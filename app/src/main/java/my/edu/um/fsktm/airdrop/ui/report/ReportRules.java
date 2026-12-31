package my.edu.um.fsktm.airdrop.ui.report;

import androidx.annotation.Nullable;
import my.edu.um.fsktm.airdrop.model.MergeResult;

/** What a report must contain before it is sent, and what the user is told afterwards. */
final class ReportRules {

    private ReportRules() { }

    /** Returns what is still missing from a fault report, or null when it can be sent. */
    @Nullable
    static String faultProblem(boolean pinPlaced, String blockFloor, @Nullable String category) {
        String problem = placeProblem(pinPlaced, blockFloor);
        if (problem != null) return problem;
        return category == null ? "Choose a fault category." : null;
    }

    /** Same check for a new dispenser, where the photo is mandatory (FR 1.4). */
    @Nullable
    static String dispenserProblem(boolean pinPlaced, String blockFloor, boolean hasWaterType, boolean hasPhoto) {
        String problem = placeProblem(pinPlaced, blockFloor);
        if (problem != null) return problem;
        if (!hasWaterType) return "Tick at least one water type.";
        return hasPhoto ? null : "Add a verification photo. A new dispenser cannot be sent without one.";
    }

    // The untouched pin sits on the same default spot for everyone. Reports sent from there would be
    // 0 m apart, so the 5 m rule (FR 2.2) would merge faults that have nothing to do with each other.
    @Nullable
    private static String placeProblem(boolean pinPlaced, String blockFloor) {
        if (!pinPlaced) return "Place the pin first: tap the map or drag the pin to the dispenser.";
        return blockFloor.trim().isEmpty() ? "Enter the block and floor." : null;
    }

    static String faultSentMessage(MergeResult result, boolean online) {
        String message = result.merged
                ? "Merged with existing ticket #" + result.ticketId + ". Priority counter increased!"
                : "Ticket #" + result.ticketId + " created.";
        return online ? message : message + " " + NetworkStatus.SAVED_OFFLINE;
    }

    static String dispenserSentMessage(boolean online) {
        return online ? "New dispenser sent for review." : NetworkStatus.SAVED_OFFLINE;
    }
}
