package my.edu.um.fsktm.airdrop.ui.report;

import android.content.Context;
import android.graphics.Typeface;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.checkbox.MaterialCheckBox;
import my.edu.um.fsktm.airdrop.R;

/** FR 1.4 fields that fragment_report.xml does not contain: water types and an optional panorama. */
final class AddDispenserSection {

    final LinearLayout view;

    private final ReportViewModel viewModel;
    private final MaterialCheckBox[] boxes = new MaterialCheckBox[ReportViewModel.WATER_TYPES.length];
    private final MaterialButton panoramaButton;

    AddDispenserSection(Context context, ReportViewModel viewModel, Runnable pickPanorama) {
        this.viewModel = viewModel;
        int gap = Math.round(12 * context.getResources().getDisplayMetrics().density);

        view = new LinearLayout(context);
        view.setOrientation(LinearLayout.VERTICAL);
        view.setPadding(0, gap, 0, 0);

        TextView title = new TextView(context);
        title.setText("Water types");
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
        view.addView(title);

        LinearLayout row = new LinearLayout(context);
        for (int i = 0; i < boxes.length; i++) {
            String type = ReportViewModel.WATER_TYPES[i];
            boxes[i] = new MaterialCheckBox(context);
            boxes[i].setText(type);
            boxes[i].setOnCheckedChangeListener((box, checked) -> viewModel.setWater(type, checked));
            row.addView(boxes[i], new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        }
        view.addView(row);

        panoramaButton = new MaterialButton(
                context, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        panoramaButton.setOnClickListener(v -> pickPanorama.run());
        view.addView(panoramaButton);
        refresh();
    }

    /** Shows what the view model holds, for example after a rotation or after sending. */
    void refresh() {
        for (int i = 0; i < boxes.length; i++) {
            boxes[i].setChecked(viewModel.hasWater(ReportViewModel.WATER_TYPES[i]));
        }
        panoramaButton.setText(viewModel.getPanoramaPath().getValue() == null
                ? "Add a panorama from gallery (optional)"
                : "Panorama added. Tap to change it.");
    }
}
