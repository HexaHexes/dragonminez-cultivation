package org.bitwisemadness.dragonminezcultivation.realm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Unit suite for the stepped realm factor (owner ruling: "Realm
 * cultivation stat multiplier should increase only with each grade
 * and realm and not with a grade's progress"). The helpers are
 * plain doubles - a grade is one layer, a realm one tier of nine
 * layers by default - so no Minecraft runtime is needed.
 */
class GradeStepsTest {

    private static final double EPSILON = 1.0E-12D;

    /** The shipped knob: 0.005 per earned grade. */
    private static final double PER_GRADE = 0.005D;

    /** Layers below the first realm / the second one (9 per tier). */
    private static final double REALM_0 = 0.0D;
    private static final double REALM_1 = 9.0D;

    /**
     * @param below the layers of the tiers below the holder's tier
     * @param progress the live progress inside the current tier
     * @return the factor for that state at the shipped knob
     */
    private static double factor(double below, double progress) {
        return GradeSteps.factor(GradeSteps.earned(below, progress),
                PER_GRADE);
    }

    @Test
    void progressInsideAGradeNeverMovesTheMultiplier() {
        // Same realm (one finished) and same grade (the fourth): the
        // factor sits still from the first step of the grade to the
        // last - the owner's "not with a grade's progress".
        assertEquals(factor(REALM_1, 4.0D), factor(REALM_1, 4.99D),
                EPSILON, "99% of a grade must not move the factor");
        // The same across realms: two finished, grade five at 0%
        // and at 99% read identically.
        assertEquals(factor(REALM_1 * 2, 5.0D),
                factor(REALM_1 * 2, 5.99D), EPSILON,
                "progress 0 -> 99% of a grade must not move the factor");
        // Half a grade of progress grants nothing yet.
        assertEquals(1.0D, factor(REALM_0, 0.5D), EPSILON,
                "a half-earned first grade must stay at the neutral 1.0");
    }

    @Test
    void crossingAGradeStepsTheMultiplierUp() {
        double before = factor(REALM_1, 4.99D);
        double after = factor(REALM_1, 5.0D);
        assertTrue(after > before,
                "completing a grade must raise the factor");
        assertEquals(PER_GRADE, after - before, EPSILON,
                "one grade must be worth exactly the per-grade knob");
        // And it never steps back down while the grade holds.
        assertEquals(after, factor(REALM_1, 5.5D), EPSILON,
                "the new step must hold for the rest of the grade");
    }

    @Test
    void crossingARealmStepsTheMultiplierUp() {
        // Same grade progress, one realm higher: the finished
        // realm's nine grades are banked, so the factor rises.
        double lower = factor(REALM_0, 2.5D);
        double higher = factor(REALM_1, 2.5D);
        assertTrue(higher > lower,
                "a realm-up must raise the factor at equal progress");
        assertEquals(PER_GRADE * 9.0D, higher - lower, EPSILON,
                "the new realm must carry exactly its nine grades");
        // A breakthrough from a full realm keeps every step the
        // last grade granted: the final grade supplied the step, so
        // crossing is neutral, never a loss.
        assertEquals(factor(REALM_0, 9.0D), factor(REALM_1, 0.0D),
                EPSILON, "the breakthrough must bank the full realm");
    }

    @Test
    void zeroKnobOrNoGradesStaysNeutral() {
        assertEquals(1.0D,
                GradeSteps.factor(GradeSteps.earned(REALM_1, 4.5D), 0.0D),
                EPSILON, "a zero knob must switch the factor off");
        assertEquals(1.0D, GradeSteps.factor(0.0D, PER_GRADE), EPSILON,
                "no completed grade must read the neutral 1.0");
    }
}
