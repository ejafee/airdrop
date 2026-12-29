package my.edu.um.fsktm.airdrop.data.repository;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import java.util.List;
import my.edu.um.fsktm.airdrop.data.local.AirdropDatabase;
import my.edu.um.fsktm.airdrop.data.local.TicketDao;
import my.edu.um.fsktm.airdrop.data.remote.AirdropMessagingService;
import my.edu.um.fsktm.airdrop.data.remote.FirestoreHelper;
import my.edu.um.fsktm.airdrop.model.Callback;
import my.edu.um.fsktm.airdrop.model.MergeResult;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;
import my.edu.um.fsktm.airdrop.sync.GeoUtils;
import my.edu.um.fsktm.airdrop.sync.OfflineSyncWorker;

/**
 * Room-first implementation of TicketRepository with FR 2.2 5-meter duplicate report merging,
 * FR 2.3 status notifications, FR 5.1 technician assignment, FR 5.2 photo/note closure validation,
 * and NFR 2 offline WorkManager queueing.
 */
public class DefaultTicketRepository implements TicketRepository {

    private final Context appContext;
    private final TicketDao ticketDao;
    private final FirestoreHelper firestoreHelper;

    public DefaultTicketRepository(@NonNull Context context) {
        this(context, AirdropDatabase.getInstance(context));
    }

    public DefaultTicketRepository(@NonNull Context context, @NonNull AirdropDatabase database) {
        this.appContext = context.getApplicationContext();
        this.ticketDao = database.ticketDao();
        this.firestoreHelper = new FirestoreHelper(this.appContext);
    }

    @Override
    public LiveData<List<ReportTicketEntity>> getAllTickets() {
        refreshFromRemoteIfConfigured();
        return ticketDao.getAllTickets();
    }

    @Override
    public void submitOrMergeTicket(ReportTicketEntity ticket, Callback<MergeResult> cb) {
        if (ticket == null) {
            MainThreadCallback.error(cb, "Ticket cannot be null.");
            return;
        }

        AirdropDatabase.DATABASE_WRITE_EXECUTOR.execute(() -> {
            try {
                long now = System.currentTimeMillis();
                List<ReportTicketEntity> openTickets = ticketDao.getOpenTickets();
                ReportTicketEntity duplicate = findDuplicateOpenTicket(ticket, openTickets);

                if (duplicate != null) {
                    duplicate.priorityCount = Math.max(1, duplicate.priorityCount) + 1;
                    duplicate.updatedAt = now;
                    duplicate.isSynced = false;
                    if (duplicate.priorityCount >= 3) {
                        duplicate.urgencyLevel = "URGENT";
                    }
                    ticketDao.upsert(duplicate);
                    OfflineSyncWorker.enqueueImmediateSync(appContext);
                    AirdropMessagingService.showLocalTicketStatusNotification(
                            appContext,
                            duplicate.id,
                            duplicate.status,
                            "Merged duplicate report. Priority count is now " + duplicate.priorityCount + "."
                    );
                    MainThreadCallback.success(cb, new MergeResult(true, duplicate.id, duplicate.priorityCount));
                    return;
                }

                if (ticket.id == null || ticket.id.trim().isEmpty()) {
                    ticket.id = generateUniqueTicketId();
                }
                if (ticket.status == null || ticket.status.trim().isEmpty()) {
                    ticket.status = "SUBMITTED";
                }
                if (ticket.urgencyLevel == null || ticket.urgencyLevel.trim().isEmpty()) {
                    ticket.urgencyLevel = "MODERATE";
                }
                ticket.priorityCount = Math.max(1, ticket.priorityCount);
                ticket.createdAt = now;
                ticket.updatedAt = now;
                ticket.isSynced = false;

                ticketDao.upsert(ticket);
                OfflineSyncWorker.enqueueImmediateSync(appContext);
                AirdropMessagingService.showLocalTicketStatusNotification(
                        appContext,
                        ticket.id,
                        ticket.status,
                        "Fault report submitted for " + ticket.faculty + " (" + ticket.category + ")."
                );
                MainThreadCallback.success(cb, new MergeResult(false, ticket.id, ticket.priorityCount));
            } catch (Exception e) {
                MainThreadCallback.error(cb, e.getMessage() != null ? e.getMessage() : "Failed to submit ticket.");
            }
        });
    }

    @Override
    public void assignTechnician(String ticketId, String techName, Callback<Void> cb) {
        if (ticketId == null || ticketId.trim().isEmpty()) {
            MainThreadCallback.error(cb, "Ticket ID is required.");
            return;
        }
        if (techName == null || techName.trim().isEmpty()) {
            MainThreadCallback.error(cb, "Technician name is required.");
            return;
        }

        AirdropDatabase.DATABASE_WRITE_EXECUTOR.execute(() -> {
            try {
                long now = System.currentTimeMillis();
                String trimmedTech = techName.trim();
                int updated = ticketDao.updateStatusAndTech(ticketId, "ASSIGNED", trimmedTech, now, false);
                if (updated == 0) {
                    MainThreadCallback.error(cb, "Ticket not found: " + ticketId);
                    return;
                }
                OfflineSyncWorker.enqueueImmediateSync(appContext);
                AirdropMessagingService.showLocalTicketStatusNotification(
                        appContext,
                        ticketId,
                        "ASSIGNED",
                        "Technician " + trimmedTech + " has been assigned to this repair."
                );
                MainThreadCallback.success(cb, null);
            } catch (Exception e) {
                MainThreadCallback.error(cb, e.getMessage() != null ? e.getMessage() : "Failed to assign technician.");
            }
        });
    }

