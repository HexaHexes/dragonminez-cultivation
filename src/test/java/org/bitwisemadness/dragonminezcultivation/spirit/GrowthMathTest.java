package org.bitwisemadness.dragonminezcultivation.spirit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The growth curves issue #2 pins, under A97.3's grade -> realm
 * rename: the per-realm time threshold, the advance that promotes
 * exactly at it, the predator payout's floor and ceiling, and the
 * richness a long life puts into a core - plus A97.1's pacing parity,
 * PROOF 3 (the beast tick-sweep equality): the realm walk must be
 * numerically identical to the old grade walk it replaced, sweep for
 * sweep, with the old algorithm inlined as the parity oracle.
 */
class GrowthMathTest {

    private static final double BASE = 24000.0D;
    private static final double SCALE = 1.5D;
    private static final double EPSILON = 1.0E-6D;

    @Test
    void realmThresholdsClimbWithTheRealm() {
        assertEquals(BASE, GrowthMath.realmUpTicks(BASE, SCALE, 1), EPSILON);
        assertEquals(BASE * SCALE, GrowthMath.realmUpTicks(BASE, SCALE, 2), EPSILON);
        assertEquals(BASE * SCALE * SCALE, GrowthMath.realmUpTicks(BASE, SCALE, 3),
                EPSILON);
        assertEquals(BASE, GrowthMath.realmUpTicks(BASE, 1.0D, 9), EPSILON);
        assertTrue(GrowthMath.realmUpTicks(BASE, SCALE, 8)
                > GrowthMath.realmUpTicks(BASE, SCALE, 7), "steps must climb");
    }

    @Test
    void advancePromotesExactlyAtTheThreshold() {
        GrowthMath.Advance shortOf = GrowthMath.advance(1, 0.0F,
                (int) BASE - 20, BASE, SCALE);
        assertEquals(1, shortOf.realm(), "just short must hold the realm");
        assertEquals(0, shortOf.ups(), "just short must buy nothing");
        assertTrue(shortOf.progress() < 1.0F, "progress must stay under a fill");

        GrowthMath.Advance crossed = GrowthMath.advance(1, 0.0F,
                (int) BASE + 1, BASE, SCALE);
        assertEquals(2, crossed.realm(), "the threshold must promote");
        assertEquals(1, crossed.ups(), "one threshold buys one step");
        assertEquals(0.0F, crossed.progress(), 1.0E-4F,
                "the fill is consumed, not banked");
    }

    @Test
    void advanceRatesEachStepAndStopsAtTheTop() {
        GrowthMath.Advance twoSteps = GrowthMath.advance(1, 0.0F,
                (int) (BASE + BASE * SCALE) + 10, BASE, SCALE);
        assertEquals(3, twoSteps.realm(), "both steps must land");
        assertEquals(2, twoSteps.ups(), "two thresholds buy two steps");

        GrowthMath.Advance topped = GrowthMath.advance(9, 0.5F,
                10_000_000, BASE, SCALE);
        assertEquals(SpiritRoll.MAX_REALM, topped.realm(),
                "realm 9 is the ceiling (A97.3's beast cap)");
        assertEquals(0, topped.ups(), "the top realm buys no further steps");
    }

    @Test
    void growthScalesWithRealmAndAge() {
        assertEquals(0.0D, GrowthMath.growth(1, 0.0F), EPSILON,
                "a fresh realm-1 starts at zero");
        assertEquals(2.0D, GrowthMath.growth(3, 0.0F), EPSILON,
                "a fresh realm-3 starts two points in");
        assertEquals(2.5D, GrowthMath.growth(3, 0.5F), EPSILON,
                "progress adds on top of the realm");
        assertEquals(0.25D, GrowthMath.statMultiplier(0.1D, 2.5D), EPSILON,
                "0.1 per point reads +25% at 2.5 growth");
        assertEquals(0.0D, GrowthMath.statMultiplier(0.1D, 0.0F), EPSILON);
    }

