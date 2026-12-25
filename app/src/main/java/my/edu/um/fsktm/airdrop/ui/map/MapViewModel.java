package my.edu.um.fsktm.airdrop.ui.map;   // the folder this file lives in

// "import" = borrow ready-made tools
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

public class MapViewModel extends AndroidViewModel {

    // LiveData = a noticeboard: the screen updates when it changes
    private final LiveData<List<DispenserEntity>> allDispensers;
    private final MediatorLiveData<List<DispenserEntity>> visibleDispensers = new MediatorLiveData<>();
    private final MediatorLiveData<FsktmSummary> fsktmSummary = new MediatorLiveData<>();

    // Which filters are switched on (true = on)
    private boolean fsktmOnly = false;
    private boolean needCold = false;
    private boolean needHot = false;
    private boolean needAmbient = false;

    // Runs once, when the brain is created
    public MapViewModel(@NonNull Application application) {
        super(application);
        allDispensers = ((AirdropApp) application).getDispenserRepository().getAllDispensers();

        // Whenever the data changes, redo both results
        visibleDispensers.addSource(allDispensers, list -> applyFilters());
        fsktmSummary.addSource(allDispensers, list -> updateSummary(list));
    }

    public LiveData<List<DispenserEntity>> getVisibleDispensers() {
        return visibleDispensers;
    }

    public LiveData<FsktmSummary> getFsktmSummary() {
        return fsktmSummary;
    }

    // The screen calls this when a filter chip is tapped
    public void setFilters(boolean fsktmOnly, boolean cold, boolean hot, boolean ambient) {
        this.fsktmOnly = fsktmOnly;
        this.needCold = cold;
        this.needHot = hot;
        this.needAmbient = ambient;
        applyFilters();
    }

    // Keep only the dispensers that pass every filter
    private void applyFilters() {
        List<DispenserEntity> all = allDispensers.getValue();
        if (all == null) return;   // no data yet, so stop here

        List<DispenserEntity> result = new ArrayList<>();
        for (DispenserEntity d : all) {   // check one dispenser at a time
            if (fsktmOnly && !"FSKTM".equalsIgnoreCase(d.faculty)) continue;   // continue = skip it
            if (needCold && !d.hasCold) continue;
            if (needHot && !d.hasHot) continue;
            if (needAmbient && !d.hasAmbient) continue;
            result.add(d);
        }
        visibleDispensers.setValue(result);
    }

    // Add up FSKTM bottles and find the newest check time
    private void updateSummary(List<DispenserEntity> all) {
        if (all == null) return;
        int bottles = 0;
        long latest = 0;
        for (DispenserEntity d : all) {
            if ("FSKTM".equalsIgnoreCase(d.faculty)) {
                bottles += d.bottlesSavedCount;
                latest = Math.max(latest, d.lastVerifiedAt);
            }
        }
        fsktmSummary.setValue(new FsktmSummary(bottles, latest));
    }

    // Closest working dispenser. Uses saved data and GPS, no internet needed
    @Nullable
    public DispenserEntity computeNearestDispenser(double userLat, double userLng) {
        List<DispenserEntity> all = allDispensers.getValue();
        if (all == null) return null;

        DispenserEntity nearest = null;
        float best = Float.MAX_VALUE;    // start with a huge distance
        float[] distance = new float[1]; // Android writes the answer here (metres)

        for (DispenserEntity d : all) {
            if (!"WORKING".equals(d.status)) continue;
            Location.distanceBetween(userLat, userLng, d.latitude, d.longitude, distance);
            if (distance[0] < best) {
                best = distance[0];
                nearest = d;
            }
        }
        return nearest;
    }

    // A small box that carries two values together
    public static class FsktmSummary {
        public final int bottlesSaved;
        public final long lastVerifiedAt;

        FsktmSummary(int bottlesSaved, long lastVerifiedAt) {
            this.bottlesSaved = bottlesSaved;
            this.lastVerifiedAt = lastVerifiedAt;
        }
    }
}