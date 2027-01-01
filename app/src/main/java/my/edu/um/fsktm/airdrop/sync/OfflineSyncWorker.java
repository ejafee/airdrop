package my.edu.um.fsktm.airdrop.sync;

import android.content.Context;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.WorkRequest;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import java.util.List;
import java.util.concurrent.TimeUnit;
import my.edu.um.fsktm.airdrop.data.local.AirdropDatabase;
import my.edu.um.fsktm.airdrop.data.remote.FirebaseConfigGuard;
import my.edu.um.fsktm.airdrop.data.remote.FirestoreHelper;
import my.edu.um.fsktm.airdrop.data.remote.StorageHelper;
import my.edu.um.fsktm.airdrop.model.CheckInEntity;
import my.edu.um.fsktm.airdrop.model.DispenserEntity;
import my.edu.um.fsktm.airdrop.model.DispenserRequestEntity;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;
import my.edu.um.fsktm.airdrop.model.UserProfileEntity;

/**
 * WorkManager offline sync engine (NFR 2).
 * Flushes all unsynced Room rows (report_tickets, dispenser_requests, check_ins) to Firebase
 * Storage + Cloud Firestore and marks each row isSynced = true on success.
 * Returns Result.retry() on transient failure so zero offline drafts are lost.
 */
public class OfflineSyncWorker extends Worker {

    private static final String TAG = "OfflineSyncWorker";
    public static final String UNIQUE_WORK_NAME = "airdrop_offline_sync";

    public OfflineSyncWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    public static void enqueueImmediateSync(@NonNull Context context) {
        try {
            Constraints constraints = new Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build();

            OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(OfflineSyncWorker.class)
                    .setConstraints(constraints)
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, WorkRequest.MIN_BACKOFF_MILLIS, TimeUnit.MILLISECONDS)
                    .build();

            WorkManager.getInstance(context.getApplicationContext())
                    .enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.REPLACE, request);
        } catch (Throwable t) {
            Log.w(TAG, "Unable to enqueue OfflineSyncWorker (WorkManager may not be initialized in tests)", t);
        }
    }

    @NonNull
    @Override
    public Result doWork() {
        Context appContext = getApplicationContext();
        if (!FirebaseConfigGuard.isFirebaseConfigured(appContext)) {
            Log.d(TAG, "Firebase not configured; keeping offline rows safely queued in Room.");
            return Result.success();
        }

        AirdropDatabase db = AirdropDatabase.getInstance(appContext);
        FirestoreHelper firestore = new FirestoreHelper(appContext);
        StorageHelper storage = new StorageHelper(appContext);

        try {
            syncUnsyncedTickets(db, firestore, storage);
            syncUnsyncedDispenserRequests(db, firestore, storage);
            syncUnsyncedCheckIns(db, firestore);
            return Result.success();
        } catch (Exception e) {
            Log.w(TAG, "Transient error while syncing offline queue; scheduling retry.", e);
            return Result.retry();
        }
    }

    private void syncUnsyncedTickets(
            @NonNull AirdropDatabase db,
            @NonNull FirestoreHelper firestore,
            @NonNull StorageHelper storage
    ) throws Exception {
        List<ReportTicketEntity> unsyncedTickets = db.ticketDao().getUnsyncedTickets();
        for (ReportTicketEntity ticket : unsyncedTickets) {
            String photoUrl = ticket.postRepairPhotoUrl;
            if (photoUrl != null && !photoUrl.trim().isEmpty() && !StorageHelper.isRemoteUrl(photoUrl)) {
                photoUrl = storage.uploadPostRepairPhotoBlocking(ticket.id, photoUrl);
                ticket.postRepairPhotoUrl = photoUrl;
            }
            if (firestore.upsertTicketBlocking(ticket)) {
                if (photoUrl != null && !photoUrl.isEmpty()) {
                    db.ticketDao().markSyncedWithPhoto(ticket.id, photoUrl);
                } else {
                    db.ticketDao().markSynced(ticket.id);
                }
            }
        }
    }

    private void syncUnsyncedDispenserRequests(
            @NonNull AirdropDatabase db,
            @NonNull FirestoreHelper firestore,
            @NonNull StorageHelper storage
    ) throws Exception {
        List<DispenserRequestEntity> unsyncedRequests = db.dispenserRequestDao().getUnsyncedRequests();
        for (DispenserRequestEntity req : unsyncedRequests) {
            String verifyUrl = req.verificationPhotoUrl;
            if (verifyUrl != null && !verifyUrl.trim().isEmpty() && !StorageHelper.isRemoteUrl(verifyUrl)) {
                verifyUrl = storage.uploadVerificationPhotoBlocking(req.id, verifyUrl);
                req.verificationPhotoUrl = verifyUrl;
            }
            String panoUrl = req.optionalPanoramaUrl;
            if (panoUrl != null && !panoUrl.trim().isEmpty() && !StorageHelper.isRemoteUrl(panoUrl)) {
                panoUrl = storage.uploadOptionalPanoramaBlocking(req.id, panoUrl);
                req.optionalPanoramaUrl = panoUrl;
            }
            if (firestore.upsertDispenserRequestBlocking(req)) {
                db.dispenserRequestDao().markSyncedWithMedia(req.id, req.verificationPhotoUrl, req.optionalPanoramaUrl);
            }
            if ("APPROVED".equalsIgnoreCase(req.reviewStatus)) {
                DispenserEntity promoted = db.dispenserDao().getDispenserByIdSync("um_" + req.id);
                if (promoted != null) {
                    firestore.upsertDispenserBlocking(promoted);
                }
            }
        }
    }

    private void syncUnsyncedCheckIns(
            @NonNull AirdropDatabase db,
            @NonNull FirestoreHelper firestore
    ) throws Exception {
        List<CheckInEntity> unsyncedCheckIns = db.checkInDao().getUnsyncedCheckIns();
        for (CheckInEntity checkIn : unsyncedCheckIns) {
            if (firestore.upsertCheckInBlocking(checkIn)) {
                db.checkInDao().markSynced(checkIn.id);
            }
            if (checkIn.dispenserId != null && !checkIn.dispenserId.isEmpty()) {
                DispenserEntity dispenser = db.dispenserDao().getDispenserByIdSync(checkIn.dispenserId);
                if (dispenser != null) {
                    firestore.upsertDispenserBlocking(dispenser);
                }
            }
            if (checkIn.userId != null && !checkIn.userId.isEmpty()) {
                UserProfileEntity user = db.userProfileDao().getUserSync(checkIn.userId);
                if (user != null) {
                    firestore.upsertUserBlocking(user);
                }
            }
        }
    }
}
