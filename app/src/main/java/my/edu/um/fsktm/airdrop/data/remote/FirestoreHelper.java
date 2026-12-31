package my.edu.um.fsktm.airdrop.data.remote;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.SetOptions;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import my.edu.um.fsktm.airdrop.model.CheckInEntity;
import my.edu.um.fsktm.airdrop.model.DispenserEntity;
import my.edu.um.fsktm.airdrop.model.DispenserRequestEntity;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;
import my.edu.um.fsktm.airdrop.model.UserProfileEntity;

/**
 * Maps all 5 locked Airdrop entities to/from Cloud Firestore collections with safe
 * fallback checks whenever Firebase is not configured.
 */
public class FirestoreHelper {

    public static final String COLLECTION_DISPENSERS = "dispensers";
    public static final String COLLECTION_REPORT_TICKETS = "report_tickets";
    public static final String COLLECTION_DISPENSER_REQUESTS = "dispenser_requests";
    public static final String COLLECTION_CHECK_INS = "check_ins";
    public static final String COLLECTION_USERS = "users";

    private static final long SYNC_TIMEOUT_SECONDS = 4L;

    private final Context appContext;

    public FirestoreHelper(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
    }

    public boolean isAvailable() {
        return FirebaseConfigGuard.isFirebaseConfigured(appContext);
    }

    @Nullable
    private FirebaseFirestore getFirestoreOrNull() {
        if (!isAvailable()) {
            return null;
        }
        try {
            return FirebaseFirestore.getInstance();
        } catch (Throwable ignored) {
            return null;
        }
    }

    public boolean upsertDispenserBlocking(@NonNull DispenserEntity entity) throws Exception {
        FirebaseFirestore db = getFirestoreOrNull();
        if (db == null) return false;
        Tasks.await(
                db.collection(COLLECTION_DISPENSERS)
                        .document(entity.id)
                        .set(dispenserToMap(entity), SetOptions.merge()),
                SYNC_TIMEOUT_SECONDS,
                TimeUnit.SECONDS
        );
        return true;
    }

    public boolean upsertTicketBlocking(@NonNull ReportTicketEntity entity) throws Exception {
        FirebaseFirestore db = getFirestoreOrNull();
        if (db == null) return false;
        Tasks.await(
                db.collection(COLLECTION_REPORT_TICKETS)
                        .document(entity.id)
                        .set(ticketToMap(entity), SetOptions.merge()),
                SYNC_TIMEOUT_SECONDS,
                TimeUnit.SECONDS
        );
        return true;
    }

    public boolean upsertDispenserRequestBlocking(@NonNull DispenserRequestEntity entity) throws Exception {
        FirebaseFirestore db = getFirestoreOrNull();
        if (db == null) return false;
        Tasks.await(
                db.collection(COLLECTION_DISPENSER_REQUESTS)
                        .document(entity.id)
                        .set(requestToMap(entity), SetOptions.merge()),
                SYNC_TIMEOUT_SECONDS,
                TimeUnit.SECONDS
        );
        return true;
    }

    public boolean upsertCheckInBlocking(@NonNull CheckInEntity entity) throws Exception {
        FirebaseFirestore db = getFirestoreOrNull();
        if (db == null) return false;
        Tasks.await(
                db.collection(COLLECTION_CHECK_INS)
                        .document(entity.id)
                        .set(checkInToMap(entity), SetOptions.merge()),
                SYNC_TIMEOUT_SECONDS,
                TimeUnit.SECONDS
        );
        return true;
    }

    public boolean upsertUserBlocking(@NonNull UserProfileEntity entity) throws Exception {
        FirebaseFirestore db = getFirestoreOrNull();
        if (db == null) return false;
        Tasks.await(
                db.collection(COLLECTION_USERS)
                        .document(entity.uid)
                        .set(userToMap(entity), SetOptions.merge()),
                SYNC_TIMEOUT_SECONDS,
                TimeUnit.SECONDS
        );
        return true;
    }

    @NonNull
    public List<DispenserEntity> fetchDispensersBlocking() throws Exception {
        List<DispenserEntity> result = new ArrayList<>();
        FirebaseFirestore db = getFirestoreOrNull();
        if (db == null) return result;
        QuerySnapshot snap = Tasks.await(
                db.collection(COLLECTION_DISPENSERS).get(),
                SYNC_TIMEOUT_SECONDS,
                TimeUnit.SECONDS
        );
        for (DocumentSnapshot doc : snap.getDocuments()) {
            DispenserEntity entity = mapToDispenser(doc.getId(), doc.getData());
            if (entity != null) result.add(entity);
        }
        return result;
    }

