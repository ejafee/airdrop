package my.edu.um.fsktm.airdrop.data.repository;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import java.util.UUID;
import my.edu.um.fsktm.airdrop.data.local.AirdropDatabase;
import my.edu.um.fsktm.airdrop.data.local.SeedDatabaseCallback;
import my.edu.um.fsktm.airdrop.data.local.UserProfileDao;
import my.edu.um.fsktm.airdrop.data.remote.FirebaseConfigGuard;
import my.edu.um.fsktm.airdrop.data.remote.FirestoreHelper;
import my.edu.um.fsktm.airdrop.model.Callback;
import my.edu.um.fsktm.airdrop.model.UserProfileEntity;

/**
 * Firebase Auth + local Room fallback implementation of AuthRepository.
 * Supports student@siswa.um.edu.my (STUDENT), jpphb@um.edu.my (ADMIN), and instant live
 * toggleDemoAdminMode() switching for demonstrations.
 */
public class DefaultAuthRepository implements AuthRepository {

    private static final String PREFS_NAME = "airdrop_auth_prefs";
    private static final String KEY_CURRENT_UID = "current_uid";
    private static final String SIGNED_OUT_SENTINEL = "__SIGNED_OUT__";
    private static final String DEFAULT_DEMO_UID = "demo_student_1";

    private final Context appContext;
    private final SharedPreferences prefs;
    private final AirdropDatabase database;
    private final UserProfileDao userProfileDao;
    private final FirestoreHelper firestoreHelper;
    private final MutableLiveData<UserProfileEntity> currentUserLive = new MutableLiveData<>();

    public DefaultAuthRepository(@NonNull Context context) {
        this(context, AirdropDatabase.getInstance(context));
    }

    public DefaultAuthRepository(@NonNull Context context, @NonNull AirdropDatabase database) {
        this.appContext = context.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.database = database;
        this.userProfileDao = database.userProfileDao();
        this.firestoreHelper = new FirestoreHelper(this.appContext);
        restoreInitialUser();
    }

    private void restoreInitialUser() {
        AirdropDatabase.DATABASE_WRITE_EXECUTOR.execute(() -> {
            SeedDatabaseCallback.seedIfNeeded(appContext, database);
            String savedUid = prefs.getString(KEY_CURRENT_UID, DEFAULT_DEMO_UID);
            if (SIGNED_OUT_SENTINEL.equals(savedUid)) {
                currentUserLive.postValue(null);
                return;
            }
            UserProfileEntity profile = savedUid != null ? userProfileDao.getUserSync(savedUid) : null;
            if (profile == null) {
                profile = userProfileDao.getUserSync(DEFAULT_DEMO_UID);
            }
            if (profile == null) {
                profile = new UserProfileEntity(
                        DEFAULT_DEMO_UID,
                        "Airdrop Student",
                        "student@siswa.um.edu.my",
                        "FSKTM",
                        "STUDENT",
                        48,
                        3.936,
                        96.0,
                        14
                );
                userProfileDao.upsert(profile);
            }
            prefs.edit().putString(KEY_CURRENT_UID, profile.uid).apply();
            currentUserLive.postValue(copyOf(profile));
        });
    }

    @Override
    public LiveData<UserProfileEntity> getCurrentUser() {
        return currentUserLive;
    }

