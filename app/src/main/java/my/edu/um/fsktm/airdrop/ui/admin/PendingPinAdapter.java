package my.edu.um.fsktm.airdrop.ui.admin;

import android.net.Uri;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import my.edu.um.fsktm.airdrop.R;
import my.edu.um.fsktm.airdrop.databinding.ItemPendingPinBinding;
import my.edu.um.fsktm.airdrop.model.DispenserRequestEntity;

/**
 * RecyclerView adapter for crowdsourced pending dispenser pins awaiting JPPHB approval (FR 5.1).
 */
public class PendingPinAdapter extends RecyclerView.Adapter<PendingPinAdapter.PinViewHolder> {

    public interface Listener {
        void onReviewPin(DispenserRequestEntity request, boolean approve);
    }

    private final List<DispenserRequestEntity> items = new ArrayList<>();
    private final Listener listener;
    private boolean adminMode = false;

    public PendingPinAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<DispenserRequestEntity> newItems) {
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
    public PinViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemPendingPinBinding binding = ItemPendingPinBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new PinViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull PinViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    final class PinViewHolder extends RecyclerView.ViewHolder {
        private final ItemPendingPinBinding binding;

        PinViewHolder(ItemPendingPinBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(DispenserRequestEntity request) {
            String title = request.faculty + " · " + request.blockFloor;
            binding.tvPendingPinTitle.setText(title);

            String waterTypes = formatWaterTypes(request);
            String submitter = (request.submittedByName != null && !request.submittedByName.trim().isEmpty())
                    ? request.submittedByName.trim()
                    : "UM Student";
            String coords = String.format(Locale.US, "%.5f, %.5f", request.latitude, request.longitude);
            binding.tvPendingPinMeta.setText(
                    "By: " + submitter + " · " + waterTypes + "\nPin: " + coords
            );

            loadVerificationPhoto(request.verificationPhotoUrl);

            float alpha = adminMode ? 1.0f : 0.45f;
            binding.btnApprovePin.setEnabled(adminMode);
            binding.btnApprovePin.setAlpha(alpha);
            binding.btnRejectPin.setEnabled(adminMode);
            binding.btnRejectPin.setAlpha(alpha);

            binding.btnApprovePin.setOnClickListener(v -> {
                if (adminMode && listener != null) listener.onReviewPin(request, true);
            });
            binding.btnRejectPin.setOnClickListener(v -> {
                if (adminMode && listener != null) listener.onReviewPin(request, false);
            });
        }

        private void loadVerificationPhoto(String photoUrl) {
            if (photoUrl == null || photoUrl.trim().isEmpty()) {
                binding.ivPendingPinPhoto.setImageResource(R.drawable.bg_card_rounded);
                return;
            }
            String trimmed = photoUrl.trim();
            Object model;
            if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.startsWith("content://")) {
                model = Uri.parse(trimmed);
            } else {
                File file = new File(trimmed);
                model = file.exists() ? file : trimmed;
            }
            Glide.with(binding.ivPendingPinPhoto)
                    .load(model)
                    .placeholder(R.drawable.bg_card_rounded)
                    .error(R.drawable.bg_card_rounded)
                    .centerCrop()
                    .into(binding.ivPendingPinPhoto);
        }

        private String formatWaterTypes(DispenserRequestEntity request) {
            List<String> types = new ArrayList<>();
            if (request.hasCold) types.add("Cold");
            if (request.hasHot) types.add("Hot");
            if (request.hasAmbient) types.add("Ambient");
            return types.isEmpty() ? "Standard" : String.join("/", types);
        }
    }
}
