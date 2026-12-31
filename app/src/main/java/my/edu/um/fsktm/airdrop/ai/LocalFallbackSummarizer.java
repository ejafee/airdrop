package my.edu.um.fsktm.airdrop.ai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import my.edu.um.fsktm.airdrop.model.AiSummaryResult;
import my.edu.um.fsktm.airdrop.model.BottleScanResult;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;

/**
 * Pure Java deterministic EN/BM fallback summarizer and bottle impact calculator.
 * Contains zero Android imports so JVM JUnit tests can verify accuracy directly.
 */
public final class LocalFallbackSummarizer {
    public static final double CO2_PER_500ML_KG = 0.082;
    public static final double RM_PER_500ML = 2.0;

    private static final int MAX_HIGHLIGHTS = 5;

    private static final String[] URGENT_KEYWORDS = {
            "leak", "bocor", "meleleh", "banjir", "flood", "spark", "shock",
            "electric", "elektrik", "broken", "rosak", "pecah", "no water",
            "tiada air", "kering", "empty", "kosong", "dirty", "kotor",
            "berkarat", "rust", "bau", "smell"
    };

    private static final String[] MODERATE_KEYWORDS = {
            "warm", "panas", "suam", "tak sejuk", "not cold", "slow", "perlahan",
            "low pressure", "tekanan rendah", "dripping", "menitis", "tray",
            "button", "butang"
    };

    private static final String[] EMPTY_KEYWORDS = {
            "empty", "kosong", "no water", "tiada air", "habis", "kering", "out of water"
    };

    private LocalFallbackSummarizer() {}

    public static String classifyUrgency(ReportTicketEntity ticket) {
        if (ticket == null) return "LOW";
        if (ticket.priorityCount >= 3) return "URGENT";

        String text = combinedText(ticket);
        for (String kw : URGENT_KEYWORDS) {
            if (text.contains(kw)) return "URGENT";
        }
        if ("URGENT".equalsIgnoreCase(safe(ticket.urgencyLevel))) {
            return "URGENT";
        }
        if (ticket.priorityCount == 2) return "MODERATE";
        for (String kw : MODERATE_KEYWORDS) {
            if (text.contains(kw)) return "MODERATE";
        }
        return "LOW";
    }

    public static boolean isEmptyIssue(ReportTicketEntity ticket) {
        if (ticket == null) return false;
        String text = combinedText(ticket);
        for (String kw : EMPTY_KEYWORDS) {
            if (text.contains(kw)) return true;
        }
        return false;
    }

    public static String normalizeIssueTopic(ReportTicketEntity ticket) {
        if (ticket == null) return "General Fault";
        String text = combinedText(ticket);

        if (containsAny(text, "leak", "bocor", "meleleh", "dripping", "menitis", "banjir", "flood")) {
            return "Leaking Pipe";
        }
        if (isEmptyIssue(ticket)) {
            return "Empty / No Water";
        }
        if (containsAny(text, "warm", "panas", "suam", "tak sejuk", "not cold", "suhu", "temperature")) {
            return "Water Temperature";
        }
        if (containsAny(text, "slow", "perlahan", "low pressure", "tekanan rendah", "pressure")) {
            return "Low Pressure";
        }
        if (containsAny(text, "dirty", "kotor", "berkarat", "rust", "bau", "smell", "filter", "penapis")) {
            return "Hygiene / Filter";
        }
        if (containsAny(text, "spark", "shock", "electric", "elektrik", "broken", "rosak", "pecah", "button", "butang")) {
            return "Hardware / Power Fault";
        }
        String category = safe(ticket.category).trim();
        return category.isEmpty() ? "General Fault" : category;
    }