    @Override
    public void signIn(String email, String password, Callback<UserProfileEntity> cb) {
        if (email == null || email.trim().isEmpty()) {
            MainThreadCallback.error(cb, "Email is required.");
            return;
        }
        String normalizedEmail = email.trim().toLowerCase();
        String safePassword = password != null ? password : "";

        if (FirebaseConfigGuard.isFirebaseConfigured(appContext)) {
            try {
                FirebaseAuth.getInstance()
                        .signInWithEmailAndPassword(normalizedEmail, safePassword)
                        .addOnSuccessListener(authResult -> {
                            FirebaseUser fbUser = authResult.getUser();
                            String uid = fbUser != null ? fbUser.getUid() : UUID.randomUUID().toString();
                            AirdropDatabase.DATABASE_WRITE_EXECUTOR.execute(() -> {
                                UserProfileEntity profile = resolveOrCreateProfile(uid, null, normalizedEmail, null);
                                persistAndPublish(profile);
                                MainThreadCallback.success(cb, copyOf(profile));
                            });
                        })
                        .addOnFailureListener(e -> MainThreadCallback.error(
                                cb,
                                e.getMessage() != null ? e.getMessage() : "Firebase sign-in failed."
                        ));
                return;
            } catch (Throwable ignored) {
                // Fall through cleanly to local Room auth fallback
            }
        }

        AirdropDatabase.DATABASE_WRITE_EXECUTOR.execute(() -> {
            try {
                UserProfileEntity existing = userProfileDao.getUserByEmailSync(normalizedEmail);
                UserProfileEntity profile;
                if (existing != null) {
                    profile = existing;
                } else {
                    boolean isAdminEmail = normalizedEmail.contains("jpphb") || normalizedEmail.contains("admin");
                    profile = new UserProfileEntity(
                            UUID.randomUUID().toString(),
                            isAdminEmail ? "JPPHB Facilities Officer" : "UM Student",
                            normalizedEmail,
                            isAdminEmail ? "JPPHB" : "FSKTM",
                            isAdminEmail ? "ADMIN" : "STUDENT",
                            0,
                            0.0,
                            0.0,
                            0
                    );
                    userProfileDao.upsert(profile);
                }
                persistAndPublish(profile);
                MainThreadCallback.success(cb, copyOf(profile));
            } catch (Exception e) {
                MainThreadCallback.error(cb, e.getMessage() != null ? e.getMessage() : "Local sign-in failed.");
            }
        });
    }

    @Override
    public void register(
            String name,
            String email,
            String password,
            String faculty,
            Callback<UserProfileEntity> cb
    ) {
        if (name == null || name.trim().isEmpty()) {
            MainThreadCallback.error(cb, "Display name is required.");
            return;
        }
        if (email == null || email.trim().isEmpty()) {
            MainThreadCallback.error(cb, "Email is required.");
            return;
        }

        String trimmedName = name.trim();
        String normalizedEmail = email.trim().toLowerCase();
        String safeFaculty = (faculty == null || faculty.trim().isEmpty()) ? "FSKTM" : faculty.trim();
        String safePassword = password != null ? password : "";

        if (FirebaseConfigGuard.isFirebaseConfigured(appContext)) {
            try {
                FirebaseAuth.getInstance()
                        .createUserWithEmailAndPassword(normalizedEmail, safePassword)
                        .addOnSuccessListener(authResult -> {
                            FirebaseUser fbUser = authResult.getUser();
                            String uid = fbUser != null ? fbUser.getUid() : UUID.randomUUID().toString();
                            AirdropDatabase.DATABASE_WRITE_EXECUTOR.execute(() -> {
                                UserProfileEntity profile = resolveOrCreateProfile(
                                        uid, trimmedName, normalizedEmail, safeFaculty
                                );
                                persistAndPublish(profile);
                                MainThreadCallback.success(cb, copyOf(profile));
                            });
                        })
                        .addOnFailureListener(e -> MainThreadCallback.error(
                                cb,
                                e.getMessage() != null ? e.getMessage() : "Firebase registration failed."
                        ));
                return;
            } catch (Throwable ignored) {
                // Fall through cleanly to local Room registration
            }
        }

        AirdropDatabase.DATABASE_WRITE_EXECUTOR.execute(() -> {
            try {
                UserProfileEntity profile = new UserProfileEntity(
                        UUID.randomUUID().toString(),
                        trimmedName,
                        normalizedEmail,
                        safeFaculty,
                        "STUDENT",
                        0,
                        0.0,
                        0.0,
                        0
                );
                userProfileDao.upsert(profile);
                persistAndPublish(profile);
                MainThreadCallback.success(cb, copyOf(profile));
            } catch (Exception e) {
                MainThreadCallback.error(cb, e.getMessage() != null ? e.getMessage() : "Local registration failed.");
            }
        });
    }