    @NonNull
    public List<ReportTicketEntity> fetchTicketsBlocking() throws Exception {
        List<ReportTicketEntity> result = new ArrayList<>();
        FirebaseFirestore db = getFirestoreOrNull();
        if (db == null) return result;
        QuerySnapshot snap = Tasks.await(
                db.collection(COLLECTION_REPORT_TICKETS).get(),
                SYNC_TIMEOUT_SECONDS,
                TimeUnit.SECONDS
        );
        for (DocumentSnapshot doc : snap.getDocuments()) {
            ReportTicketEntity entity = mapToTicket(doc.getId(), doc.getData());
            if (entity != null) result.add(entity);
        }
        return result;
    }

    @NonNull
    public List<DispenserRequestEntity> fetchDispenserRequestsBlocking() throws Exception {
        List<DispenserRequestEntity> result = new ArrayList<>();
        FirebaseFirestore db = getFirestoreOrNull();
        if (db == null) return result;
        QuerySnapshot snap = Tasks.await(
                db.collection(COLLECTION_DISPENSER_REQUESTS).get(),
                SYNC_TIMEOUT_SECONDS,
                TimeUnit.SECONDS
        );
        for (DocumentSnapshot doc : snap.getDocuments()) {
            DispenserRequestEntity entity = mapToRequest(doc.getId(), doc.getData());
            if (entity != null) result.add(entity);
        }
        return result;
    }

    @Nullable
    public UserProfileEntity fetchUserBlocking(@NonNull String uid) throws Exception {
        FirebaseFirestore db = getFirestoreOrNull();
        if (db == null) return null;
        DocumentSnapshot doc = Tasks.await(
                db.collection(COLLECTION_USERS).document(uid).get(),
                SYNC_TIMEOUT_SECONDS,
                TimeUnit.SECONDS
        );
        if (!doc.exists()) return null;
        return mapToUser(doc.getId(), doc.getData());
    }

