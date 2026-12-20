package my.edu.um.fsktm.airdrop.data.repository;

import androidx.lifecycle.LiveData;
import my.edu.um.fsktm.airdrop.model.Callback;
import my.edu.um.fsktm.airdrop.model.UserProfileEntity;

public interface AuthRepository {
    LiveData<UserProfileEntity> getCurrentUser();
    void signIn(String email, String password, Callback<UserProfileEntity> cb);
    void register(String name, String email, String password, String faculty, Callback<UserProfileEntity> cb);
    void toggleDemoAdminMode(boolean isAdmin);
    void signOut();
}
