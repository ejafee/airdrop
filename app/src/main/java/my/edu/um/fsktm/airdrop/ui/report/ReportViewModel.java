package my.edu.um.fsktm.airdrop.ui.report;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import java.util.List;
import java.util.UUID;
import my.edu.um.fsktm.airdrop.AirdropApp;
import my.edu.um.fsktm.airdrop.data.repository.DispenserRepository;
import my.edu.um.fsktm.airdrop.data.repository.TicketRepository;
import my.edu.um.fsktm.airdrop.model.DispenserEntity;
import my.edu.um.fsktm.airdrop.model.DispenserRequestEntity;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;
import my.edu.um.fsktm.airdrop.model.UserProfileEntity;

/** Holds the report being written and sends it (FR 1.4, FR 2.1). */
public class ReportViewModel extends AndroidViewModel {

    public enum Mode { FAULT, ADD_DISPENSER }

    static final String[] WATER_TYPES = {"Cold", "Hot", "Ambient"};

    // The map's "Report Issue" button opens this screen with exactly these three keys.
    private static final String DISPENSER_ID = "dispenserId";
    private static final String LATITUDE = "latitude";
    private static final String LONGITUDE = "longitude";

    private static final String MODE = "mode";
    private static final String CATEGORY = "category";
    private static final String PHOTO = "photoPath";
    private static final String PANORAMA = "panoramaPath";
    private static final String WATER = "water_";
    private static final String LOCATION_ASKED = "locationAsked";
    private static final String PREFILLED = "prefilled";

    // Who placed the pin. Missing means nobody has, so it still sits on the default spot.
    private static final String PIN = "pin";
    private static final String BY_GPS = "gps";
    private static final String BY_USER = "user";

    // Survives rotation, and also Android closing the app while the camera is open.
    private final SavedStateHandle state;
    private final TicketRepository ticketRepository;
    private final DispenserRepository dispenserRepository;
    private final LiveData<UserProfileEntity> user;
    private final MediatorLiveData<DispenserEntity> reportedDispenser = new MediatorLiveData<>();
    private final MutableLiveData<Boolean> sending = new MutableLiveData<>(false);
    private final MutableLiveData<Outcome> outcome = new MutableLiveData<>();

    public ReportViewModel(@NonNull Application application, @NonNull SavedStateHandle state) {
        super(application);
        this.state = state;

        AirdropApp app = (AirdropApp) application;
        ticketRepository = app.getTicketRepository();
        dispenserRepository = app.getDispenserRepository();
        user = app.getAuthRepository().getCurrentUser();

        boolean openedFromMap = state.contains(LATITUDE) && !state.contains(PIN);
        if (openedFromMap) state.set(PIN, BY_USER);

        reportedDispenser.addSource(dispenserRepository.getAllDispensers(), this::findReportedDispenser);
    }

    // ---- What the user has filled in ----

    public LiveData<Mode> getMode() { return state.getLiveData(MODE, Mode.FAULT); }

    public void setMode(Mode mode) { state.set(MODE, mode); }

    @Nullable
    public String getCategory() { return state.get(CATEGORY); }

    public void setCategory(@Nullable String category) { state.set(CATEGORY, category); }

    public LiveData<String> getPhotoPath() { return state.getLiveData(PHOTO); }

    public void setPhotoPath(@Nullable String path) { state.set(PHOTO, path); }

    public LiveData<String> getPanoramaPath() { return state.getLiveData(PANORAMA); }

    public void setPanoramaPath(@Nullable String path) { state.set(PANORAMA, path); }

    public boolean hasWater(String type) { return Boolean.TRUE.equals(state.get(WATER + type)); }

    public void setWater(String type, boolean available) { state.set(WATER + type, available); }

    // ---- Where the pin is ----

    public double getLatitude() { return coordinate(LATITUDE, CampusArea.FSKTM_LATITUDE); }

    public double getLongitude() { return coordinate(LONGITUDE, CampusArea.FSKTM_LONGITUDE); }

    private double coordinate(String key, double fallback) {
        Double value = state.get(key);
        return value == null ? fallback : value;
    }

    public boolean isPinPlaced() { return state.contains(PIN); }

    /** The user dragged the pin or tapped the map. From now on GPS may not move it. */
    public void placePin(double latitude, double longitude) {
        movePin(latitude, longitude, BY_USER);
    }

    /** Returns true if the pin should move to this fix. A pin the user placed always wins. */
    public boolean offerGpsFix(double latitude, double longitude) {
        if (BY_USER.equals(state.get(PIN)) || !CampusArea.contains(latitude, longitude)) return false;
        movePin(latitude, longitude, BY_GPS);
        return true;
    }

    private void movePin(double latitude, double longitude, String movedBy) {
        state.set(LATITUDE, latitude);
        state.set(LONGITUDE, longitude);
        state.set(PIN, movedBy);
    }

