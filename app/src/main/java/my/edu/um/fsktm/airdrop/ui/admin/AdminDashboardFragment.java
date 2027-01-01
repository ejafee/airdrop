package my.edu.um.fsktm.airdrop.ui.admin;

import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import my.edu.um.fsktm.airdrop.R;
import my.edu.um.fsktm.airdrop.databinding.FragmentAdminBinding;
import my.edu.um.fsktm.airdrop.model.AiSummaryResult;
import my.edu.um.fsktm.airdrop.model.Callback;
import my.edu.um.fsktm.airdrop.model.DispenserRequestEntity;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;
import my.edu.um.fsktm.airdrop.model.UserProfileEntity;
import my.edu.um.fsktm.airdrop.ui.report.LayoutTools;

/**
 * Module 5 Admin / JPPHB Dashboard (FR 5.1, FR 5.2, FR 5.3) with live Module 3 AI summary
 * and instant Student/JPPHB Admin demo role switch.
 */
public class AdminDashboardFragment extends Fragment {
    private static final String[] PRESET_TECHS = {
            "Encik Hafiz (JPPHB)",
            "Encik Razak (Plumbing)",
            "Cik Farah (FSKTM Facilities)"
    };

    private FragmentAdminBinding binding;
    private AdminViewModel viewModel;
    private RepairTicketAdapter repairTicketAdapter;
    private PendingPinAdapter pendingPinAdapter;

    private List<ReportTicketEntity> latestTickets = new ArrayList<>();
    private AiSummaryResult latestSummary;
    private boolean isAdminMode = false;
    private boolean updatingSwitch = false;
    private String lastSummarySignature = "";
    private Toast activeToast;

    private ActivityResultLauncher<String> galleryPickerLauncher;
    private ActivityResultLauncher<Void> cameraPreviewLauncher;

