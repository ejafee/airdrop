package my.edu.um.fsktm.airdrop.ui.map;

import android.content.Context;
import android.graphics.Color;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.webkit.WebViewAssetLoader;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.Chip;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Locale;
import java.util.UUID;
import my.edu.um.fsktm.airdrop.AirdropApp;
import my.edu.um.fsktm.airdrop.R;
import my.edu.um.fsktm.airdrop.ai.AiService;
import my.edu.um.fsktm.airdrop.data.repository.AuthRepository;
import my.edu.um.fsktm.airdrop.data.repository.CheckInRepository;
import my.edu.um.fsktm.airdrop.model.BottleScanResult;
import my.edu.um.fsktm.airdrop.model.Callback;
import my.edu.um.fsktm.airdrop.model.CheckInEntity;
import my.edu.um.fsktm.airdrop.model.DispenserEntity;
import my.edu.um.fsktm.airdrop.model.UserProfileEntity;
import my.edu.um.fsktm.airdrop.ui.impact.ImpactCalculator;
import my.edu.um.fsktm.airdrop.ui.report.LocationFinder;
import my.edu.um.fsktm.airdrop.ui.report.NetworkStatus;
import my.edu.um.fsktm.airdrop.ui.report.Notice;
import my.edu.um.fsktm.airdrop.ui.report.PhotoPicker;

/**
 * 360 room view and direct 1-tap refill check-in dialog (FR 1.2, FR 3.3, FR 4.1).
 * Commits check-ins straight to CheckInRepository so consecutive Map refills save immediately,
 * supports optional AI bottle scanning, and hides the WebView when no panorama photo exists.
 */
public class Panorama360DialogFragment extends BottomSheetDialogFragment {

    public static final String ARG_DISPENSER_ID = "dispenser_id";

    private static final String TAG = "Panorama360Dialog";
    private static final String STATE_VOLUME_ML = "state_volume_ml";
    private static final String STATE_SCANNED_VOLUME_ML = "state_scanned_volume_ml";
    private static final String FALLBACK_USER_ID = "demo_student_1";
    private static final int BOTTLE_PHOTO_PX = 1024;

    private WebView web;
    private TextView emptyPanoramaView;
    private TextView confirmButton;
    private TextView scanResultView;
    private View scanButton;
    private Chip chip250;
    private Chip chip500;
    private Chip chip1L;

    private CheckInRepository checkInRepository;
    private AuthRepository authRepository;
    private AiService aiService;

    private DispenserEntity currentDispenser;
    private String loadedPanoramaUrl;
    private int selectedVolumeMl = 500;
    private int scannedVolumeMl = -1;
    private boolean choseSinceScan = false;
    private boolean saving = false;
    private boolean scanning = false;

    private final PhotoPicker bottlePhoto =
            new PhotoPicker(this, "bottle_scans", BOTTLE_PHOTO_PX, this::runBottleScan);

