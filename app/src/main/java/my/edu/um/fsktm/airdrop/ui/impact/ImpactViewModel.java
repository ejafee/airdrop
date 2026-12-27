package my.edu.um.fsktm.airdrop.ui.impact;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.Transformations;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import my.edu.um.fsktm.airdrop.AirdropApp;
import my.edu.um.fsktm.airdrop.data.repository.CheckInRepository;
import my.edu.um.fsktm.airdrop.model.CheckInEntity;
import my.edu.um.fsktm.airdrop.model.DispenserEntity;
import my.edu.um.fsktm.airdrop.model.UserProfileEntity;

/** Turns refills, profiles and dispenser counters into what the Impact screen shows (FR 4.2, FR 4.3). */
public class ImpactViewModel extends AndroidViewModel {

    public enum Scope { PERSONAL, FSKTM }

    /** The four numbers at the top of the screen. */
    public static final class Totals {
        public final int bottles;
        public final double co2Kg;
        public final double moneyRm;
        public final int streakDays;

        private Totals(int bottles, int streakDays) {
            this.bottles = bottles;
            this.co2Kg = ImpactCalculator.co2Kg(bottles);
            this.moneyRm = ImpactCalculator.moneyRm(bottles);
            this.streakDays = streakDays;
        }
    }

    private static final String FSKTM = "FSKTM";
    private static final String SCOPE = "scope";
    private static final String TAB = "tab";

    private final SavedStateHandle state;
    private final LiveData<UserProfileEntity> user;
    private final LiveData<List<CheckInEntity>> refills;
    private final LiveData<List<UserProfileEntity>> people;
    private final LiveData<List<DispenserEntity>> dispensers;
    private final LiveData<Totals> totals;
    private final LiveData<List<Badge>> badges;
    private final LiveData<List<LeaderboardRow>> leaderboard;

    public ImpactViewModel(@NonNull Application application, @NonNull SavedStateHandle state) {
        super(application);
        this.state = state;
        AirdropApp app = (AirdropApp) application;
        CheckInRepository checkInRepository = app.getCheckInRepository();
        user = app.getAuthRepository().getCurrentUser();
        refills = Transformations.map(CheckInHelper.refillsOf(user, checkInRepository), ImpactViewModel::newestFirst);
        people = checkInRepository.getFacultyLeaderboard();
        dispensers = app.getDispenserRepository().getAllDispensers();

        totals = combine(this::computeTotals, getScope(), user, refills, people, dispensers);
        badges = combine(this::computeBadges, user, refills, people);
        leaderboard = combine(this::computeLeaderboard, user, refills, people, dispensers);
    }

    /** Works the result out again whenever one of the sources changes. */
    private static <T> LiveData<T> combine(Supplier<T> compute, LiveData<?>... sources) {
        MediatorLiveData<T> result = new MediatorLiveData<>();
        for (LiveData<?> source : sources) {
            result.addSource(source, changed -> result.setValue(compute.get()));
        }
        return result;
    }

    private static List<CheckInEntity> newestFirst(@Nullable List<CheckInEntity> refills) {
        if (refills == null) return Collections.emptyList();
        List<CheckInEntity> sorted = new ArrayList<>(refills);
        sorted.sort((a, b) -> Long.compare(b.createdAt, a.createdAt));
        return sorted;
    }

    private static <T> List<T> loaded(LiveData<List<T>> source) {
        return source.getValue() == null ? Collections.emptyList() : source.getValue();
    }

    public LiveData<Scope> getScope() { return state.getLiveData(SCOPE, Scope.PERSONAL); }

    public void setScope(Scope scope) { state.set(SCOPE, scope); }

    public int getTab() {
        Integer tab = state.get(TAB);
        return tab == null ? 0 : tab;
    }

    public void setTab(int tab) { state.set(TAB, tab); }

    public LiveData<List<CheckInEntity>> getRefills() { return refills; }

    public LiveData<Totals> getTotals() { return totals; }

    public LiveData<List<Badge>> getBadges() { return badges; }

    LiveData<List<LeaderboardRow>> getLeaderboard() { return leaderboard; }

