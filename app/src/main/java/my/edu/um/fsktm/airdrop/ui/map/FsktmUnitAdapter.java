package my.edu.um.fsktm.airdrop.ui.map;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;
import my.edu.um.fsktm.airdrop.R;
import my.edu.um.fsktm.airdrop.model.DispenserEntity;

public class FsktmUnitAdapter extends RecyclerView.Adapter<FsktmUnitAdapter.Row> {

    // How the list tells the pop-up "this row was tapped"
    public interface OnUnitClick {
        void onClick(DispenserEntity unit);
    }

    private final List<DispenserEntity> units = new ArrayList<>();
    private final OnUnitClick listener;
    private String selectedId;

    public FsktmUnitAdapter(OnUnitClick listener) {
        this.listener = listener;
    }

    // Give the list new data and redraw it
    public void show(List<DispenserEntity> newUnits, String selected) {
        units.clear();
        units.addAll(newUnits);
        selectedId = selected;
        notifyDataSetChanged();
    }

    // Create an empty row from the team's row design
    @NonNull
    @Override
    public Row onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_fsktm_unit, parent, false);
        return new Row(view);
    }

    // Fill one row with one dispenser
    @Override
    public void onBindViewHolder(@NonNull Row row, int position) {
        DispenserEntity unit = units.get(position);
        row.name.setText(unit.name);
        row.meta.setText(MapViewModel.joinLocation(unit.block, unit.floor));
        row.itemView.setAlpha(unit.id.equals(selectedId) ? 1f : 0.55f); // fade unselected rows
        row.itemView.setOnClickListener(v -> listener.onClick(unit));
    }

    @Override
    public int getItemCount() {
        return units.size();   // how many rows
    }

    // Holds the two text boxes of one row
    static class Row extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView meta;

        Row(View view) {
            super(view);
            name = view.findViewById(R.id.tvItemUnitName);
            meta = view.findViewById(R.id.tvItemUnitMeta);
        }
    }
}