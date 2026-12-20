package my.edu.um.fsktm.airdrop.model;

public class MergeResult {
    public final boolean merged;
    public final String ticketId;
    public final int priorityCount;

    public MergeResult(boolean merged, String ticketId, int priorityCount) {
        this.merged = merged;
        this.ticketId = ticketId;
        this.priorityCount = priorityCount;
    }
}
