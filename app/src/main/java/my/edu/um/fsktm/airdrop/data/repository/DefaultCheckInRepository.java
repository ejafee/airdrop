package my.edu.um.fsktm.airdrop.data.repository;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import java.util.List;
import java.util.UUID;
import my.edu.um.fsktm.airdrop.data.local.AirdropDatabase;
import my.edu.um.fsktm.airdrop.data.local.CheckInDao;
import my.edu.um.fsktm.airdrop.data.local.DispenserDao;
import my.edu.um.fsktm.airdrop.data.local.UserProfileDao;
import my.edu.um.fsktm.airdrop.model.Callback;
import my.edu.um.fsktm.airdrop.model.CheckInEntity;
import my.edu.um.fsktm.airdrop.model.UserProfileEntity;
import my.edu.um.fsktm.airdrop.sync.OfflineSyncWorker;

/**
 * Room-first implementation of CheckInRepository handling FR 4.1 refill check-ins with anti-spam
 * cooldown, sustainability impact math (CO2 & RM saved), and FR 1.3 atomic dispenser counter updates.
 */
public class DefaultCheckInRepository implements CheckInRepository {

    public static final long DEFAULT_COOLDOWN_MS = 10L * 60L * 1000L; // 10 minutes
    public static final double CO2_KG_PER_BOTTLE = 0.082;
    public static final double RM_SAVED_PER_BOTTLE = 2.00;
    private static final String DEFAULT_USER_ID = "demo_student_1";

    private final Context appContext;
    private final AirdropDatabase database;
    private final CheckInDao checkInDao;
    private final DispenserDao dispenserDao;
    private final UserProfileDao userProfileDao;
    private final long cooldownMs;

    public DefaultCheckInRepository(@NonNull Context context) {
        this(context, AirdropDatabase.getInstance(context), DEFAULT_COOLDOWN_MS);
    }

    public DefaultCheckInRepository(
            @NonNull Context context,
            @NonNull AirdropDatabase database,
            long cooldownMs
    ) {
        this.appContext = context.getApplicationContext();
        this.database = database;
        this.checkInDao = database.checkInDao();
        this.dispenserDao = database.dispenserDao();
        this.userProfileDao = database.userProfileDao();
        this.cooldownMs = Math.max(0L, cooldownMs);
    }

    @Override
    public LiveData<List<CheckInEntity>> getUserCheckIns(String userId) {
        String effectiveUserId = (userId == null || userId.trim().isEmpty()) ? DEFAULT_USER_ID : userId.trim();
        return checkInDao.getUserCheckIns(effectiveUserId);
    }

    @Override
    public LiveData<List<UserProfileEntity>> getFacultyLeaderboard() {
        return userProfileDao.getLeaderboard();
    }

    @Override
    public void logRefillCheckIn(CheckInEntity checkIn, double userLat, double userLng, Callback<Void> cb) {
        if (checkIn == null) {
            MainThreadCallback.error(cb, "Check-in data cannot be null.");
            return;
        }
        if (checkIn.dispenserId == null || checkIn.dispenserId.trim().isEmpty()) {
            MainThreadCallback.error(cb, "Dispenser ID is required for refill check-in.");
            return;
        }

        AirdropDatabase.DATABASE_WRITE_EXECUTOR.execute(() -> {
            try {
                long now = System.currentTimeMillis();
                String userId = (checkIn.userId == null || checkIn.userId.trim().isEmpty())
                        ? DEFAULT_USER_ID
                        : checkIn.userId.trim();
                String dispenserId = checkIn.dispenserId.trim();

                CheckInEntity lastCheckIn = checkInDao.getLastCheckInForDispenser(userId, dispenserId);
                if (lastCheckIn != null && isWithinCooldown(lastCheckIn.createdAt, now, cooldownMs)) {
                    long remainingMs = cooldownMs - (now - lastCheckIn.createdAt);
                    long remainingMinutes = Math.max(1L, (remainingMs + 59_999L) / 60_000L);
                    MainThreadCallback.error(
                            cb,
                            "Please wait " + remainingMinutes + " min before checking in at this dispenser again."
                    );
                    return;
                }

                if (checkIn.id == null || checkIn.id.trim().isEmpty()) {
                    checkIn.id = UUID.randomUUID().toString();
                }
                checkIn.userId = userId;
                checkIn.dispenserId = dispenserId;
                if (checkIn.volumeMl <= 0) {
                    checkIn.volumeMl = 500;
                }
                checkIn.bottlesEquivalent = computeBottlesEquivalent(checkIn.volumeMl);
                checkIn.co2SavedKg = computeCo2SavedKg(checkIn.bottlesEquivalent);
                checkIn.moneySavedRm = computeMoneySavedRm(checkIn.bottlesEquivalent);
                checkIn.createdAt = now;
                checkIn.isSynced = false;

                database.runInTransaction(() -> {
                    checkInDao.insert(checkIn);
                    dispenserDao.incrementBottlesAndVerify(
                            checkIn.dispenserId,
                            checkIn.bottlesEquivalent,
                            now
                    );
                    userProfileDao.incrementImpact(
                            checkIn.userId,
                            checkIn.bottlesEquivalent,
                            checkIn.co2SavedKg,
                            checkIn.moneySavedRm
                    );
                });

                OfflineSyncWorker.enqueueImmediateSync(appContext);
                MainThreadCallback.success(cb, null);
            } catch (Exception e) {
                MainThreadCallback.error(cb, e.getMessage() != null ? e.getMessage() : "Failed to log refill check-in.");
            }
        });
    }

    public static int computeBottlesEquivalent(int volumeMl) {
        return volumeMl >= 1000 ? 2 : 1;
    }

    public static double computeCo2SavedKg(int bottlesEquivalent) {
        return bottlesEquivalent * CO2_KG_PER_BOTTLE;
    }

    public static double computeMoneySavedRm(int bottlesEquivalent) {
        return bottlesEquivalent * RM_SAVED_PER_BOTTLE;
    }

    public static boolean isWithinCooldown(long lastCheckInAtMs, long nowMs, long cooldownMs) {
        return cooldownMs > 0L && lastCheckInAtMs > 0L && (nowMs - lastCheckInAtMs) < cooldownMs;
    }
}
