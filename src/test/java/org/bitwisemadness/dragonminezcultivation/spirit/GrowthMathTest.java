package org.bitwisemadness.dragonminezcultivation.spirit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The growth curves issue #2 pins: the per-grade time threshold, the
 * advance that promotes exactly at it, the predator payout's floor and
 * ceiling, and the richness a long life puts into a core.
 */
class GrowthMathTest {

    private static final double BASE = 24000.0D;
    private static final double SCALE = 1.5D;
    private static final double EPSILON = 1.0E-6D;

    @Test
    void gradeThresholdsClimbWithTheGrade() {
        assertEquals(BASE, GrowthMath.gradeUpTicks(BASE, SCALE, 1), EPSILON);
        assertEquals(BASE * SCALE, GrowthMath.gradeUpTicks(BASE, SCALE, 2), EPSILON);
        assertEquals(BASE * SCALE * SCALE, GrowthMath.gradeUpTicks(BASE, SCALE, 3),
                EPSILON);
        assertEquals(BASE, GrowthMath.gradeUpTicks(BASE, 1.0D, 9), EPSILON);
        assertTrue(GrowthMath.gradeUpTicks(BASE, SCALE, 8)
                > GrowthMath.gradeUpTicks(BASE, SCALE, 7), "steps must climb");
    }

    @Test
    void advancePromotesExactlyAtTheThreshold() {
        GrowthMath.Advance shortOf = GrowthMath.advance(1, 0.0F,
                (int) BASE - 20, BASE, SCALE);
        assertEquals(1, shortOf.grade(), "just short must hold the grade");
        assertEquals(0, shortOf.ups(), "just short must buy nothing");
        assertTrue(shortOf.progress() < 1.0F, "progress must stay under a fill");

        GrowthMath.Advance crossed = GrowthMath.advance(1, 0.0F,
                (int) BASE + 1, BASE, SCALE);
        assertEquals(2, crossed.grade(), "the threshold must promote");
        assertEquals(1, crossed.ups(), "one threshold buys one step");
        assertEquals(0.0F, crossed.progress(), 1.0E-4F,
                "the fill is consumed, not banked");
    }

    @Test
    void advanceRatesEachStepAndStopsAtTheTop() {
        GrowthMath.Advance twoSteps = GrowthMath.advance(1, 0.0F,
                (int) (BASE + BASE * SCALE) + 10, BASE, SCALE);
        assertEquals(3, twoSteps.grade(), "both steps must land");
        assertEquals(2, twoSteps.ups(), "two thresholds buy two steps");

        GrowthMath.Advance topped = GrowthMath.advance(9, 0.5F,
                10_000_000, BASE, SCALE);
        assertEquals(SpiritRoll.MAX_GRADE, topped.grade(), "grade 9 is the ceiling");
        assertEquals(0, topped.ups(), "the top grade buys no further steps");
    }

    @Test
    void growthScalesWithGradeAndAge() {
        assertEquals(0.0D, GrowthMath.growth(1, 0.0F), EPSILON,
                "a fresh grade-1 starts at zero");
        assertEquals(2.0D, GrowthMath.growth(3, 0.0F), EPSILON,
                "a fresh grade-3 starts two points in");
        assertEquals(2.5D, GrowthMath.growth(3, 0.5F), EPSILON,
                "progress adds on top of the grade");
        assertEquals(0.25D, GrowthMath.statMultiplier(0.1D, 2.5D), EPSILON,
                "0.1 per point reads +25% at 2.5 growth");
        assertEquals(0.0D, GrowthMath.statMultiplier(0.1D, 0.0F), EPSILON);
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
