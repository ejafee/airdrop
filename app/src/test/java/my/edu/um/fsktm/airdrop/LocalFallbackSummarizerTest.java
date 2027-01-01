package my.edu.um.fsktm.airdrop;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import my.edu.um.fsktm.airdrop.ai.LocalFallbackSummarizer;
import my.edu.um.fsktm.airdrop.model.AiSummaryResult;
import my.edu.um.fsktm.airdrop.model.DispenserEntity;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;
import my.edu.um.fsktm.airdrop.ui.map.MapViewModel;
import org.junit.Test;

/**
 * Unit tests for LocalFallbackSummarizer (EN/BM keywords, duplicate grouping, urgency levels,
 * empty input) plus MapViewModel formatting helpers fixed during QA pass #1 (AD-17).
 */
public class LocalFallbackSummarizerTest {

    @Test
    public void bahasaMelayuKeywordsClassifyTopicsAndUrgency() {
        ReportTicketEntity bocor = ticket("BM-1", "fsktm_1", "Block A, L1", "Paip", "Paip bocor dekat DK1", 1, "SUBMITTED");
        assertEquals("Leaking Pipe", LocalFallbackSummarizer.normalizeIssueTopic(bocor));
        assertEquals("URGENT", LocalFallbackSummarizer.classifyUrgency(bocor));

        ReportTicketEntity kosong = ticket("BM-2", "fsktm_2", "Block A, L2", "Supply", "Tangki kosong sejak pagi", 1, "SUBMITTED");
        assertEquals("Empty / No Water", LocalFallbackSummarizer.normalizeIssueTopic(kosong));
        assertEquals("URGENT", LocalFallbackSummarizer.classifyUrgency(kosong));
        assertTrue(LocalFallbackSummarizer.isEmptyIssue(kosong));

        ReportTicketEntity panas = ticket("BM-3", "fsktm_4", "Block B, L2", "Temp", "Air sejuk keluar panas", 1, "SUBMITTED");
        assertEquals("Water Temperature", LocalFallbackSummarizer.normalizeIssueTopic(panas));
        assertEquals("MODERATE", LocalFallbackSummarizer.classifyUrgency(panas));

        ReportTicketEntity perlahan = ticket("BM-4", "fsktm_3", "Block B, L1", "Flow", "Aliran air perlahan", 1, "SUBMITTED");
        assertEquals("Low Pressure", LocalFallbackSummarizer.normalizeIssueTopic(perlahan));
        assertEquals("MODERATE", LocalFallbackSummarizer.classifyUrgency(perlahan));
    }

    @Test
    public void englishUrgencyLevelsAndPriorityEscalationWork() {
        ReportTicketEntity low = ticket("EN-1", "fsktm_1", "Block A, L1", "Label", "Sticker peeling slightly", 1, "SUBMITTED");
        assertEquals("LOW", LocalFallbackSummarizer.classifyUrgency(low));

        ReportTicketEntity modByCount = ticket("EN-2", "fsktm_1", "Block A, L1", "Label", "Sticker peeling slightly", 2, "SUBMITTED");
        assertEquals("MODERATE", LocalFallbackSummarizer.classifyUrgency(modByCount));

        ReportTicketEntity urgentByCount = ticket("EN-3", "fsktm_1", "Block A, L1", "Label", "Sticker peeling slightly", 3, "SUBMITTED");
        assertEquals("URGENT", LocalFallbackSummarizer.classifyUrgency(urgentByCount));

        ReportTicketEntity urgentByKeyword = ticket("EN-4", "fsktm_3", "Block B, L1", "Pipe", "Big leak under sink", 1, "SUBMITTED");
        assertEquals("URGENT", LocalFallbackSummarizer.classifyUrgency(urgentByKeyword));
    }

