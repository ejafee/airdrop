package my.edu.um.fsktm.airdrop.model;

public class BottleScanResult {
    public final int volumeMl;
    public final double confidence;
    public final String label;
    public final double co2SavedKg;
    public final double moneySavedRm;
    public final boolean usedFallback;

    public BottleScanResult(
            int volumeMl,
            double confidence,
            String label,
            double co2SavedKg,
            double moneySavedRm,
            boolean usedFallback
    ) {
        this.volumeMl = volumeMl;
        this.confidence = confidence;
        this.label = label;
        this.co2SavedKg = co2SavedKg;
        this.moneySavedRm = moneySavedRm;
        this.usedFallback = usedFallback;
    }
}
