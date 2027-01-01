package my.edu.um.fsktm.airdrop;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.Instant;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import my.edu.um.fsktm.airdrop.ai.LocalFallbackSummarizer;
import my.edu.um.fsktm.airdrop.data.repository.DefaultCheckInRepository;
import my.edu.um.fsktm.airdrop.model.BottleScanResult;
import my.edu.um.fsktm.airdrop.ui.impact.ImpactCalculator;
import org.junit.Test;

/**
 * FR 4.1 & FR 4.2 unit tests covering refill bottle conversions, CO2 and RM savings math,
 * anti-spam check-in cooldown logic, AI volume snapping consistency, and daily streaks.
 */
public class ImpactMathAndCooldownTest {

    private static final double EPS = 1e-6;
    private static final long TEN_MIN_MS = 10L * 60L * 1000L;
    private static final ZoneId KL_ZONE = ZoneId.of("Asia/Kuala_Lumpur");

    @Test
    public void bottleEquivalentsMatchBlueprintSpec() {
        assertEquals(0, ImpactCalculator.bottlesEquivalent(0));
        assertEquals(0, ImpactCalculator.bottlesEquivalent(-250));
        assertEquals(1, ImpactCalculator.bottlesEquivalent(250));
        assertEquals(1, ImpactCalculator.bottlesEquivalent(500));
        assertEquals(1, ImpactCalculator.bottlesEquivalent(999));
        assertEquals(2, ImpactCalculator.bottlesEquivalent(1000));
        assertEquals(2, ImpactCalculator.bottlesEquivalent(1500));

        // Cross-check repository implementation agrees for the three UI chip sizes
        assertEquals(1, DefaultCheckInRepository.computeBottlesEquivalent(250));
        assertEquals(1, DefaultCheckInRepository.computeBottlesEquivalent(500));
        assertEquals(2, DefaultCheckInRepository.computeBottlesEquivalent(1000));
    }

    @Test
    public void co2AndMoneySavingsMathAreExact() {
        // 1 bottle (250 ml or 500 ml)
        assertEquals(0.082, ImpactCalculator.co2Kg(1), EPS);
        assertEquals(2.00, ImpactCalculator.moneyRm(1), EPS);
        assertEquals(0.082, DefaultCheckInRepository.computeCo2SavedKg(1), EPS);
        assertEquals(2.00, DefaultCheckInRepository.computeMoneySavedRm(1), EPS);

        // 2 bottles (1000 ml)
        assertEquals(0.164, ImpactCalculator.co2Kg(2), EPS);
        assertEquals(4.00, ImpactCalculator.moneyRm(2), EPS);
        assertEquals(0.164, DefaultCheckInRepository.computeCo2SavedKg(2), EPS);
        assertEquals(4.00, DefaultCheckInRepository.computeMoneySavedRm(2), EPS);

        // Matches seeded demo_student_1 profile (48 bottles -> 3.936 kg CO2, RM 96.00)
        assertEquals(3.936, ImpactCalculator.co2Kg(48), EPS);
        assertEquals(96.00, ImpactCalculator.moneyRm(48), EPS);

        // Matches total FSKTM pilot seed (382 + 294 + 348 + 216 = 1240 bottles)
        int fsktmTotal = 382 + 294 + 348 + 216;
        assertEquals(1240, fsktmTotal);
        assertEquals(101.68, ImpactCalculator.co2Kg(fsktmTotal), EPS);
        assertEquals(2480.00, ImpactCalculator.moneyRm(fsktmTotal), EPS);
    }

