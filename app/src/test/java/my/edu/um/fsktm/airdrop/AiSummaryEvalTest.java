package my.edu.um.fsktm.airdrop;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import my.edu.um.fsktm.airdrop.ai.LocalFallbackSummarizer;
import my.edu.um.fsktm.airdrop.model.AiSummaryResult;
import my.edu.um.fsktm.airdrop.model.BottleScanResult;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;
import org.junit.Test;

/**
 * FR 3.1 & FR 3.2 evaluation suite testing the deterministic EN/BM complaint summarizer across
 * 20 realistic Universiti Malaya FSKTM student reports (10 English + 10 Bahasa Melayu).
 * Prints detailed per-sample results and accuracy percentages to stdout for Report Section 5.
 */
public class AiSummaryEvalTest {

    private static final class EvalCase {
        final String id;
        final String lang;
        final String dispenserId;
        final String blockFloor;
        final String category;
        final String description;
        final int priorityCount;
        final String expectedTopic;
        final String expectedUrgency;
        final boolean expectedEmpty;

        EvalCase(
                String id,
                String lang,
                String dispenserId,
                String blockFloor,
                String category,
                String description,
                int priorityCount,
                String expectedTopic,
                String expectedUrgency,
                boolean expectedEmpty
        ) {
            this.id = id;
            this.lang = lang;
            this.dispenserId = dispenserId;
            this.blockFloor = blockFloor;
            this.category = category;
            this.description = description;
            this.priorityCount = priorityCount;
            this.expectedTopic = expectedTopic;
            this.expectedUrgency = expectedUrgency;
            this.expectedEmpty = expectedEmpty;
        }

        ReportTicketEntity toTicket() {
            ReportTicketEntity t = new ReportTicketEntity();
            t.id = id;
            t.dispenserId = dispenserId;
            t.faculty = "FSKTM";
            t.blockFloor = blockFloor;
            t.category = category;
            t.description = description;
            t.priorityCount = priorityCount;
            t.status = "SUBMITTED";
            t.urgencyLevel = "LOW";
            return t;
        }
    }

