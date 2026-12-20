package my.edu.um.fsktm.airdrop.data.repository;

import androidx.lifecycle.LiveData;
import java.util.List;
import my.edu.um.fsktm.airdrop.model.Callback;
import my.edu.um.fsktm.airdrop.model.DispenserEntity;
import my.edu.um.fsktm.airdrop.model.DispenserRequestEntity;

public interface DispenserRepository {
    LiveData<List<DispenserEntity>> getAllDispensers();
    LiveData<List<DispenserEntity>> getFsktmDispensers();
    LiveData<DispenserEntity> getDispenserById(String id);
    void submitNewDispenserRequest(DispenserRequestEntity request, String localPhotoPath, Callback<Void> cb);
    LiveData<List<DispenserRequestEntity>> getPendingDispenserRequests();
    void reviewDispenserRequest(String requestId, boolean approve, Callback<Void> cb);
}