    @Test
    public void cooldownBlocksRapidRepeatAndAllowsAfterTenMinutes() {
        long baseTime = 1_767_225_600_000L; // 2027-01-01T00:00:00Z

        // Never checked in (lastMillis = 0) -> allowed
        assertFalse(ImpactCalculator.isWithinCooldown(0L, baseTime, TEN_MIN_MS));
        assertFalse(DefaultCheckInRepository.isWithinCooldown(0L, baseTime, TEN_MIN_MS));

        // 1 second later -> blocked
        assertTrue(ImpactCalculator.isWithinCooldown(baseTime, baseTime + 1_000L, TEN_MIN_MS));
        assertTrue(DefaultCheckInRepository.isWithinCooldown(baseTime, baseTime + 1_000L, TEN_MIN_MS));

        // 9 min 59.999 s later -> still blocked
        assertTrue(ImpactCalculator.isWithinCooldown(baseTime, baseTime + TEN_MIN_MS - 1L, TEN_MIN_MS));
        assertTrue(DefaultCheckInRepository.isWithinCooldown(baseTime, baseTime + TEN_MIN_MS - 1L, TEN_MIN_MS));

        // Exactly 10 min later -> allowed
        assertFalse(ImpactCalculator.isWithinCooldown(baseTime, baseTime + TEN_MIN_MS, TEN_MIN_MS));
        assertFalse(DefaultCheckInRepository.isWithinCooldown(baseTime, baseTime + TEN_MIN_MS, TEN_MIN_MS));

        // 15 min later -> allowed
        assertFalse(ImpactCalculator.isWithinCooldown(baseTime, baseTime + 15L * 60_000L, TEN_MIN_MS));
        assertFalse(DefaultCheckInRepository.isWithinCooldown(baseTime, baseTime + 15L * 60_000L, TEN_MIN_MS));

        // Repository cooldown = 0 ms disables blocking
        assertFalse(DefaultCheckInRepository.isWithinCooldown(baseTime, baseTime + 100L, 0L));
    }

    @Test
    public void nearestVolumeSnappingTiesDownToAvoidOverstatingSavings() {
        assertEquals(250, ImpactCalculator.nearestVolumeMl(150));
        assertEquals(250, ImpactCalculator.nearestVolumeMl(375));
        assertEquals(500, ImpactCalculator.nearestVolumeMl(376));
        assertEquals(500, ImpactCalculator.nearestVolumeMl(500));
        assertEquals(500, ImpactCalculator.nearestVolumeMl(750));
        assertEquals(1000, ImpactCalculator.nearestVolumeMl(751));
        assertEquals(1000, ImpactCalculator.nearestVolumeMl(1200));
    }

    @Test
    public void aiBottleResultAgreesWithImpactCalculator() {
        BottleScanResult small = LocalFallbackSummarizer.buildBottleResult(300, 0.88, "Small bottle", false);
        assertEquals(250, small.volumeMl);
        assertEquals(0.041, small.co2SavedKg, 0.001);
        assertEquals(1.00, small.moneySavedRm, 0.01);

        BottleScanResult standard = LocalFallbackSummarizer.buildBottleResult(500, 0.92, "Standard 500ml", false);
        assertEquals(500, standard.volumeMl);
        assertEquals(ImpactCalculator.co2Kg(1), standard.co2SavedKg, 0.001);
        assertEquals(ImpactCalculator.moneyRm(1), standard.moneySavedRm, 0.01);

        BottleScanResult large = LocalFallbackSummarizer.buildBottleResult(1000, 0.95, "1L sports bottle", false);
        assertEquals(1000, large.volumeMl);
        assertEquals(ImpactCalculator.co2Kg(2), large.co2SavedKg, 0.001);
        assertEquals(ImpactCalculator.moneyRm(2), large.moneySavedRm, 0.01);
    }

    @Test
    public void streakDaysHandlesTodayYesterdayAndGaps() {
        long day4 = Instant.parse("2027-01-04T04:00:00Z").toEpochMilli();
        long day3 = Instant.parse("2027-01-03T04:00:00Z").toEpochMilli();
        long day2 = Instant.parse("2027-01-02T04:00:00Z").toEpochMilli();
        long day1 = Instant.parse("2027-01-01T04:00:00Z").toEpochMilli();
        long day0 = Instant.parse("2026-12-30T04:00:00Z").toEpochMilli(); // gap on Dec 31

        assertEquals(0, ImpactCalculator.streakDays(Collections.emptyList(), day4, KL_ZONE));

        List<Long> activeToday = Arrays.asList(day4, day3, day2, day2 + 3_600_000L, day1, day0);
        assertEquals(4, ImpactCalculator.streakDays(activeToday, day4, KL_ZONE));

        // No refill yet on day4, but day3-day1 are consecutive -> streak stays alive at 3
        List<Long> aliveFromYesterday = Arrays.asList(day3, day2, day1);
        assertEquals(3, ImpactCalculator.streakDays(aliveFromYesterday, day4, KL_ZONE));

        // Last refill two days ago -> streak broken
        assertEquals(0, ImpactCalculator.streakDays(Collections.singletonList(day2), day4, KL_ZONE));
    }
}
