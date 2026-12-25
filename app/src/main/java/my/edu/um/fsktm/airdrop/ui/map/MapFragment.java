package my.edu.um.fsktm.airdrop.ui.map;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.chip.Chip;
import java.util.ArrayList;
import java.util.List;
import my.edu.um.fsktm.airdrop.R;
import my.edu.um.fsktm.airdrop.model.DispenserEntity;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.CustomZoomButtonsController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

public class MapFragment extends Fragment {

    private MapView map;
    private MapViewModel viewModel;
    private MyLocationNewOverlay myLocation;
    private final List<Marker> markers = new ArrayList<>();   // pins now on the map

    // Shows the "Allow location?" popup and receives the answer
    private final ActivityResultLauncher<String[]> askLocation = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), answers -> {
                if (answers.containsValue(true)) {
                    showMyLocation();
                } else if (map != null) {
                    map.getController().animateTo(new GeoPoint(3.12825, 101.65055)); // go to FSKTM
                }
            });

    // Runs when the screen is first built
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        // Set up the map library BEFORE the map is created
        Context app = requireContext().getApplicationContext();
        Configuration.getInstance().load(app, app.getSharedPreferences("osmdroid", Context.MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue(app.getPackageName()); // tells the map server who we are
        return inflater.inflate(R.layout.fragment_map, container, false);
    }

    // Runs after the screen exists, so we can connect things to it
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        map = view.findViewById(R.id.osmdroidMapView);
        map.setTileSource(TileSourceFactory.MAPNIK);   // the map pictures; viewed areas are saved
        map.setMultiTouchControls(true);               // pinch to zoom
        map.getZoomController().setVisibility(CustomZoomButtonsController.Visibility.NEVER);
        map.setMinZoomLevel(15.0);
        map.setScrollableAreaLimitDouble(new BoundingBox(3.140, 101.670, 3.110, 101.642)); // UM area
        map.getController().setZoom(16.0);
        map.getController().setCenter(new GeoPoint(3.1209, 101.6538));

        viewModel = new ViewModelProvider(this).get(MapViewModel.class);

        // The row that holds the filter buttons
        View chipBar = (View) view.findViewById(R.id.chipGroupFilters).getParent();
        // Remember its original gap from the top
        int originalTop = ((ViewGroup.MarginLayoutParams) chipBar.getLayoutParams()).topMargin;
        // "Insets" = the screen areas covered by system bars
        ViewCompat.setOnApplyWindowInsetsListener(chipBar, (bar, insets) -> {
            int statusBar = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) bar.getLayoutParams();
            params.topMargin = originalTop + statusBar;   // original gap + bar height
            bar.setLayoutParams(params);
            return insets;
        });
        ViewCompat.requestApplyInsets(chipBar);   // ask the phone for the sizes now
        setUpChips(view);
        view.findViewById(R.id.btnOpenFsktmDetail).setOnClickListener(v -> openFsktmDetail());

        // "observe" = watch the noticeboard and react to changes
        viewModel.getVisibleDispensers().observe(getViewLifecycleOwner(), this::drawMarkers);

        TextView bottles = view.findViewById(R.id.tvPreviewBottles);
        TextView verified = view.findViewById(R.id.tvPreviewVerified);
        viewModel.getFsktmSummary().observe(getViewLifecycleOwner(), summary -> {
            bottles.setText(summary.bottlesSaved + " bottles saved");
            verified.setText("Verified " + timeAgo(summary.lastVerifiedAt));
        });

        if (hasLocationPermission()) {
            showMyLocation();
        } else {
            // wait 0.7 seconds so the screen change can finish
            view.postDelayed(() -> {
                if (!isResumed()) return;   // only ask if the map is fully on screen
                askLocation.launch(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION});
            }, 700);
        }
    }

    private void setUpChips(View view) {
        Chip all = view.findViewById(R.id.chipAllUm);
        Chip fsktm = view.findViewById(R.id.chipFsktm);
        Chip cold = view.findViewById(R.id.chipCold);
        Chip hot = view.findViewById(R.id.chipHot);
        Chip ambient = view.findViewById(R.id.chipAmbient);

        Runnable apply = () -> viewModel.setFilters(fsktm.isChecked(), cold.isChecked(),
                hot.isChecked(), ambient.isChecked());

        // Only one of "All UM" and "FSKTM" can be on
        all.setOnClickListener(v -> { all.setChecked(true); fsktm.setChecked(false); apply.run(); });
        fsktm.setOnClickListener(v -> { fsktm.setChecked(true); all.setChecked(false); apply.run(); });
        cold.setOnClickListener(v -> apply.run());
        hot.setOnClickListener(v -> apply.run());
        ambient.setOnClickListener(v -> apply.run());
        apply.run();
    }

    // Remove old pins, then draw the filtered ones
    private void drawMarkers(List<DispenserEntity> list) {
        map.getOverlays().removeAll(markers);
        markers.clear();

        int fsktmCount = 0;
        double latSum = 0, lngSum = 0;

        for (DispenserEntity d : list) {
            if ("FSKTM".equalsIgnoreCase(d.faculty)) {   // group FSKTM into one bubble
                fsktmCount++;
                latSum += d.latitude;
                lngSum += d.longitude;
            } else {
                addMarker(d.latitude, d.longitude, d.name, dotIcon());
            }
        }

        if (fsktmCount > 0) {   // place the bubble in the middle of the FSKTM units
            Marker bubble = addMarker(latSum / fsktmCount, lngSum / fsktmCount, "FSKTM",
                    bubbleIcon("FSKTM (" + fsktmCount + " units)"));
            bubble.setOnMarkerClickListener((marker, mapView) -> {
                openFsktmDetail();
                return true;   // true = we handled the tap
            });
        }
        map.invalidate();   // redraw the map
    }

    private Marker addMarker(double lat, double lng, String title, Drawable icon) {
        Marker marker = new Marker(map);
        marker.setPosition(new GeoPoint(lat, lng));
        marker.setTitle(title);
        marker.setIcon(icon);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
        map.getOverlays().add(marker);
        markers.add(marker);
        return marker;
    }

    // A light-blue circle with a white border
    private Drawable dotIcon() {
        float dp = getResources().getDisplayMetrics().density;  // keeps size right on any screen
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(Color.parseColor("#4DA3FF"));
        dot.setStroke((int) (3 * dp), Color.WHITE);
        dot.setSize((int) (22 * dp), (int) (22 * dp));
        return dot;
    }

    // Draws a blue pill with text inside
    private Drawable bubbleIcon(String text) {
        float dp = getResources().getDisplayMetrics().density;
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTextSize(14 * dp);
        paint.setFakeBoldText(true);

        int width = (int) (paint.measureText(text) + 28 * dp);
        int height = (int) (36 * dp);
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888); // blank picture
        Canvas canvas = new Canvas(bitmap);

        paint.setColor(Color.parseColor("#0060A9"));
        canvas.drawRoundRect(0, 0, width, height, height / 2f, height / 2f, paint);
        paint.setColor(Color.WHITE);
        canvas.drawText(text, 14 * dp, 23 * dp, paint);
        return new BitmapDrawable(getResources(), bitmap);
    }

    // Temporary message. We replace this when the pop-up is built
    private void openFsktmDetail() {
        if (getParentFragmentManager().findFragmentByTag("fsktm") != null) return; // already open
        new FsktmDetailBottomSheet().show(getParentFragmentManager(), "fsktm");
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void showMyLocation() {
        if (map == null || myLocation != null) return;
        myLocation = new MyLocationNewOverlay(new GpsMyLocationProvider(requireContext()), map);
        myLocation.enableMyLocation();
        map.getOverlays().add(myLocation);

        // When GPS first finds you, say which dispenser is nearest
        MapView currentMap = map;
        myLocation.runOnFirstFix(() -> currentMap.post(() -> {
            if (map != currentMap || myLocation == null || myLocation.getMyLocation() == null) return;
            DispenserEntity nearest = viewModel.computeNearestDispenser(
                    myLocation.getMyLocation().getLatitude(), myLocation.getMyLocation().getLongitude());
            if (nearest != null) {
                Toast.makeText(requireContext(), "Nearest: " + nearest.name, Toast.LENGTH_LONG).show();
            }
        }));
    }

    // Turns a timestamp into "12m ago"
    private String timeAgo(long time) {
        long minutes = Math.max(0, (System.currentTimeMillis() - time) / 60000);
        if (minutes < 60) return minutes + "m ago";
        if (minutes < 1440) return (minutes / 60) + "h ago";
        return (minutes / 1440) + "d ago";
    }

    @Override
    public void onResume() {
        super.onResume();
        if (map != null) map.onResume();
    }

    @Override
    public void onPause() {
        if (map != null) map.onPause();   // save battery when hidden
        super.onPause();
    }

    // Clean up when the screen is closed
    @Override
    public void onDestroyView() {
        if (myLocation != null) myLocation.disableMyLocation();
        if (map != null) map.onDetach();
        myLocation = null;
        map = null;
        markers.clear();
        super.onDestroyView();
    }
}