    /** Asked once, and only when the pin still needs a place. */
    public boolean shouldAskForLocation() { return !isPinPlaced() && isFirstTime(LOCATION_ASKED); }

    private boolean isFirstTime(String step) {
        if (state.contains(step)) return false;
        state.set(step, true);
        return true;
    }

    // ---- The dispenser this report is about, when it was opened from the map ----

    public LiveData<DispenserEntity> getReportedDispenser() { return reportedDispenser; }

    /** The place is filled in once. Later updates must not overwrite what the user typed. */
    public boolean shouldPrefill() { return isFirstTime(PREFILLED); }

    private void findReportedDispenser(@Nullable List<DispenserEntity> dispensers) {
        String id = state.get(DISPENSER_ID);
        if (id == null || dispensers == null) return;
        for (DispenserEntity dispenser : dispensers) {
            if (id.equals(dispenser.id)) reportedDispenser.setValue(dispenser);
        }
    }

    /** For example "Block A, Level 1". Approved community dispensers have it all in block, and no floor. */
    public static String placeOf(DispenserEntity dispenser) {
        return dispenser.floor.isEmpty() ? dispenser.block : dispenser.block + ", " + dispenser.floor;
    }

    // If the user typed another place, the ticket must not stay attached to the old dispenser.
    @Nullable
    private String dispenserIdAt(String faculty, String place) {
        DispenserEntity dispenser = reportedDispenser.getValue();
        boolean samePlace = dispenser != null && dispenser.faculty.equals(faculty) && placeOf(dispenser).equals(place);
        return samePlace ? dispenser.id : null;
    }

    // ---- Sending ----

    public LiveData<Boolean> isSending() { return sending; }

    public LiveData<Outcome> getOutcome() { return outcome; }

    public void outcomeShown() { outcome.setValue(null); }

    public void sendFault(String faculty, String blockFloor, String description) {
        String place = blockFloor.trim();
        if (!canSend(ReportRules.faultProblem(isPinPlaced(), place, getCategory()))) return;

        UserProfileEntity me = user.getValue();
        ReportTicketEntity ticket = new ReportTicketEntity(); // the repository gives it a UM-#### number
        ticket.dispenserId = dispenserIdAt(faculty, place);
        ticket.faculty = faculty;
        ticket.blockFloor = place;
        ticket.latitude = getLatitude();
        ticket.longitude = getLongitude();
        ticket.category = getCategory();
        ticket.description = description.trim();
        ticket.reporterUserId = me.uid;
        ticket.createdAt = System.currentTimeMillis();
        ticket.updatedAt = ticket.createdAt;

        sending.setValue(true);
        ticketRepository.submitOrMergeTicket(ticket, new UiCallback<>(
                result -> sent(ReportRules.faultSentMessage(result)), this::sendFailed));
    }

    public void sendNewDispenser(String faculty, String blockFloor) {
        String place = blockFloor.trim();
        String photo = getPhotoPath().getValue();
        boolean hasWaterType = hasWater("Cold") || hasWater("Hot") || hasWater("Ambient");
        if (!canSend(ReportRules.dispenserProblem(isPinPlaced(), place, hasWaterType, photo != null))) return;

        DispenserRequestEntity request = new DispenserRequestEntity();
        request.id = UUID.randomUUID().toString();
        request.faculty = faculty;
        request.blockFloor = place;
        request.latitude = getLatitude();
        request.longitude = getLongitude();
        request.hasCold = hasWater("Cold");
        request.hasHot = hasWater("Hot");
        request.hasAmbient = hasWater("Ambient");
        request.optionalPanoramaUrl = getPanoramaPath().getValue();
        request.submittedByName = user.getValue().displayName;
        request.createdAt = System.currentTimeMillis();

        sending.setValue(true);
        dispenserRepository.submitNewDispenserRequest(request, photo, new UiCallback<>(
                done -> sent(ReportRules.dispenserSentMessage()), this::sendFailed));
    }

    private boolean canSend(@Nullable String problem) {
        if (Boolean.TRUE.equals(sending.getValue())) return false; // double tap
        if (problem == null && user.getValue() == null) problem = "Sign in first, so you can track your report.";
        if (problem != null) outcome.setValue(new Outcome(false, problem));
        return problem == null;
    }

    private void sent(String message) {
        setCategory(null);
        setPhotoPath(null);
        setPanoramaPath(null);
        for (String type : WATER_TYPES) setWater(type, false);
        // The next report may be about another place. With the old pin it would be 0 m from this one,
        // and the 5 m rule would merge the two.
        for (String key : new String[] {PIN, LATITUDE, LONGITUDE}) state.remove(key);
        sending.setValue(false);
        outcome.setValue(new Outcome(true, message));
    }

    private void sendFailed(String reason) {
        sending.setValue(false);
        outcome.setValue(new Outcome(false, "Could not send. " + reason));
    }
}
