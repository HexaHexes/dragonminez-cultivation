package org.bitwisemadness.dragonminezcultivation.realm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Unit suite for canon A79's per-grade per-realm experience curve -
 * the owner's snippet adapted. The curve is plain doubles (no
 * Minecraft types, {@link GradeSteps}' precedent), so every expected
 * figure below is the owner's formula evaluated by hand:
 * {@code baseXp x (divineJump at realm >= 9) x realmMultiplier^realm
 * x (1 + gradeStep)^grade}, rounded, never below 1, and the
 * discounted variant divided by {@code 1 + purity x scale}.
 */
class CultivationXpCurveTest {

    /** The owner's growth sample: base 100, x1.5/realm, +25%/grade. */
    private static final double BASE = 100.0D;
    private static final double REALM_MULTIPLIER = 1.5D;
    private static final double GRADE_STEP = 0.25D;
    private static final double DIVINE_JUMP = 4.0D;

    /** The shipped defaults (canon A79.1 + the A79.2 table). */
    private static final double SHIPPED_BASE = 100.0D;
    private static final double SHIPPED_REALM = 2.2D;
    private static final double SHIPPED_STEP = 0.16D;
    private static final double SHIPPED_JUMP = 4.0D;

    /**
     * @param realmIndex the zero-based realm
     * @param gradeIndex the zero-based grade
     * @return the cost under the growth sample
     */
    private static long cost(int realmIndex, int gradeIndex) {
        return CultivationXpCurve.xpForGrade(realmIndex, gradeIndex, BASE,
                REALM_MULTIPLIER, GRADE_STEP, DIVINE_JUMP);
    }

    /**
     * @param realmIndex the zero-based realm
     * @param gradeIndex the zero-based grade
     * @return the cost at the shipped defaults
     */
    private static long shipped(int realmIndex, int gradeIndex) {
        return CultivationXpCurve.xpForGrade(realmIndex, gradeIndex,
                SHIPPED_BASE, SHIPPED_REALM, SHIPPED_STEP, SHIPPED_JUMP);
    }

    /**
     * @param realmIndex the zero-based realm
     * @param gradeIndex the zero-based grade
     * @param expected the owner's table cell (A79.2)
     */
    private static void assertCell(int realmIndex, int gradeIndex, long expected) {
        assertEquals(expected, shipped(realmIndex, gradeIndex),
                "A79.2 table cell (r" + realmIndex + ", g" + gradeIndex + ")");
    }

    @Test
    void ladderDomainMatchesTheShippedLadder() {
        assertEquals(9, CultivationXpCurve.MORTAL_REALMS,
                "canon A20.3: 9 mortal realms per path");
        assertEquals(3, CultivationXpCurve.DIVINE_REALMS,
                "canon A20.3: 3 divine realms per path");
        assertEquals(12, CultivationXpCurve.TOTAL_REALMS,
                "the ladder ships 12 tiers per path");
        assertEquals(9, CultivationXpCurve.GRADES_PER_REALM,
                "canon A23: 9 grades per realm");
    }

    /**
     * Canon A79.2's owner table IS the regression fixture: all twelve
     * cells, Math.round from the raw product exactly as the snippet
     * computes it. Every cell lands on the owner's number - no +-1
     * rounding drift anywhere (r10 g8's raw 3,482,977.856 rounds to
     * the table's 3,482,978). The r9-r11 cells also pin A79.2's
     * formula ruling: the divine band keeps the realm exponent AND
     * applies divineJump (a reset exponent would read 400 at r9 g0).
     */
    @Test
    void ownerCostTableIsTheRegressionFixture() {
        assertCell(0, 0, 100L);
        assertCell(0, 8, 328L);
        assertCell(4, 0, 2343L);
        assertCell(4, 8, 7680L);
        assertCell(8, 0, 54876L);
        assertCell(8, 8, 179906L);
        assertCell(9, 0, 482908L);
        assertCell(9, 8, 1583172L);
        assertCell(10, 0, 1062397L);
        assertCell(10, 8, 3482978L);
        assertCell(11, 0, 2337273L);
        assertCell(11, 8, 7662551L);
    }

    @Test
    void neutralKnobsCostAFlatHundredEverywhere() {
        // The formula property behind the pre-A79.1 flat ladder:
        // with base 100 and every growth knob neutral, every grade
        // of every realm costs exactly 100 points.
        for (int realm = 0; realm < CultivationXpCurve.TOTAL_REALMS; realm++) {
            for (int grade = 0; grade < CultivationXpCurve.GRADES_PER_REALM;
                    grade++) {
                assertEquals(100L, CultivationXpCurve.xpForGrade(realm, grade,
                                100.0D, 1.0D, 0.0D, 1.0D),
                        "neutral knobs must cost 100 at (" + realm + "," + grade + ")");
            }
        }
    }

