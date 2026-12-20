package my.edu.um.fsktm.airdrop.data.repository;

import androidx.lifecycle.LiveData;
import java.util.List;
import my.edu.um.fsktm.airdrop.model.Callback;
import my.edu.um.fsktm.airdrop.model.CheckInEntity;
import my.edu.um.fsktm.airdrop.model.UserProfileEntity;

public interface CheckInRepository {
    LiveData<List<CheckInEntity>> getUserCheckIns(String userId);
    LiveData<List<UserProfileEntity>> getFacultyLeaderboard();
    void logRefillCheckIn(CheckInEntity checkIn, double userLat, double userLng, Callback<Void> cb);
}
