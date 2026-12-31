package my.edu.um.fsktm.airdrop.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;
import my.edu.um.fsktm.airdrop.model.CheckInEntity;

@Dao
public interface CheckInDao {

    @Query("SELECT * FROM check_ins WHERE userId = :userId ORDER BY createdAt DESC")
    LiveData<List<CheckInEntity>> getUserCheckIns(String userId);

    @Query("SELECT * FROM check_ins WHERE userId = :userId AND dispenserId = :dispenserId ORDER BY createdAt DESC LIMIT 1")
    CheckInEntity getLastCheckInForDispenser(String userId, String dispenserId);

    @Query("SELECT * FROM check_ins WHERE isSynced = 0 ORDER BY createdAt ASC")
    List<CheckInEntity> getUnsyncedCheckIns();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(CheckInEntity checkIn);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<CheckInEntity> checkIns);

    @Query("UPDATE check_ins SET isSynced = 1 WHERE id = :id")
    void markSynced(String id);
}
