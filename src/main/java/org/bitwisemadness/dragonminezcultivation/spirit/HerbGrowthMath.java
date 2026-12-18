package org.bitwisemadness.dragonminezcultivation.spirit;

/**
 * The pure growth-throttle curve (canon A54.1 + A97): how many
 * eligible growth attempts a stamped spirit herb swallows before
 * vanilla gets one, as a monotonic function of its realm - the higher
 * it is, the longer the plant takes to mature. A97 removed the grade
 * dimension: the old grade factor is folded into the curve at its
 * MEAN ({@code 1 + perGrade x 4} over grades 1-9), so the summed cost
 * of a realm across all nine grades it used to span is exactly the
 * nine the realm-only curve charges - pacing parity by construction
 * (the identity is pinned by {@code HerbGrowthMathTest}). No Minecraft
 * types: the unit suite grades this directly, and the block entity
 * only fetches the knobs.
 */
public final class HerbGrowthMath {

    /**
     * The interval ceiling: absurd knob combinations and corrupt stamps
     * still resolve to a finite attempt count (ten million growth
     * opportunities is throttle enough for any horizon).
     */
    public static final double MAX_INTERVAL = 1.0E7D;

    /**
     * The retired grade dimension's mean spread (A97's fold): grades
     * 1..9 place {@code grade - 1} at 0..8, whose mean is 4 - so the
     * mean grade factor over the band is {@code 1 + perGrade x 4}
     * (x2.0 at the shipped 0.25). Exact identity for any knob set:
     * {@code sum over g of intervalOld(r, g) == 9 x intervalNew(r)}
     * (up to float associativity).
     */
    public static final double MEAN_GRADE_SPREAD = 4.0D;

    /**
     * The three curve knobs the config ships.
     *
     * @param baseInterval attempts per age step at realm 1
     *     (1.0 = the stock crop speed at the floor)
     * @param perRealm extra attempts multiplier per realm above 1
     * @param perGrade the old per-grade multiplier, now folded at the
     *     band's mean ({@link #MEAN_GRADE_SPREAD}) as a constant - the
     *     key keeps its name and default (FLAG), its grade axis is gone
     */
    public record Curves(double baseInterval, double perRealm, double perGrade) {
    }

    private HerbGrowthMath() {
    }

    /**
     * The realm growth interval at full precision: {@code base x (1 +
     * perRealm x (realm - 1)) x (1 + perGrade x MEAN_GRADE_SPREAD)},
     * floored at one attempt and capped at {@link #MAX_INTERVAL} before
     * the rounding {@link #interval} applies. Exposed so the parity
     * suite can assert the exact mean-fold identity against the old
     * grade-spanned curve.
     *
     * @param realm the stamped realm (1-based)
     * @param curves the configured curve
     * @return the interval value before rounding
     */
    public static double intervalValue(int realm, Curves curves) {
        double base = Math.max(1.0D, curves.baseInterval());
        double realmFactor = 1.0D
                + Math.max(0.0D, curves.perRealm()) * (Math.max(1, realm) - 1.0D);
        double gradeFactor = 1.0D
                + Math.max(0.0D, curves.perGrade()) * MEAN_GRADE_SPREAD;
        double value = base * realmFactor * gradeFactor;
        return Double.isFinite(value) ? Math.min(Math.max(value, 1.0D), MAX_INTERVAL)
                : MAX_INTERVAL;
    }

    /**
     * The realm growth interval: the mean-folded curve rounded into a
     * whole attempt count, floored at one attempt and capped at
     * {@link #MAX_INTERVAL}. Monotonic non-decreasing in the realm for
     * any non-negative knob set; realms below 1 read as 1 so a corrupt
     * stamp can never earn a faster-than-stock plant.
     *
     * @param realm the stamped realm (1-based)
     * @param curves the configured curve
     * @return how many eligible growth attempts one age step costs
     */
    public static int interval(int realm, Curves curves) {
        return (int) Math.round(intervalValue(realm, curves));
    }
}
