package my.edu.um.fsktm.airdrop.ui.impact;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import java.util.Collections;
import java.util.List;
import my.edu.um.fsktm.airdrop.data.repository.CheckInRepository;
import my.edu.um.fsktm.airdrop.model.CheckInEntity;
import my.edu.um.fsktm.airdrop.model.UserProfileEntity;

/** What the screens in this package share about refills. */
public final class CheckInHelper {

    private CheckInHelper() { }

    /** The refills of whoever is signed in. Asks the repository again only when the person changes. */
    static LiveData<List<CheckInEntity>> refillsOf(LiveData<UserProfileEntity> user, CheckInRepository repository) {
        LiveData<String> uid = Transformations.distinctUntilChanged(
                Transformations.map(user, person -> person == null ? null : person.uid));
        return Transformations.switchMap(uid, id ->
                id == null ? new MutableLiveData<>(Collections.emptyList()) : repository.getUserCheckIns(id));
    }

    static String volumeLabel(int ml) {
        return ml == 1000 ? "1L" : ml + "ml";
    }
}
