package my.edu.um.fsktm.airdrop.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "dispenser_requests")
public class DispenserRequestEntity {
    @PrimaryKey
    @NonNull
    public String id = "";
    public String faculty = "";
    public String blockFloor = "";
    public double latitude;
    public double longitude;
    public boolean hasCold;
    public boolean hasHot;
    public boolean hasAmbient;
    public String verificationPhotoUrl = "";
    public String optionalPanoramaUrl;
    public String reviewStatus = "PENDING";
    public String submittedByName = "";
    public long createdAt;
    public boolean isSynced;

    public DispenserRequestEntity() {}
}
