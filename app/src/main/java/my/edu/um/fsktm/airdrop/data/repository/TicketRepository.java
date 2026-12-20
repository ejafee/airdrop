package my.edu.um.fsktm.airdrop.data.repository;

import androidx.lifecycle.LiveData;
import java.util.List;
import my.edu.um.fsktm.airdrop.model.Callback;
import my.edu.um.fsktm.airdrop.model.MergeResult;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;

public interface TicketRepository {
    LiveData<List<ReportTicketEntity>> getAllTickets();
    void submitOrMergeTicket(ReportTicketEntity ticket, Callback<MergeResult> cb);
    void assignTechnician(String ticketId, String techName, Callback<Void> cb);
    void resolveTicket(String ticketId, String localPhotoPath, String note, Callback<Void> cb);
}
