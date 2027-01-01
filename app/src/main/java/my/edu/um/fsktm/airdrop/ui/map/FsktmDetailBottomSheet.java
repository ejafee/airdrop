package my.edu.um.fsktm.airdrop.ui.map;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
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

    private final List<DispenserEntity> all = new ArrayList<>();
    private DispenserEntity selected;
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

        adapter = new FsktmUnitAdapter(unit -> {
            selected = unit;
            refresh();
        });
        RecyclerView list = view.findViewById(R.id.recyclerFsktmUnits);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);

        view.findViewById(R.id.btnCloseSheet).setOnClickListener(v -> dismiss());
        view.findViewById(R.id.chipBlockA).setOnClickListener(v -> refresh());
        view.findViewById(R.id.chipBlockB).setOnClickListener(v -> refresh());

        view.findViewById(R.id.btnOpen360View).setOnClickListener(v -> openRoomView());

        View checkIn = view.findViewById(R.id.btnCheckInRefill);
        checkIn.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.primary_blue));
        ((TextView) checkIn).setTextColor(ContextCompat.getColor(requireContext(), R.color.surface_white));
        checkIn.setOnClickListener(v -> openRoomView());

        // Navigate cleanly to Report without leaving reportFragment stuck inside Map's saved tab stack.
        view.findViewById(R.id.btnReportIssue).setOnClickListener(v -> {
            if (selected == null) return;
            Bundle data = new Bundle();
            data.putString("dispenserId", selected.id);
            data.putDouble("latitude", selected.latitude);
            data.putDouble("longitude", selected.longitude);

            NavController navController = NavHostFragment.findNavController(this);
            NavOptions options = new NavOptions.Builder()
                    .setLaunchSingleTop(true)
                    .setRestoreState(false)
                    .setPopUpTo(R.id.mapFragment, false, false)
                    .build();
            dismiss();
            navController.navigate(R.id.reportFragment, data, options);
        });

        ((AirdropApp) requireActivity().getApplication()).getDispenserRepository()
                .getFsktmDispensers().observe(getViewLifecycleOwner(), units -> {
                    all.clear();
                    if (units != null) {
                        all.addAll(units);
                    }
                    refresh();
                });
    }

    private void openRoomView() {
        if (selected == null) return;
        if (getParentFragmentManager().findFragmentByTag("room360") != null) return;
        Panorama360DialogFragment.newInstance(selected.id).show(getParentFragmentManager(), "room360");
    }

    private void refresh() {
        if (root == null) return;
        boolean blockA = ((Chip) root.findViewById(R.id.chipBlockA)).isChecked();
        boolean blockB = ((Chip) root.findViewById(R.id.chipBlockB)).isChecked();

        List<DispenserEntity> shown = new ArrayList<>();
        int online = 0;
        for (DispenserEntity d : all) {
            if ("WORKING".equalsIgnoreCase(d.status)) online++;
            if ("Block A".equalsIgnoreCase(d.block) && !blockA) continue;
            if ("Block B".equalsIgnoreCase(d.block) && !blockB) continue;
            shown.add(d);
        }
        setText(R.id.tvOnlineStatusPill, online + "/" + all.size() + " Online");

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
        status.setText(MapViewModel.formatStatusLabel(selected.status));
        int color = R.color.status_empty;
        if ("WORKING".equalsIgnoreCase(selected.status)) color = R.color.status_working;
        if ("MAINTENANCE".equalsIgnoreCase(selected.status)) color = R.color.status_maintenance;
        status.setTextColor(ContextCompat.getColor(requireContext(), color));

        setText(R.id.tvUnitWaterTypes, MapViewModel.formatWaterTypes(selected));
        setText(R.id.tvUnitBottlesSaved, selected.bottlesSavedCount + " Bottles Saved");

        String verified = MapViewModel.formatTimeAgo(selected.lastVerifiedAt, System.currentTimeMillis());
        setText(R.id.tvUnitLastVerified, "Last verified " + verified);
    }

    private void setText(int id, String text) {
        ((TextView) root.findViewById(id)).setText(text);
    }

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() instanceof BottomSheetDialog) {
            ((BottomSheetDialog) getDialog()).getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        }
    }

    @Override
    public void onDestroyView() {
        root = null;
        super.onDestroyView();
    }
}