    @Test
    public void summarizeGroupsDuplicateBilingualReportsOnSameDispenser() {
        ReportTicketEntity enLeak = ticket("T-1", "fsktm_1", "Block A, L1", "Leaking Pipe", "Valve leak near DK1", 2, "SUBMITTED");
        ReportTicketEntity bmLeak = ticket("T-2", "fsktm_1", "Block A, L1", "Paip", "Paip bocor dekat tangga", 1, "ASSIGNED");
        ReportTicketEntity emptyUnit = ticket("T-3", "fsktm_2", "Block A, L2", "No Water", "Tangki kosong", 1, "SUBMITTED");
        ReportTicketEntity resolved = ticket("T-4", "fsktm_1", "Block A, L1", "Leaking Pipe", "Already fixed leak", 5, "RESOLVED");

        AiSummaryResult result = LocalFallbackSummarizer.summarize(Arrays.asList(enLeak, bmLeak, emptyUnit, resolved));

        assertTrue(result.usedFallback);
        assertEquals(3, result.urgentCount);
        assertEquals(1, result.emptyCount);
        assertTrue(result.summaryText.contains("3 open tickets"));
        assertTrue(result.summaryText.contains("2 issue clusters"));
        assertTrue(result.groupedHighlights.get(0).contains("Leaking Pipe (3 reports)"));
        assertFalse(result.summaryText.contains("Already fixed"));
    }

    @Test
    public void emptyAndNullListsReturnCleanFallbackMessage() {
        AiSummaryResult empty = LocalFallbackSummarizer.summarize(Collections.emptyList());
        assertTrue(empty.usedFallback);
        assertEquals(0, empty.urgentCount);
        assertEquals(0, empty.emptyCount);
        assertTrue(empty.groupedHighlights.isEmpty());
        assertTrue(empty.summaryText.contains("No open fault tickets"));

        AiSummaryResult nullResult = LocalFallbackSummarizer.summarize(null);
        assertTrue(nullResult.usedFallback);
        assertEquals(0, nullResult.urgentCount);
    }

    @Test
    public void mapFormattingHelpersHandleTimestampsAndEmptyLocationFields() {
        long now = 1_767_300_000_000L;
        assertEquals("Unknown", MapViewModel.formatTimeAgo(0L, now));
        assertEquals("Just now", MapViewModel.formatTimeAgo(now - 30_000L, now));
        assertEquals("Just now", MapViewModel.formatTimeAgo(now + 5_000L, now));
        assertEquals("12m ago", MapViewModel.formatTimeAgo(now - 12L * 60_000L, now));
        assertEquals("3h ago", MapViewModel.formatTimeAgo(now - 3L * 3_600_000L, now));
        assertEquals("2d ago", MapViewModel.formatTimeAgo(now - 2L * 86_400_000L, now));

        assertEquals("Block A, Level 1", MapViewModel.joinLocation("Block A", "Level 1"));
        assertEquals("Block C", MapViewModel.joinLocation("Block C", ""));
        assertEquals("Ground", MapViewModel.joinLocation(null, "Ground"));
        assertEquals("", MapViewModel.joinLocation("  ", null));

        DispenserEntity d = new DispenserEntity();
        d.hasCold = true;
        d.hasHot = false;
        d.hasAmbient = true;
        assertEquals("Cold, Ambient", MapViewModel.formatWaterTypes(d));
        assertEquals("Working", MapViewModel.formatStatusLabel("WORKING"));
        assertEquals("Maintenance", MapViewModel.formatStatusLabel("MAINTENANCE"));
        assertEquals("Empty", MapViewModel.formatStatusLabel("EMPTY"));
    }

    private static ReportTicketEntity ticket(
            String id,
            String dispenserId,
            String blockFloor,
            String category,
            String description,
            int priorityCount,
            String status
    ) {
        ReportTicketEntity t = new ReportTicketEntity();
        t.id = id;
        t.dispenserId = dispenserId;
        t.faculty = "FSKTM";
        t.blockFloor = blockFloor;
        t.category = category;
        t.description = description;
        t.priorityCount = priorityCount;
        t.status = status;
        t.urgencyLevel = "LOW";
        return t;
    }
}
