package org.bitwisemadness.dragonminezcultivation.spirit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Unit suite for canon A54.1's growth curve under A97's mean fold: the
 * shipped knob shape, monotonicity in the realm and the safety clamps -
 * plus A97.1's pacing parity, PROOF 2 (the maturity sum identity): the
 * summed cost of a realm across the nine grades the old curve spanned
 * equals exactly nine times the new realm-only interval, for every
 * realm and several knob sets. No Minecraft types: the unit suite
 * grades this directly, and the block entity only fetches the knobs.
 */
class HerbGrowthMathTest {

    /** The shipped defaults (growthIntervalBase / perRealm / perGrade). */
    private static final HerbGrowthMath.Curves DEFAULTS =
            new HerbGrowthMath.Curves(1.0D, 0.5D, 0.25D);

    @Test
    void theFloorIsStockSpeedTimesTheMeanGradeFactor() {
        assertEquals(2, HerbGrowthMath.interval(1, DEFAULTS),
                "realm 1 costs base x the mean grade factor (1 x 2.0 = 2"
                        + " attempts) - the exact mean of the old grade"
                        + " span at the floor");
        assertEquals(10, HerbGrowthMath.interval(9, DEFAULTS),
                "realm 9 composes to 5 x 2.0 = 10 attempts (mean-folded)");
        assertEquals(13, HerbGrowthMath.interval(12, DEFAULTS),
                "realm 12 composes to 6.5 x 2.0 = 13 attempts, rounded");
        assertEquals(2.0D, HerbGrowthMath.intervalValue(1, DEFAULTS),
                1.0E-12D, "the shipped knobs fold to exactly x2.0 (A97)");
    }

    @Test
    void theIntervalIsMonotonicInTheRealm() {
        int previous = 0;
        for (int realm = 1; realm <= 12; realm++) {
            int interval = HerbGrowthMath.interval(realm, DEFAULTS);
            assertTrue(interval >= previous,
                    "raising the realm must never shorten the interval"
                            + " (realm " + realm + " reads " + interval
                            + " after " + previous + ")");
            previous = interval;
        }
    }

    @Test
    void flatKnobsKeepEveryStampAtTheFloor() {
        HerbGrowthMath.Curves flat = new HerbGrowthMath.Curves(1.0D, 0.0D, 0.0D);
        assertEquals(1, HerbGrowthMath.interval(12, flat),
                "zero multipliers must leave the curve at the base interval");
        HerbGrowthMath.Curves doubled =
                new HerbGrowthMath.Curves(2.0D, 0.0D, 0.0D);
        assertEquals(2, HerbGrowthMath.interval(1, doubled),
                "the base knob alone scales the floor interval");
    }

    @Test
    void absurdInputsResolveToAFiniteIntervalAtOrAboveOne() {
        assertEquals(2, HerbGrowthMath.interval(0, DEFAULTS),
                "corrupt sub-floor realms must read as the floor - which"
                        + " still costs the folded mean, never below 1");
        assertEquals(1, HerbGrowthMath.interval(1,
                        new HerbGrowthMath.Curves(0.0D, 0.0D, 0.0D)),
                "a zero base floors at one attempt, never zero");
        assertEquals((int) HerbGrowthMath.MAX_INTERVAL,
                HerbGrowthMath.interval(1,
                        new HerbGrowthMath.Curves(Double.MAX_VALUE, 0.0D, 0.0D)),
                "an absurd base resolves to the interval ceiling");
    }

    /**
     * A97.1's pacing parity, PROOF 2 (the maturity sum identity): for
     * every realm and several knob sets, the old grade-spanned curve's
     * nine intervals sum to exactly nine times the new realm-only
     * interval - so a realm matures at the same MEAN pace it did when
     * grades existed. The old formula (canon A54.1, grade factor per
     * grade) is inlined as the parity oracle; production is
     * {@link HerbGrowthMath#intervalValue}. Exact up to float
     * associativity (1e-9 over values of magnitude ~1e2).
     */
    @Test
    void theMeanFoldKeepsTheNineGradeCostsTheRealmUsedToCharge() {
        double[][] knobSets = {
            {1.0D, 0.5D, 0.25D},  // shipped defaults
            {2.0D, 0.0D, 0.1D},   // flat realm, gentle grade curve
            {1.0D, 1.0D, 1.0D},   // every knob hot
            {3.5D, 0.25D, 0.0D},  // grade knob off: fold must be neutral
            {0.5D, 0.75D, 2.0D}   // sub-1 base (both curves clamp it)
        };
        for (double[] knobs : knobSets) {
            HerbGrowthMath.Curves curves =
                    new HerbGrowthMath.Curves(knobs[0], knobs[1], knobs[2]);
            for (int realm = 1; realm <= 12; realm++) {
                double oldSum = 0.0D;
                for (int grade = 1; grade <= 9; grade++) {
                    // The old A54.1 production formula, inlined:
                    // base x realmFactor x gradeFactor, base floored at 1.
                    oldSum += Math.max(1.0D, knobs[0])
                            * (1.0D + Math.max(0.0D, knobs[1]) * (realm - 1.0D))
                            * (1.0D + Math.max(0.0D, knobs[2]) * (grade - 1.0D));
                }
                double nineNew = 9.0D
                        * HerbGrowthMath.intervalValue(realm, curves);
                assertEquals(oldSum, nineNew, 1.0E-9D,
                        "sum of the nine old grade intervals must equal"
                                + " 9 x the new realm interval (knobs "
                                + knobs[0] + "/" + knobs[1] + "/" + knobs[2]
                                + ", realm " + realm + ")");
            }
        }
    }
}