    @Test
    void growthSampleMatchesTheOwnersFormula() {
        assertEquals(100L, cost(0, 0), "realm 1 grade 1 is the base");
        assertEquals(125L, cost(0, 1), "grade 2 = 100 x 1.25");
        assertEquals(596L, cost(0, 8), "grade 9 = 100 x 1.25^8 = 596.046");
        assertEquals(150L, cost(1, 0), "realm 2 grade 1 = 100 x 1.5");
        assertEquals(1483L, cost(5, 3),
                "realm 6 grade 4 = 100 x 1.5^5 x 1.25^3 = 1483.154");
        assertEquals(15276L, cost(8, 8),
                "mortal cap: 100 x 1.5^8 x 1.25^8 = 15276.019");
    }

    @Test
    void divineJumpAppliesFromRealmNineOnwards() {
        // The jump multiplies the raw product before rounding: realm
        // 10 = 100 x 4 x 1.5^9 = 15377.344 -> 15377, the same realm
        // without it = 100 x 1.5^9 = 3844.336 -> 3844.
        assertEquals(2563L, cost(8, 0),
                "the last mortal realm must ignore divineJump (100 x 1.5^8)");
        assertEquals(3844L, CultivationXpCurve.xpForGrade(9, 0, BASE,
                        REALM_MULTIPLIER, GRADE_STEP, 1.0D),
                "the divine realm without the jump must cost 100 x 1.5^9");
        assertEquals(15377L, cost(9, 0),
                "realm 10 (index 9) = 100 x 4 x 1.5^9 = 15377.344");
    }

    @Test
    void indicesClampToTheLadderDomain() {
        assertEquals(100L, cost(-5, -7), "a negative realm/grade reads the floor");
        assertEquals(206226L, cost(99, 99),
                "an out-of-range realm/grade reads the ceiling (11,8)");
        assertEquals(cost(11, 8), cost(99, 99),
                "past-the-top indices must clamp, not grow");
        assertEquals(cost(0, 0), cost(-5, -7),
                "below-the-bottom indices must clamp, not wrap");
    }

    @Test
    void costNeverDropsBelowOnePoint() {
        assertEquals(1L, CultivationXpCurve.xpForGrade(0, 0, 0.01D, 1.0D,
                        0.0D, 1.0D), "a sub-point cost rounds up to the 1-point floor");
        assertEquals(1L, CultivationXpCurve.xpForGrade(11, 8, 0.4D, 0.1D,
                        0.0D, 1.0D), "the floor holds anywhere in the domain");
    }

    @Test
    void purityDiscountDividesAndNeverHitsZero() {
        double flat = 100.0D;
        double neutral = CultivationXpCurve.discountedXpForGrade(0, 0, 0.0D,
                0.1D, flat, 1.0D, 0.0D, 1.0D);
        assertEquals(100L, neutral, "zero purity must divide by exactly 1");
        assertEquals(100L, CultivationXpCurve.discountedXpForGrade(0, 0, -10.0D,
                        0.1D, flat, 1.0D, 0.0D, 1.0D),
                "a negative purity stat clamps to zero - no discount, no boost");
        assertEquals(17L, CultivationXpCurve.discountedXpForGrade(0, 0, 50.0D,
                        0.1D, flat, 1.0D, 0.0D, 1.0D),
                "50 purity at 0.1 scale divides 100 by 6 = 16.67 -> 17");
        assertEquals(9L, CultivationXpCurve.discountedXpForGrade(0, 0, 1000.0D,
                        0.01D, flat, 1.0D, 0.0D, 1.0D),
                "1000 purity at 0.01 scale divides 100 by 11 = 9.09 -> 9");
        assertEquals(1L, CultivationXpCurve.discountedXpForGrade(0, 0, 1.0E9D,
                        1.0D, flat, 1.0D, 0.0D, 1.0D),
                "the discount floors at 1 point, like the raw curve");
    }

    @Test
    void discountComposesWithTheDivineJump() {
        // Realm 10 at the 4x jump costs 15377 raw; 99 purity at
        // 0.01 scale divides that by 1.99, so the divine premium and
        // the discount compose exactly once each.
        long discounted = CultivationXpCurve.discountedXpForGrade(9, 0, 99.0D,
                0.01D, BASE, REALM_MULTIPLIER, GRADE_STEP, DIVINE_JUMP);
        assertEquals(7727L, discounted, "15377 / 1.99 = 7727.136 -> 7727");
        assertTrue(discounted < cost(9, 0),
                "a purity discount must never raise the cost");
    }
}
