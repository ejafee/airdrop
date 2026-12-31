package my.edu.um.fsktm.airdrop.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;
import my.edu.um.fsktm.airdrop.model.UserProfileEntity;

@Dao
public interface UserProfileDao {

    @Query("SELECT * FROM user_profiles WHERE uid = :uid LIMIT 1")
    LiveData<UserProfileEntity> getUser(String uid);

    @Query("SELECT * FROM user_profiles WHERE uid = :uid LIMIT 1")
    UserProfileEntity getUserSync(String uid);

    @Query("SELECT * FROM user_profiles WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    UserProfileEntity getUserByEmailSync(String email);

    @Query("SELECT * FROM user_profiles ORDER BY totalBottlesSaved DESC, streakDays DESC")
    LiveData<List<UserProfileEntity>> getLeaderboard();

    @Query("SELECT COUNT(*) FROM user_profiles")
    int countSync();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(UserProfileEntity user);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsertAll(List<UserProfileEntity> users);

    @Query("UPDATE user_profiles SET totalBottlesSaved = totalBottlesSaved + :bottlesAdded, totalCo2Kg = totalCo2Kg + :co2Added, totalMoneyRm = totalMoneyRm + :moneyAdded WHERE uid = :uid")
    int incrementImpact(String uid, int bottlesAdded, double co2Added, double moneyAdded);

    @Query("UPDATE user_profiles SET role = :role WHERE uid = :uid")
    int updateRole(String uid, String role);
}
