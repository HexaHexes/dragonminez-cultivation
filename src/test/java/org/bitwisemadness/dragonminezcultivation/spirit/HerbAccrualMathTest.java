package org.bitwisemadness.dragonminezcultivation.spirit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Unit suite for canon A54.2's pure accrual arithmetic, A97.1's
 * realm-only rework and A103.1's mortal-band ladder: the ley rate the
 * site's quantity and purity buy, the nine-rungs-per-realm walk those
 * steps climb to its 81-rung ceiling, and the exactness proofs that
 * the realm-only walk IS the old joint realm/grade walk (the old step
 * inlined here as the parity oracle) over the mortal band - plus the
 * kept decode for wild starts and drops. No Minecraft and no Sky's Ley
 * Lines types - these grade the exact functions the spirit block
 * entity's ticker calls.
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
    void theRungWalkFillsNineRungsPerRealm() {
        assertEquals(9, HerbAccrualMath.RUNGS_PER_REALM,
                "A97.1's parity key: nine rungs per realm, the retired"
                        + " grade band's width");
        assertEquals(9, HerbAccrualMath.FALLBACK_REALM_CAP,
                "A103.1: the fallback cap IS the mortal band");
        assertEquals(80, HerbAccrualMath.rungCeiling(12),
                "A103.1: any caller's cap clamps to the 81-rung mortal"
                        + " ladder (9 realms x 9 rungs, ceiling rung 80)");
        assertEquals(1, HerbAccrualMath.step(0, 12),
                "the floor rung steps one rung up");
        assertEquals(1, HerbAccrualMath.realmAt(0, 12),
                "rung zero is realm 1");
        assertEquals(1, HerbAccrualMath.realmAt(8, 12),
                "eight rungs still sit inside realm 1");
        assertEquals(2, HerbAccrualMath.realmAt(9, 12),
                "nine rungs fill one realm");
        assertEquals(2, HerbAccrualMath.realmAt(17, 12),
                "realm 2 spans rungs 9..17");
        assertEquals(80, HerbAccrualMath.step(107, 12),
                "a capped rung answers the mortal ceiling so banking stops");
        assertEquals(9, HerbAccrualMath.realmAt(80, 12),
                "the ceiling rung decodes to the top mortal realm");
        assertEquals(9, HerbAccrualMath.realmAt(81, 12),
                "rung 81 (the 82nd) clamps back to realm 9");
        assertEquals(1, HerbAccrualMath.realmAt(-3, 12),
                "a corrupt negative rung clamps to the floor");
        assertEquals(9, HerbAccrualMath.realmAt(9999, 12),
                "a corrupt over-ceiling rung clamps to the mortal cap");
        assertEquals(1, HerbAccrualMath.step(-4, 12),
                "a corrupt sub-floor rung floors and steps up from it");
        assertEquals(17, HerbAccrualMath.step(999, 2),
                "a custom two-realm ladder caps at its own ceiling rung");
        assertEquals(2, HerbAccrualMath.realmAt(17, 2),
                "and decodes inside its own cap");
    }

    @Test
    void climbingFromTheFloorToTheCapIsOneUnbrokenMonotonicWalk() {
        int rung = 0;
        int steps = 0;
        while (rung < HerbAccrualMath.rungCeiling(12)) {
            int next = HerbAccrualMath.step(rung, 12);
            assertTrue(next > rung, "every step must climb, never fall");
            rung = next;
            steps++;
            assertTrue(steps < 500, "the walk must terminate at the cap");
        }
        assertEquals(80, HerbAccrualMath.rungCeiling(12),
                "8 mortal realm crossings x 9 rungs + 8 rungs = 80 rungs"
                        + " past the floor (81 rungs total, A103.1)");
        assertEquals(80, steps,
                "the floor must reach the ceiling in exactly 80 steps");
        assertEquals(9, HerbAccrualMath.realmAt(rung, 12),
                "the walk ends at the mortal band's top realm");
    }

    @Test
    void ladderAtDecodesTheRungWalkInBothDirections() {
        assertEquals(new HerbAccrualMath.Ladder(1, 1),
                HerbAccrualMath.ladderAt(0, 12, 9),
                "rung zero is the floor");
        assertEquals(new HerbAccrualMath.Ladder(2, 1),
                HerbAccrualMath.ladderAt(9, 12, 9),
                "nine rungs fill one realm's grades");
        assertEquals(new HerbAccrualMath.Ladder(9, 9),
                HerbAccrualMath.ladderAt(80, 12, 9),
                "the 81st rung decodes to the mortal cap pair");
        assertEquals(new HerbAccrualMath.Ladder(1, 1),
                HerbAccrualMath.ladderAt(-3, 12, 9),
                "a corrupt negative rung clamps to the floor");
        assertEquals(new HerbAccrualMath.Ladder(9, 9),
                HerbAccrualMath.ladderAt(9999, 12, 9),
                "a corrupt over-ceiling rung clamps to the mortal cap");
        // Every rung the step walk visits decodes back to itself, and
        // the realm-only read agrees with the kept decode (A97).
        int rung = 0;
        for (int i = 0; i < 80; i++) {
            HerbAccrualMath.Ladder decoded = HerbAccrualMath.ladderAt(i, 12, 9);
            assertEquals(i, (decoded.realm() - 1) * 9 + decoded.grade() - 1,
                    "rung " + i + " must decode to the walk's position");
            assertEquals(decoded.realm(), HerbAccrualMath.realmAt(i, 12),
                    "realmAt must agree with the kept 81-rung decode at "
                            + i);
            rung = HerbAccrualMath.step(rung, 12);
        }
        assertEquals(80, rung, "the walk must land on the ceiling rung");
    }

    @Test
    void theWildStartMapsTheFieldOntoTheLadderMonotonically() {
        assertEquals(new HerbAccrualMath.Ladder(1, 1),
                HerbAccrualMath.startLadder(0.0D, 1.0D, DEFAULTS, 12, 9),
                "a dead field starts at the floor");
        assertEquals(new HerbAccrualMath.Ladder(9, 9),
                HerbAccrualMath.startLadder(1.0D, 1.0D, DEFAULTS, 12, 9),
                "a full-strength pure nexus starts at the MORTAL ceiling"
                        + " (A103.1: no divine wild starts)");
        assertEquals(new HerbAccrualMath.Ladder(9, 9),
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
            assertTrue(start.realm() <= HerbAccrualMath.MORTAL_REALM_CAP,
                    "no wild start may carry a divine realm (A103.1)");
            previous = start;
        }
    }

    /**
     * A97.1's pacing parity, PROOF 1 (the old-vs-new step sweep),
     * re-based by A103.1: the realm-only production walk must land on
     * exactly the realm the old joint realm/grade walk reached after
     * the same number of steps - for every step 0..81 over the mortal
     * band, with the old walk capped at realm 9 and production read
     * BOTH at the mortal cap and through a 12-cap caller (the
     * by-construction clamp). The mortal-band portion stays
     * byte-identical to the old grade-first walk; the divine tail is
     * gone (A103.1). The old algorithm is inlined below as the
     * parity oracle.
     */
    @Test
    void realmOnlyWalkMatchesTheOldJointWalkForEveryStep() {
        int oldRealm = 1;
        int oldGrade = 1;
        for (int step = 0; step <= 81; step++) {
            assertEquals(oldRealm, HerbAccrualMath.realmAt(step, 9),
                    "realm after " + step + " steps must match the old"
                            + " joint walk at the mortal cap (old at "
                            + oldRealm + ")");
            assertEquals(oldRealm, HerbAccrualMath.realmAt(step, 12),
                    "a 12-cap caller must still see the mortal ladder"
                            + " after " + step + " steps (A103.1)");
            // The old A54.2 joint step, inlined: grades fill first,
            // then the realm steps up and restarts the grade; a capped
            // carrier answers its own position (mortal cap here).
            if (oldGrade < 9) {
                oldGrade++;
            } else if (oldRealm < 9) {
                oldRealm++;
                oldGrade = 1;
            }
        }
    }

    /**
     * A97.1's pacing parity, PROOF 4 (the golden accrual), re-based by
     * A103.1 to the 81-rung mortal ladder: a pinned rung -> realm
     * sequence at the ladder's structural points - the floor, the
     * nine-rungs-per-realm boundaries, realm 9's floor, the ceiling
     * rung and past-cap clamping (rungs 0/8/9/10/18/40/72/80/81 ->
     * realms 1/1/2/2/3/5/9/9/9) - so any future drift in the walk
     * fails on an exact number, not a relationship.
     */
    @Test
    void theGoldenAccrualSequencePinsTheRealmWalk() {
        assertEquals(1, HerbAccrualMath.realmAt(0, 12), "rung 0");
        assertEquals(1, HerbAccrualMath.realmAt(8, 12), "rung 8");
        assertEquals(2, HerbAccrualMath.realmAt(9, 12), "rung 9");
        assertEquals(2, HerbAccrualMath.realmAt(10, 12), "rung 10");
        assertEquals(3, HerbAccrualMath.realmAt(18, 12), "rung 18");
        assertEquals(5, HerbAccrualMath.realmAt(40, 12), "rung 40");
        assertEquals(9, HerbAccrualMath.realmAt(72, 12),
                "rung 72 - realm 9's floor");
        assertEquals(9, HerbAccrualMath.realmAt(80, 12),
                "rung 80 - the 81st rung, ladder top");
        assertEquals(9, HerbAccrualMath.realmAt(81, 12),
                "rung 81 - past the top clamps to realm 9");
        assertEquals(9, HerbAccrualMath.realmAt(200, 12),
                "far past the cap stays mortal");

        // The walk itself: 72 climbs reach realm 9's floor, 80 the top.
        int rung = 0;
        for (int i = 0; i < 72; i++) {
            rung = HerbAccrualMath.step(rung, 12);
        }
        assertEquals(72, rung, "72 steps must land on realm 9's floor");
        assertEquals(9, HerbAccrualMath.realmAt(rung, 12),
                "at the mortal top realm");
        for (int i = 0; i < 8; i++) {
            rung = HerbAccrualMath.step(rung, 12);
        }
        assertEquals(80, rung, "8 more steps must reach the 81-rung ceiling");
        assertEquals(80, HerbAccrualMath.step(rung, 12),
                "the ceiling must hold against further banking");
    }

    /**
     * The stamp decode (A97 + A103.1): a stamped realm+grade position
     * resolves to the rung the old joint state named, so commands and
     * wild starts land exactly where they always did - grade == realm
     * from the mirrored command rolls puts the herb mid-realm exactly
     * as before, ladderAt's grade half seeds the wild start, and a
     * divine stamp clamps to the mortal top rather than escaping the
     * band.
     */
    @Test
    void rungOfResolvesTheStampBackToItsOldPosition() {
        assertEquals(0, HerbAccrualMath.rungOf(1, 1, 12),
                "the floor stamp sits on rung zero");
        assertEquals(40, HerbAccrualMath.rungOf(5, 5, 12),
                "the mirrored command stamp (realm 5, grade 5) keeps the"
                        + " old mid-realm position");
        assertEquals(80, HerbAccrualMath.rungOf(9, 9, 12),
                "the top command stamp keeps the old (9, 9) position");
        assertEquals(80, HerbAccrualMath.rungOf(12, 9, 12),
                "a divine stamp clamps to the mortal top (A103.1)");
        assertEquals(9, HerbAccrualMath.realmAt(
                HerbAccrualMath.rungOf(12, 9, 12), 12),
                "and decodes back to the mortal top realm");
        assertEquals(9, HerbAccrualMath.rungOf(99, 9, 12) % 9 + 1,
                "an absurd realm clamps into the ladder first");
    }
}
