package my.edu.um.fsktm.airdrop.ui.report;

/** The result of sending something, with the sentence to show the user. */
public final class Outcome {

    public final boolean success;
    public final String message;

    public Outcome(boolean success, String message) {
        this.success = success;
        this.message = message;
    }
}
