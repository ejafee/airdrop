package my.edu.um.fsktm.airdrop.ui.report;

import android.graphics.Rect;
import android.location.Location;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import my.edu.um.fsktm.airdrop.R;
import my.edu.um.fsktm.airdrop.model.DispenserEntity;
import my.edu.um.fsktm.airdrop.ui.report.ReportViewModel.Mode;

/** Report Fault / Add Dispenser screen (FR 1.4, FR 2.1, FR 2.2, FR 2.3). */
public class ReportFragment extends Fragment {

    private static final List<String> FACULTIES =
            Arrays.asList("FSKTM", "Engineering", "Main Library", "DTC", "Science");
    private static final int PHOTO_PX = 1600;
    private static final int PANORAMA_PX = 4096; // wide pictures need more pixels to stay readable

    private ReportViewModel viewModel;
    private final PhotoPicker photoPicker = new PhotoPicker(this, "report_photos", PHOTO_PX,
            file -> viewModel.setPhotoPath(file.getPath()));
    private final PhotoPicker panoramaPicker = new PhotoPicker(this, "report_panoramas", PANORAMA_PX,
            file -> viewModel.setPanoramaPath(file.getPath()));

    private PinPicker pin;
    private TextView pinCoordinates;
    private Spinner faculty;
    private TextView blockFloor;
    private ChipGroup categories;
    private TextView description;
    private AddDispenserSection addDispenser;
    private boolean hadDarkStatusIcons;

