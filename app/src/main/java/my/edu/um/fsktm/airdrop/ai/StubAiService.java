package my.edu.um.fsktm.airdrop.ai;

import java.util.Collections;
import java.util.List;
import my.edu.um.fsktm.airdrop.model.AiSummaryResult;
import my.edu.um.fsktm.airdrop.model.BottleScanResult;
import my.edu.um.fsktm.airdrop.model.Callback;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;

/**
 * Wave 0 placeholder AI service. Faeyza replaces this with GeminiAiService on feat/ai-admin-auth.
 */
public class StubAiService implements AiService {
    @Override
    public void summarizeTickets(List<ReportTicketEntity> openTickets, Callback<AiSummaryResult> cb) {
        int count = openTickets != null ? openTickets.size() : 0;
        cb.onSuccess(new AiSummaryResult(
                "Wave 0 preview: " + count + " open tickets ready for AI summarization.",
                0,
                0,
                Collections.singletonList("Connect GeminiAiService in Module 3"),
                true
        ));
    }

    @Override
    public void estimateBottleFromImage(byte[] jpegBytes, Callback<BottleScanResult> cb) {
        cb.onSuccess(new BottleScanResult(500, 0.0, "Fallback 500ml (connect GeminiAiService)", 0.082, 2.0, true));
    }
}