    @Override
    public void toggleDemoAdminMode(boolean isAdmin) {
        String targetRole = isAdmin ? "ADMIN" : "STUDENT";
        UserProfileEntity current = currentUserLive.getValue();
        if (current != null) {
            UserProfileEntity updated = copyOf(current);
            updated.role = targetRole;
            currentUserLive.postValue(updated);
            AirdropDatabase.DATABASE_WRITE_EXECUTOR.execute(() -> {
                userProfileDao.updateRole(updated.uid, targetRole);
                syncUserBestEffort(updated);
            });
            return;
        }

        AirdropDatabase.DATABASE_WRITE_EXECUTOR.execute(() -> {
            String savedUid = prefs.getString(KEY_CURRENT_UID, DEFAULT_DEMO_UID);
            String lookupUid = (savedUid == null || SIGNED_OUT_SENTINEL.equals(savedUid))
                    ? DEFAULT_DEMO_UID
                    : savedUid;
            UserProfileEntity loaded = userProfileDao.getUserSync(lookupUid);
            if (loaded == null) {
                loaded = new UserProfileEntity(
                        DEFAULT_DEMO_UID,
                        isAdmin ? "JPPHB Facilities Officer" : "Airdrop Student",
                        isAdmin ? "jpphb@um.edu.my" : "student@siswa.um.edu.my",
                        isAdmin ? "JPPHB" : "FSKTM",
                        targetRole,
                        48,
                        3.936,
                        96.0,
                        14
                );
                userProfileDao.upsert(loaded);
            } else {
                loaded.role = targetRole;
                userProfileDao.updateRole(loaded.uid, targetRole);
            }
            persistAndPublish(loaded);
            syncUserBestEffort(loaded);
        });
    }

    @Override
    public void signOut() {
        if (FirebaseConfigGuard.isFirebaseConfigured(appContext)) {
            try {
                FirebaseAuth.getInstance().signOut();
            } catch (Throwable ignored) {
                // Ignore if FirebaseAuth unavailable
            }
        }
        prefs.edit().putString(KEY_CURRENT_UID, SIGNED_OUT_SENTINEL).apply();
        currentUserLive.postValue(null);
    }

    private UserProfileEntity resolveOrCreateProfile(
            @NonNull String uid,
            @Nullable String displayName,
            @NonNull String email,
            @Nullable String faculty
    ) {
        UserProfileEntity remote = null;
        try {
            remote = firestoreHelper.fetchUserBlocking(uid);
        } catch (Exception ignored) {
            // Fall back to local Room profile
        }
        if (remote != null) {
            userProfileDao.upsert(remote);
            return remote;
        }

        UserProfileEntity local = userProfileDao.getUserSync(uid);
        if (local == null) {
            local = userProfileDao.getUserByEmailSync(email);
        }
        if (local != null) {
            return local;
        }

        boolean isAdminEmail = email.contains("jpphb") || email.contains("admin");
        UserProfileEntity created = new UserProfileEntity(
                uid,
                (displayName != null && !displayName.isEmpty())
                        ? displayName
                        : (isAdminEmail ? "JPPHB Facilities Officer" : "UM Student"),
                email,
                (faculty != null && !faculty.isEmpty()) ? faculty : (isAdminEmail ? "JPPHB" : "FSKTM"),
                isAdminEmail ? "ADMIN" : "STUDENT",
                0,
                0.0,
                0.0,
                0
        );
        userProfileDao.upsert(created);
        syncUserBestEffort(created);
        return created;
    }

    private void persistAndPublish(@NonNull UserProfileEntity profile) {
        prefs.edit().putString(KEY_CURRENT_UID, profile.uid).apply();
        currentUserLive.postValue(copyOf(profile));
    }

    private void syncUserBestEffort(@NonNull UserProfileEntity profile) {
        if (!firestoreHelper.isAvailable()) return;
        try {
            firestoreHelper.upsertUserBlocking(profile);
        } catch (Exception ignored) {
            // Local Room holds latest state safely
        }
    }

    @NonNull
    private static UserProfileEntity copyOf(@NonNull UserProfileEntity src) {
        return new UserProfileEntity(
                src.uid,
                src.displayName,
                src.email,
                src.faculty,
                src.role,
                src.totalBottlesSaved,
                src.totalCo2Kg,
                src.totalMoneyRm,
                src.streakDays
        );
    }
}
