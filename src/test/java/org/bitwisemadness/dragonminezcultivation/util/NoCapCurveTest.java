package org.bitwisemadness.dragonminezcultivation.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The no-cap curve (cultivation#4's "no upper stat cultivation"
 * constraint, box 30's cost/yield suite): full base at zero, one halving
 * per exponent once the value reaches the knee, and a yield that decays
 * forever but never caps and never goes negative - every knob floored so
 * the division stays finite.
 */
class NoCapCurveTest {

    private static final double EPSILON = 1.0E-9D;

    @Test
    void zeroValueEarnsTheFullBase() {
        assertEquals(10.0D, NoCapCurve.apply(10.0D, 0.0D, 2.0D, 100.0D),
                EPSILON, "nothing invested yet means no decay");
    }

    @Test
    void theKneeHalvesTheBaseOncePerExponent() {
        assertEquals(5.0D, NoCapCurve.apply(10.0D, 100.0D, 1.0D, 100.0D),
                EPSILON, "at the knee the ratio is one half");
        assertEquals(2.5D, NoCapCurve.apply(10.0D, 100.0D, 2.0D, 100.0D),
                EPSILON, "the exponent stacks the halving");
    }

    @Test
    void nonPositiveBaseDisablesTheStream() {
        assertEquals(0.0D, NoCapCurve.apply(0.0D, 5.0D, 1.0D, 10.0D),
                EPSILON, "zero base is a closed stream");
        assertEquals(0.0D, NoCapCurve.apply(-3.0D, 5.0D, 1.0D, 10.0D),
                EPSILON, "a negative base is treated as closed, not flipped");
    }

    @Test
    void zeroOrNegativeExponentIsFlat() {
        assertEquals(7.0D, NoCapCurve.apply(7.0D, 1000000.0D, 0.0D, 10.0D),
                EPSILON, "exponent 0 disables the decay");
        assertEquals(7.0D, NoCapCurve.apply(7.0D, 1000000.0D, -2.0D, 10.0D),
                EPSILON, "a negative exponent floors to flat, never flips");
    }

    @Test
    void negativeValueClampsToTheFullBase() {
        assertEquals(9.0D, NoCapCurve.apply(9.0D, -50.0D, 1.5D, 5.0D),
                EPSILON, "a corrupt negative stat earns the full base");
    }

    @Test
    void aFlooredKneeKeepsTheDivisionFinite() {
        assertEquals(4.0D, NoCapCurve.apply(4.0D, 0.0D, 1.0D, -7.0D),
                EPSILON, "the knee floors just above zero: ratio one");
        double sliver = NoCapCurve.apply(4.0D, 1.0D, 1.0D, -7.0D);
        assertTrue(sliver > 0.0D && sliver < 1.0E-3D,
                "positive value against a floored knee decays to a "
                        + "positive sliver - no division by zero, no sign "
                        + "flip");
    }

    @Test
    void decayIsMonotoneAndNeverCaps() {
        double previous = NoCapCurve.apply(10.0D, 0.0D, 2.0D, 50.0D);
        for (double value : new double[] {1.0D, 10.0D, 100.0D, 1000.0D}) {
            double yield = NoCapCurve.apply(10.0D, value, 2.0D, 50.0D);
            assertTrue(yield < previous,
                    "more value never earns more yield (value " + value + ")");
            previous = yield;
        }
        double huge = NoCapCurve.apply(10.0D, 1.0E12D, 3.0D, 50.0D);
        assertTrue(huge > 0.0D,
                "an enormous stat still earns something - decay never caps");
    }
}