    public ReportFragment() {
        new LocationFinder(this, () -> viewModel.shouldAskForLocation(),
                () -> Notice.show(this, "Location is off. Drag the pin to the dispenser instead."),
                this::movePinTo);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ReportViewModel.class);
        photoPicker.restoreState(savedInstanceState);
    }

    // From Android 15 this pale screen runs behind the status bar, where white icons cannot be seen.
    @Override
    public void onResume() {
        super.onResume();
        hadDarkStatusIcons = systemBars().isAppearanceLightStatusBars();
        systemBars().setAppearanceLightStatusBars(true);
    }

    @Override
    public void onPause() {
        systemBars().setAppearanceLightStatusBars(hadDarkStatusIcons);
        super.onPause();
    }

    private WindowInsetsControllerCompat systemBars() {
        Window window = requireActivity().getWindow();
        return WindowCompat.getInsetsController(window, window.getDecorView());
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        photoPicker.saveState(outState);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        PinPicker.configure(requireContext());
        return inflater.inflate(R.layout.fragment_report, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        LayoutTools.padForStatusBarAndKeyboard(view);
        pinCoordinates = view.findViewById(R.id.tvPinCoordinates);
        pin = new PinPicker(view.findViewById(R.id.osmdroidPinPicker),
                viewModel.getLatitude(), viewModel.getLongitude(), (lat, lng) -> {
                    viewModel.placePin(lat, lng);
                    updatePinCoordinates(lat, lng);
                });
        pin.setOnPinDraggingListener(this::updatePinCoordinates);
        updatePinCoordinates(viewModel.getLatitude(), viewModel.getLongitude());
        blockFloor = view.findViewById(R.id.etBlockFloor);
        description = view.findViewById(R.id.etDescription);
        keepVisibleOnFocus(blockFloor);
        keepVisibleOnFocus(description);
        setUpFaculty(view);
        setUpCategories(view);
        setUpPhoto(view);
        setUpModes(view);
        setUpTracker(view);
        setUpSending(view);
    }

    private void updatePinCoordinates(double lat, double lng) {
        if (pinCoordinates != null) {
            pinCoordinates.setText(String.format(Locale.US, "Pin: %.5f, %.5f", lat, lng));
        }
    }

    private void keepVisibleOnFocus(View field) {
        int extraPx = Math.round(24 * getResources().getDisplayMetrics().density);
        field.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                v.postDelayed(() -> v.requestRectangleOnScreen(
                        new Rect(0, 0, v.getWidth(), v.getHeight() + extraPx), false), 150);
            }
        });
    }

    private void setUpFaculty(View view) {
        faculty = view.findViewById(R.id.spinnerFaculty);
        ArrayAdapter<String> names = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_item, new ArrayList<>(FACULTIES));
        names.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        faculty.setAdapter(names);

        // Opened from "Report Issue" on the map: the place is already known.
        viewModel.getReportedDispenser().observe(getViewLifecycleOwner(), dispenser -> {
            if (names.getPosition(dispenser.faculty) < 0) names.add(dispenser.faculty);
            if (viewModel.shouldPrefill()) prefill(names, dispenser);
        });
    }

    private void prefill(ArrayAdapter<String> names, DispenserEntity dispenser) {
        faculty.setSelection(names.getPosition(dispenser.faculty));
        blockFloor.setText(ReportViewModel.placeOf(dispenser));
    }

    private void setUpCategories(View view) {
        categories = view.findViewById(R.id.chipGroupFaultCategory);
        categories.setSaveFromParentEnabled(false); // the view model remembers the choice
        categories.setSingleSelection(true);
        for (int i = 0; i < categories.getChildCount(); i++) {
            Chip chip = (Chip) categories.getChildAt(i);
            chip.setChecked(chip.getText().toString().equals(viewModel.getCategory()));
        }
        categories.setOnCheckedStateChangeListener((group, checkedIds) -> {
            Chip chip = checkedIds.isEmpty() ? null : group.findViewById(checkedIds.get(0));
            viewModel.setCategory(chip == null ? null : chip.getText().toString());
        });
    }

    private void setUpPhoto(View view) {
        ImageView preview = view.findViewById(R.id.ivVerifyPhotoPreview);
        view.findViewById(R.id.btnUploadVerifyPhoto).setOnClickListener(v -> photoPicker.choose());
        viewModel.getPhotoPath().observe(getViewLifecycleOwner(), path -> {
            preview.setVisibility(path == null ? View.GONE : View.VISIBLE);
            Glide.with(this).load(path).into(preview);
        });

        addDispenser = new AddDispenserSection(requireContext(), viewModel, panoramaPicker::openGallery);
        viewModel.getPanoramaPath().observe(getViewLifecycleOwner(), path -> addDispenser.refresh());
    }

    private void setUpModes(View view) {
        MaterialButtonToggleGroup modes = view.findViewById(R.id.toggleReportMode);
        View photoButton = view.findViewById(R.id.btnUploadVerifyPhoto);
        TextView sendButton = view.findViewById(R.id.btnSubmitReport);
        View[] inBothModes = {modes, view.findViewById(R.id.osmdroidPinPicker), faculty, blockFloor, photoButton,
                view.findViewById(R.id.ivVerifyPhotoPreview), view.findViewById(R.id.layoutHelpdeskTracker), sendButton};
        View categorySection = LayoutTools.sectionOf(categories, view, inBothModes);
        View descriptionSection = LayoutTools.sectionOf(description, view, inBothModes);
        View photoSection = LayoutTools.sectionOf(photoButton, view, categories, description, modes,
                view.findViewById(R.id.osmdroidPinPicker), faculty, blockFloor,
                view.findViewById(R.id.layoutHelpdeskTracker), sendButton);
        LayoutTools.insertAbove(photoSection, addDispenser.view);

        modes.setSaveFromParentEnabled(false); // the view model remembers the mode
        modes.setSelectionRequired(true);
        modes.check(viewModel.getMode().getValue() == Mode.FAULT ? R.id.btnModeFault : R.id.btnModeAddDispenser);
        modes.addOnButtonCheckedListener((group, id, checked) -> {
            if (checked) viewModel.setMode(id == R.id.btnModeFault ? Mode.FAULT : Mode.ADD_DISPENSER);
        });

        viewModel.getMode().observe(getViewLifecycleOwner(), mode -> {
            boolean fault = mode == Mode.FAULT;
            categorySection.setVisibility(fault ? View.VISIBLE : View.GONE);
            descriptionSection.setVisibility(fault ? View.VISIBLE : View.GONE);
            addDispenser.view.setVisibility(fault ? View.GONE : View.VISIBLE);
            // A ticket has no field for a photo, so say before the user picks one that it is not sent.
            LayoutTools.relabel(photoButton, fault
                    ? "Add a photo for your own record (optional)" : "Upload Verification Photo (required)");
            sendButton.setText(fault ? "Send to UM Helpdesk" : "Submit New Dispenser Pin");
        });
    }

    private void setUpTracker(View view) {
        HelpdeskTracker tracker = new HelpdeskTracker(view.findViewById(R.id.layoutHelpdeskTracker));
        viewModel.getTrackedTicket().observe(getViewLifecycleOwner(), ticket ->
                tracker.show(ticket, ticket == null ? null : viewModel.photoOf(ticket)));
    }

    private void setUpSending(View view) {
        View sendButton = view.findViewById(R.id.btnSubmitReport);
        sendButton.setOnClickListener(v -> {
            // The keyboard would cover the message that is about to appear.
            systemBars().hide(WindowInsetsCompat.Type.ime());
            send();
        });
        viewModel.isSending().observe(getViewLifecycleOwner(), sending -> sendButton.setEnabled(!sending));
        viewModel.getOutcome().observe(getViewLifecycleOwner(), outcome -> {
            if (outcome == null) return;
            viewModel.outcomeShown();
            Notice.show(this, outcome.message);
            if (outcome.success) {
                categories.clearCheck();
                blockFloor.setText("");
                description.setText("");
                pin.moveTo(viewModel.getLatitude(), viewModel.getLongitude());
                updatePinCoordinates(viewModel.getLatitude(), viewModel.getLongitude());
                addDispenser.refresh();
            }
        });
    }

    private void send() {
        String facultyName = faculty.getSelectedItem().toString();
        String place = blockFloor.getText().toString();
        if (viewModel.getMode().getValue() == Mode.FAULT) {
            viewModel.sendFault(facultyName, place, description.getText().toString());
        } else {
            viewModel.sendNewDispenser(facultyName, place);
        }
    }

    private void movePinTo(Location fix) {
        boolean accepted = viewModel.offerGpsFix(fix.getLatitude(), fix.getLongitude());
        if (accepted) {
            pin.moveTo(fix.getLatitude(), fix.getLongitude());
            updatePinCoordinates(fix.getLatitude(), fix.getLongitude());
        }
    }
}
