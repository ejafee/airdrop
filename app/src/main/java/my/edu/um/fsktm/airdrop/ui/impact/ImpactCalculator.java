package my.edu.um.fsktm.airdrop.ui.impact;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/** Impact maths for FR 4.1 and FR 4.2. No Android code in here, so plain JUnit tests can call it. */
public final class ImpactCalculator {

    public static final double CO2_KG_PER_BOTTLE = 0.082;
    public static final double RM_PER_BOTTLE = 2.00;
    public static final long CHECK_IN_COOLDOWN_MS = 10 * 60 * 1000L;

    private ImpactCalculator() { }

    /** Plastic bottles one refill replaces: 1 for 250 ml or 500 ml, 2 for a litre. */
    public static int bottlesEquivalent(int ml) {
        if (ml <= 0) return 0;
        return ml >= 1000 ? 2 : 1;
    }

    public static double co2Kg(int bottles) {
        return bottles * CO2_KG_PER_BOTTLE;
    }

    public static double moneyRm(int bottles) {
        return bottles * RM_PER_BOTTLE;
    }

    /** True while it is still too soon to check in again. Use 0 as lastMillis for "never". */
    public static boolean isWithinCooldown(long lastMillis, long nowMillis, long cooldownMs) {
        return nowMillis - lastMillis < cooldownMs;
    }

    /** Matches an AI estimate to the closest chip. A tie goes down, so savings are never overstated. */
    public static int nearestVolumeMl(int ml) {
        if (ml <= 375) return 250;
        return ml <= 750 ? 500 : 1000;
    }

    /** Days in a row with a refill. A streak that reached yesterday is still alive until today ends. */
    public static int streakDays(Collection<Long> refillTimes, long nowMillis, ZoneId zone) {
        Set<LocalDate> refillDays = new HashSet<>();
        for (long time : refillTimes) refillDays.add(dayOf(time, zone));

        LocalDate day = dayOf(nowMillis, zone);
        if (!refillDays.contains(day)) day = day.minusDays(1);

        int streak = 0;
        while (refillDays.contains(day)) {
            streak++;
            day = day.minusDays(1);
        }
        return streak;
    }

    private static LocalDate dayOf(long millis, ZoneId zone) {
        return Instant.ofEpochMilli(millis).atZone(zone).toLocalDate();
    }
}
