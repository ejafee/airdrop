package my.edu.um.fsktm.airdrop.ui.impact;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import my.edu.um.fsktm.airdrop.AirdropApp;
import my.edu.um.fsktm.airdrop.ai.AiService;
import my.edu.um.fsktm.airdrop.data.repository.CheckInRepository;
import my.edu.um.fsktm.airdrop.model.BottleScanResult;
import my.edu.um.fsktm.airdrop.model.CheckInEntity;
import my.edu.um.fsktm.airdrop.model.DispenserEntity;
import my.edu.um.fsktm.airdrop.model.UserProfileEntity;
import my.edu.um.fsktm.airdrop.ui.report.NetworkStatus;
import my.edu.um.fsktm.airdrop.ui.report.Outcome;
import my.edu.um.fsktm.airdrop.ui.report.UiCallback;

/** One refill check-in: which dispenser, how much water, and saving it (FR 4.1, FR 3.3). */
public class CheckInViewModel extends AndroidViewModel {

    private static final String VOLUME = "volume";
    private static final int DEFAULT_VOLUME_ML = 500;
    private static final long MINUTE_MS = 60_000L;
    private static final long MAX_WAIT_MS = 3_000L;
    private static final Handler MAIN_THREAD = new Handler(Looper.getMainLooper());

    private final SavedStateHandle state;
    private final CheckInRepository checkInRepository;
    private final AiService aiService;
    private final LiveData<UserProfileEntity> user;
    private final LiveData<List<DispenserEntity>> dispensers;
    private final LiveData<List<CheckInEntity>> refills;

    private final MediatorLiveData<DispenserEntity> dispenser = new MediatorLiveData<>();
    private final MediatorLiveData<Outcome> outcome = new MediatorLiveData<>();
    private final MutableLiveData<Boolean> scanning = new MutableLiveData<>(false);
    private final MutableLiveData<String> scanMessage = new MutableLiveData<>();

    // NaN means "unknown". 0,0 would be a real place in the Atlantic and fail any distance check.
    private double latitude = Double.NaN;
    private double longitude = Double.NaN;
    private int scannedVolumeMl;
    private boolean choseSinceScan;
    private boolean saving;
    private boolean confirmWhenLoaded;

    public CheckInViewModel(@NonNull Application application, @NonNull SavedStateHandle state) {
        super(application);
        this.state = state;
        AirdropApp app = (AirdropApp) application;
        checkInRepository = app.getCheckInRepository();
        aiService = app.getAiService();
        user = app.getAuthRepository().getCurrentUser();
        dispensers = app.getDispenserRepository().getAllDispensers();
        refills = CheckInHelper.refillsOf(user, checkInRepository);

        dispenser.addSource(dispensers, list -> chooseDispenser());
        outcome.addSource(dispenser, d -> confirmIfLoaded());
        outcome.addSource(refills, list -> confirmIfLoaded());
    }

    // ---- Which dispenser ----

    /** Null when the chosen dispenser no longer exists. */
    public LiveData<DispenserEntity> getDispenser() { return dispenser; }

    public void setLocation(double latitude, double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
        chooseDispenser();
    }

    public List<DispenserEntity> getAllDispensers() {
        return dispensers.getValue() == null ? Collections.emptyList() : dispensers.getValue();
    }

    /** The user corrects the automatic choice. From now on GPS may not change it. */
    public void pickDispenser(String id) {
        state.set(CheckInHelper.DISPENSER_ID, id);
        chooseDispenser();
    }

    private void chooseDispenser() {
        if (dispensers.getValue() == null) return;
        dispenser.setValue(CheckInHelper.choose(
                dispensers.getValue(), state.get(CheckInHelper.DISPENSER_ID), latitude, longitude));
    }

    // ---- How much water ----

    public LiveData<Integer> getVolumeMl() { return state.getLiveData(VOLUME, DEFAULT_VOLUME_ML); }

    public void chooseVolume(int ml) {
        choseSinceScan = true;
        state.set(VOLUME, ml);
    }

    // ---- Optional AI scan ----

    public LiveData<Boolean> isScanning() { return scanning; }

    public LiveData<String> getScanMessage() { return scanMessage; }