    private static List<EvalCase> buildDataset() {
        return Arrays.asList(
                // 10 English complaints
                new EvalCase("E01", "EN", "fsktm_1", "Block A, Level 1", "Leaking Pipe",
                        "Water leaking heavily near DK1 stairs, puddle forming", 2,
                        "Leaking Pipe", "URGENT", false),
                new EvalCase("E02", "EN", "fsktm_2", "Block A, Level 2", "No Water",
                        "No water coming out at all outside MM2 lab", 1,
                        "Empty / No Water", "URGENT", true),
                new EvalCase("E03", "EN", "fsktm_3", "Block B, Level 1", "Low Pressure",
                        "Water flow is very slow and low pressure at foyer", 1,
                        "Low Pressure", "MODERATE", false),
                new EvalCase("E04", "EN", "fsktm_4", "Block B, Level 2", "Water Temperature",
                        "Cold tap dispenses warm water, not cold at all", 1,
                        "Water Temperature", "MODERATE", false),
                new EvalCase("E05", "EN", "fsktm_3", "Block B, Level 1", "Foul Odor",
                        "Foul smell coming from the foyer dispenser nozzle", 1,
                        "Hygiene / Filter", "URGENT", false),
                new EvalCase("E06", "EN", "fsktm_4", "Block B, Level 2", "Hardware Fault",
                        "Power socket sparks when pressing the cold button", 1,
                        "Hardware / Power Fault", "URGENT", false),
                new EvalCase("E07", "EN", "fsktm_2", "Block A, Level 2", "Leaking Pipe",
                        "Mini flood around MM2 walkway because valve broke", 3,
                        "Leaking Pipe", "URGENT", false),
                new EvalCase("E08", "EN", "fsktm_1", "Block A, Level 1", "Empty",
                        "Dispenser is empty right before morning lecture", 1,
                        "Empty / No Water", "URGENT", true),
                new EvalCase("E09", "EN", "fsktm_3", "Block B, Level 1", "Expired Filter",
                        "Filter looks dirty and overdue for replacement", 1,
                        "Hygiene / Filter", "URGENT", false),
                new EvalCase("E10", "EN", "fsktm_1", "Block A, Level 1", "Minor Issue",
                        "Sticker label near dispenser is peeling off", 1,
                        "Minor Issue", "LOW", false),

                // 10 Bahasa Melayu complaints
                new EvalCase("M01", "BM", "fsktm_1", "Block A, Level 1", "Leaking Pipe",
                        "Paip bocor dekat tangga DK1, air meleleh ke lantai", 2,
                        "Leaking Pipe", "URGENT", false),
                new EvalCase("M02", "BM", "fsktm_2", "Block A, Level 2", "No Water",
                        "Tiada air langsung dekat makmal MM2, tangki kosong", 1,
                        "Empty / No Water", "URGENT", true),
                new EvalCase("M03", "BM", "fsktm_3", "Block B, Level 1", "Low Pressure",
                        "Tekanan rendah, air keluar perlahan sangat dekat foyer", 1,
                        "Low Pressure", "MODERATE", false),
                new EvalCase("M04", "BM", "fsktm_4", "Block B, Level 2", "Water Temperature",
                        "Air sejuk rasa suam dan tak sejuk sejak pagi", 1,
                        "Water Temperature", "MODERATE", false),
                new EvalCase("M05", "BM", "fsktm_1", "Block A, Level 1", "Foul Odor",
                        "Air ada bau pelik dan warna berkarat sikit", 1,
                        "Hygiene / Filter", "URGENT", false),
                new EvalCase("M06", "BM", "fsktm_4", "Block B, Level 2", "Hardware Fault",
                        "Suis rosak dan body besi ada renjatan elektrik", 1,
                        "Hardware / Power Fault", "URGENT", false),
                new EvalCase("M07", "BM", "fsktm_3", "Block B, Level 1", "Leaking Pipe",
                        "Air menitis tanpa henti dari paip foyer", 1,
                        "Leaking Pipe", "MODERATE", false),
                new EvalCase("M08", "BM", "fsktm_2", "Block A, Level 2", "No Water",
                        "Air dah habis dekat MM2 lepas waktu makan tengah hari", 1,
                        "Empty / No Water", "URGENT", true),
                new EvalCase("M09", "BM", "fsktm_4", "Block B, Level 2", "Expired Filter",
                        "Penapis kotor sangat, perlu tukar segera", 1,
                        "Hygiene / Filter", "URGENT", false),
                new EvalCase("M10", "BM", "fsktm_2", "Block A, Level 2", "Minor Issue",
                        "Lampu penunjuk kecil dah malap sikit", 1,
                        "Minor Issue", "LOW", false)
        );
    }

