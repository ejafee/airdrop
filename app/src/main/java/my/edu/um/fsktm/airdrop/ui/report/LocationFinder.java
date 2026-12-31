package my.edu.um.fsktm.airdrop.ui.report;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.CancellationSignal;
import android.os.SystemClock;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Finds the phone while a screen is open, without Google Play Services. There is no answer when
 * permission or GPS is off, so every screen must also work without one.
 */
public final class LocationFinder implements DefaultLifecycleObserver {

    private static final long FRESH_NANOS = TimeUnit.MINUTES.toNanos(2);
    // "Approximate" location can be 2 km off, which is worse than no answer for finding a dispenser.
    private static final float MAX_ERROR_METRES = 100;

    private final Fragment fragment;
    private final BooleanSupplier shouldAsk;
    private final Consumer<Location> onFix;
    private final ActivityResultLauncher<String[]> askPermission;
    private final List<CancellationSignal> searches = new ArrayList<>();
    @Nullable private Location best;

    /**
     * Create this as a field of the fragment: Android wants launchers registered before it starts.
     * onFix runs again each time a more accurate position arrives.
     */
    public LocationFinder(Fragment fragment, BooleanSupplier shouldAsk, Runnable onDenied, Consumer<Location> onFix) {
        this.fragment = fragment;
        this.shouldAsk = shouldAsk;
        this.onFix = onFix;
        askPermission = fragment.registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(), answers -> {
                    if (!hasPermission(fragment.requireContext())) onDenied.run();
                });
        fragment.getLifecycle().addObserver(this);
    }

    @Override
    public void onResume(@NonNull LifecycleOwner owner) {
        // Closing the permission question resumes the screen, so a "yes" is picked up here too.
        if (hasPermission(fragment.requireContext())) {
            find(fragment.requireContext());
        } else if (!wasRefused() && shouldAsk.getAsBoolean()) {
            askPermission.launch(new String[] {
                    Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION});
        }
    }

    @Override
    public void onPause(@NonNull LifecycleOwner owner) {
        for (CancellationSignal search : searches) search.cancel();
        searches.clear();
    }

    // Android 8 to 10 would show the question again every time a screen opens.
    private boolean wasRefused() {
        return fragment.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION);
    }

    // Indoors, Wi-Fi usually answers first and GPS later or never, so every source is asked.
    @SuppressLint("MissingPermission")
    private void find(Context context) {
        best = null;
        offer(lastKnown(context));
        LocationManager manager = context.getSystemService(LocationManager.class);
        for (String provider : manager.getProviders(true)) {
            if (LocationManager.PASSIVE_PROVIDER.equals(provider)) continue; // never looks by itself
            CancellationSignal search = new CancellationSignal(); // can stop only one request, so one for each
            searches.add(search);
            LocationManagerCompat.getCurrentLocation(manager, provider, search,
                    ContextCompat.getMainExecutor(context), fix -> {
                        if (!search.isCanceled()) offer(fix);
                    });
        }
    }

    private void offer(@Nullable Location fix) {
        if (!isUsable(fix)) return;
        if (best != null && fix.getAccuracy() > best.getAccuracy()) return;
        best = fix;
        onFix.accept(fix);
    }

    /** The most accurate position from the last two minutes, or null. */
    @Nullable
    @SuppressLint("MissingPermission")
    public static Location lastKnown(Context context) {
        if (!hasPermission(context)) return null;
        LocationManager manager = context.getSystemService(LocationManager.class);
        Location best = null;
        for (String provider : manager.getProviders(true)) {
            Location fix = manager.getLastKnownLocation(provider);
            if (!isUsable(fix)) continue;
            if (SystemClock.elapsedRealtimeNanos() - fix.getElapsedRealtimeNanos() > FRESH_NANOS) continue;
            if (best == null || fix.getAccuracy() < best.getAccuracy()) best = fix;
        }
        return best;
    }

    private static boolean isUsable(@Nullable Location fix) {
        return fix != null && fix.getAccuracy() <= MAX_ERROR_METRES;
    }

    private static boolean hasPermission(Context context) {
        return isGranted(context, Manifest.permission.ACCESS_FINE_LOCATION)
                || isGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    private static boolean isGranted(Context context, String permission) {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED;
    }
}