    /**
     * A97.1's pacing parity, PROOF 3 (the beast tick-sweep equality):
     * for every start realm and a sweep of tick counts (short of one
     * step, exactly on thresholds, multi-step, past the cap), the
     * production realm walk must return exactly what the old GRADE walk
     * returned - realm mirrored grade, so a pure rename must not move a
     * single promotion. The old algorithm (grade axis, gradeUpTicks
     * formula, 1-9 band) is inlined as the parity oracle.
     */
    @Test
    void theRealmWalkIsNumericallyIdenticalToTheOldGradeWalk() {
        int[] tickSweep = {0, 1, 19, 23_980, 24_000, 24_001, 54_000,
                90_000, 500_000, 10_000_000};
        float[] progressSweep = {0.0F, 0.37F, 0.999F};
        for (float progress : progressSweep) {
            for (int start = SpiritRoll.MIN_REALM;
                    start <= SpiritRoll.MAX_REALM; start++) {
                for (int ticks : tickSweep) {
                    GrowthMath.Advance now = GrowthMath.advance(
                            start, progress, ticks, BASE, SCALE);
                    // The old grade-axis walk, inlined from the
                    // pre-A97.3 source: gradeUpTicks + the 1..9 band.
                    int oldGrade = Math.max(SpiritRoll.MIN_GRADE, start);
                    double oldPoints = Math.max(0.0D, progress);
                    int oldUps = 0;
                    for (int i = 0; i < ticks
                            && oldGrade < SpiritRoll.MAX_GRADE; i++) {
                        oldPoints += 1.0D / (Math.max(1.0D, BASE)
                                * Math.pow(Math.max(1.0D, SCALE),
                                        Math.max(SpiritRoll.MIN_GRADE, oldGrade) - 1));
                        if (oldPoints >= 1.0D) {
                            oldPoints -= 1.0D;
                            oldGrade++;
                            oldUps++;
                        }
                    }
                    String where = "start " + start + " ticks " + ticks
                            + " progress " + progress;
                    assertEquals(oldGrade, now.realm(),
                            "realm must equal the old grade (" + where + ")");
                    assertEquals(oldUps, now.ups(),
                            "ups must match the old walk (" + where + ")");
                    assertEquals((float) oldPoints, now.progress(), 1.0E-6F,
                            "leftover progress must match (" + where + ")");
                }
            }
        }
    }

    @Test
    void predatorGainFloorsAndCaps() {
        double base = 0.15D;
        assertEquals(base, GrowthMath.predatorGain(base, 100.0D, 100.0D, 0.1D, 3.0D),
                EPSILON, "equal power pays the base");
        assertEquals(base * 0.1D,
                GrowthMath.predatorGain(base, 1.0D, 1000.0D, 0.1D, 3.0D),
                EPSILON, "a worthless victim bottoms out at the floor");
        assertEquals(base * 3.0D,
                GrowthMath.predatorGain(base, 1000.0D, 100.0D, 0.1D, 3.0D),
                EPSILON, "a much stronger victim caps at the ratio");
        assertTrue(GrowthMath.predatorGain(base, 500.0D, 100.0D, 0.1D, 3.0D)
                > GrowthMath.predatorGain(base, 120.0D, 100.0D, 0.1D, 3.0D),
                "stronger victims must pay more than weaker ones");
        assertEquals(0.0D, GrowthMath.predatorGain(0.0D, 10.0D, 10.0D, 0.1D, 3.0D),
                EPSILON, "a disabled base pays nothing");
    }

    @Test
    void richnessGrowsWithAgeAndProgressAndCaps() {
        double fresh = GrowthMath.richness(0.0D, 0.0F, 0.1D, 0.25D, 3.0D);
        assertEquals(1.0D, fresh, EPSILON, "a fresh beast pays exactly the base");

        double old = GrowthMath.richness(5.0D * GrowthMath.TICKS_PER_DAY, 0.9F,
                0.1D, 0.25D, 3.0D);
        assertTrue(old > fresh, "an old beast must yield a richer core");
        assertEquals(1.0D + 0.5D + 0.9D * 0.25D, old, EPSILON,
                "the age and progress terms must add");

        double capped = GrowthMath.richness(1.0E9D, 1.0F, 10.0D, 10.0D, 3.0D);
        assertEquals(3.0D, capped, EPSILON, "the cap must hold");
    }

    @Test
    void densityStaysInsideTheConcentrationAxis() {
        assertEquals(0.288D, GrowthMath.coreDensity(0.2D, 1.44D), EPSILON);
        assertEquals(1.0D, GrowthMath.coreDensity(0.8D, 4.0D), EPSILON,
                "density never climbs past the axis ceiling");
        assertEquals(0.0D, GrowthMath.coreDensity(-1.0D, 2.0D), EPSILON);
    }

    @Test
    void dropChanceReadsItsClassRow() {
        List<Double> chances = List.of(0.15D, 0.35D, 0.55D, 0.8D, 1.0D);
        assertEquals(0.15D, GrowthMath.dropChance(chances, 0), EPSILON,
                "mortal is the rare row");
        assertEquals(1.0D, GrowthMath.dropChance(chances, 4), EPSILON,
                "divine always drops");
        assertEquals(0.0D, GrowthMath.dropChance(chances, -1), EPSILON,
                "an unknown class drops nothing");
        assertEquals(0.0D, GrowthMath.dropChance(chances, 5), EPSILON,
                "an out-of-range class drops nothing");
        assertEquals(0.0D, GrowthMath.dropChance(null, 0), EPSILON,
                "no rows drop nothing");
        assertEquals(1.0D, GrowthMath.dropChance(List.of(7.0D), 0), EPSILON,
                "the chance clamps into 0..1");
    }
}