    @Test
    public void evaluateTwentyBilingualFsktmComplaints() {
        List<EvalCase> dataset = buildDataset();
        assertEquals(20, dataset.size());

        int topicCorrect = 0;
        int urgencyCorrect = 0;
        int emptyCorrect = 0;
        List<ReportTicketEntity> tickets = new ArrayList<>();

        System.out.println("=== AI Fallback Summarizer 20-Prompt EN/BM Evaluation ===");
        for (EvalCase ec : dataset) {
            ReportTicketEntity t = ec.toTicket();
            tickets.add(t);

            String actualTopic = LocalFallbackSummarizer.normalizeIssueTopic(t);
            String actualUrgency = LocalFallbackSummarizer.classifyUrgency(t);
            boolean actualEmpty = LocalFallbackSummarizer.isEmptyIssue(t);

            boolean tOk = ec.expectedTopic.equals(actualTopic);
            boolean uOk = ec.expectedUrgency.equals(actualUrgency);
            boolean eOk = ec.expectedEmpty == actualEmpty;

            if (tOk) topicCorrect++;
            if (uOk) urgencyCorrect++;
            if (eOk) emptyCorrect++;

            if (!tOk || !uOk || !eOk) {
                System.out.printf(Locale.ROOT,
                        "MISS [%s/%s] \"%s\" -> topic=%s(exp:%s), urgency=%s(exp:%s), empty=%s(exp:%s)%n",
                        ec.id, ec.lang, ec.description,
                        actualTopic, ec.expectedTopic,
                        actualUrgency, ec.expectedUrgency,
                        actualEmpty, ec.expectedEmpty);
            }
        }

        double topicAcc = (topicCorrect * 100.0) / dataset.size();
        double urgencyAcc = (urgencyCorrect * 100.0) / dataset.size();
        double emptyAcc = (emptyCorrect * 100.0) / dataset.size();
        double overallAcc = ((topicCorrect + urgencyCorrect + emptyCorrect) * 100.0) / (dataset.size() * 3.0);

        System.out.printf(Locale.ROOT,
                "Topic Accuracy:   %d/20 (%.1f%%)%nUrgency Accuracy: %d/20 (%.1f%%)%nEmpty Accuracy:   %d/20 (%.1f%%)%nOverall Accuracy: %.1f%%%n",
                topicCorrect, topicAcc, urgencyCorrect, urgencyAcc, emptyCorrect, emptyAcc, overallAcc);

        AiSummaryResult summary = LocalFallbackSummarizer.summarize(tickets);
        System.out.println("Summary Output: " + summary.summaryText);
        for (String h : summary.groupedHighlights) {
            System.out.println("  - " + h);
        }

        // Verify meaningful clustering (20 raw tickets collapse into fewer dispenser::topic clusters)
        assertTrue(summary.usedFallback);
        assertNotNull(summary.summaryText);
        assertTrue(summary.summaryText.contains("20 open tickets"));
        assertTrue("Expected top 5 grouped highlights, got " + summary.groupedHighlights.size(),
                summary.groupedHighlights.size() <= 5 && !summary.groupedHighlights.isEmpty());
        // fsktm_1 has E01 (priorityCount=2) + M01 (priorityCount=2) = 4 merged leaking pipe reports
        assertTrue("Expected fsktm_1 leaking pipe cluster (4 reports) in highlights",
                summary.groupedHighlights.stream().anyMatch(h -> h.contains("Leaking Pipe") && h.contains("4 reports")));
        assertEquals(4, summary.emptyCount);

        // Enforce strong baseline accuracy while keeping honest visibility into edge-case misses
        assertTrue("Topic accuracy should be >= 85%, got " + topicAcc, topicAcc >= 85.0);
        assertTrue("Urgency accuracy should be >= 85%, got " + urgencyAcc, urgencyAcc >= 85.0);
        assertTrue("Empty-detection accuracy should be >= 90%, got " + emptyAcc, emptyAcc >= 90.0);
    }

    @Test
    public void summarizeExcludesResolvedTicketsAndHandlesEmptyInput() {
        AiSummaryResult empty = LocalFallbackSummarizer.summarize(Collections.emptyList());
        assertTrue(empty.usedFallback);
        assertEquals(0, empty.urgentCount);
        assertEquals(0, empty.emptyCount);
        assertTrue(empty.groupedHighlights.isEmpty());
        assertTrue(empty.summaryText.contains("No open fault tickets"));

        ReportTicketEntity resolved = new ReportTicketEntity();
        resolved.id = "UM-4000";
        resolved.status = "RESOLVED";
        resolved.category = "Leaking Pipe";
        resolved.description = "Already fixed leak";

        ReportTicketEntity open = new ReportTicketEntity();
        open.id = "UM-4099";
        open.status = "ASSIGNED";
        open.dispenserId = "fsktm_4";
        open.faculty = "FSKTM";
        open.blockFloor = "Block B, Level 2";
        open.category = "No Water";
        open.description = "Tiada air";
        open.priorityCount = 1;

        List<ReportTicketEntity> filtered = LocalFallbackSummarizer.filterOpenTickets(Arrays.asList(resolved, open));
        assertEquals(1, filtered.size());
        assertEquals("UM-4099", filtered.get(0).id);

        AiSummaryResult result = LocalFallbackSummarizer.summarize(Arrays.asList(resolved, open));
        assertTrue(result.summaryText.contains("1 open ticket"));
        assertEquals(1, result.urgentCount);
        assertEquals(1, result.emptyCount);
    }

    @Test
    public void offlineBottleFallbackReturnsSafeDefaults() {
        BottleScanResult fallback = LocalFallbackSummarizer.buildOfflineBottleFallback("");
        assertTrue(fallback.usedFallback);
        assertEquals(500, fallback.volumeMl);
        assertEquals(0.0, fallback.confidence, 1e-6);
        assertEquals(0.082, fallback.co2SavedKg, 1e-6);
        assertEquals(2.00, fallback.moneySavedRm, 1e-6);
        assertFalse(fallback.label.isEmpty());
    }
}
