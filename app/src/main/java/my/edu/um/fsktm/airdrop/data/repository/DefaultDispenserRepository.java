package my.edu.um.fsktm.airdrop.data.repository;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import java.util.List;
import java.util.UUID;
import my.edu.um.fsktm.airdrop.data.local.AirdropDatabase;
import my.edu.um.fsktm.airdrop.data.local.DispenserDao;
import my.edu.um.fsktm.airdrop.data.local.DispenserRequestDao;
import my.edu.um.fsktm.airdrop.data.remote.FirestoreHelper;
import my.edu.um.fsktm.airdrop.model.Callback;
import my.edu.um.fsktm.airdrop.model.DispenserEntity;
import my.edu.um.fsktm.airdrop.model.DispenserRequestEntity;
import my.edu.um.fsktm.airdrop.sync.OfflineSyncWorker;

/**
 * Room-first implementation of DispenserRepository with Firestore/Storage sync via OfflineSyncWorker.
 * Satisfies NFR 1 (instant local cache reads) and FR 1.4 / FR 5.1 community dispenser workflows.
 */
public class DefaultDispenserRepository implements DispenserRepository {

    private final Context appContext;
    private final AirdropDatabase database;
    private final DispenserDao dispenserDao;
    private final DispenserRequestDao requestDao;
    private final FirestoreHelper firestoreHelper;

    public DefaultDispenserRepository(@NonNull Context context) {
        this(context, AirdropDatabase.getInstance(context));
    }

    public DefaultDispenserRepository(@NonNull Context context, @NonNull AirdropDatabase database) {
        this.appContext = context.getApplicationContext();
        this.database = database;
        this.dispenserDao = database.dispenserDao();
        this.requestDao = database.dispenserRequestDao();
        this.firestoreHelper = new FirestoreHelper(this.appContext);
    }

    @Override
    public LiveData<List<DispenserEntity>> getAllDispensers() {
        refreshFromRemoteIfConfigured();
        return dispenserDao.getAllDispensers();
    }

    @Override
    public LiveData<List<DispenserEntity>> getFsktmDispensers() {
        return dispenserDao.getFsktmDispensers();
    }

    @Override
    public LiveData<DispenserEntity> getDispenserById(String id) {
        return dispenserDao.getDispenserById(id);
    }

    @Override
    public void submitNewDispenserRequest(
            DispenserRequestEntity request,
            String localPhotoPath,
            Callback<Void> cb
    ) {
        if (request == null) {
            MainThreadCallback.error(cb, "Dispenser request cannot be null.");
            return;
        }
        String resolvedPhoto = (localPhotoPath != null && !localPhotoPath.trim().isEmpty())
                ? localPhotoPath.trim()
                : (request.verificationPhotoUrl != null ? request.verificationPhotoUrl.trim() : "");
        if (resolvedPhoto.isEmpty()) {
            MainThreadCallback.error(cb, "Verification photo is required to add a new dispenser.");
            return;
        }

        AirdropDatabase.DATABASE_WRITE_EXECUTOR.execute(() -> {
            try {
                if (request.id == null || request.id.trim().isEmpty()) {
                    request.id = UUID.randomUUID().toString();
                }
                request.verificationPhotoUrl = resolvedPhoto;
                request.reviewStatus = "PENDING";
                request.createdAt = System.currentTimeMillis();
                request.isSynced = false;

                requestDao.upsert(request);
                OfflineSyncWorker.enqueueImmediateSync(appContext);
                MainThreadCallback.success(cb, null);
            } catch (Exception e) {
                MainThreadCallback.error(cb, e.getMessage() != null ? e.getMessage() : "Failed to save dispenser request.");
            }
        });
    }

    @Override
    public LiveData<List<DispenserRequestEntity>> getPendingDispenserRequests() {
        return requestDao.getPendingRequests();
    }

    @Override
    public void reviewDispenserRequest(String requestId, boolean approve, Callback<Void> cb) {
        if (requestId == null || requestId.trim().isEmpty()) {
            MainThreadCallback.error(cb, "Request ID is required.");
            return;
        }

        AirdropDatabase.DATABASE_WRITE_EXECUTOR.execute(() -> {
            try {
                DispenserRequestEntity req = requestDao.getRequestByIdSync(requestId);
                if (req == null) {
                    MainThreadCallback.error(cb, "Request not found: " + requestId);
                    return;
                }

                String newStatus = approve ? "APPROVED" : "REJECTED";
                long now = System.currentTimeMillis();
                database.runInTransaction(() -> {
                    requestDao.updateReviewStatus(requestId, newStatus, false);
                    if (approve) {
                        String faculty = req.faculty != null ? req.faculty.trim() : "UM Campus";
                        String blockFloor = req.blockFloor != null ? req.blockFloor.trim() : "";
                        String displayName = (faculty + " " + blockFloor).trim();
                        DispenserEntity promoted = new DispenserEntity(
                                "um_" + req.id,
                                displayName.isEmpty() ? "Community Dispenser" : displayName,
                                faculty,
                                blockFloor,
                                "",
                                "Community verified",
                                req.latitude,
                                req.longitude,
                                "WORKING",
                                req.hasCold,
                                req.hasHot,
                                req.hasAmbient,
                                0,
                                now,
                                req.optionalPanoramaUrl != null ? req.optionalPanoramaUrl : "",
                                false
                        );
                        dispenserDao.upsert(promoted);
                    }
                });

                OfflineSyncWorker.enqueueImmediateSync(appContext);
                MainThreadCallback.success(cb, null);
            } catch (Exception e) {
                MainThreadCallback.error(cb, e.getMessage() != null ? e.getMessage() : "Failed to review dispenser request.");
            }
        });
    }

    private void refreshFromRemoteIfConfigured() {
        if (!firestoreHelper.isAvailable()) {
            return;
        }
        AirdropDatabase.DATABASE_WRITE_EXECUTOR.execute(() -> {
            try {
                List<DispenserEntity> remoteDispensers = firestoreHelper.fetchDispensersBlocking();
                if (!remoteDispensers.isEmpty()) {
                    dispenserDao.upsertAll(remoteDispensers);
                }
            } catch (Exception ignored) {
                // Keep cached Room data seamlessly when offline
            }
        });
    }
}