    private Totals computeTotals() {
        return getScope().getValue() == Scope.FSKTM
                ? new Totals(sumBottlesByFaculty().getOrDefault(FSKTM, 0), bestFsktmStreak())
                : new Totals(myBottles(), myStreak());
    }

    private List<Badge> computeBadges() {
        Set<String> fsktmUnits = new HashSet<>();
        for (CheckInEntity refill : loaded(refills)) {
            if (FSKTM.equals(refill.faculty)) fsktmUnits.add(refill.dispenserId);
        }
        return Badge.listFor(myBottles(), myStreak(), fsktmUnits.size());
    }

    // The same person can appear in three places that may not agree yet: the signed-in profile can be
    // a copy from login, the leaderboard can lag, and the log can miss refills made on another phone.
    // Savings never go down, so the highest number is the most recent one.
    private int myBottles() {
        if (user.getValue() == null) return 0;
        int logged = 0;
        for (CheckInEntity refill : loaded(refills)) logged += refill.bottlesEquivalent;
        int most = Math.max(logged, user.getValue().totalBottlesSaved);
        for (UserProfileEntity person : loaded(people)) {
            if (isMe(person)) most = Math.max(most, person.totalBottlesSaved);
        }
        return most;
    }

    private int myStreak() {
        if (user.getValue() == null) return 0;
        List<Long> times = new ArrayList<>();
        for (CheckInEntity refill : loaded(refills)) times.add(refill.createdAt);
        int counted = ImpactCalculator.streakDays(times, System.currentTimeMillis(), ZoneId.systemDefault());
        return Math.max(counted, user.getValue().streakDays);
    }

    private boolean isMe(UserProfileEntity person) {
        return user.getValue() != null && person.uid.equals(user.getValue().uid);
    }

    private int bestFsktmStreak() {
        int best = 0;
        for (UserProfileEntity person : loaded(people)) {
            if (FSKTM.equals(person.faculty)) best = Math.max(best, person.streakDays);
        }
        return best;
    }

    // Counted at the dispensers, so it includes everyone who refilled there. The leaderboard only
    // lists the people it knows about.
    private Map<String, Integer> sumBottlesByFaculty() {
        Map<String, Integer> bottles = new HashMap<>();
        for (DispenserEntity unit : loaded(dispensers)) bottles.merge(unit.faculty, unit.bottlesSavedCount, Integer::sum);
        return bottles;
    }

    private List<LeaderboardRow> computeLeaderboard() {
        List<LeaderboardRow> rows = new ArrayList<>();
        addFaculties(rows);
        addPeople(rows);
        return rows;
    }

    private void addFaculties(List<LeaderboardRow> rows) {
        Map<String, Integer> bottles = sumBottlesByFaculty();
        Map<String, Integer> units = new HashMap<>();
        for (DispenserEntity unit : loaded(dispensers)) units.merge(unit.faculty, 1, Integer::sum);

        List<String> faculties = new ArrayList<>(bottles.keySet());
        faculties.sort((a, b) -> bottles.get(b) - bottles.get(a));
        if (!faculties.isEmpty()) rows.add(LeaderboardRow.heading("Faculties"));
        int rank = 1;
        for (String faculty : faculties) {
            int count = units.get(faculty);
            String name = faculty + " (" + count + (count == 1 ? " dispenser)" : " dispensers)");
            rows.add(new LeaderboardRow(rank++, name, withCommas(bottles.get(faculty))));
        }
    }

    private void addPeople(List<LeaderboardRow> rows) {
        List<UserProfileEntity> ranked = new ArrayList<>(loaded(people));
        ranked.sort((a, b) -> bottlesOf(b) - bottlesOf(a));
        if (!ranked.isEmpty()) rows.add(LeaderboardRow.heading("Top refillers"));
        int rank = 1;
        for (UserProfileEntity person : ranked) {
            String name = person.displayName + ", " + person.faculty + (isMe(person) ? " (you)" : "");
            rows.add(new LeaderboardRow(rank++, name, withCommas(bottlesOf(person))));
        }
    }

    private int bottlesOf(UserProfileEntity person) {
        return isMe(person) ? myBottles() : person.totalBottlesSaved;
    }

    static String withCommas(int number) {
        return String.format(Locale.ENGLISH, "%,d", number);
    }
}