    private String pendingResolveTicketId;
    private String selectedCloseoutPhotoPath;
    private ImageView activeDialogPhotoPreview;
    private TextView activeDialogPhotoStatus;
    private EditText activeDialogNoteInput;
    private AlertDialog activeResolveDialog;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        galleryPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                this::handlePickedGalleryUri
        );
        cameraPreviewLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicturePreview(),
                this::handleCapturedBitmap
        );
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentAdminBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        LayoutTools.padForStatusBar(binding.adminHeader);
        viewModel = new ViewModelProvider(this).get(AdminViewModel.class);

        setupRecyclerViews();
        setupListeners();
        observeViewModel();
    }

    private void setupRecyclerViews() {
        repairTicketAdapter = new RepairTicketAdapter(new RepairTicketAdapter.Listener() {
            @Override
            public void onAssignTech(ReportTicketEntity ticket) {
                showAssignTechDialog(ticket);
            }

            @Override
            public void onResolveWithPhoto(ReportTicketEntity ticket) {
                showResolveWithPhotoDialog(ticket);
            }
        });
        binding.recyclerRepairTickets.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerRepairTickets.setNestedScrollingEnabled(false);
        binding.recyclerRepairTickets.setItemAnimator(null);
        binding.recyclerRepairTickets.setAdapter(repairTicketAdapter);

        pendingPinAdapter = new PendingPinAdapter(this::handlePinReview);
        binding.recyclerPendingPins.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerPendingPins.setNestedScrollingEnabled(false);
        binding.recyclerPendingPins.setItemAnimator(null);
        binding.recyclerPendingPins.setAdapter(pendingPinAdapter);
    }

    private void setupListeners() {
        binding.switchDemoAdminRole.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (updatingSwitch) return;
            viewModel.toggleDemoAdminMode(isChecked);
            showToast(isChecked ? "Switched to JPPHB Admin mode" : "Switched to Student Preview mode");
        });

        binding.btnSwitchAccount.setOnClickListener(v -> {
            cancelToast();
            viewModel.signOut();
            NavOptions options = new NavOptions.Builder()
                    .setPopUpTo(R.id.nav_graph, true)
                    .build();
            NavHostFragment.findNavController(this).navigate(R.id.loginFragment, null, options);
        });

        binding.btnRefreshAiSummary.setOnClickListener(v -> viewModel.refreshAiSummary(latestTickets));
    }

    private void observeViewModel() {
        viewModel.getCurrentUser().observe(getViewLifecycleOwner(), this::applyUserRole);

        viewModel.getAllTickets().observe(getViewLifecycleOwner(), tickets -> {
            if (binding == null) return;
            latestTickets = viewModel.sortTicketsForQueue(tickets);
            int openCount = viewModel.computeOpenTicketsCount(latestTickets);
            String avgFix = viewModel.computeAvgFixTimeLabel(latestTickets);

            binding.tvOpenTicketsCount.setText(openCount + "\nOpen Tickets");
            binding.tvAvgFixTime.setText(avgFix + "\nAvg Fix");
            repairTicketAdapter.submitList(latestTickets);
            binding.recyclerRepairTickets.requestLayout();

            String sig = buildTicketSignature(latestTickets);
            if (!sig.equals(lastSummarySignature)) {
                lastSummarySignature = sig;
                viewModel.refreshAiSummary(latestTickets);
            }
        });

        viewModel.getPendingDispenserRequests().observe(getViewLifecycleOwner(), requests -> {
            if (binding == null) return;
            List<DispenserRequestEntity> list = requests != null ? requests : new ArrayList<>();
            binding.tvPendingPinsCount.setText(list.size() + "\nPending Pins");
            pendingPinAdapter.submitList(list);
            binding.recyclerPendingPins.requestLayout();
        });

        viewModel.getIsSummarizing().observe(getViewLifecycleOwner(), summarizing -> {
            if (binding == null) return;
            boolean busy = Boolean.TRUE.equals(summarizing);
            binding.btnRefreshAiSummary.setEnabled(!busy);
            if (busy && latestSummary == null) {
                binding.tvAiSummaryBody.setText("Summarizing open EN & BM reports...");
            }
        });

        viewModel.getAiSummary().observe(getViewLifecycleOwner(), summary -> {
            if (binding == null || summary == null) return;
            latestSummary = summary;
            renderSummaryText();
        });

        viewModel.getStatusMessage().observe(getViewLifecycleOwner(), message -> {
            if (message != null && !message.trim().isEmpty()) {
                showToast(message);
            }
        });
    }

    private void applyUserRole(@Nullable UserProfileEntity user) {
        if (binding == null) return;
        isAdminMode = user != null && "ADMIN".equalsIgnoreCase(user.role);
        updatingSwitch = true;
        binding.switchDemoAdminRole.setChecked(isAdminMode);
        updatingSwitch = false;

        repairTicketAdapter.setAdminMode(isAdminMode);
        pendingPinAdapter.setAdminMode(isAdminMode);
        renderSummaryText();
    }

    private void renderSummaryText() {
        if (binding == null) return;
        StringBuilder sb = new StringBuilder();
        if (!isAdminMode) {
            sb.append("Student Preview Mode (toggle Admin switch above to assign techs, resolve tickets, or approve pins).\n\n");
        }
        if (latestSummary == null) {
            sb.append("Tap refresh to summarize open EN & BM reports.");
        } else {
            sb.append(latestSummary.summaryText);
            if (latestSummary.groupedHighlights != null && !latestSummary.groupedHighlights.isEmpty()) {
                sb.append("\n");
                for (String line : latestSummary.groupedHighlights) {
                    sb.append("\n- ").append(line);
                }
            }
            sb.append("\n\n")
                    .append(latestSummary.usedFallback ? "(Offline EN/BM Fallback)" : "(Gemini AI)");
        }
        binding.tvAiSummaryBody.setText(sb.toString());
    }

    private void showAssignTechDialog(ReportTicketEntity ticket) {
        LinearLayout container = buildDialogContainer();
        EditText input = new EditText(requireContext());
        input.setHint("Technician name");
        String initial = (ticket.assignedTechName != null && !ticket.assignedTechName.trim().isEmpty())
                ? ticket.assignedTechName.trim()
                : PRESET_TECHS[0];
        input.setText(initial);
        input.setSelection(initial.length());
        container.addView(input);

        for (String preset : PRESET_TECHS) {
            MaterialButton chipBtn = new MaterialButton(
                    requireContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            chipBtn.setText(preset);
            chipBtn.setOnClickListener(v -> {
                input.setText(preset);
                input.setSelection(preset.length());
            });
            container.addView(chipBtn);
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Assign Technician (" + ticket.id + ")")
                .setView(container)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Assign", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positive.setOnClickListener(v -> {
                String techName = input.getText() != null ? input.getText().toString().trim() : "";
                if (techName.isEmpty()) {
                    input.setError("Enter a technician name");
                    return;
                }
                positive.setEnabled(false);
                viewModel.assignTechnician(ticket.id, techName, new Callback<Void>() {
                    @Override
                    public void onSuccess(Void result) {
                        if (!isAdded()) return;
                        showToast("Assigned to " + techName);
                        dialog.dismiss();
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) return;
                        positive.setEnabled(true);
                        showToast(message);
                    }
                });
            });
        });
        dialog.show();
    }

    private void showResolveWithPhotoDialog(ReportTicketEntity ticket) {
        pendingResolveTicketId = ticket.id;
        selectedCloseoutPhotoPath = null;

        LinearLayout container = buildDialogContainer();

        activeDialogPhotoPreview = new ImageView(requireContext());
        int previewHeight = dpToPx(140);
        LinearLayout.LayoutParams imgParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, previewHeight);
        imgParams.bottomMargin = dpToPx(8);
        activeDialogPhotoPreview.setLayoutParams(imgParams);
        activeDialogPhotoPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        activeDialogPhotoPreview.setVisibility(View.GONE);
        container.addView(activeDialogPhotoPreview);

        activeDialogPhotoStatus = new TextView(requireContext());
        activeDialogPhotoStatus.setText("Post-repair photo required before closing ticket.");
        container.addView(activeDialogPhotoStatus);

        MaterialButton galleryBtn = new MaterialButton(
                requireContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        galleryBtn.setText("Choose Gallery Photo");
        galleryBtn.setOnClickListener(v -> galleryPickerLauncher.launch("image/*"));
        container.addView(galleryBtn);

        MaterialButton cameraBtn = new MaterialButton(
                requireContext(), null, com.google.android.material.R.attr.materialButtonTonalStyle);
        cameraBtn.setText("Take Photo");
        cameraBtn.setOnClickListener(v -> cameraPreviewLauncher.launch(null));
        container.addView(cameraBtn);

        activeDialogNoteInput = new EditText(requireContext());
        activeDialogNoteInput.setHint("Resolution note (required)");
        activeDialogNoteInput.setMinLines(2);
        container.addView(activeDialogNoteInput);

        ScrollView scrollWrapper = new ScrollView(requireContext());
        scrollWrapper.setFillViewport(true);
        scrollWrapper.addView(container);

        activeResolveDialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Close Ticket (" + ticket.id + ")")
                .setView(scrollWrapper)
                .setNegativeButton("Cancel", (d, w) -> clearResolveDialogRefs())
                .setPositiveButton("Mark Resolved", null)
                .create();

        activeResolveDialog.setOnDismissListener(d -> clearResolveDialogRefs());
        activeResolveDialog.setOnShowListener(d -> {
            Button positive = activeResolveDialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positive.setEnabled(false);

            activeDialogNoteInput.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override
                public void afterTextChanged(Editable s) {
                    updateResolveButtonState();
                }
            });

            positive.setOnClickListener(v -> {
                String note = activeDialogNoteInput.getText() != null
                        ? activeDialogNoteInput.getText().toString().trim()
                        : "";
                if (selectedCloseoutPhotoPath == null || selectedCloseoutPhotoPath.isEmpty() || note.isEmpty()) {
                    updateResolveButtonState();
                    return;
                }
                positive.setEnabled(false);
                viewModel.resolveTicket(ticket.id, selectedCloseoutPhotoPath, note, new Callback<Void>() {
                    @Override
                    public void onSuccess(Void result) {
                        if (!isAdded()) return;
                        showToast("Ticket " + ticket.id + " marked resolved");
                        if (activeResolveDialog != null) activeResolveDialog.dismiss();
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) return;
                        showToast(message);
                        updateResolveButtonState();
                    }
                });
            });
        });

        activeResolveDialog.show();
    }

    private void handlePickedGalleryUri(@Nullable Uri uri) {
        if (uri == null || !isAdded()) return;
        String savedPath = copyUriToCache(uri);
        if (savedPath != null) {
            applyCloseoutPhoto(savedPath);
        } else {
            Toast.makeText(requireContext(), "Could not read selected photo", Toast.LENGTH_SHORT).show();
        }
    }

    private void handleCapturedBitmap(@Nullable Bitmap bitmap) {
        if (bitmap == null || !isAdded()) return;
        String savedPath = saveBitmapToCache(bitmap);
        if (savedPath != null) {
            applyCloseoutPhoto(savedPath);
        } else {
            Toast.makeText(requireContext(), "Could not save captured photo", Toast.LENGTH_SHORT).show();
        }
    }

    private void applyCloseoutPhoto(String filePath) {
        selectedCloseoutPhotoPath = filePath;
        if (activeDialogPhotoPreview != null) {
            activeDialogPhotoPreview.setVisibility(View.VISIBLE);
            Glide.with(activeDialogPhotoPreview)
                    .load(new File(filePath))
                    .centerCrop()
                    .into(activeDialogPhotoPreview);
        }
        if (activeDialogPhotoStatus != null) {
            activeDialogPhotoStatus.setText("Post-repair photo attached (ready to submit)");
        }
        updateResolveButtonState();
    }

    private void updateResolveButtonState() {
        if (activeResolveDialog == null || activeDialogNoteInput == null) return;
        Button positive = activeResolveDialog.getButton(AlertDialog.BUTTON_POSITIVE);
        if (positive == null) return;
        String note = activeDialogNoteInput.getText() != null
                ? activeDialogNoteInput.getText().toString().trim()
                : "";
        boolean hasPhoto = selectedCloseoutPhotoPath != null && !selectedCloseoutPhotoPath.isEmpty();
        positive.setEnabled(hasPhoto && !note.isEmpty());
    }

    private void handlePinReview(DispenserRequestEntity request, boolean approve) {
        viewModel.reviewDispenserRequest(request.id, approve, new Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                if (!isAdded()) return;
                showToast(approve ? "Pin approved and added to map" : "Pin rejected");
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                showToast(message);
            }
        });
    }

    @Nullable
    private String copyUriToCache(Uri uri) {
        File outFile = buildCloseoutCacheFile();
        try (InputStream is = requireContext().getContentResolver().openInputStream(uri);
             FileOutputStream fos = new FileOutputStream(outFile)) {
            if (is == null) return null;
            byte[] buffer = new byte[4096];
            int read;
            while ((read = is.read(buffer)) != -1) {
                fos.write(buffer, 0, read);
            }
            return outFile.getAbsolutePath();
        } catch (Exception ignored) {
            return null;
        }
    }

    @Nullable
    private String saveBitmapToCache(Bitmap bitmap) {
        File outFile = buildCloseoutCacheFile();
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, fos);
            return outFile.getAbsolutePath();
        } catch (Exception ignored) {
            return null;
        }
    }

    private File buildCloseoutCacheFile() {
        String safeId = (pendingResolveTicketId != null ? pendingResolveTicketId : "ticket")
                .replaceAll("[^A-Za-z0-9_-]", "_");
        String fileName = "post_repair_" + safeId + "_" + System.currentTimeMillis() + ".jpg";
        return new File(requireContext().getCacheDir(), fileName);
    }

    private LinearLayout buildDialogContainer() {
        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = dpToPx(20);
        container.setPadding(pad, dpToPx(12), pad, dpToPx(4));
        return container;
    }

    private int dpToPx(int dp) {
        return Math.round(dp * requireContext().getResources().getDisplayMetrics().density);
    }

    private String buildTicketSignature(List<ReportTicketEntity> tickets) {
        StringBuilder sb = new StringBuilder();
        for (ReportTicketEntity t : tickets) {
            if (t == null) continue;
            sb.append(t.id).append(':').append(t.status).append(':').append(t.priorityCount).append(';');
        }
        return sb.toString();
    }

    private void clearResolveDialogRefs() {
        activeDialogPhotoPreview = null;
        activeDialogPhotoStatus = null;
        activeDialogNoteInput = null;
        activeResolveDialog = null;
        selectedCloseoutPhotoPath = null;
        pendingResolveTicketId = null;
    }

    private void showToast(String message) {
        if (!isAdded() || !isResumed() || message == null || message.trim().isEmpty()) return;
        cancelToast();
        activeToast = Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT);
        activeToast.show();
    }

    private void cancelToast() {
        if (activeToast != null) {
            activeToast.cancel();
            activeToast = null;
        }
    }

    @Override
    public void onPause() {
        cancelToast();
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        cancelToast();
        super.onDestroyView();
        binding = null;
    }
}
