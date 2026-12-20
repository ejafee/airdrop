package my.edu.um.fsktm.airdrop.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "dispensers")
public class DispenserEntity {
    @PrimaryKey
    @NonNull
    public String id = "";
    public String name = "";
    public String faculty = "";
    public String block = "";
    public String floor = "";
    public String landmarkNote = "";
    public double latitude;
    public double longitude;
    public String status = "WORKING";
    public boolean hasCold;
    public boolean hasHot;
    public boolean hasAmbient;
    public int bottlesSavedCount;
    public long lastVerifiedAt;
    public String panoramaAssetOrUrl = "";
    public boolean isPilotVerified;

    public DispenserEntity() {}

    public DispenserEntity(
            @NonNull String id,
            String name,
            String faculty,
            String block,
            String floor,
            String landmarkNote,
            double latitude,
            double longitude,
            String status,
            boolean hasCold,
            boolean hasHot,
            boolean hasAmbient,
            int bottlesSavedCount,
            long lastVerifiedAt,
            String panoramaAssetOrUrl,
            boolean isPilotVerified
    ) {
        this.id = id;
        this.name = name;
        this.faculty = faculty;
        this.block = block;
        this.floor = floor;
        this.landmarkNote = landmarkNote;
        this.latitude = latitude;
        this.longitude = longitude;
        this.status = status;
        this.hasCold = hasCold;
        this.hasHot = hasHot;
        this.hasAmbient = hasAmbient;
        this.bottlesSavedCount = bottlesSavedCount;
        this.lastVerifiedAt = lastVerifiedAt;
        this.panoramaAssetOrUrl = panoramaAssetOrUrl;
        this.isPilotVerified = isPilotVerified;
    }
}
