package org.bitwisemadness.dragonminezcultivation.spirit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Unit suite for canon A54.1's pure growth curve: the shipped knob shape,
 * monotonicity in both axes and the safety clamps. No Minecraft types -
 * these grade the exact function the spirit block entity calls on every
 * eligible growth attempt.
 */
class HerbGrowthMathTest {

    /** The shipped defaults (growthIntervalBase / perRealm / perGrade). */
    private static final HerbGrowthMath.Curves DEFAULTS =
            new HerbGrowthMath.Curves(1.0D, 0.5D, 0.25D);

    @Test
    void theFloorIsStockSpeedAndTheCeilingIsTheShippedMultiple() {
        assertEquals(1, HerbGrowthMath.interval(1, 1, DEFAULTS),
                "realm 1 / grade 1 must cost exactly one attempt per age"
                        + " step - the stock crop speed at the floor");
        assertEquals(15, HerbGrowthMath.interval(9, 9, DEFAULTS),
                "realm 9 / grade 9 composes to 5 x 3 = 15 attempts");
        assertEquals(20, HerbGrowthMath.interval(12, 9, DEFAULTS),
                "realm 12 / grade 9 composes to 6.5 x 3 = 19.5, rounded");
    }

    @Test
    void theIntervalIsMonotonicInBothAxes() {
        for (int grade = 1; grade <= 9; grade++) {
            int previousRealm = 0;
            for (int realm = 1; realm <= 12; realm++) {
                int interval = HerbGrowthMath.interval(realm, grade, DEFAULTS);
                assertTrue(interval >= previousRealm,
                        "raising the realm must never shorten the interval"
                                + " (realm " + realm + " grade " + grade
                                + " reads " + interval + " after "
                                + previousRealm + ")");
                previousRealm = interval;
            }
        }
        for (int realm = 1; realm <= 12; realm++) {
            int previousGrade = 0;
            for (int grade = 1; grade <= 9; grade++) {
                int interval = HerbGrowthMath.interval(realm, grade, DEFAULTS);
                assertTrue(interval >= previousGrade,
                        "raising the grade must never shorten the interval"
                                + " (realm " + realm + " grade " + grade
                                + " reads " + interval + " after "
                                + previousGrade + ")");
                previousGrade = interval;
            }
        }
    }

    @Test
    void flatKnobsKeepEveryStampAtTheFloor() {
        HerbGrowthMath.Curves flat = new HerbGrowthMath.Curves(1.0D, 0.0D, 0.0D);
        assertEquals(1, HerbGrowthMath.interval(12, 9, flat),
                "zero multipliers must leave the curve at the base interval");
        HerbGrowthMath.Curves doubled =
                new HerbGrowthMath.Curves(2.0D, 0.0D, 0.0D);
        assertEquals(2, HerbGrowthMath.interval(1, 1, doubled),
                "the base knob alone scales the floor interval");
    }

    @Test
    void absurdInputsResolveToAFiniteIntervalAtOrAboveOne() {
        assertEquals(1, HerbGrowthMath.interval(0, -3, DEFAULTS),
                "corrupt sub-floor stamps must read as the floor, never"
                        + " faster than stock");
        assertEquals(1, HerbGrowthMath.interval(1, 1,
                        new HerbGrowthMath.Curves(0.0D, 0.0D, 0.0D)),
                "a zero base floors at one attempt, never zero");
        assertEquals((int) HerbGrowthMath.MAX_INTERVAL,
                HerbGrowthMath.interval(1, 1,
                        new HerbGrowthMath.Curves(Double.MAX_VALUE, 0.0D, 0.0D)),
                "an absurd base resolves to the interval ceiling");
    }
}
