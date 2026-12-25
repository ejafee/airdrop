package my.edu.um.fsktm.airdrop.ui.map;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.Chip;
import java.util.ArrayList;
import java.util.List;
import my.edu.um.fsktm.airdrop.AirdropApp;
import my.edu.um.fsktm.airdrop.R;
import my.edu.um.fsktm.airdrop.model.DispenserEntity;

public class FsktmDetailBottomSheet extends BottomSheetDialogFragment {

    private final List<DispenserEntity> all = new ArrayList<>(); // the FSKTM units
    private DispenserEntity selected;                            // the tapped unit
    private FsktmUnitAdapter adapter;
    private View root;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_fsktm_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        root = view;

        // Set up the list
        adapter = new FsktmUnitAdapter(unit -> {
            selected = unit;
            refresh();
        });
        RecyclerView list = view.findViewById(R.id.recyclerFsktmUnits);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);

        // Buttons
        view.findViewById(R.id.btnCloseSheet).setOnClickListener(v -> dismiss());
        view.findViewById(R.id.chipBlockA).setOnClickListener(v -> refresh());
        view.findViewById(R.id.chipBlockB).setOnClickListener(v -> refresh());

        view.findViewById(R.id.btnOpen360View).setOnClickListener(v -> openRoomView());

        View checkIn = view.findViewById(R.id.btnCheckInRefill);
        checkIn.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.primary_blue));
        ((TextView) checkIn).setTextColor(ContextCompat.getColor(requireContext(), R.color.surface_white));
        checkIn.setOnClickListener(v -> openRoomView());   // the refill form is on that screen
        // Go to the Report screen, carrying this dispenser's details
        view.findViewById(R.id.btnReportIssue).setOnClickListener(v -> {
            if (selected == null) return;
            Bundle data = new Bundle();
            data.putString("dispenserId", selected.id);
            data.putDouble("latitude", selected.latitude);
            data.putDouble("longitude", selected.longitude);
            NavHostFragment.findNavController(this).navigate(R.id.reportFragment, data);
            dismiss();
        });

        // Get the FSKTM dispensers and watch for changes
        ((AirdropApp) requireActivity().getApplication()).getDispenserRepository()
                .getFsktmDispensers().observe(getViewLifecycleOwner(), units -> {
                    all.clear();
                    all.addAll(units);
                    refresh();
                });
    }

    private void openRoomView() {
        if (selected == null) return;
        Panorama360DialogFragment.newInstance(selected.id).show(getParentFragmentManager(), "room360");
    }

    // Redraw everything based on the block buttons and the tapped unit
    private void refresh() {
        boolean blockA = ((Chip) root.findViewById(R.id.chipBlockA)).isChecked();
        boolean blockB = ((Chip) root.findViewById(R.id.chipBlockB)).isChecked();

        List<DispenserEntity> shown = new ArrayList<>();
        int online = 0;
        for (DispenserEntity d : all) {
            if ("WORKING".equals(d.status)) online++;
            if ("Block A".equals(d.block) && !blockA) continue;
            if ("Block B".equals(d.block) && !blockB) continue;
            shown.add(d);
        }
        setText(R.id.tvOnlineStatusPill, online + "/" + all.size() + " Online");

        // If the tapped unit is hidden, pick the first visible one
        String wantedId = selected == null ? "" : selected.id;
        selected = shown.isEmpty() ? null : shown.get(0);
        for (DispenserEntity d : shown) {
            if (d.id.equals(wantedId)) selected = d;
        }
        adapter.show(shown, selected == null ? null : selected.id);
        showDetails();
    }

    private void showDetails() {
        TextView status = root.findViewById(R.id.tvUnitStatus);
        if (selected == null) {
            setText(R.id.tvUnitTitle, "No unit selected");
            status.setText("");
            setText(R.id.tvUnitWaterTypes, "");
            setText(R.id.tvUnitBottlesSaved, "");
            setText(R.id.tvUnitLastVerified, "");
            return;
        }

        setText(R.id.tvUnitTitle, selected.name);
        status.setText(selected.status);
        int color = R.color.status_empty;                          // red
        if ("WORKING".equals(selected.status)) color = R.color.status_working;          // green
        if ("MAINTENANCE".equals(selected.status)) color = R.color.status_maintenance;  // amber
        status.setTextColor(ContextCompat.getColor(requireContext(), color));

        List<String> water = new ArrayList<>();
        if (selected.hasCold) water.add("Cold");
        if (selected.hasHot) water.add("Hot");
        if (selected.hasAmbient) water.add("Ambient");
        setText(R.id.tvUnitWaterTypes, String.join(", ", water));
        setText(R.id.tvUnitBottlesSaved, selected.bottlesSavedCount + " Bottles Saved");

        long days = (System.currentTimeMillis() - selected.lastVerifiedAt) / 86400000L;
        setText(R.id.tvUnitLastVerified, "Last verified " + days + "d ago");
    }

    private void setText(int id, String text) {
        ((TextView) root.findViewById(id)).setText(text);
    }

    // Open the pop-up fully, not half way
    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() instanceof BottomSheetDialog) {
            ((BottomSheetDialog) getDialog()).getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        }
    }
}