    public static Panorama360DialogFragment newInstance(String dispenserId) {
        Panorama360DialogFragment fragment = new Panorama360DialogFragment();
        Bundle args = new Bundle();
        args.putString(ARG_DISPENSER_ID, dispenserId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        bottlePhoto.restoreState(savedInstanceState);
        if (savedInstanceState != null) {
            selectedVolumeMl = savedInstanceState.getInt(STATE_VOLUME_ML, 500);
            scannedVolumeMl = savedInstanceState.getInt(STATE_SCANNED_VOLUME_ML, -1);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        bottlePhoto.saveState(outState);
        outState.putInt(STATE_VOLUME_ML, selectedVolumeMl);
        outState.putInt(STATE_SCANNED_VOLUME_ML, scannedVolumeMl);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_360_checkin, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        AirdropApp app = (AirdropApp) requireActivity().getApplication();
        checkInRepository = app.getCheckInRepository();
        authRepository = app.getAuthRepository();
        aiService = app.getAiService();

        String id = requireArguments().getString(ARG_DISPENSER_ID);
        web = view.findViewById(R.id.webView360);
        confirmButton = view.findViewById(R.id.btnConfirmCheckIn);
        scanButton = view.findViewById(R.id.btnScanBottleAi);
        scanResultView = view.findViewById(R.id.tvScanEstimateResult);
        chip250 = view.findViewById(R.id.chip250ml);
        chip500 = view.findViewById(R.id.chip500ml);
        chip1L = view.findViewById(R.id.chip1L);

        setupWebView();
        setupEmptyPanoramaView(view);
        setupVolumeChips();
        setupScanButton();
        setupConfirmButton();

        // Keep LiveData observer alive for auth profile value without blocking guest/demo check-in.
        authRepository.getCurrentUser().observe(getViewLifecycleOwner(), ignored -> { });

        app.getDispenserRepository().getDispenserById(id).observe(getViewLifecycleOwner(), d -> {
            if (d == null || getView() == null) return;
            currentDispenser = d;
            confirmButton.setEnabled(!saving);

            TextView landmark = view.findViewById(R.id.tvRoomLandmark);
            String label = (d.landmarkNote != null && !d.landmarkNote.trim().isEmpty())
                    ? d.landmarkNote.trim()
                    : d.name;
            landmark.setText(label);

            bindPanorama(d.panoramaAssetOrUrl);
        });
    }

    private void setupWebView() {
        WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(requireContext()))
                .build();
        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest request) {
                return loader.shouldInterceptRequest(request.getUrl());
            }
        });
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(false);
    }

    private void setupEmptyPanoramaView(View root) {
        if (web.getParent() instanceof FrameLayout) {
            FrameLayout container = (FrameLayout) web.getParent();
            emptyPanoramaView = new TextView(requireContext());
            emptyPanoramaView.setLayoutParams(new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            emptyPanoramaView.setBackgroundColor(Color.parseColor("#001C38"));
            emptyPanoramaView.setTextColor(Color.WHITE);
            emptyPanoramaView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            emptyPanoramaView.setGravity(Gravity.CENTER);
            int pad = Math.round(24 * getResources().getDisplayMetrics().density);
            emptyPanoramaView.setPadding(pad, pad, pad, pad);
            emptyPanoramaView.setText(R.string.panorama_empty_message);
            emptyPanoramaView.setVisibility(View.GONE);
            // Insert right behind the landmark pill so the pill stays visible on top.
            container.addView(emptyPanoramaView, 0);
            View landmark = root.findViewById(R.id.tvRoomLandmark);
            if (landmark != null) {
                landmark.bringToFront();
            }
        }
    }

    private void bindPanorama(@Nullable String panoramaAssetOrUrl) {
        if (web == null) return;
        String trimmed = panoramaAssetOrUrl != null ? panoramaAssetOrUrl.trim() : "";
        if (trimmed.isEmpty()) {
            loadedPanoramaUrl = "";
            web.stopLoading();
            web.setVisibility(View.GONE);
            if (emptyPanoramaView != null) {
                emptyPanoramaView.setVisibility(View.VISIBLE);
            }
            return;
        }
        if (trimmed.equals(loadedPanoramaUrl) && web.getVisibility() == View.VISIBLE) {
            return;
        }
        loadedPanoramaUrl = trimmed;
        if (emptyPanoramaView != null) {
            emptyPanoramaView.setVisibility(View.GONE);
        }
        web.setVisibility(View.VISIBLE);
        String url = "https://appassets.androidplatform.net/assets/panoramas/pannellum.html"
                + "?img=" + Uri.encode(trimmed)
                + "&haov=360&title=" + Uri.encode("360 View");
        web.loadUrl(url);
    }

    private void setupVolumeChips() {
        applySelectedVolume(selectedVolumeMl, false);
        chip250.setOnClickListener(v -> applySelectedVolume(250, true));
        chip500.setOnClickListener(v -> applySelectedVolume(500, true));
        chip1L.setOnClickListener(v -> applySelectedVolume(1000, true));
    }

    private void applySelectedVolume(int ml, boolean fromUser) {
        selectedVolumeMl = ml;
        if (fromUser) {
            choseSinceScan = true;
        }
        chip250.setChecked(ml == 250);
        chip500.setChecked(ml == 500);
        chip1L.setChecked(ml == 1000);
        confirmButton.setText(getString(R.string.checkin_confirm_dynamic, volumeLabel(ml)));
    }

    private void setupScanButton() {
        scanButton.setOnClickListener(v -> {
            if (scanning) return;
            if (!NetworkStatus.isOnline(requireContext())) {
                showScanMessage(getString(R.string.checkin_scan_offline));
                return;
            }
            bottlePhoto.choose();
        });
    }

    private void runBottleScan(File photo) {
        byte[] bytes;
        try {
            bytes = Files.readAllBytes(photo.toPath());
        } catch (IOException e) {
            Log.w(TAG, "Could not read bottle photo", e);
            showScanMessage(getString(R.string.checkin_scan_failed));
            if (!photo.delete()) Log.w(TAG, "Could not delete " + photo);
            return;
        }
        if (!photo.delete()) Log.w(TAG, "Could not delete " + photo);

        if (aiService == null) {
            showScanMessage(getString(R.string.checkin_scan_offline));
            return;
        }

        choseSinceScan = false;
        scanning = true;
        scanButton.setEnabled(false);
        showScanMessage(getString(R.string.checkin_scan_reading));

        aiService.estimateBottleFromImage(bytes, new Callback<BottleScanResult>() {
            @Override
            public void onSuccess(BottleScanResult result) {
                if (!isAdded() || getView() == null) return;
                scanning = false;
                scanButton.setEnabled(true);
                if (result == null || result.usedFallback || result.volumeMl <= 0) {
                    String fallbackText = (result != null && result.label != null && !result.label.trim().isEmpty())
                            ? result.label.trim()
                            : getString(R.string.checkin_scan_offline);
                    showScanMessage(fallbackText);
                    return;
                }
                scannedVolumeMl = ImpactCalculator.nearestVolumeMl(result.volumeMl);
                if (!choseSinceScan) {
                    applySelectedVolume(scannedVolumeMl, false);
                }
                int bottles = ImpactCalculator.bottlesEquivalent(scannedVolumeMl);
                String bottleText = bottles == 1 ? "1 bottle" : bottles + " bottles";
                showScanMessage(String.format(Locale.ENGLISH,
                        "Looks like %s (%d%% sure). Saves %s, %.2f kg CO2 and RM %.2f.",
                        volumeLabel(scannedVolumeMl),
                        Math.round(result.confidence * 100),
                        bottleText,
                        ImpactCalculator.co2Kg(bottles),
                        ImpactCalculator.moneyRm(bottles)));
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || getView() == null) return;
                scanning = false;
                scanButton.setEnabled(true);
                showScanMessage(getString(R.string.checkin_scan_failed));
            }
        });
    }

    private void showScanMessage(String text) {
        if (scanResultView == null) return;
        scanResultView.setText(text);
        scanResultView.setVisibility(View.VISIBLE);
    }

    private void setupConfirmButton() {
        confirmButton.setBackgroundTintList(
                ContextCompat.getColorStateList(requireContext(), R.color.primary_blue));
        confirmButton.setTextColor(ContextCompat.getColor(requireContext(), R.color.surface_white));
        confirmButton.setEnabled(false);

        confirmButton.setOnClickListener(v -> submitCheckIn());
    }

    private void submitCheckIn() {
        if (saving || currentDispenser == null) return;

        UserProfileEntity currentUser = authRepository.getCurrentUser().getValue();
        String userId = (currentUser != null && currentUser.uid != null && !currentUser.uid.trim().isEmpty())
                ? currentUser.uid.trim()
                : FALLBACK_USER_ID;

        int volumeMl = selectedVolumeMl;
        int bottles = ImpactCalculator.bottlesEquivalent(volumeMl);

        CheckInEntity checkIn = new CheckInEntity();
        checkIn.id = UUID.randomUUID().toString();
        checkIn.dispenserId = currentDispenser.id;
        checkIn.dispenserName = currentDispenser.name;
        checkIn.faculty = currentDispenser.faculty;
        checkIn.userId = userId;
        checkIn.volumeMl = volumeMl;
        checkIn.bottlesEquivalent = bottles;
        checkIn.co2SavedKg = ImpactCalculator.co2Kg(bottles);
        checkIn.moneySavedRm = ImpactCalculator.moneyRm(bottles);
        checkIn.usedAiScanner = (volumeMl == scannedVolumeMl);
        checkIn.createdAt = System.currentTimeMillis();
        checkIn.isSynced = false;

        Location here = LocationFinder.lastKnown(requireContext());
        double userLat = here != null ? here.getLatitude() : 0.0;
        double userLng = here != null ? here.getLongitude() : 0.0;

        Context appContext = requireContext().getApplicationContext();
        saving = true;
        confirmButton.setEnabled(false);

        checkInRepository.logRefillCheckIn(checkIn, userLat, userLng, new Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                saving = false;
                String bottleText = bottles == 1 ? "1 bottle" : bottles + " bottles";
                String message = "Refill logged (" + volumeLabel(volumeMl) + "). Saved " + bottleText + ".";
                if (!NetworkStatus.isOnline(appContext)) {
                    message += " " + NetworkStatus.SAVED_OFFLINE;
                }
                Notice.showOnTop(appContext, message);
                if (isAdded() && getDialog() != null) {
                    dismissAllowingStateLoss();
                }
            }

            @Override
            public void onError(String message) {
                saving = false;
                String feedback = (message != null && !message.trim().isEmpty())
                        ? message.trim()
                        : "Could not log refill. Please try again.";
                if (isAdded() && getView() != null) {
                    confirmButton.setEnabled(true);
                    Notice.show(Panorama360DialogFragment.this, feedback);
                } else {
                    Notice.showOnTop(appContext, feedback);
                }
            }
        });
    }

    private static String volumeLabel(int ml) {
        return ml == 1000 ? "1L" : ml + "ml";
    }

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() instanceof BottomSheetDialog) {
            BottomSheetBehavior<?> behavior = ((BottomSheetDialog) getDialog()).getBehavior();
            behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            behavior.setDraggable(false);
        }
    }

    @Override
    public void onDestroyView() {
        if (web != null) {
            web.stopLoading();
            if (web.getParent() instanceof ViewGroup) {
                ((ViewGroup) web.getParent()).removeView(web);
            }
            web.destroy();
            web = null;
        }
        emptyPanoramaView = null;
        confirmButton = null;
        scanResultView = null;
        scanButton = null;
        chip250 = null;
        chip500 = null;
        chip1L = null;
        loadedPanoramaUrl = null;
        super.onDestroyView();
    }
}
