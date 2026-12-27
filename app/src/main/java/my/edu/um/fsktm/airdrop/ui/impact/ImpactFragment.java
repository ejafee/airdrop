package my.edu.um.fsktm.airdrop.ui.impact;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.tabs.TabLayout;
import java.util.Locale;
import my.edu.um.fsktm.airdrop.R;
import my.edu.um.fsktm.airdrop.ui.impact.ImpactAdapters.BadgeAdapter;
import my.edu.um.fsktm.airdrop.ui.impact.ImpactAdapters.LeaderboardAdapter;
import my.edu.um.fsktm.airdrop.ui.impact.ImpactAdapters.RefillLogAdapter;
import my.edu.um.fsktm.airdrop.ui.impact.ImpactViewModel.Scope;
import my.edu.um.fsktm.airdrop.ui.report.LayoutTools;

/** Bottles, CO2 and money saved, plus refill log, badges and leaderboard (FR 4.1, FR 4.2, FR 4.3). */
public class ImpactFragment extends Fragment {

    private static final String CHECK_IN_SHEET = "check_in";
    private static final int SPACE_UNDER_BUTTON_DP = 160; // the last row must scroll clear of the + button

    private ImpactViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_impact, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(ImpactViewModel.class);
        setUpScope(view);
        setUpTotals(view);
        setUpLists(view);
        view.findViewById(R.id.fabQuickCheckIn).setOnClickListener(v -> openCheckIn());
        CheckInHelper.listen(this);
    }

    private void openCheckIn() {
        if (getChildFragmentManager().findFragmentByTag(CHECK_IN_SHEET) != null) return; // double tap
        CheckInBottomSheet.newInstance(null).showNow(getChildFragmentManager(), CHECK_IN_SHEET);
    }

    private void setUpScope(View view) {
        MaterialButtonToggleGroup scopes = view.findViewById(R.id.toggleScope);
        LayoutTools.padForStatusBar(LayoutTools.sectionOf(scopes, view, view.findViewById(R.id.tabLayoutImpact),
                view.findViewById(R.id.recyclerImpactContent), view.findViewById(R.id.fabQuickCheckIn)));

        scopes.setSaveFromParentEnabled(false); // the view model remembers the choice
        scopes.setSelectionRequired(true);
        scopes.check(viewModel.getScope().getValue() == Scope.FSKTM ? R.id.btnFsktm : R.id.btnPersonal);
        scopes.addOnButtonCheckedListener((group, id, checked) -> {
            if (checked) viewModel.setScope(id == R.id.btnFsktm ? Scope.FSKTM : Scope.PERSONAL);
        });
    }

    private void setUpTotals(View view) {
        TextView bottles = view.findViewById(R.id.tvHeroBottlesSaved);
        TextView co2 = view.findViewById(R.id.tvCo2Saved);
        TextView money = view.findViewById(R.id.tvMoneySaved);
        TextView streak = view.findViewById(R.id.tvStreakDays);
        String co2Caption = captionOf(co2);
        String moneyCaption = captionOf(money);
        String streakCaption = captionOf(streak);

        viewModel.getTotals().observe(getViewLifecycleOwner(), totals -> {
            boolean everyone = viewModel.getScope().getValue() == Scope.FSKTM;
            bottles.setText(ImpactViewModel.withCommas(totals.bottles));
            co2.setText(String.format(Locale.ENGLISH, "%,.1f kg", totals.co2Kg) + co2Caption);
            money.setText(String.format(Locale.ENGLISH, "RM %,.0f", totals.moneyRm) + moneyCaption);
            // FSKTM as a whole has no streak of its own, so this is the best one among its students.
            streak.setText(totals.streakDays + "-Day" + (everyone ? streakCaption.replace("\n", "\nBest ") : streakCaption));
        });
    }

    /** The layout puts a caption on the second line of a tile, for example "RM 96" above "Saved". */
    private static String captionOf(TextView tile) {
        String text = tile.getText().toString();
        int secondLine = text.indexOf('\n');
        return secondLine < 0 ? "" : text.substring(secondLine);
    }

    private void setUpLists(View view) {
        RefillLogAdapter refills = new RefillLogAdapter();
        BadgeAdapter badges = new BadgeAdapter();
        LeaderboardAdapter leaderboard = new LeaderboardAdapter();
        viewModel.getRefills().observe(getViewLifecycleOwner(), refills::show);
        viewModel.getBadges().observe(getViewLifecycleOwner(), badges::show);
        viewModel.getLeaderboard().observe(getViewLifecycleOwner(), leaderboard::show);
        RecyclerView.Adapter<?>[] lists = {refills, badges, leaderboard}; // same order as the tabs

        RecyclerView list = view.findViewById(R.id.recyclerImpactContent);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setClipToPadding(false);
        list.setPadding(list.getPaddingLeft(), list.getPaddingTop(), list.getPaddingRight(),
                Math.round(SPACE_UNDER_BUTTON_DP * getResources().getDisplayMetrics().density));

        TabLayout tabs = view.findViewById(R.id.tabLayoutImpact);
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                viewModel.setTab(tab.getPosition());
                list.setAdapter(lists[tab.getPosition()]);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) { }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
                list.smoothScrollToPosition(0);
            }
        });
        list.setAdapter(lists[viewModel.getTab()]);
        tabs.selectTab(tabs.getTabAt(viewModel.getTab()));
    }
}