    @NonNull
    public static Map<String, Object> dispenserToMap(@NonNull DispenserEntity e) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", e.id);
        map.put("name", e.name);
        map.put("faculty", e.faculty);
        map.put("block", e.block);
        map.put("floor", e.floor);
        map.put("landmarkNote", e.landmarkNote);
        map.put("latitude", e.latitude);
        map.put("longitude", e.longitude);
        map.put("status", e.status);
        map.put("hasCold", e.hasCold);
        map.put("hasHot", e.hasHot);
        map.put("hasAmbient", e.hasAmbient);
        map.put("bottlesSavedCount", e.bottlesSavedCount);
        map.put("lastVerifiedAt", e.lastVerifiedAt);
        map.put("panoramaAssetOrUrl", e.panoramaAssetOrUrl);
        map.put("isPilotVerified", e.isPilotVerified);
        return map;
    }

    @Nullable
    public static DispenserEntity mapToDispenser(@NonNull String docId, @Nullable Map<String, Object> map) {
        if (map == null) return null;
        DispenserEntity e = new DispenserEntity();
        e.id = asString(map.get("id"), docId);
        e.name = asString(map.get("name"), "");
        e.faculty = asString(map.get("faculty"), "");
        e.block = asString(map.get("block"), "");
        e.floor = asString(map.get("floor"), "");
        e.landmarkNote = asString(map.get("landmarkNote"), "");
        e.latitude = asDouble(map.get("latitude"), 0.0);
        e.longitude = asDouble(map.get("longitude"), 0.0);
        e.status = asString(map.get("status"), "WORKING");
        e.hasCold = asBoolean(map.get("hasCold"), false);
        e.hasHot = asBoolean(map.get("hasHot"), false);
        e.hasAmbient = asBoolean(map.get("hasAmbient"), false);
        e.bottlesSavedCount = asInt(map.get("bottlesSavedCount"), 0);
        e.lastVerifiedAt = asLong(map.get("lastVerifiedAt"), 0L);
        e.panoramaAssetOrUrl = asString(map.get("panoramaAssetOrUrl"), "");
        e.isPilotVerified = asBoolean(map.get("isPilotVerified"), false);
        return e;
    }

    @NonNull
    public static Map<String, Object> ticketToMap(@NonNull ReportTicketEntity e) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", e.id);
        map.put("dispenserId", e.dispenserId);
        map.put("faculty", e.faculty);
        map.put("blockFloor", e.blockFloor);
        map.put("latitude", e.latitude);
        map.put("longitude", e.longitude);
        map.put("category", e.category);
        map.put("description", e.description);
        map.put("status", e.status);
        map.put("priorityCount", e.priorityCount);
        map.put("urgencyLevel", e.urgencyLevel);
        map.put("assignedTechName", e.assignedTechName);
        map.put("postRepairPhotoUrl", e.postRepairPhotoUrl);
        map.put("resolutionNote", e.resolutionNote);
        map.put("reporterUserId", e.reporterUserId);
        map.put("createdAt", e.createdAt);
        map.put("updatedAt", e.updatedAt);
        map.put("isSynced", true);
        return map;
    }

    @Nullable
    public static ReportTicketEntity mapToTicket(@NonNull String docId, @Nullable Map<String, Object> map) {
        if (map == null) return null;
        ReportTicketEntity e = new ReportTicketEntity();
        e.id = asString(map.get("id"), docId);
        e.dispenserId = asNullableString(map.get("dispenserId"));
        e.faculty = asString(map.get("faculty"), "");
        e.blockFloor = asString(map.get("blockFloor"), "");
        e.latitude = asDouble(map.get("latitude"), 0.0);
        e.longitude = asDouble(map.get("longitude"), 0.0);
        e.category = asString(map.get("category"), "");
        e.description = asString(map.get("description"), "");
        e.status = asString(map.get("status"), "SUBMITTED");
        e.priorityCount = asInt(map.get("priorityCount"), 1);
        e.urgencyLevel = asString(map.get("urgencyLevel"), "MODERATE");
        e.assignedTechName = asNullableString(map.get("assignedTechName"));
        e.postRepairPhotoUrl = asNullableString(map.get("postRepairPhotoUrl"));
        e.resolutionNote = asNullableString(map.get("resolutionNote"));
        e.reporterUserId = asString(map.get("reporterUserId"), "");
        e.createdAt = asLong(map.get("createdAt"), 0L);
        e.updatedAt = asLong(map.get("updatedAt"), 0L);
        e.isSynced = true;
        return e;
    }

    @NonNull
    public static Map<String, Object> requestToMap(@NonNull DispenserRequestEntity e) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", e.id);
        map.put("faculty", e.faculty);
        map.put("blockFloor", e.blockFloor);
        map.put("latitude", e.latitude);
        map.put("longitude", e.longitude);
        map.put("hasCold", e.hasCold);
        map.put("hasHot", e.hasHot);
        map.put("hasAmbient", e.hasAmbient);
        map.put("verificationPhotoUrl", e.verificationPhotoUrl);
        map.put("optionalPanoramaUrl", e.optionalPanoramaUrl);
        map.put("reviewStatus", e.reviewStatus);
        map.put("submittedByName", e.submittedByName);
        map.put("createdAt", e.createdAt);
        map.put("isSynced", true);
        return map;
    }

    @Nullable
    public static DispenserRequestEntity mapToRequest(@NonNull String docId, @Nullable Map<String, Object> map) {
        if (map == null) return null;
        DispenserRequestEntity e = new DispenserRequestEntity();
        e.id = asString(map.get("id"), docId);
        e.faculty = asString(map.get("faculty"), "");
        e.blockFloor = asString(map.get("blockFloor"), "");
        e.latitude = asDouble(map.get("latitude"), 0.0);
        e.longitude = asDouble(map.get("longitude"), 0.0);
        e.hasCold = asBoolean(map.get("hasCold"), false);
        e.hasHot = asBoolean(map.get("hasHot"), false);
        e.hasAmbient = asBoolean(map.get("hasAmbient"), false);
        e.verificationPhotoUrl = asString(map.get("verificationPhotoUrl"), "");
        e.optionalPanoramaUrl = asNullableString(map.get("optionalPanoramaUrl"));
        e.reviewStatus = asString(map.get("reviewStatus"), "PENDING");
        e.submittedByName = asString(map.get("submittedByName"), "");
        e.createdAt = asLong(map.get("createdAt"), 0L);
        e.isSynced = true;
        return e;
    }

    @NonNull
    public static Map<String, Object> checkInToMap(@NonNull CheckInEntity e) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", e.id);
        map.put("dispenserId", e.dispenserId);
        map.put("dispenserName", e.dispenserName);
        map.put("faculty", e.faculty);
        map.put("userId", e.userId);
        map.put("volumeMl", e.volumeMl);
        map.put("bottlesEquivalent", e.bottlesEquivalent);
        map.put("co2SavedKg", e.co2SavedKg);
        map.put("moneySavedRm", e.moneySavedRm);
        map.put("usedAiScanner", e.usedAiScanner);
        map.put("createdAt", e.createdAt);
        map.put("isSynced", true);
        return map;
    }

    @Nullable
    public static CheckInEntity mapToCheckIn(@NonNull String docId, @Nullable Map<String, Object> map) {
        if (map == null) return null;
        CheckInEntity e = new CheckInEntity();
        e.id = asString(map.get("id"), docId);
        e.dispenserId = asString(map.get("dispenserId"), "");
        e.dispenserName = asString(map.get("dispenserName"), "");
        e.faculty = asString(map.get("faculty"), "");
        e.userId = asString(map.get("userId"), "");
        e.volumeMl = asInt(map.get("volumeMl"), 500);
        e.bottlesEquivalent = asInt(map.get("bottlesEquivalent"), 1);
        e.co2SavedKg = asDouble(map.get("co2SavedKg"), 0.082);
        e.moneySavedRm = asDouble(map.get("moneySavedRm"), 2.00);
        e.usedAiScanner = asBoolean(map.get("usedAiScanner"), false);
        e.createdAt = asLong(map.get("createdAt"), 0L);
        e.isSynced = true;
        return e;
    }

    @NonNull
    public static Map<String, Object> userToMap(@NonNull UserProfileEntity e) {
        Map<String, Object> map = new HashMap<>();
        map.put("uid", e.uid);
        map.put("displayName", e.displayName);
        map.put("email", e.email);
        map.put("faculty", e.faculty);
        map.put("role", e.role);
        map.put("totalBottlesSaved", e.totalBottlesSaved);
        map.put("totalCo2Kg", e.totalCo2Kg);
        map.put("totalMoneyRm", e.totalMoneyRm);
        map.put("streakDays", e.streakDays);
        return map;
    }

    @Nullable
    public static UserProfileEntity mapToUser(@NonNull String docId, @Nullable Map<String, Object> map) {
        if (map == null) return null;
        UserProfileEntity e = new UserProfileEntity();
        e.uid = asString(map.get("uid"), docId);
        e.displayName = asString(map.get("displayName"), "");
        e.email = asString(map.get("email"), "");
        e.faculty = asString(map.get("faculty"), "FSKTM");
        e.role = asString(map.get("role"), "STUDENT");
        e.totalBottlesSaved = asInt(map.get("totalBottlesSaved"), 0);
        e.totalCo2Kg = asDouble(map.get("totalCo2Kg"), 0.0);
        e.totalMoneyRm = asDouble(map.get("totalMoneyRm"), 0.0);
        e.streakDays = asInt(map.get("streakDays"), 0);
        return e;
    }

    private static String asString(@Nullable Object value, @NonNull String fallback) {
        return value != null ? String.valueOf(value) : fallback;
    }

    @Nullable
    private static String asNullableString(@Nullable Object value) {
        return value != null ? String.valueOf(value) : null;
    }

    private static double asDouble(@Nullable Object value, double fallback) {
        if (value instanceof Number) return ((Number) value).doubleValue();
        if (value instanceof String) {
            try {
                return Double.parseDouble((String) value);
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    private static long asLong(@Nullable Object value, long fallback) {
        if (value instanceof Number) return ((Number) value).longValue();
        if (value instanceof String) {
            try {
                return Long.parseLong((String) value);
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    private static int asInt(@Nullable Object value, int fallback) {
        return (int) asLong(value, fallback);
    }

    private static boolean asBoolean(@Nullable Object value, boolean fallback) {
        if (value instanceof Boolean) return (Boolean) value;
        if (value instanceof String) return Boolean.parseBoolean((String) value);
        return fallback;
    }
}
