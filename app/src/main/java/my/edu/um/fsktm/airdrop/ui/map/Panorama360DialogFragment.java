package my.edu.um.fsktm.airdrop.ui.map;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.webkit.WebViewAssetLoader;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.Chip;
import my.edu.um.fsktm.airdrop.AirdropApp;
import my.edu.um.fsktm.airdrop.R;

public class Panorama360DialogFragment extends BottomSheetDialogFragment {

    public static final String ARG_DISPENSER_ID = "dispenser_id";
    private WebView web;

    // The way to create this screen: tell it which dispenser to show
    public static Panorama360DialogFragment newInstance(String dispenserId) {
        Panorama360DialogFragment fragment = new Panorama360DialogFragment();
        Bundle args = new Bundle();
        args.putString(ARG_DISPENSER_ID, dispenserId);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_360_checkin, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        String id = requireArguments().getString(ARG_DISPENSER_ID);
        web = view.findViewById(R.id.webView360);

        // Lets the mini browser read files stored inside the app
        WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(requireContext()))
                .build();
        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest request) {
                return loader.shouldInterceptRequest(request.getUrl());
            }
        });
        web.getSettings().setJavaScriptEnabled(true);   // needed for dragging
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(false);    // safety: no other phone files

        // Find this dispenser, then open its picture
        ((AirdropApp) requireActivity().getApplication()).getDispenserRepository()
                .getDispenserById(id).observe(getViewLifecycleOwner(), d -> {
                    if (d == null || web == null) return;
                    ((TextView) view.findViewById(R.id.tvRoomLandmark)).setText(d.landmarkNote);
                    String url = "https://appassets.androidplatform.net/assets/panoramas/pannellum.html"
                            + "?img=" + Uri.encode(d.panoramaAssetOrUrl)
                            + "&haov=360&title=";   // empty title: the label above already shows it
                    web.loadUrl(url + Uri.encode("360 View"));
                });

        View confirm = view.findViewById(R.id.btnConfirmCheckIn);
        confirm.setBackgroundTintList(androidx.core.content.ContextCompat
                .getColorStateList(requireContext(), R.color.primary_blue));
        ((TextView) confirm).setTextColor(androidx.core.content.ContextCompat
                .getColor(requireContext(), R.color.surface_white));

        // Confirm button: leaves a note for the check-in code
        view.findViewById(R.id.btnConfirmCheckIn).setOnClickListener(v -> {
            int ml = 500;
            if (((Chip) view.findViewById(R.id.chip250ml)).isChecked()) ml = 250;
            if (((Chip) view.findViewById(R.id.chip1L)).isChecked()) ml = 1000;
            Bundle data = new Bundle();
            data.putString(ARG_DISPENSER_ID, id);
            data.putInt("volume_ml", ml);
            getParentFragmentManager().setFragmentResult("check_in_request", data);
            dismiss();
        });
    }

    // Open fully, and stop the pop-up moving while you drag the picture
    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() instanceof BottomSheetDialog) {
            BottomSheetBehavior<?> behavior = ((BottomSheetDialog) getDialog()).getBehavior();
            behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            behavior.setDraggable(false);
        }
    }

    // Close the mini browser to free memory
    @Override
    public void onDestroyView() {
        if (web != null) {
            web.stopLoading();
            ((ViewGroup) web.getParent()).removeView(web);
            web.destroy();
            web = null;
        }
        super.onDestroyView();
    }
}