    @Override
    public void resolveTicket(String ticketId, String localPhotoPath, String note, Callback<Void> cb) {
        if (ticketId == null || ticketId.trim().isEmpty()) {
            MainThreadCallback.error(cb, "Ticket ID is required.");
            return;
        }
        if (localPhotoPath == null || localPhotoPath.trim().isEmpty()) {
            MainThreadCallback.error(cb, "Post-repair photo is required before closing a ticket (FR 5.2).");
            return;
        }
        if (note == null || note.trim().isEmpty()) {
            MainThreadCallback.error(cb, "Resolution note is required before closing a ticket (FR 5.2).");
            return;
        }

        AirdropDatabase.DATABASE_WRITE_EXECUTOR.execute(() -> {
            try {
                long now = System.currentTimeMillis();
                String trimmedPhoto = localPhotoPath.trim();
                String trimmedNote = note.trim();
                int updated = ticketDao.resolveTicket(ticketId, trimmedPhoto, trimmedNote, now, false);
                if (updated == 0) {
                    MainThreadCallback.error(cb, "Ticket not found: " + ticketId);
                    return;
                }
                OfflineSyncWorker.enqueueImmediateSync(appContext);
                AirdropMessagingService.showLocalTicketStatusNotification(
                        appContext,
                        ticketId,
                        "RESOLVED",
                        "Dispenser repair completed: " + trimmedNote
                );
                MainThreadCallback.success(cb, null);
            } catch (Exception e) {
                MainThreadCallback.error(cb, e.getMessage() != null ? e.getMessage() : "Failed to resolve ticket.");
            }
        });
    }

    /**
     * Pure duplicate matching rule for FR 2.2:
     * Matches an open ticket if either within <= 5.0m (Haversine) OR targeting the same dispenser and fault category.
     */
    @Nullable
    public static ReportTicketEntity findDuplicateOpenTicket(
            @NonNull ReportTicketEntity incoming,
            @Nullable List<ReportTicketEntity> openTickets
    ) {
        if (openTickets == null) return null;
        for (ReportTicketEntity existing : openTickets) {
            if ("RESOLVED".equalsIgnoreCase(existing.status)) {
                continue;
            }
            if (isDuplicateMatch(incoming, existing)) {
                return existing;
            }
        }
        return null;
    }

    public static boolean isDuplicateMatch(
            @NonNull ReportTicketEntity incoming,
            @NonNull ReportTicketEntity existing
    ) {
        boolean hasCoordsIncoming = incoming.latitude != 0.0 || incoming.longitude != 0.0;
        boolean hasCoordsExisting = existing.latitude != 0.0 || existing.longitude != 0.0;
        if (hasCoordsIncoming && hasCoordsExisting
                && GeoUtils.isWithinMergeRadius(incoming.latitude, incoming.longitude, existing.latitude, existing.longitude)) {
            return true;
        }
        boolean sameDispenser = incoming.dispenserId != null && !incoming.dispenserId.trim().isEmpty()
                && existing.dispenserId != null
                && incoming.dispenserId.trim().equalsIgnoreCase(existing.dispenserId.trim());
        boolean sameCategory = incoming.category != null && !incoming.category.trim().isEmpty()
                && existing.category != null
                && incoming.category.trim().equalsIgnoreCase(existing.category.trim());
        return sameDispenser && sameCategory;
    }

    private String generateUniqueTicketId() {
        int suffix = 4100 + ticketDao.countSync();
        String candidate = "UM-" + suffix;
        while (ticketDao.getTicketByIdSync(candidate) != null) {
            suffix++;
            candidate = "UM-" + suffix;
        }
        return candidate;
    }

    private void refreshFromRemoteIfConfigured() {
        if (!firestoreHelper.isAvailable()) {
            return;
        }
        AirdropDatabase.DATABASE_WRITE_EXECUTOR.execute(() -> {
            try {
                List<ReportTicketEntity> remoteTickets = firestoreHelper.fetchTicketsBlocking();
                for (ReportTicketEntity remote : remoteTickets) {
                    ReportTicketEntity local = ticketDao.getTicketByIdSync(remote.id);
                    if (local == null || (local.isSynced && remote.updatedAt >= local.updatedAt)) {
                        ticketDao.upsert(remote);
                    }
                }
            } catch (Exception ignored) {
                // Keep local Room tickets when offline
            }
        });
    }
}
