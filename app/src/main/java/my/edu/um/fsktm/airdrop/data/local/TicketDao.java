package my.edu.um.fsktm.airdrop.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;

@Dao
public interface TicketDao {

    @Query("SELECT * FROM report_tickets ORDER BY updatedAt DESC, createdAt DESC")
    LiveData<List<ReportTicketEntity>> getAllTickets();

    @Query("SELECT * FROM report_tickets WHERE status != 'RESOLVED' ORDER BY priorityCount DESC, updatedAt DESC")
    List<ReportTicketEntity> getOpenTickets();

    @Query("SELECT * FROM report_tickets WHERE status != 'RESOLVED' ORDER BY priorityCount DESC, updatedAt DESC")
    LiveData<List<ReportTicketEntity>> getOpenTicketsLive();

    @Query("SELECT * FROM report_tickets WHERE isSynced = 0 ORDER BY updatedAt ASC")
    List<ReportTicketEntity> getUnsyncedTickets();

    @Query("SELECT * FROM report_tickets WHERE id = :id LIMIT 1")
    ReportTicketEntity getTicketByIdSync(String id);

    @Query("SELECT COUNT(*) FROM report_tickets")
    int countSync();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(ReportTicketEntity ticket);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsertAll(List<ReportTicketEntity> tickets);

    @Query("UPDATE report_tickets SET status = :status, assignedTechName = :techName, updatedAt = :updatedAt, isSynced = :isSynced WHERE id = :ticketId")
    int updateStatusAndTech(String ticketId, String status, String techName, long updatedAt, boolean isSynced);

    @Query("UPDATE report_tickets SET status = 'RESOLVED', postRepairPhotoUrl = :photoUrl, resolutionNote = :note, updatedAt = :updatedAt, isSynced = :isSynced WHERE id = :ticketId")
    int resolveTicket(String ticketId, String photoUrl, String note, long updatedAt, boolean isSynced);

    @Query("UPDATE report_tickets SET isSynced = 1 WHERE id = :ticketId")
    void markSynced(String ticketId);

    @Query("UPDATE report_tickets SET postRepairPhotoUrl = :remotePhotoUrl, isSynced = 1 WHERE id = :ticketId")
    void markSyncedWithPhoto(String ticketId, String remotePhotoUrl);
}
