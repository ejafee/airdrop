package my.edu.um.fsktm.airdrop.ai;

import java.util.List;
import my.edu.um.fsktm.airdrop.model.AiSummaryResult;
import my.edu.um.fsktm.airdrop.model.BottleScanResult;
import my.edu.um.fsktm.airdrop.model.Callback;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;

public interface AiService {
    void summarizeTickets(List<ReportTicketEntity> openTickets, Callback<AiSummaryResult> cb);
    void estimateBottleFromImage(byte[] jpegBytes, Callback<BottleScanResult> cb);
}
