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
import android.location.Location;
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
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.ArrayList;
import java.util.List;
import my.edu.um.fsktm.airdrop.R;
import my.edu.um.fsktm.airdrop.model.DispenserEntity;
import my.edu.um.fsktm.airdrop.ui.report.LocationFinder;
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

    private static final GeoPoint FSKTM_CENTER = new GeoPoint(3.12825, 101.65055);
    private static final GeoPoint UM_CENTER = new GeoPoint(3.1209, 101.6538);

    private MapView map;
    private MapViewModel viewModel;
    private MyLocationNewOverlay myLocation;
    private final List<Marker> markers = new ArrayList<>();

    private Chip chipAll;
    private Chip chipFsktm;
    private Chip chipCold;
    private Chip chipHot;
    private Chip chipAmbient;

    private Toast activeToast;
    private Runnable pendingPermissionPrompt;
    private boolean userRequestedNearest = false;

    private final ActivityResultLauncher<String[]> askLocation = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), answers -> {
                if (answers.containsValue(true)) {
                    showMyLocation();
                    if (userRequestedNearest) {
                        userRequestedNearest = false;
                        locateNearestDispenser(true);
                    }
                } else {
                    userRequestedNearest = false;
                    if (map != null) {
                        map.getController().animateTo(FSKTM_CENTER);
                    }
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        Context app = requireContext().getApplicationContext();
        Configuration.getInstance().load(app, app.getSharedPreferences("osmdroid", Context.MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue(app.getPackageName());
        return inflater.inflate(R.layout.fragment_map, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        map = view.findViewById(R.id.osmdroidMapView);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        map.getZoomController().setVisibility(CustomZoomButtonsController.Visibility.NEVER);
        map.setMinZoomLevel(15.0);
        map.setScrollableAreaLimitDouble(new BoundingBox(3.140, 101.670, 3.110, 101.642));
        map.getController().setZoom(16.0);
        map.getController().setCenter(UM_CENTER);

        viewModel = new ViewModelProvider(this).get(MapViewModel.class);

        View chipContainer = view.findViewById(R.id.filterChipContainer);
        if (chipContainer != null) {
            int origTop = chipContainer.getPaddingTop();
            int origStart = chipContainer.getPaddingStart();
            int origEnd = chipContainer.getPaddingEnd();
            ViewCompat.setOnApplyWindowInsetsListener(chipContainer, (bar, insets) -> {
                Insets safe = insets.getInsets(
                        WindowInsetsCompat.Type.statusBars() | WindowInsetsCompat.Type.displayCutout());
                bar.setPaddingRelative(origStart + safe.left, origTop + safe.top, origEnd + safe.right,
                        bar.getPaddingBottom());
                return insets;
            });
            ViewCompat.requestApplyInsets(chipContainer);
        }

        setUpChips(view);
        view.findViewById(R.id.btnOpenFsktmDetail).setOnClickListener(v -> openFsktmDetail());
        View btnNearest = view.findViewById(R.id.btnNearestDispenser);
        if (btnNearest != null) {
            btnNearest.setOnClickListener(v -> onNearestButtonClicked());
        }

        viewModel.getVisibleDispensers().observe(getViewLifecycleOwner(), this::drawMarkers);

        TextView previewTitle = view.findViewById(R.id.tvPreviewTitle);
        TextView previewStatus = view.findViewById(R.id.tvPreviewStatus);
        TextView bottles = view.findViewById(R.id.tvPreviewBottles);
        TextView verified = view.findViewById(R.id.tvPreviewVerified);
        viewModel.getFsktmSummary().observe(getViewLifecycleOwner(), summary -> {
            if (previewTitle != null) {
                previewTitle.setText(summary.unitCount == 1
                        ? "FSKTM Pilot Faculty (1 Dispenser)"
                        : "FSKTM Pilot Faculty (" + summary.unitCount + " Dispensers)");
            }
            if (previewStatus != null) {
                previewStatus.setText(summary.onlineCount + "/" + summary.unitCount + " Online");
            }
            bottles.setText(summary.bottlesSaved + " bottles saved");
            verified.setText("Verified " + MapViewModel.formatTimeAgo(
                    summary.lastVerifiedAt, System.currentTimeMillis()));
        });

        if (hasLocationPermission()) {
            showMyLocation();
        } else {
            pendingPermissionPrompt = () -> {
                pendingPermissionPrompt = null;
                if (!isAdded() || !isResumed()) return;
                askLocation.launch(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                });
            };
            view.postDelayed(pendingPermissionPrompt, 700);
        }
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        // Reapply after Android restores chip checked state so markers match highlighted chips.
        applyChipFilters();
    }

    private void setUpChips(View view) {
        chipAll = view.findViewById(R.id.chipAllUm);
        chipFsktm = view.findViewById(R.id.chipFsktm);
        chipCold = view.findViewById(R.id.chipCold);
        chipHot = view.findViewById(R.id.chipHot);
        chipAmbient = view.findViewById(R.id.chipAmbient);

        chipAll.setOnClickListener(v -> {
            chipAll.setChecked(true);
            chipFsktm.setChecked(false);
            applyChipFilters();
        });
        chipFsktm.setOnClickListener(v -> {
            chipFsktm.setChecked(true);
            chipAll.setChecked(false);
            applyChipFilters();
        });
        chipCold.setOnClickListener(v -> applyChipFilters());
        chipHot.setOnClickListener(v -> applyChipFilters());
        chipAmbient.setOnClickListener(v -> applyChipFilters());
        applyChipFilters();
    }

    private void applyChipFilters() {
        if (viewModel == null || chipAll == null || chipFsktm == null
                || chipCold == null || chipHot == null || chipAmbient == null) {
            return;
        }
        if (chipFsktm.isChecked() && chipAll.isChecked()) {
            chipAll.setChecked(false);
        } else if (!chipFsktm.isChecked() && !chipAll.isChecked()) {
            chipAll.setChecked(true);
        }
        viewModel.setFilters(chipFsktm.isChecked(), chipCold.isChecked(),
                chipHot.isChecked(), chipAmbient.isChecked());
    }

    private void drawMarkers(List<DispenserEntity> list) {
        if (map == null) return;
        map.getOverlays().removeAll(markers);
        markers.clear();

        int fsktmCount = 0;
        double latSum = 0;
        double lngSum = 0;

        for (DispenserEntity d : list) {
            if ("FSKTM".equalsIgnoreCase(d.faculty)) {
                fsktmCount++;
                latSum += d.latitude;
                lngSum += d.longitude;
            } else {
                Marker pin = addMarker(d.latitude, d.longitude, d.name, dotIcon());
                pin.setSnippet(buildDispenserSnippet(d));
                pin.setOnMarkerClickListener((marker, mapView) -> {
                    showDispenserDetailsDialog(d);
                    return true;
                });
            }
        }

        if (fsktmCount > 0) {
            String label = fsktmCount == 1
                    ? "FSKTM (1 unit)"
                    : "FSKTM (" + fsktmCount + " units)";
            Marker bubble = addMarker(latSum / fsktmCount, lngSum / fsktmCount, "FSKTM", bubbleIcon(label));
            bubble.setOnMarkerClickListener((marker, mapView) -> {
                openFsktmDetail();
                return true;
            });
        }
        map.invalidate();
    }

    private String buildDispenserSnippet(DispenserEntity d) {
        String location = MapViewModel.joinLocation(d.block, d.floor);
        String header = location.isEmpty() ? d.faculty : d.faculty + " · " + location;
        String verified = MapViewModel.formatTimeAgo(d.lastVerifiedAt, System.currentTimeMillis());
        return header
                + "\nStatus: " + MapViewModel.formatStatusLabel(d.status)
                + "\nWater: " + MapViewModel.formatWaterTypes(d)
                + "\nBottles saved: " + d.bottlesSavedCount
                + "\nVerified: " + verified;
    }

    private void showDispenserDetailsDialog(DispenserEntity d) {
        if (!isAdded() || !isResumed()) return;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(d.name)
                .setMessage(buildDispenserSnippet(d))
                .setPositiveButton("Close", null)
                .show();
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

    private Drawable dotIcon() {
        float dp = getResources().getDisplayMetrics().density;
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(Color.parseColor("#4DA3FF"));
        dot.setStroke((int) (3 * dp), Color.WHITE);
        dot.setSize((int) (22 * dp), (int) (22 * dp));
        return dot;
    }

    private Drawable bubbleIcon(String text) {
        float dp = getResources().getDisplayMetrics().density;
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTextSize(14 * dp);
        paint.setFakeBoldText(true);

        int width = (int) (paint.measureText(text) + 28 * dp);
        int height = (int) (36 * dp);
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        paint.setColor(Color.parseColor("#0060A9"));
        canvas.drawRoundRect(0, 0, width, height, height / 2f, height / 2f, paint);
        paint.setColor(Color.WHITE);
        canvas.drawText(text, 14 * dp, 23 * dp, paint);
        return new BitmapDrawable(getResources(), bitmap);
    }

    private void openFsktmDetail() {
        if (!isAdded() || getParentFragmentManager().findFragmentByTag("fsktm") != null) return;
        new FsktmDetailBottomSheet().show(getParentFragmentManager(), "fsktm");
    }

    private void onNearestButtonClicked() {
        if (!hasLocationPermission()) {
            userRequestedNearest = true;
            askLocation.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
            return;
        }
        showMyLocation();
        locateNearestDispenser(true);
    }

    private void locateNearestDispenser(boolean animateAndFallback) {
        if (!isAdded() || !isResumed() || map == null || viewModel == null) return;

        double lat;
        double lng;
        boolean usedFallback = false;
        if (myLocation != null && myLocation.getMyLocation() != null) {
            lat = myLocation.getMyLocation().getLatitude();
            lng = myLocation.getMyLocation().getLongitude();
        } else {
            Location last = LocationFinder.lastKnown(requireContext());
            if (last != null) {
                lat = last.getLatitude();
                lng = last.getLongitude();
            } else if (animateAndFallback) {
                lat = FSKTM_CENTER.getLatitude();
                lng = FSKTM_CENTER.getLongitude();
                usedFallback = true;
            } else {
                return;
            }
        }

        DispenserEntity nearest = viewModel.computeNearestDispenser(lat, lng);
        if (nearest == null) {
            showNearestToast("No working dispensers available yet.");
            return;
        }
        if (animateAndFallback) {
            map.getController().animateTo(new GeoPoint(nearest.latitude, nearest.longitude));
        }
        float[] dist = new float[1];
        Location.distanceBetween(lat, lng, nearest.latitude, nearest.longitude, dist);
        String msg = usedFallback
                ? "Nearest to FSKTM: " + nearest.name
                : "Nearest: " + nearest.name + " (~" + Math.round(dist[0]) + " m)";
        showNearestToast(msg);
    }

    private void showNearestToast(String message) {
        if (!isAdded() || !isResumed()) return;
        cancelActiveToast();
        activeToast = Toast.makeText(requireContext(), message, Toast.LENGTH_LONG);
        activeToast.show();
    }

    private void cancelActiveToast() {
        if (activeToast != null) {
            activeToast.cancel();
            activeToast = null;
        }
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

        MapView currentMap = map;
        myLocation.runOnFirstFix(() -> currentMap.post(() -> {
            if (!isAdded() || !isResumed() || map != currentMap
                    || myLocation == null || myLocation.getMyLocation() == null) {
                return;
            }
            DispenserEntity nearest = viewModel.computeNearestDispenser(
                    myLocation.getMyLocation().getLatitude(), myLocation.getMyLocation().getLongitude());
            if (nearest != null) {
                showNearestToast("Nearest: " + nearest.name);
            }
        }));
    }

    @Override
    public void onResume() {
        super.onResume();
        if (map != null) map.onResume();
        applyChipFilters();
    }

    @Override
    public void onPause() {
        cancelActiveToast();
        if (map != null) map.onPause();
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        cancelActiveToast();
        View view = getView();
        if (view != null && pendingPermissionPrompt != null) {
            view.removeCallbacks(pendingPermissionPrompt);
            pendingPermissionPrompt = null;
        }
        if (myLocation != null) myLocation.disableMyLocation();
        if (map != null) map.onDetach();
        myLocation = null;
        map = null;
        chipAll = null;
        chipFsktm = null;
        chipCold = null;
        chipHot = null;
        chipAmbient = null;
        markers.clear();
        super.onDestroyView();
    }
}