    public static AiSummaryResult summarize(List<ReportTicketEntity> tickets) {
        List<ReportTicketEntity> openTickets = filterOpenTickets(tickets);
        if (openTickets.isEmpty()) {
            return new AiSummaryResult(
                    "All dispensers clear. No open fault tickets right now.",
                    0,
                    0,
                    Collections.emptyList(),
                    true
            );
        }

        int urgentTicketCount = 0;
        int emptyTicketCount = 0;
        Map<String, IssueCluster> clusterMap = new LinkedHashMap<>();

        for (ReportTicketEntity ticket : openTickets) {
            String urgency = classifyUrgency(ticket);
            if ("URGENT".equals(urgency)) urgentTicketCount++;
            if (isEmptyIssue(ticket)) emptyTicketCount++;

            String topic = normalizeIssueTopic(ticket);
            String location = formatLocation(ticket);
            String keyLocation = !safe(ticket.dispenserId).trim().isEmpty()
                    ? safe(ticket.dispenserId).trim().toLowerCase(Locale.ROOT)
                    : location.toLowerCase(Locale.ROOT);
            String clusterKey = keyLocation + "::" + topic.toLowerCase(Locale.ROOT);

            IssueCluster cluster = clusterMap.get(clusterKey);
            if (cluster == null) {
                cluster = new IssueCluster(location, topic, urgency);
                clusterMap.put(clusterKey, cluster);
            }
            cluster.totalReports += Math.max(1, ticket.priorityCount);
            if (urgencyRank(urgency) > urgencyRank(cluster.urgency)) {
                cluster.urgency = urgency;
            }
        }

        List<IssueCluster> clusters = new ArrayList<>(clusterMap.values());
        clusters.sort(Comparator
                .comparingInt((IssueCluster c) -> -urgencyRank(c.urgency))
                .thenComparingInt(c -> -c.totalReports)
                .thenComparing(c -> c.location));

        List<String> highlights = new ArrayList<>();
        int limit = Math.min(MAX_HIGHLIGHTS, clusters.size());
        for (int i = 0; i < limit; i++) {
            IssueCluster c = clusters.get(i);
            String reportWord = c.totalReports == 1 ? "report" : "reports";
            highlights.add("[" + c.urgency + "] " + c.location + " - " + c.topic
                    + " (" + c.totalReports + " " + reportWord + ")");
        }

        StringBuilder brief = new StringBuilder();
        brief.append(openTickets.size())
                .append(openTickets.size() == 1 ? " open ticket" : " open tickets")
                .append(" grouped into ")
                .append(clusters.size())
                .append(clusters.size() == 1 ? " issue cluster" : " issue clusters")
                .append(" (")
                .append(urgentTicketCount)
                .append(" urgent, ")
                .append(emptyTicketCount)
                .append(" empty).");

        IssueCluster top = clusters.get(0);
        brief.append(" Prioritize ")
                .append(top.location)
                .append(" for ")
                .append(top.topic.toLowerCase(Locale.ROOT))
                .append(" (")
                .append(top.totalReports)
                .append(top.totalReports == 1 ? " report" : " reports")
                .append(").");

        if (clusters.size() > 1) {
            IssueCluster second = clusters.get(1);
            brief.append(" Next: inspect ")
                    .append(second.location)
                    .append(" (")
                    .append(second.topic)
                    .append(").");
        }

        return new AiSummaryResult(
                brief.toString(),
                urgentTicketCount,
                emptyTicketCount,
                highlights,
                true
        );
    }

    public static List<ReportTicketEntity> filterOpenTickets(List<ReportTicketEntity> tickets) {
        List<ReportTicketEntity> open = new ArrayList<>();
        if (tickets == null) return open;
        for (ReportTicketEntity t : tickets) {
            if (t == null) continue;
            if (!"RESOLVED".equalsIgnoreCase(safe(t.status).trim())) {
                open.add(t);
            }
        }
        return open;
    }

    public static BottleScanResult buildOfflineBottleFallback(String reason) {
        String label = (reason == null || reason.trim().isEmpty())
                ? "Scan unavailable offline, select volume manually"
                : reason.trim();
        return new BottleScanResult(500, 0.0, label, CO2_PER_500ML_KG, RM_PER_500ML, true);
    }

    public static BottleScanResult buildBottleResult(
            int rawVolumeMl,
            double confidence,
            String label,
            boolean usedFallback
    ) {
        int snapped;
        if (rawVolumeMl <= 375) {
            snapped = 250;
        } else if (rawVolumeMl <= 750) {
            snapped = 500;
        } else {
            snapped = 1000;
        }

        double clampedConfidence = Math.max(0.0, Math.min(1.0, confidence));
        double units = snapped / 500.0;
        double co2Kg = Math.round(units * CO2_PER_500ML_KG * 1000.0) / 1000.0;
        double moneyRm = Math.round(units * RM_PER_500ML * 100.0) / 100.0;
        String cleanLabel = (label == null || label.trim().isEmpty())
                ? snapped + "ml bottle"
                : label.trim();

        return new BottleScanResult(snapped, clampedConfidence, cleanLabel, co2Kg, moneyRm, usedFallback);
    }

    private static String combinedText(ReportTicketEntity ticket) {
        return (safe(ticket.category) + " " + safe(ticket.description)).toLowerCase(Locale.ROOT);
    }

    private static boolean containsAny(String haystack, String... needles) {
        for (String n : needles) {
            if (haystack.contains(n)) return true;
        }
        return false;
    }

    private static String formatLocation(ReportTicketEntity ticket) {
        String faculty = safe(ticket.faculty).trim();
        String blockFloor = safe(ticket.blockFloor).trim();
        if (!faculty.isEmpty() && !blockFloor.isEmpty()) {
            return faculty + " " + blockFloor;
        }
        if (!faculty.isEmpty()) return faculty;
        if (!blockFloor.isEmpty()) return blockFloor;
        String dispenserId = safe(ticket.dispenserId).trim();
        return dispenserId.isEmpty() ? "UM Campus" : dispenserId;
    }

    private static int urgencyRank(String urgency) {
        if ("URGENT".equalsIgnoreCase(urgency)) return 3;
        if ("MODERATE".equalsIgnoreCase(urgency)) return 2;
        return 1;
    }

    private static String safe(String value) {
        return value != null ? value : "";
    }

    private static final class IssueCluster {
        final String location;
        final String topic;
        String urgency;
        int totalReports;

        IssueCluster(String location, String topic, String urgency) {
            this.location = location;
            this.topic = topic;
            this.urgency = urgency;
        }
    }
}
