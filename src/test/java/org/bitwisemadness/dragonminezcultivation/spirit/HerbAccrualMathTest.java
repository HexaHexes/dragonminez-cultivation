package org.bitwisemadness.dragonminezcultivation.spirit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Unit suite for canon A54.2's pure accrual arithmetic: the ley rate the
 * site's quantity and purity buy, and the joint realm/grade ladder those
 * steps climb to its cap. No Minecraft and no Sky's Ley Lines types -
 * these grade the exact functions the spirit block entity's ticker calls.
 */
class HerbAccrualMathTest {

    private static final double EPSILON = 1.0E-9D;

    /** The shipped defaults (baseRate / quantityExponent / purityScale). */
    private static final HerbAccrualMath.Curves DEFAULTS =
            new HerbAccrualMath.Curves(0.10D, 1.0D, 0.5D);

    @Test
    void theRateGatesOnQuantityAndEnrichesWithPurity() {
        assertEquals(0.15D, HerbAccrualMath.rate(1.0D, 1.0D, DEFAULTS),
                EPSILON, "a full-strength pure site buys 0.10 x 1.5");
        assertEquals(0.10D, HerbAccrualMath.rate(1.0D, 0.0D, DEFAULTS),
                EPSILON, "purity 0 runs the base rate exactly");
        assertEquals(0.05D, HerbAccrualMath.rate(0.5D, 0.0D, DEFAULTS),
                EPSILON, "the linear quantity curve halves the rate");
        assertEquals(0.0D, HerbAccrualMath.rate(0.0D, 1.0D, DEFAULTS),
                EPSILON, "an off-line site (quantity 0) accrues nothing");
        assertEquals(0.0D, HerbAccrualMath.rate(1.0D, 1.0D,
                        new HerbAccrualMath.Curves(0.0D, 1.0D, 0.5D)),
                EPSILON, "a disabled base rate accrues nothing");
        assertEquals(0.025D, HerbAccrualMath.rate(0.5D, 0.0D,
                        new HerbAccrualMath.Curves(0.10D, 2.0D, 0.5D)),
                EPSILON, "exponent 2 squares the quantity gate (0.5 -> 0.25)");
        assertEquals(0.0D, HerbAccrualMath.rate(Double.NaN, 1.0D, DEFAULTS),
                EPSILON, "a dead reading floors at zero, never NaN");
    }

    @Test
    void theLadderFillsGradesFirstThenStepsTheRealmUp() {
        assertEquals(new HerbAccrualMath.Ladder(1, 2),
                HerbAccrualMath.step(1, 1, 12, 9),
                "the floor rung is one grade up inside its realm");
        assertEquals(new HerbAccrualMath.Ladder(2, 1),
                HerbAccrualMath.step(1, 9, 12, 9),
                "a full realm steps the realm up and restarts the grade");
        assertEquals(new HerbAccrualMath.Ladder(12, 9),
                HerbAccrualMath.step(12, 9, 12, 9),
                "a capped carrier answers its own rung so banking stops");
        assertEquals(new HerbAccrualMath.Ladder(12, 9),
                HerbAccrualMath.step(12, 8, 12, 9),
                "the last grade still fills before the cap holds");
    }

    @Test
    void climbingFromTheFloorToTheCapIsOneUnbrokenMonotonicWalk() {
        HerbAccrualMath.Ladder rung = new HerbAccrualMath.Ladder(1, 1);
        int steps = 0;
        while (true) {
            HerbAccrualMath.Ladder next = HerbAccrualMath.step(
                    rung.realm(), rung.grade(), 12, 9);
            if (next.realm() == rung.realm() && next.grade() == rung.grade()) {
                break;
            }
            assertTrue(next.realm() > rung.realm()
                            || (next.realm() == rung.realm()
                            && next.grade() > rung.grade()),
                    "every step must climb, never fall");
            rung = next;
            steps++;
            assertTrue(steps < 500, "the walk must terminate at the cap");
        }
        assertEquals(new HerbAccrualMath.Ladder(12, 9), rung,
                "the walk ends at the ladder's ceiling");
        assertEquals(107, steps,
                "11 realm crossings x 9 rungs + 8 grades = 107 steps");
    }

