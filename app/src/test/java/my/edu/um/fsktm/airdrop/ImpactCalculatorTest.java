package my.edu.um.fsktm.airdrop;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import my.edu.um.fsktm.airdrop.ui.impact.ImpactCalculator;
import org.junit.Test;

/**
 * Unit tests for ImpactCalculator (FR 4.1 & FR 4.2): bottles equivalent for 250ml/500ml/1L,
 * CO2 saved (0.082 kg per 500ml equivalent), and RM 2.00 saved per 500ml equivalent.
 */
public class ImpactCalculatorTest {

    private static final double EPS = 1e-6;

    @Test
    public void bottlesEquivalentCovers250ml500mlAnd1L() {
        assertEquals(0, ImpactCalculator.bottlesEquivalent(0));
        assertEquals(1, ImpactCalculator.bottlesEquivalent(250));
        assertEquals(1, ImpactCalculator.bottlesEquivalent(500));
        assertEquals(2, ImpactCalculator.bottlesEquivalent(1000));
    }

    @Test
    public void co2AndMoneySavedPer500mlEquivalentAreExact() {
        int b250 = ImpactCalculator.bottlesEquivalent(250);
        int b500 = ImpactCalculator.bottlesEquivalent(500);
        int b1L = ImpactCalculator.bottlesEquivalent(1000);

        assertEquals(0.082, ImpactCalculator.co2Kg(b250), EPS);
        assertEquals(2.00, ImpactCalculator.moneyRm(b250), EPS);

        assertEquals(0.082, ImpactCalculator.co2Kg(b500), EPS);
        assertEquals(2.00, ImpactCalculator.moneyRm(b500), EPS);

        assertEquals(0.164, ImpactCalculator.co2Kg(b1L), EPS);
        assertEquals(4.00, ImpactCalculator.moneyRm(b1L), EPS);
    }

    @Test
    public void cooldownAndNearestVolumeSnapBehaveSafely() {
        long now = 1_767_300_000_000L;
        long tenMin = ImpactCalculator.CHECK_IN_COOLDOWN_MS;

        assertFalse(ImpactCalculator.isWithinCooldown(0L, now, tenMin));
        assertTrue(ImpactCalculator.isWithinCooldown(now - 120_000L, now, tenMin));
        assertFalse(ImpactCalculator.isWithinCooldown(now - tenMin, now, tenMin));

        assertEquals(250, ImpactCalculator.nearestVolumeMl(375));
        assertEquals(500, ImpactCalculator.nearestVolumeMl(376));
        assertEquals(500, ImpactCalculator.nearestVolumeMl(750));
        assertEquals(1000, ImpactCalculator.nearestVolumeMl(751));
    }
}
