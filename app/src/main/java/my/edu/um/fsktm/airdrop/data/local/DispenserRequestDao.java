package my.edu.um.fsktm.airdrop.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;
import my.edu.um.fsktm.airdrop.model.DispenserRequestEntity;

@Dao
public interface DispenserRequestDao {

    @Query("SELECT * FROM dispenser_requests WHERE reviewStatus = 'PENDING' ORDER BY createdAt DESC")
    LiveData<List<DispenserRequestEntity>> getPendingRequests();

    @Query("SELECT * FROM dispenser_requests WHERE isSynced = 0 ORDER BY createdAt ASC")
    List<DispenserRequestEntity> getUnsyncedRequests();

    @Query("SELECT * FROM dispenser_requests WHERE id = :id LIMIT 1")
    DispenserRequestEntity getRequestByIdSync(String id);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(DispenserRequestEntity request);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsertAll(List<DispenserRequestEntity> requests);

    @Query("UPDATE dispenser_requests SET reviewStatus = :status, isSynced = :isSynced WHERE id = :id")
    int updateReviewStatus(String id, String status, boolean isSynced);

    @Query("UPDATE dispenser_requests SET isSynced = 1 WHERE id = :id")
    void markSynced(String id);

    @Query("UPDATE dispenser_requests SET verificationPhotoUrl = :remotePhotoUrl, optionalPanoramaUrl = :remotePanoramaUrl, isSynced = 1 WHERE id = :id")
    void markSyncedWithMedia(String id, String remotePhotoUrl, String remotePanoramaUrl);
}
