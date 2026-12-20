package my.edu.um.fsktm.airdrop.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "check_ins")
public class CheckInEntity {
    @PrimaryKey
    @NonNull
    public String id = "";
    public String dispenserId = "";
    public String dispenserName = "";
    public String faculty = "";
    public String userId = "";
    public int volumeMl;
    public int bottlesEquivalent;
    public double co2SavedKg;
    public double moneySavedRm;
    public boolean usedAiScanner;
    public long createdAt;
    public boolean isSynced;

    public CheckInEntity() {}
}
