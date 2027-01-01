package my.edu.um.fsktm.airdrop.ui.map;

import android.app.Application;
import android.location.Location;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import java.util.ArrayList;
import java.util.List;
import my.edu.um.fsktm.airdrop.AirdropApp;
import my.edu.um.fsktm.airdrop.model.DispenserEntity;

/** ViewModel for the UM Campus Map screen (FR 1.1, FR 1.3, NFR 2 offline nearest lookup). */
public class MapViewModel extends AndroidViewModel {

    private static final long MINUTE_MS = 60_000L;
    private static final long HOUR_MS = 3_600_000L;
    private static final long DAY_MS = 86_400_000L;

    private final LiveData<List<DispenserEntity>> allDispensers;
    private final MediatorLiveData<List<DispenserEntity>> visibleDispensers = new MediatorLiveData<>();
    private final MediatorLiveData<FsktmSummary> fsktmSummary = new MediatorLiveData<>();

    private boolean fsktmOnly = false;
    private boolean needCold = false;
    private boolean needHot = false;
    private boolean needAmbient = false;

    public MapViewModel(@NonNull Application application) {
        super(application);
        allDispensers = ((AirdropApp) application).getDispenserRepository().getAllDispensers();

        visibleDispensers.addSource(allDispensers, list -> applyFilters());
        fsktmSummary.addSource(allDispensers, this::updateSummary);
    }

    public LiveData<List<DispenserEntity>> getVisibleDispensers() {
        return visibleDispensers;
    }

    public LiveData<FsktmSummary> getFsktmSummary() {
        return fsktmSummary;
    }

    public void setFilters(boolean fsktmOnly, boolean cold, boolean hot, boolean ambient) {
        this.fsktmOnly = fsktmOnly;
        this.needCold = cold;
        this.needHot = hot;
        this.needAmbient = ambient;
        applyFilters();
    }

    private void applyFilters() {
        List<DispenserEntity> all = allDispensers.getValue();
        if (all == null) return;

        List<DispenserEntity> result = new ArrayList<>();
        for (DispenserEntity d : all) {
            if (fsktmOnly && !"FSKTM".equalsIgnoreCase(d.faculty)) continue;
            if (needCold && !d.hasCold) continue;
            if (needHot && !d.hasHot) continue;
            if (needAmbient && !d.hasAmbient) continue;
            result.add(d);
        }
        visibleDispensers.setValue(result);
    }

    private void updateSummary(@Nullable List<DispenserEntity> all) {
        if (all == null) return;
        int unitCount = 0;
        int onlineCount = 0;
        int bottles = 0;
        long latest = 0;
        for (DispenserEntity d : all) {
            if ("FSKTM".equalsIgnoreCase(d.faculty)) {
                unitCount++;
                if ("WORKING".equalsIgnoreCase(d.status)) {
                    onlineCount++;
                }
                bottles += d.bottlesSavedCount;
                latest = Math.max(latest, d.lastVerifiedAt);
            }
        }
        fsktmSummary.setValue(new FsktmSummary(unitCount, onlineCount, bottles, latest));
    }

    @Nullable
    public DispenserEntity computeNearestDispenser(double userLat, double userLng) {
        List<DispenserEntity> all = allDispensers.getValue();
        if (all == null) return null;

        DispenserEntity nearest = null;
        float best = Float.MAX_VALUE;
        float[] distance = new float[1];

        for (DispenserEntity d : all) {
            if (!"WORKING".equalsIgnoreCase(d.status)) continue;
            Location.distanceBetween(userLat, userLng, d.latitude, d.longitude, distance);
            if (distance[0] < best) {
                best = distance[0];
                nearest = d;
            }
        }
        return nearest;
    }

    /** Formats a verification timestamp as "Just now", "Xm ago", "Xh ago", or "Xd ago". */
    public static String formatTimeAgo(long timestampMs, long nowMs) {
        if (timestampMs <= 0L) return "Unknown";
        long diffMs = Math.max(0L, nowMs - timestampMs);
        if (diffMs < MINUTE_MS) return "Just now";
        if (diffMs < HOUR_MS) return (diffMs / MINUTE_MS) + "m ago";
        if (diffMs < DAY_MS) return (diffMs / HOUR_MS) + "h ago";
        return (diffMs / DAY_MS) + "d ago";
    }

    /** Joins optional block and floor labels without leaving a trailing or leading comma. */
    public static String joinLocation(@Nullable String block, @Nullable String floor) {
        String cleanBlock = block != null ? block.trim() : "";
        String cleanFloor = floor != null ? floor.trim() : "";
        if (!cleanBlock.isEmpty() && !cleanFloor.isEmpty()) {
            return cleanBlock + ", " + cleanFloor;
        }
        return !cleanBlock.isEmpty() ? cleanBlock : cleanFloor;
    }

    /** Formats water temperature availability concisely. */
    public static String formatWaterTypes(@NonNull DispenserEntity d) {
        List<String> water = new ArrayList<>();
        if (d.hasCold) water.add("Cold");
        if (d.hasHot) water.add("Hot");
        if (d.hasAmbient) water.add("Ambient");
        return water.isEmpty() ? "Not specified" : String.join(", ", water);
    }

    /** Formats backend status tokens for clean UI display. */
    public static String formatStatusLabel(@Nullable String status) {
        if (status == null) return "Unknown";
        if ("WORKING".equalsIgnoreCase(status)) return "Working";
        if ("MAINTENANCE".equalsIgnoreCase(status)) return "Maintenance";
        if ("EMPTY".equalsIgnoreCase(status)) return "Empty";
        return status.trim();
    }

    public static class FsktmSummary {
        public final int unitCount;
        public final int onlineCount;
        public final int bottlesSaved;
        public final long lastVerifiedAt;

        FsktmSummary(int unitCount, int onlineCount, int bottlesSaved, long lastVerifiedAt) {
            this.unitCount = unitCount;
            this.onlineCount = onlineCount;
            this.bottlesSaved = bottlesSaved;
            this.lastVerifiedAt = lastVerifiedAt;
        }
    }
}