    /** The scan needs internet. Says so here, before the user takes a photo for nothing. */
    public boolean canScan() {
        boolean online = NetworkStatus.isOnline(getApplication());
        if (!online) scanMessage.setValue("The AI scan needs internet. Pick the size yourself.");
        return online;
    }

    public void scan(byte[] jpeg) {
        choseSinceScan = false;
        scanning.setValue(true);
        scanMessage.setValue("Reading the bottle size...");
        aiService.estimateBottleFromImage(jpeg, new UiCallback<>(this::scanned, error -> scanFailed()));
    }

    private void scanned(BottleScanResult result) {
        if (result.usedFallback || result.volumeMl <= 0) { // a guess, not a reading
            scanFailed();
            return;
        }
        scanning.setValue(false);
        scannedVolumeMl = ImpactCalculator.nearestVolumeMl(result.volumeMl);
        if (!choseSinceScan) state.set(VOLUME, scannedVolumeMl); // a size tapped while waiting wins
        int bottles = ImpactCalculator.bottlesEquivalent(scannedVolumeMl);
        scanMessage.setValue(String.format(Locale.ENGLISH,
                "Looks like %s (%d%% sure). Saves %s, %.2f kg CO2 and RM %.2f.",
                CheckInHelper.volumeLabel(scannedVolumeMl), Math.round(result.confidence * 100),
                CheckInHelper.bottles(bottles), ImpactCalculator.co2Kg(bottles), ImpactCalculator.moneyRm(bottles)));
    }

    private void scanFailed() {
        scanning.setValue(false);
        scanMessage.setValue("Could not read the bottle size. Pick it yourself.");
    }

    // ---- Saving ----

    public LiveData<Outcome> getOutcome() { return outcome; }

    public void outcomeShown() { outcome.setValue(null); }

    /** For a check-in confirmed on another screen, which can arrive before the data is loaded. */
    public void confirmFor(@Nullable String dispenserId, int volumeMl) {
        pickDispenser(dispenserId);
        chooseVolume(volumeMl);
        confirmWhenLoaded = true;
        confirmIfLoaded();
        // Something may never load, for example a profile when nobody has signed in. Then confirm()
        // tells the user what is missing.
        MAIN_THREAD.postDelayed(this::confirmIfWaiting, MAX_WAIT_MS);
    }

    private void confirmIfLoaded() {
        if (dispensers.getValue() != null && refills.getValue() != null) confirmIfWaiting();
    }

    private void confirmIfWaiting() {
        if (!confirmWhenLoaded) return;
        confirmWhenLoaded = false;
        confirm();
    }

    public void confirm() {
        if (saving) return; // double tap
        UserProfileEntity me = user.getValue();
        DispenserEntity unit = dispenser.getValue();
        long now = System.currentTimeMillis();
        if (me == null) {
            fail("Sign in first, so your refill counts.");
            return;
        }
        if (unit == null) {
            fail("This dispenser is no longer on the map. Pick another one.");
            return;
        }
        long waitMs = CheckInHelper.waitMs(refills.getValue(), unit.id, now);
        if (waitMs > 0) {
            long minutes = (waitMs + MINUTE_MS - 1) / MINUTE_MS;
            fail("You already logged a refill here. Try again in " + minutes + " min.");
            return;
        }

        int volumeMl = getVolumeMl().getValue();
        CheckInEntity checkIn = CheckInHelper.newCheckIn(unit, me.uid, volumeMl, volumeMl == scannedVolumeMl, now);
        saving = true;
        checkInRepository.logRefillCheckIn(checkIn, latitude, longitude, new UiCallback<>(done -> {
            saving = false;
            outcome.setValue(new Outcome(true, savedMessage(checkIn)));
        }, reason -> {
            saving = false;
            fail("Could not log the refill. " + reason);
        }));
    }

    private void fail(String message) {
        outcome.setValue(new Outcome(false, message));
    }

    private String savedMessage(CheckInEntity checkIn) {
        String message = "Refill logged. You saved " + CheckInHelper.bottles(checkIn.bottlesEquivalent) + ".";
        return NetworkStatus.isOnline(getApplication()) ? message : message + " " + NetworkStatus.SAVED_OFFLINE;
    }
}
