package my.edu.um.fsktm.airdrop.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;
import my.edu.um.fsktm.airdrop.model.DispenserEntity;

@Dao
public interface DispenserDao {

    @Query("SELECT * FROM dispensers ORDER BY isPilotVerified DESC, faculty ASC, id ASC")
    LiveData<List<DispenserEntity>> getAllDispensers();

    @Query("SELECT * FROM dispensers WHERE faculty = 'FSKTM' ORDER BY id ASC")
    LiveData<List<DispenserEntity>> getFsktmDispensers();

    @Query("SELECT * FROM dispensers WHERE id = :id LIMIT 1")
    LiveData<DispenserEntity> getDispenserById(String id);

    @Query("SELECT * FROM dispensers WHERE id = :id LIMIT 1")
    DispenserEntity getDispenserByIdSync(String id);

    @Query("SELECT * FROM dispensers ORDER BY isPilotVerified DESC, faculty ASC, id ASC")
    List<DispenserEntity> getAllDispensersSync();

    @Query("SELECT COUNT(*) FROM dispensers")
    int countSync();

    @Query("UPDATE dispensers SET bottlesSavedCount = bottlesSavedCount + :bottlesAdded, lastVerifiedAt = :timestamp WHERE id = :id")
    int incrementBottlesAndVerify(String id, int bottlesAdded, long timestamp);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(DispenserEntity dispenser);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsertAll(List<DispenserEntity> dispensers);
}
