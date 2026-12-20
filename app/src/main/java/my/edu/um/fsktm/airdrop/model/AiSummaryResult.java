package my.edu.um.fsktm.airdrop.model;

import java.util.Collections;
import java.util.List;

public class AiSummaryResult {
    public final String summaryText;
    public final int urgentCount;
    public final int emptyCount;
    public final List<String> groupedHighlights;
    public final boolean usedFallback;

    public AiSummaryResult(
            String summaryText,
            int urgentCount,
            int emptyCount,
            List<String> groupedHighlights,
            boolean usedFallback
    ) {
        this.summaryText = summaryText;
        this.urgentCount = urgentCount;
        this.emptyCount = emptyCount;
        this.groupedHighlights = groupedHighlights != null ? groupedHighlights : Collections.emptyList();
        this.usedFallback = usedFallback;
    }
}
