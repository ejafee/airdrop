package my.edu.um.fsktm.airdrop.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "report_tickets")
public class ReportTicketEntity {
    @PrimaryKey
    @NonNull
    public String id = "";
    public String dispenserId;
    public String faculty = "";
    public String blockFloor = "";
    public double latitude;
    public double longitude;
    public String category = "";
    public String description = "";
    public String status = "SUBMITTED";
    public int priorityCount = 1;
    public String urgencyLevel = "MODERATE";
    public String assignedTechName;
    public String postRepairPhotoUrl;
    public String resolutionNote;
    public String reporterUserId = "";
    public long createdAt;
    public long updatedAt;
    public boolean isSynced;

    public ReportTicketEntity() {}
}
