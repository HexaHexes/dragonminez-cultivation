package org.bitwisemadness.dragonminezcultivation.realm;

/**
 * The per-grade per-realm experience curve (canon A79, the owner's
 * snippet adapted to our ladder): how many grade points - meridians -
 * fill one grade of one realm.
 *
 * <p>The owner's formula, verbatim in shape:
 * {@code baseXp x (divineJump when the realm is divine) x
 * realmMultiplier^realm x (1 + gradeStep)^grade}, rounded to whole
 * points and never below 1; the discounted variant divides that cost
 * by {@code 1 + purityStat x purityScale} (a negative stat reads as
 * zero). The five parameters arrive from the {@code xpCurve} server
 * config at the call site - this class holds no config and no
 * Minecraft types, exactly like {@link GradeSteps}, so the unit
 * suite grades the formula directly.</p>
 *
 * <p>The domain is the shipped ladder (cited in A79's research): 12
 * realms per path - 9 mortal + 3 divine, canon A20.3, the ladder's
 * indices 9-11 flagged {@code divine} in {@link RealmLadderTables} -
 * and 9 grades per realm (canon A23, {@link Tier#DEFAULT_LAYERS}).
 * Both indices clamp to that domain the way the owner's snippet
 * does, so an out-of-range realm or grade reads the band's edge
 * instead of exploding; a datapack ladder that grows past 9 layers
 * or 12 tiers therefore repeats the edge grade's cost (flagged for
 * the owner).</p>
 */
public final class CultivationXpCurve {

    /** Mortal realms per path (ladder indices 0-8). */
    public static final int MORTAL_REALMS = 9;

    /** Divine realms per path (ladder indices 9-11). */
    public static final int DIVINE_REALMS = 3;

    /** Realms per path: mortal + divine (the ladder's tier count). */
    public static final int TOTAL_REALMS = MORTAL_REALMS + DIVINE_REALMS;

    /** Grades per realm (the ladder's default layers per tier). */
    public static final int GRADES_PER_REALM = 9;

    private CultivationXpCurve() {
    }

    /**
     * The points one grade of one realm costs before any purity
     * discount - the owner's {@code xpForGrade}, adapted only in
     * that the clamps are plain Java ({@code Mth.clamp} needs no
     * Minecraft import to reproduce: min of max of value and floor).
     *
     * @param realmIndex the zero-based realm, clamped to 0..11
     * @param gradeIndex the zero-based grade inside the realm,
     *     clamped to 0..8
     * @param baseXp the points the first mortal grade costs
     * @param realmMultiplier the growth factor per realm climbed
     * @param gradeStep the growth per grade ({@code 1 + step} per grade)
     * @param divineJump the multiplier applied to the divine band
     *     (realms 9-11); 1.0 = no premium
     * @return the whole points, never below 1
     */
    public static long xpForGrade(int realmIndex, int gradeIndex,
                                  double baseXp, double realmMultiplier,
                                  double gradeStep, double divineJump) {
        int r = clamp(realmIndex, 0, TOTAL_REALMS - 1);
        int g = clamp(gradeIndex, 0, GRADES_PER_REALM - 1);
        double domainMult = r >= MORTAL_REALMS ? divineJump : 1.0D;
        double raw = baseXp * domainMult * Math.pow(realmMultiplier, r)
                * Math.pow(1.0D + gradeStep, g);
        return Math.max(1L, Math.round(raw));
    }

    /**
     * The same cost after the holder's purity discount (canon A79):
     * divided by {@code 1 + purityStat x purityScale}, rounded, and
     * never below 1 - a purity stat at or below zero divides by
     * exactly 1, so a path without a purity stat (spiritual) pays
     * the undiscounted cost.
     *
     * @param realmIndex the zero-based realm, clamped to 0..11
     * @param gradeIndex the zero-based grade, clamped to 0..8
     * @param purityStat the holder's purity stat for this path
     * @param purityScale the configured discount scale
     * @param baseXp the points the first mortal grade costs
     * @param realmMultiplier the growth factor per realm climbed
     * @param gradeStep the growth per grade
     * @param divineJump the divine-band multiplier
     * @return the whole points, never below 1
     */
    public static long discountedXpForGrade(int realmIndex, int gradeIndex,
                                            double purityStat, double purityScale,
                                            double baseXp, double realmMultiplier,
                                            double gradeStep, double divineJump) {
        long base = xpForGrade(realmIndex, gradeIndex, baseXp, realmMultiplier,
                gradeStep, divineJump);
        double divisor = 1.0D + Math.max(0.0D, purityStat) * purityScale;
        return Math.max(1L, Math.round(base / divisor));
    }

    /**
     * The XP before a grade on one realm - the sum of every lower
     * grade's cost (canon A77.4): the cumulative threshold the fill
     * side derives grades from and the spend side steps down through.
     *
     * @param realmIndex the zero-based realm, clamped to 0..11
     * @param gradeIndex the zero-based grade the sum stops below
     *     (clamped to 0..9)
     * @param baseXp the points the first mortal grade costs
     * @param realmMultiplier the growth factor per realm climbed
     * @param gradeStep the growth per grade
     * @param divineJump the divine-band multiplier
     * @return the whole XP below that grade
     */
    public static double cumulativeXp(int realmIndex, int gradeIndex,
                                      double baseXp, double realmMultiplier,
                                      double gradeStep, double divineJump) {
        int stop = clamp(gradeIndex, 0, GRADES_PER_REALM);
        double total = 0.0D;
        for (int grade = 0; grade < stop; grade++) {
            total += xpForGrade(realmIndex, grade, baseXp, realmMultiplier,
                    gradeStep, divineJump);
        }
        return total;
    }

    /**
     * The owner's {@code Mth.clamp} in plain Java - this class must
     * load without Minecraft so the unit suite can grade it.
     *
     * @param value the value to clamp
     * @param min the floor
     * @param max the ceiling
     * @return the value inside {@code [min, max]}
     */
    private static int clamp(int value, int min, int max) {
        return Math.min(Math.max(value, min), max);
    }
}