    @Test
    void theCapFollowsTheGivenLadderAndCorruptRungsClamp() {
        assertEquals(new HerbAccrualMath.Ladder(3, 2),
                HerbAccrualMath.step(3, 1, 3, 2),
                "the custom grade ceiling still fills the last grade");
        assertEquals(new HerbAccrualMath.Ladder(3, 2),
                HerbAccrualMath.step(3, 2, 3, 2),
                "a custom cap pair stops the walk at its own ceiling");
        assertEquals(new HerbAccrualMath.Ladder(1, 2),
                HerbAccrualMath.step(-4, -9, 12, 9),
                "corrupt sub-floor rungs clamp to the floor and step up from it");
        assertEquals(new HerbAccrualMath.Ladder(12, 9),
                HerbAccrualMath.step(40, 40, 12, 9),
                "corrupt over-ceiling rungs clamp to the cap");
    }

    @Test
    void ladderAtDecodesTheRungWalkInBothDirections() {
        assertEquals(new HerbAccrualMath.Ladder(1, 1),
                HerbAccrualMath.ladderAt(0, 12, 9),
                "rung zero is the floor");
        assertEquals(new HerbAccrualMath.Ladder(2, 1),
                HerbAccrualMath.ladderAt(9, 12, 9),
                "nine rungs fill one realm's grades");
        assertEquals(new HerbAccrualMath.Ladder(12, 9),
                HerbAccrualMath.ladderAt(107, 12, 9),
                "the ceiling rung decodes to the cap pair");
        assertEquals(new HerbAccrualMath.Ladder(1, 1),
                HerbAccrualMath.ladderAt(-3, 12, 9),
                "a corrupt negative rung clamps to the floor");
        assertEquals(new HerbAccrualMath.Ladder(12, 9),
                HerbAccrualMath.ladderAt(9999, 12, 9),
                "a corrupt over-ceiling rung clamps to the cap");
        // Every rung the step walk visits must decode back to itself.
        HerbAccrualMath.Ladder rung = new HerbAccrualMath.Ladder(1, 1);
        for (int i = 0; i < 107; i++) {
            assertEquals(rung, HerbAccrualMath.ladderAt(i, 12, 9),
                    "rung " + i + " must decode to the walk's position");
            rung = HerbAccrualMath.step(rung.realm(), rung.grade(), 12, 9);
        }
    }

    @Test
    void theWildStartMapsTheFieldOntoTheLadderMonotonically() {
        assertEquals(new HerbAccrualMath.Ladder(1, 1),
                HerbAccrualMath.startLadder(0.0D, 1.0D, DEFAULTS, 12, 9),
                "a dead field starts at the floor");
        assertEquals(new HerbAccrualMath.Ladder(12, 9),
                HerbAccrualMath.startLadder(1.0D, 1.0D, DEFAULTS, 12, 9),
                "a full-strength pure nexus starts at the ceiling");
        assertEquals(new HerbAccrualMath.Ladder(12, 9),
                HerbAccrualMath.startLadder(1.0D, 1.0D,
                        new HerbAccrualMath.Curves(0.0D, 1.0D, 0.5D), 12, 9),
                "the base-rate knob is a rate, never a start shape");
        HerbAccrualMath.Ladder previous = new HerbAccrualMath.Ladder(1, 1);
        for (int step = 0; step <= 10; step++) {
            double quantity = step / 10.0D;
            HerbAccrualMath.Ladder start = HerbAccrualMath.startLadder(
                    quantity, 0.0D, DEFAULTS, 12, 9);
            assertTrue(start.realm() > previous.realm()
                            || (start.realm() == previous.realm()
                            && start.grade() >= previous.grade()),
                    "a stronger field must never start lower (quantity "
                            + quantity + " reads " + start + ")");
            previous = start;
        }
    }
}
