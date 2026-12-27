package my.edu.um.fsktm.airdrop.ui.report;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.ColorRes;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.bumptech.glide.Glide;
import java.time.ZoneId;
import java.util.List;
import my.edu.um.fsktm.airdrop.R;
import my.edu.um.fsktm.airdrop.model.ReportTicketEntity;

/**
 * FR 2.3: draws Submitted, Assigned, Resolved for one ticket inside layoutHelpdeskTracker.
 * Only the container's ID is guaranteed by the layout contract, so the steps are built here in code.
 */
final class HelpdeskTracker {

    private static final String[] STEPS = {"Submitted", "Assigned", "Resolved"};

    private final ViewGroup container;
    private final Context context;

    HelpdeskTracker(ViewGroup container) {
        this.container = container;
        this.context = container.getContext();
    }

    /**
     * Picks the ticket to follow. The remembered one is the user's last submission, which may belong
     * to someone else if it was merged. Otherwise it is the newest ticket the user created.
     */
    @Nullable
    static ReportTicketEntity latestFor(@Nullable List<ReportTicketEntity> tickets, String userId,
                                        @Nullable String rememberedId) {
        if (tickets == null) return null;
        ReportTicketEntity newest = null;
        for (ReportTicketEntity ticket : tickets) {
            if (ticket.id.equals(rememberedId)) return ticket;
            boolean isMine = userId.equals(ticket.reporterUserId);
            if (isMine && (newest == null || ticket.createdAt > newest.createdAt)) newest = ticket;
        }
        return newest;
    }

    static int stepOf(@Nullable String status) {
        if ("RESOLVED".equals(status)) return 2;
        return "ASSIGNED".equals(status) ? 1 : 0;
    }

    void show(@Nullable ReportTicketEntity ticket, @Nullable String photoPath) {
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        column.addView(header(ticket));
        if (ticket == null) {
            column.addView(text("No reports yet. Your ticket's progress will show here.", 13, R.color.text_muted));
        } else {
            column.addView(steps(ticket.status));
            column.addView(text(place(ticket), 13, R.color.text_primary));
            column.addView(text(progress(ticket), 13, R.color.text_muted));
            if (photoPath != null) column.addView(photo(photoPath));
        }
        container.removeAllViews();
        container.addView(column, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private View header(@Nullable ReportTicketEntity ticket) {
        LinearLayout row = new LinearLayout(context);
        TextView title = text("UM Helpdesk Tracker", 15, R.color.text_primary);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        if (ticket != null) {
            TextView id = text("#" + ticket.id, 13, R.color.primary_blue);
            id.setTypeface(Typeface.DEFAULT_BOLD);
            row.addView(id);
        }
        return row;
    }

    private View steps(@Nullable String status) {
        int current = stepOf(status);
        boolean finished = current == STEPS.length - 1;
        LinearLayout row = new LinearLayout(context);
        row.setPadding(0, dp(12), 0, dp(8));
        for (int i = 0; i < STEPS.length; i++) {
            row.addView(step(i, i < current || finished, i == current),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        }
        row.setContentDescription("Step " + (current + 1) + " of 3: " + STEPS[current]);
        return row;
    }

    private View step(int index, boolean done, boolean current) {
        int fill = done ? R.color.status_working_bg : current ? R.color.primary_blue : R.color.pill_surface_soft;
        int ink = done ? R.color.status_working : current ? R.color.surface_white : R.color.text_muted;

        TextView circle = text(done ? "\u2713" : String.valueOf(index + 1), 14, ink);
        circle.setTypeface(Typeface.DEFAULT_BOLD);
        circle.setGravity(Gravity.CENTER);
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.OVAL);
        shape.setColor(ContextCompat.getColor(context, fill));
        circle.setBackground(shape);

        TextView label = text(STEPS[index], 12, done || current ? R.color.text_primary : R.color.text_muted);
        label.setGravity(Gravity.CENTER);

        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        column.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        column.addView(circle, new LinearLayout.LayoutParams(dp(32), dp(32)));
        column.addView(label);
        return column;
    }

    private static String place(ReportTicketEntity ticket) {
        return ticket.category + " at " + ticket.faculty + ", " + ticket.blockFloor;
    }

    private static String progress(ReportTicketEntity ticket) {
        String updated = " Updated " + TimeText.dayAndTime(
                ticket.updatedAt, System.currentTimeMillis(), ZoneId.systemDefault()) + ".";
        switch (stepOf(ticket.status)) {
            case 2:
                return "Fixed." + (isBlank(ticket.resolutionNote) ? "" : " " + ticket.resolutionNote) + updated;
            case 1:
                return (isBlank(ticket.assignedTechName) ? "A technician has been assigned."
                        : ticket.assignedTechName + " is on it.") + updated;
            default:
                return "Waiting for a technician." + (ticket.priorityCount > 1
                        ? " Reported " + ticket.priorityCount + " times." : "") + updated;
        }
    }

    private View photo(String path) {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, 0);
        ImageView image = new ImageView(context);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Glide.with(image).load(path).into(image);
        row.addView(image, new LinearLayout.LayoutParams(dp(56), dp(56)));
        TextView caption = text("Your photo. It stays on this phone.", 12, R.color.text_muted);
        caption.setPadding(dp(10), 0, 0, 0);
        row.addView(caption);
        return row;
    }

    private TextView text(String value, int sizeSp, @ColorRes int color) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(ContextCompat.getColor(context, color));
        return view;
    }

    private static boolean isBlank(@Nullable String value) {
        return value == null || value.trim().isEmpty();
    }

    private int dp(int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
