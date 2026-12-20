package my.edu.um.fsktm.airdrop.data.repository;

import android.content.Context;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import my.edu.um.fsktm.airdrop.model.Callback;
import my.edu.um.fsktm.airdrop.model.CheckInEntity;
import my.edu.um.fsktm.airdrop.model.DispenserEntity;
import my.edu.um.fsktm.airdrop.model.DispenserRequestEntity;
import my.edu.um.fsktm.airdrop.model.MergeResult;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;
import my.edu.um.fsktm.airdrop.model.UserProfileEntity;

/**
 * Wave 0 in-memory fallback seeded from assets/seed_dispensers.json so every teammate branch
 * compiles and launches immediately before Aulia plugs in Room + Firebase on feat/data-room-firebase.
 */
public class InMemoryStubRepositories
        implements DispenserRepository, TicketRepository, CheckInRepository, AuthRepository {

    private final List<DispenserEntity> dispensers = new ArrayList<>();
    private final List<ReportTicketEntity> tickets = new ArrayList<>();
    private final List<DispenserRequestEntity> requests = new ArrayList<>();
    private final List<CheckInEntity> checkIns = new ArrayList<>();
    private final List<UserProfileEntity> users = new ArrayList<>();

    private final MutableLiveData<List<DispenserEntity>> dispensersLive = new MutableLiveData<>();
    private final MutableLiveData<List<DispenserEntity>> fsktmLive = new MutableLiveData<>();
    private final MutableLiveData<List<ReportTicketEntity>> ticketsLive = new MutableLiveData<>();
    private final MutableLiveData<List<DispenserRequestEntity>> pendingRequestsLive = new MutableLiveData<>();
    private final MutableLiveData<List<CheckInEntity>> checkInsLive = new MutableLiveData<>();
    private final MutableLiveData<List<UserProfileEntity>> leaderboardLive = new MutableLiveData<>();
    private final MutableLiveData<UserProfileEntity> currentUserLive = new MutableLiveData<>();

    public InMemoryStubRepositories(Context context) {
        loadSeeds(context);
        if (!users.isEmpty()) {
            currentUserLive.setValue(users.get(0));
        } else {
            UserProfileEntity demo = new UserProfileEntity(
                    "demo_student_1", "Airdrop Student", "student@siswa.um.edu.my",
                    "FSKTM", "STUDENT", 48, 3.936, 96.0, 14);
            users.add(demo);
            currentUserLive.setValue(demo);
        }
        publishAll();
    }

    private void loadSeeds(Context context) {
        try (InputStream is = context.getAssets().open("seed_dispensers.json");
             InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
            Gson gson = new Gson();
            Type mapType = new TypeToken<Map<String, Object>>() {}.getType();
            Map<String, Object> root = gson.fromJson(reader, mapType);
            if (root == null) return;
            if (root.containsKey("dispensers")) {
                Type t = new TypeToken<List<DispenserEntity>>() {}.getType();
                List<DispenserEntity> list = gson.fromJson(gson.toJson(root.get("dispensers")), t);
                if (list != null) dispensers.addAll(list);
            }
            if (root.containsKey("tickets")) {
                Type t = new TypeToken<List<ReportTicketEntity>>() {}.getType();
                List<ReportTicketEntity> list = gson.fromJson(gson.toJson(root.get("tickets")), t);
                if (list != null) tickets.addAll(list);
            }
            if (root.containsKey("users")) {
                Type t = new TypeToken<List<UserProfileEntity>>() {}.getType();
                List<UserProfileEntity> list = gson.fromJson(gson.toJson(root.get("users")), t);
                if (list != null) users.addAll(list);
            }
        } catch (Exception ignored) {
            // Leave empty lists if seed file is unavailable in unit tests
        }
    }

    private void publishAll() {
        dispensersLive.postValue(new ArrayList<>(dispensers));
        List<DispenserEntity> fsktm = new ArrayList<>();
        for (DispenserEntity d : dispensers) {
            if ("FSKTM".equalsIgnoreCase(d.faculty)) fsktm.add(d);
        }
        fsktmLive.postValue(fsktm);
        ticketsLive.postValue(new ArrayList<>(tickets));
        List<DispenserRequestEntity> pending = new ArrayList<>();
        for (DispenserRequestEntity r : requests) {
            if ("PENDING".equalsIgnoreCase(r.reviewStatus)) pending.add(r);
        }
        pendingRequestsLive.postValue(pending);
        checkInsLive.postValue(new ArrayList<>(checkIns));
        leaderboardLive.postValue(new ArrayList<>(users));
    }

    @Override
    public LiveData<List<DispenserEntity>> getAllDispensers() { return dispensersLive; }

    @Override
    public LiveData<List<DispenserEntity>> getFsktmDispensers() { return fsktmLive; }

    @Override
    public LiveData<DispenserEntity> getDispenserById(String id) {
        MutableLiveData<DispenserEntity> result = new MutableLiveData<>();
        for (DispenserEntity d : dispensers) {
            if (d.id.equals(id)) {
                result.setValue(d);
                break;
            }
        }
        return result;
    }

    @Override
    public void submitNewDispenserRequest(DispenserRequestEntity request, String localPhotoPath, Callback<Void> cb) {
        if (request.id == null || request.id.isEmpty()) request.id = UUID.randomUUID().toString();
        request.verificationPhotoUrl = localPhotoPath != null ? localPhotoPath : "";
        request.reviewStatus = "PENDING";
        request.createdAt = System.currentTimeMillis();
        requests.add(request);
        publishAll();
        cb.onSuccess(null);
    }

    @Override
    public LiveData<List<DispenserRequestEntity>> getPendingDispenserRequests() { return pendingRequestsLive; }

    @Override
    public void reviewDispenserRequest(String requestId, boolean approve, Callback<Void> cb) {
        for (DispenserRequestEntity r : requests) {
            if (r.id.equals(requestId)) {
                r.reviewStatus = approve ? "APPROVED" : "REJECTED";
                if (approve) {
                    dispensers.add(new DispenserEntity(
                            "um_" + requestId, r.faculty + " " + r.blockFloor, r.faculty,
                            r.blockFloor, "", "Community added", r.latitude, r.longitude,
                            "WORKING", r.hasCold, r.hasHot, r.hasAmbient,
                            0, System.currentTimeMillis(), r.optionalPanoramaUrl != null ? r.optionalPanoramaUrl : "", false));
                }
                publishAll();
                cb.onSuccess(null);
                return;
            }
        }
        cb.onError("Request not found: " + requestId);
    }

    @Override
    public LiveData<List<ReportTicketEntity>> getAllTickets() { return ticketsLive; }

    @Override
    public void submitOrMergeTicket(ReportTicketEntity ticket, Callback<MergeResult> cb) {
        if (ticket.id == null || ticket.id.isEmpty()) ticket.id = "UM-" + (4100 + tickets.size());
        ticket.createdAt = System.currentTimeMillis();
        ticket.updatedAt = ticket.createdAt;
        tickets.add(0, ticket);
        publishAll();
        cb.onSuccess(new MergeResult(false, ticket.id, ticket.priorityCount));
    }

    @Override
    public void assignTechnician(String ticketId, String techName, Callback<Void> cb) {
        for (ReportTicketEntity t : tickets) {
            if (t.id.equals(ticketId)) {
                t.assignedTechName = techName;
                t.status = "ASSIGNED";
                t.updatedAt = System.currentTimeMillis();
                publishAll();
                cb.onSuccess(null);
                return;
            }
        }
        cb.onError("Ticket not found: " + ticketId);
    }

    @Override
    public void resolveTicket(String ticketId, String localPhotoPath, String note, Callback<Void> cb) {
        if (localPhotoPath == null || localPhotoPath.trim().isEmpty()) {
            cb.onError("Post-repair photo is required.");
            return;
        }
        if (note == null || note.trim().isEmpty()) {
            cb.onError("Resolution note is required.");
            return;
        }
        for (ReportTicketEntity t : tickets) {
            if (t.id.equals(ticketId)) {
                t.postRepairPhotoUrl = localPhotoPath;
                t.resolutionNote = note;
                t.status = "RESOLVED";
                t.updatedAt = System.currentTimeMillis();
                publishAll();
                cb.onSuccess(null);
                return;
            }
        }
        cb.onError("Ticket not found: " + ticketId);
    }

    @Override
    public LiveData<List<CheckInEntity>> getUserCheckIns(String userId) { return checkInsLive; }

    @Override
    public LiveData<List<UserProfileEntity>> getFacultyLeaderboard() { return leaderboardLive; }

    @Override
    public void logRefillCheckIn(CheckInEntity checkIn, double userLat, double userLng, Callback<Void> cb) {
        if (checkIn.id == null || checkIn.id.isEmpty()) checkIn.id = UUID.randomUUID().toString();
        checkIn.createdAt = System.currentTimeMillis();
        checkIns.add(0, checkIn);
        for (DispenserEntity d : dispensers) {
            if (d.id.equals(checkIn.dispenserId)) {
                d.bottlesSavedCount += checkIn.bottlesEquivalent;
                d.lastVerifiedAt = checkIn.createdAt;
                break;
            }
        }
        publishAll();
        cb.onSuccess(null);
    }

    @Override
    public LiveData<UserProfileEntity> getCurrentUser() { return currentUserLive; }

    @Override
    public void signIn(String email, String password, Callback<UserProfileEntity> cb) {
        for (UserProfileEntity u : users) {
            if (u.email.equalsIgnoreCase(email)) {
                currentUserLive.postValue(u);
                cb.onSuccess(u);
                return;
            }
        }
        UserProfileEntity fallback = new UserProfileEntity(
                UUID.randomUUID().toString(), "UM Student", email, "FSKTM", "STUDENT", 0, 0.0, 0.0, 0);
        users.add(fallback);
        currentUserLive.postValue(fallback);
        cb.onSuccess(fallback);
    }

    @Override
    public void register(String name, String email, String password, String faculty, Callback<UserProfileEntity> cb) {
        UserProfileEntity u = new UserProfileEntity(
                UUID.randomUUID().toString(), name, email, faculty, "STUDENT", 0, 0.0, 0.0, 0);
        users.add(u);
        currentUserLive.postValue(u);
        publishAll();
        cb.onSuccess(u);
    }

    @Override
    public void toggleDemoAdminMode(boolean isAdmin) {
        UserProfileEntity u = currentUserLive.getValue();
        if (u != null) {
            u.role = isAdmin ? "ADMIN" : "STUDENT";
            currentUserLive.postValue(u);
        }
    }

    @Override
    public void signOut() {
        currentUserLive.postValue(null);
    }
}
