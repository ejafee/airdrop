package my.edu.um.fsktm.airdrop.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "user_profiles")
public class UserProfileEntity {
    @PrimaryKey
    @NonNull
    public String uid = "";
    public String displayName = "";
    public String email = "";
    public String faculty = "FSKTM";
    public String role = "STUDENT";
    public int totalBottlesSaved;
    public double totalCo2Kg;
    public double totalMoneyRm;
    public int streakDays;

    public UserProfileEntity() {}

    public UserProfileEntity(
            @NonNull String uid,
            String displayName,
            String email,
            String faculty,
            String role,
            int totalBottlesSaved,
            double totalCo2Kg,
            double totalMoneyRm,
            int streakDays
    ) {
        this.uid = uid;
        this.displayName = displayName;
        this.email = email;
        this.faculty = faculty;
        this.role = role;
        this.totalBottlesSaved = totalBottlesSaved;
        this.totalCo2Kg = totalCo2Kg;
        this.totalMoneyRm = totalMoneyRm;
        this.streakDays = streakDays;
    }
}
