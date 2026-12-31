package my.edu.um.fsktm.airdrop.ui.impact;

import android.content.Context;
import android.os.Bundle;
import android.util.AttributeSet;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import my.edu.um.fsktm.airdrop.R;
import my.edu.um.fsktm.airdrop.model.DispenserEntity;
import my.edu.um.fsktm.airdrop.ui.report.LocationFinder;
import my.edu.um.fsktm.airdrop.ui.report.Notice;
import my.edu.um.fsktm.airdrop.ui.report.PhotoPicker;
import my.edu.um.fsktm.airdrop.ui.report.ReportViewModel;

/** 1-tap refill check-in with an optional AI bottle scan (FR 4.1, FR 3.3). */
public class CheckInBottomSheet extends BottomSheetDialogFragment {

    private static final int BOTTLE_PHOTO_PX = 1024;

    private CheckInViewModel viewModel;
    private final PhotoPicker bottlePhoto = new PhotoPicker(this, "bottle_scans", BOTTLE_PHOTO_PX, this::scan);
    private boolean mayAskForLocation;

    public CheckInBottomSheet() {
        new LocationFinder(this, this::askForLocationOnce, () -> { },
                fix -> viewModel.setLocation(fix.getLatitude(), fix.getLongitude()));
    }

    /** Pass null to use the nearest working dispenser. */
    public static CheckInBottomSheet newInstance(@Nullable String dispenserId) {
        Bundle args = new Bundle();
        args.putString(CheckInHelper.DISPENSER_ID, dispenserId);
        CheckInBottomSheet sheet = new CheckInBottomSheet();
        sheet.setArguments(args);
        return sheet;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(this).get(CheckInViewModel.class);
        bottlePhoto.restoreState(savedInstanceState);
        mayAskForLocation = savedInstanceState == null;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        bottlePhoto.saveState(outState);
    }

    private boolean askForLocationOnce() {
        boolean ask = mayAskForLocation;
        mayAskForLocation = false;
        return ask;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // The layout is shared with the map's 360 view. Starting a WebView is slow, and it crashes while
        // Android is updating that component, so this sheet puts an empty view in its place.
        LayoutInflater withoutWebView = inflater.cloneInContext(inflater.getContext());
        withoutWebView.setFactory2(new NoWebViewFactory());
        return withoutWebView.inflate(R.layout.dialog_360_checkin, container, false);
    }

    private static final class NoWebViewFactory implements LayoutInflater.Factory2 {
        @Nullable
        @Override
        public View onCreateView(@Nullable View parent, @NonNull String name, @NonNull Context context, @NonNull AttributeSet attrs) {
            return name.equals("WebView") ? new View(context, attrs) : null; // null: create it as usual
        }

        @Nullable
        @Override
        public View onCreateView(@NonNull String name, @NonNull Context context, @NonNull AttributeSet attrs) {
            return onCreateView(null, name, context, attrs);
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        BottomSheetBehavior<?> behavior = ((BottomSheetDialog) requireDialog()).getBehavior();
        behavior.setSkipCollapsed(true);
        behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        shrinkPanoramaBox(view);
        setUpDispenserLabel(view);
        setUpVolume(view);
        setUpScan(view);
        setUpConfirm(view);
    }

    // Without a panorama, the box around it only has to fit the dispenser label.
    private static void shrinkPanoramaBox(View view) {
        View panorama = view.findViewById(R.id.webView360);
        panorama.setVisibility(View.GONE);
        ((View) panorama.getParent()).getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
    }

    private void setUpDispenserLabel(View view) {
        TextView label = view.findViewById(R.id.tvRoomLandmark);
        label.setOnClickListener(v -> letUserPickDispenser());
        viewModel.getDispenser().observe(getViewLifecycleOwner(), unit -> label.setText(unit == null
                ? "Dispenser not found. Tap to pick one."
                : unit.name + "\n" + unit.faculty + ", " + ReportViewModel.placeOf(unit) + ". Tap to change."));
    }

    // GPS cannot tell Level 1 from Level 2, so the nearest dispenser is only a first guess.
    private void letUserPickDispenser() {
        List<DispenserEntity> units = viewModel.getAllDispensers();
        String[] names = new String[units.size()];
        for (int i = 0; i < names.length; i++) names[i] = units.get(i).name;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Where did you refill?")
                .setItems(names, (dialog, i) -> viewModel.pickDispenser(units.get(i).id))
                .show();
    }

    private void setUpVolume(View view) {
        TextView confirm = view.findViewById(R.id.btnConfirmCheckIn);
        setUpChip(view.findViewById(R.id.chip250ml), 250);
        setUpChip(view.findViewById(R.id.chip500ml), 500);
        setUpChip(view.findViewById(R.id.chip1L), 1000);
        viewModel.getVolumeMl().observe(getViewLifecycleOwner(), ml ->
                confirm.setText("Confirm Check-In (" + CheckInHelper.volumeLabel(ml) + ")"));
    }

    // The chip group in the layout allows several choices, so "only one at a time" is done here.
    private void setUpChip(Chip chip, int ml) {
        chip.setSaveEnabled(false); // the view model remembers the choice
        chip.setOnClickListener(v -> viewModel.chooseVolume(ml));
        viewModel.getVolumeMl().observe(getViewLifecycleOwner(), chosen -> chip.setChecked(chosen == ml));
    }

    private void setUpScan(View view) {
        View scanButton = view.findViewById(R.id.btnScanBottleAi);
        TextView result = view.findViewById(R.id.tvScanEstimateResult);
        scanButton.setOnClickListener(v -> {
            if (viewModel.canScan()) bottlePhoto.choose();
        });
        viewModel.isScanning().observe(getViewLifecycleOwner(), scanning -> scanButton.setEnabled(!scanning));
        viewModel.getScanMessage().observe(getViewLifecycleOwner(), message -> {
            result.setText(message);
            result.setVisibility(View.VISIBLE);
        });
    }

    private void scan(File photo) {
        try {
            viewModel.scan(Files.readAllBytes(photo.toPath()));
        } catch (IOException e) {
            Log.w("CheckInBottomSheet", "Could not read the bottle photo", e);
            Notice.show(this, "That photo could not be read. Pick the size yourself.");
        }
        if (!photo.delete()) Log.w("CheckInBottomSheet", "Could not delete " + photo);
    }

    private void setUpConfirm(View view) {
        TextView confirm = view.findViewById(R.id.btnConfirmCheckIn);
        // Inside a bottom sheet Material turns this into a plain text button. Make it look like one to press.
        confirm.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.primary_blue));
        confirm.setTextColor(ContextCompat.getColor(requireContext(), R.color.surface_white));
        confirm.setOnClickListener(v -> viewModel.confirm());
        viewModel.getOutcome().observe(getViewLifecycleOwner(), outcome -> {
            if (outcome == null) return;
            viewModel.outcomeShown();
            if (outcome.success) {
                Notice.showOnTop(requireContext(), outcome.message); // the map's sheet may be open behind this one
                dismiss();
            } else {
                Notice.show(this, outcome.message);
            }
        });
    }
}
