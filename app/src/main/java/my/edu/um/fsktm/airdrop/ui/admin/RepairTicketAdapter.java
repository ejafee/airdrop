package my.edu.um.fsktm.airdrop.ui.admin;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;
import my.edu.um.fsktm.airdrop.ai.LocalFallbackSummarizer;
import my.edu.um.fsktm.airdrop.databinding.ItemRepairTicketBinding;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;

/**
 * RecyclerView adapter for JPPHB repair tickets (FR 5.1 assign tech, FR 5.2 photo closeout).
 */
public class RepairTicketAdapter extends RecyclerView.Adapter<RepairTicketAdapter.TicketViewHolder> {

    public interface Listener {
        void onAssignTech(ReportTicketEntity ticket);
        void onResolveWithPhoto(ReportTicketEntity ticket);
    }

    private final List<ReportTicketEntity> items = new ArrayList<>();
    private final Listener listener;
    private boolean adminMode = false;

    public RepairTicketAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<ReportTicketEntity> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    public void setAdminMode(boolean isAdmin) {
        if (this.adminMode != isAdmin) {
            this.adminMode = isAdmin;
            notifyDataSetChanged();
        }
    }

    @NonNull
    @Override
    public TicketViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemRepairTicketBinding binding = ItemRepairTicketBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new TicketViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull TicketViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    final class TicketViewHolder extends RecyclerView.ViewHolder {
        private final ItemRepairTicketBinding binding;

        TicketViewHolder(ItemRepairTicketBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(ReportTicketEntity ticket) {
            String urgency = ticket.urgencyLevel != null && !ticket.urgencyLevel.trim().isEmpty()
                    ? ticket.urgencyLevel.trim().toUpperCase()
                    : LocalFallbackSummarizer.classifyUrgency(ticket);
            int reportCount = Math.max(1, ticket.priorityCount);
            String category = ticket.category != null && !ticket.category.trim().isEmpty()
                    ? ticket.category.trim()
                    : "Fault";
            String title = "[" + urgency + "] " + ticket.id + " · " + category + " (x" + reportCount + ")";
            binding.tvTicketTitle.setText(title);

            StringBuilder meta = new StringBuilder();
            meta.append(ticket.faculty)
                    .append(" · ")
                    .append(ticket.blockFloor)
                    .append(" · Status: ")
                    .append(ticket.status);

            if (ticket.description != null && !ticket.description.trim().isEmpty()) {
                meta.append("\n").append(ticket.description.trim());
            }
            if (ticket.assignedTechName != null && !ticket.assignedTechName.trim().isEmpty()) {
                meta.append("\nTech: ").append(ticket.assignedTechName.trim());
            }
            if (ticket.resolutionNote != null && !ticket.resolutionNote.trim().isEmpty()) {
                meta.append("\nResolved note: ").append(ticket.resolutionNote.trim());
            }
            binding.tvTicketDesc.setText(meta.toString());

            boolean isResolved = "RESOLVED".equalsIgnoreCase(ticket.status);
            boolean canAct = adminMode && !isResolved;
            float disabledAlpha = 0.45f;

            binding.btnAssignTech.setEnabled(canAct);
            binding.btnAssignTech.setAlpha(canAct ? 1.0f : disabledAlpha);
            binding.btnAssignTech.setText(
                    ticket.assignedTechName != null && !ticket.assignedTechName.trim().isEmpty()
                            ? "Reassign Tech"
                            : "Assign Tech"
            );

            binding.btnResolveWithPhoto.setEnabled(canAct);
            binding.btnResolveWithPhoto.setAlpha(canAct ? 1.0f : disabledAlpha);
            binding.btnResolveWithPhoto.setText(isResolved ? "Resolved" : "Post-Repair Photo");

            binding.btnAssignTech.setOnClickListener(v -> {
                if (canAct && listener != null) listener.onAssignTech(ticket);
            });
            binding.btnResolveWithPhoto.setOnClickListener(v -> {
                if (canAct && listener != null) listener.onResolveWithPhoto(ticket);
            });
        }
    }
}
