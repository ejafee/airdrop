package my.edu.um.fsktm.airdrop.ui.impact;

import android.location.Location;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModelProvider;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import my.edu.um.fsktm.airdrop.data.repository.CheckInRepository;
import my.edu.um.fsktm.airdrop.model.CheckInEntity;
import my.edu.um.fsktm.airdrop.model.DispenserEntity;
import my.edu.um.fsktm.airdrop.model.UserProfileEntity;
import my.edu.um.fsktm.airdrop.ui.report.CampusArea;
import my.edu.um.fsktm.airdrop.ui.report.LocationFinder;
import my.edu.um.fsktm.airdrop.ui.report.Notice;

/** Rules shared by both ways to check in (FR 4.1): the 360 view on the map, and the Impact screen. */
public final class CheckInHelper {

    static final String DISPENSER_ID = "dispenser_id";

    private static final String REQUEST = "check_in_request"; // sent by the map's 360 view
    private static final String VOLUME_ML = "volume_ml";
    private static final String FSKTM_UNIT_1 = "fsktm_1";

    private CheckInHelper() { }

    /**
     * Saves the check-ins that the user confirms in the map's 360 view. Call it in onViewCreated.
     * A request sent while no screen is listening waits for the next screen that calls this.
     */
    public static void listen(Fragment fragment) {
        CheckInViewModel viewModel = new ViewModelProvider(fragment).get(CheckInViewModel.class);
        viewModel.getOutcome().observe(fragment.getViewLifecycleOwner(), outcome -> {
            if (outcome == null) return;
            viewModel.outcomeShown();
            Notice.showOnTop(fragment.requireContext(), outcome.message); // the map's own sheet may still be open
        });
        fragment.getParentFragmentManager().setFragmentResultListener(
                REQUEST, fragment.getViewLifecycleOwner(), (key, request) -> {
                    Location here = LocationFinder.lastKnown(fragment.requireContext());
                    if (here != null) viewModel.setLocation(here.getLatitude(), here.getLongitude());
                    viewModel.confirmFor(request.getString(DISPENSER_ID), request.getInt(VOLUME_ML));
                });
    }

    /** The refills of whoever is signed in. Asks the repository again only when the person changes. */
    static LiveData<List<CheckInEntity>> refillsOf(LiveData<UserProfileEntity> user, CheckInRepository repository) {
        LiveData<String> uid = Transformations.distinctUntilChanged(
                Transformations.map(user, person -> person == null ? null : person.uid));
        return Transformations.switchMap(uid, id ->
                id == null ? new MutableLiveData<>(Collections.emptyList()) : repository.getUserCheckIns(id));
    }

    /** The dispenser the user chose, otherwise the nearest working one, otherwise FSKTM Unit #1. */
    @Nullable
    static DispenserEntity choose(List<DispenserEntity> dispensers, @Nullable String chosenId,
                                  double latitude, double longitude) {
        if (chosenId != null) return find(dispensers, chosenId);
        DispenserEntity nearest = CampusArea.contains(latitude, longitude)
                ? nearestWorking(dispensers, latitude, longitude) : null;
        return nearest != null ? nearest : find(dispensers, FSKTM_UNIT_1);
    }

    @Nullable
    private static DispenserEntity find(List<DispenserEntity> dispensers, String id) {
        for (DispenserEntity dispenser : dispensers) {
            if (id.equals(dispenser.id)) return dispenser;
        }
        return null;
    }

    @Nullable
    private static DispenserEntity nearestWorking(List<DispenserEntity> dispensers, double latitude, double longitude) {
        DispenserEntity nearest = null;
        float shortest = Float.MAX_VALUE;
        float[] metres = new float[1];
        for (DispenserEntity dispenser : dispensers) {
            Location.distanceBetween(latitude, longitude, dispenser.latitude, dispenser.longitude, metres);
            if ("WORKING".equals(dispenser.status) && metres[0] < shortest) {
                nearest = dispenser;
                shortest = metres[0];
            }
        }
        return nearest;
    }

    /** Milliseconds until this dispenser accepts another refill, or 0 if it does now. */
    static long waitMs(@Nullable List<CheckInEntity> refills, String dispenserId, long now) {
        if (refills == null) return 0; // still loading; the repository checks the cooldown too
        long last = 0;
        for (CheckInEntity refill : refills) {
            if (dispenserId.equals(refill.dispenserId)) last = Math.max(last, refill.createdAt);
        }
        return ImpactCalculator.isWithinCooldown(last, now, ImpactCalculator.CHECK_IN_COOLDOWN_MS)
                ? ImpactCalculator.CHECK_IN_COOLDOWN_MS - (now - last) : 0;
    }

    static CheckInEntity newCheckIn(DispenserEntity dispenser, String userId, int volumeMl, boolean usedAi, long now) {
        CheckInEntity checkIn = new CheckInEntity();
        checkIn.id = UUID.randomUUID().toString();
        checkIn.dispenserId = dispenser.id;
        checkIn.dispenserName = dispenser.name;
        checkIn.faculty = dispenser.faculty;
        checkIn.userId = userId;
        checkIn.volumeMl = volumeMl;
        checkIn.bottlesEquivalent = ImpactCalculator.bottlesEquivalent(volumeMl);
        checkIn.co2SavedKg = ImpactCalculator.co2Kg(checkIn.bottlesEquivalent);
        checkIn.moneySavedRm = ImpactCalculator.moneyRm(checkIn.bottlesEquivalent);
        checkIn.usedAiScanner = usedAi;
        checkIn.createdAt = now;
        return checkIn;
    }

    static String bottles(int count) {
        return count == 1 ? "1 bottle" : count + " bottles";
    }

    static String volumeLabel(int ml) {
        return ml == 1000 ? "1L" : ml + "ml";
    }
}
