package my.edu.um.fsktm.airdrop.ui.impact;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;
import my.edu.um.fsktm.airdrop.R;
import my.edu.um.fsktm.airdrop.model.CheckInEntity;
import my.edu.um.fsktm.airdrop.ui.report.TimeText;

/** The three lists on the Impact screen (FR 4.2, FR 4.3). */
final class ImpactAdapters {

    private ImpactAdapters() { }

    private static final class Row extends RecyclerView.ViewHolder {
        Row(View view) {
            super(view);
        }

        TextView text(int id) {
            return itemView.findViewById(id);
        }
    }

    /** What the three adapters have in common: a list of items and one row layout. */
    private abstract static class ListAdapter<T> extends RecyclerView.Adapter<Row> {

        @LayoutRes private final int rowLayout;
        List<T> items = Collections.emptyList();

        ListAdapter(@LayoutRes int rowLayout) {
            this.rowLayout = rowLayout;
        }

        void show(List<T> newItems) {
            items = newItems;
            notifyDataSetChanged();
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        @NonNull
        @Override
        public Row onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Row(LayoutInflater.from(parent.getContext()).inflate(rowLayout, parent, false));
        }
    }

    static final class RefillLogAdapter extends ListAdapter<CheckInEntity> {

        RefillLogAdapter() {
            super(R.layout.item_checkin_history);
        }

        @Override
        public int getItemCount() {
            return Math.max(1, items.size()); // an empty log still shows one line, with a hint
        }

        @Override
        public void onBindViewHolder(@NonNull Row row, int position) {
            if (items.isEmpty()) {
                row.text(R.id.tvCheckInTitle).setText("No refills yet");
                row.text(R.id.tvCheckInTime).setText("Tap + after you fill your bottle.");
                row.text(R.id.tvCheckInVolume).setText("");
                return;
            }
            CheckInEntity refill = items.get(position);
            row.text(R.id.tvCheckInTitle).setText(refill.dispenserName);
            row.text(R.id.tvCheckInTime).setText(TimeText.dayAndTime(
                    refill.createdAt, System.currentTimeMillis(), ZoneId.systemDefault()));
            row.text(R.id.tvCheckInVolume).setText("+" + CheckInHelper.volumeLabel(refill.volumeMl));
        }
    }

    static final class BadgeAdapter extends ListAdapter<Badge> {

        BadgeAdapter() {
            super(R.layout.item_checkin_history);
        }

        @Override
        public void onBindViewHolder(@NonNull Row row, int position) {
            Badge badge = items.get(position);
            row.text(R.id.tvCheckInTitle).setText(badge.title);
            row.text(R.id.tvCheckInTime).setText(badge.rule);
            TextView status = row.text(R.id.tvCheckInVolume);
            status.setText(badge.isUnlocked() ? "Unlocked" : badge.progressText());
            status.setTextColor(ContextCompat.getColor(status.getContext(),
                    badge.isUnlocked() ? R.color.status_working : R.color.text_muted));
        }
    }

    static final class LeaderboardAdapter extends ListAdapter<LeaderboardRow> {

        private static final int HEADING = 1;

        LeaderboardAdapter() {
            super(R.layout.item_leaderboard_row);
        }

        @Override
        public int getItemViewType(int position) {
            return items.get(position).isHeading() ? HEADING : 0;
        }

        @NonNull
        @Override
        public Row onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            Row row = super.onCreateViewHolder(parent, viewType);
            if (viewType == HEADING) {
                row.itemView.setBackground(null);
                row.text(R.id.tvRank).setVisibility(View.GONE);
                row.text(R.id.tvLeaderName).setTypeface(Typeface.DEFAULT_BOLD);
            }
            return row;
        }

        @Override
        public void onBindViewHolder(@NonNull Row row, int position) {
            LeaderboardRow item = items.get(position);
            row.text(R.id.tvRank).setText(String.valueOf(item.rank));
            row.text(R.id.tvLeaderName).setText(item.name);
            row.text(R.id.tvLeaderScore).setText(item.isHeading() ? "" : item.score);
        }
    }
}
