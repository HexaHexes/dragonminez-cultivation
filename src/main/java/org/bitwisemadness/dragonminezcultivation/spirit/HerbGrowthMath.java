package org.bitwisemadness.dragonminezcultivation.spirit;

/**
 * The pure growth-throttle curve (canon A54.1): how many eligible growth
 * attempts a stamped spirit herb swallows before vanilla gets one, as a
 * monotonic function of its realm and grade - the higher both are, the
 * longer the plant takes to mature. No Minecraft types: the unit suite
 * grades this directly, and the block entity only fetches the knobs.
 */
public final class HerbGrowthMath {

    /**
     * The interval ceiling: absurd knob combinations and corrupt stamps
     * still resolve to a finite attempt count (ten million growth
     * opportunities is throttle enough for any horizon).
     */
    public static final double MAX_INTERVAL = 1.0E7D;

    /**
     * The three curve knobs the config ships.
     *
     * @param baseInterval attempts per age step at realm 1 / grade 1
     *     (1.0 = the stock crop speed at the floor)
     * @param perRealm extra attempts multiplier per realm above 1
     * @param perGrade extra attempts multiplier per grade above 1
     */
    public record Curves(double baseInterval, double perRealm, double perGrade) {
    }

    private HerbGrowthMath() {
    }

    /**
     * The realm-and-grade growth interval: {@code base x (1 + perRealm x
     * (realm - 1)) x (1 + perGrade x (grade - 1))}, floored at one
     * attempt and capped at {@link #MAX_INTERVAL}. Monotonic non-
     * decreasing in both axes for any non-negative knob set; realms and
     * grades below 1 read as 1 so a corrupt stamp can never earn a
     * faster-than-stock plant.
     *
     * @param realm the stamped realm (1-based)
     * @param grade the stamped grade (1-9)
     * @param curves the configured curve
     * @return how many eligible growth attempts one age step costs
     */
    public static int interval(int realm, int grade, Curves curves) {
        double base = Math.max(1.0D, curves.baseInterval());
        double realmFactor = 1.0D
                + Math.max(0.0D, curves.perRealm()) * (Math.max(1, realm) - 1.0D);
        double gradeFactor = 1.0D
                + Math.max(0.0D, curves.perGrade()) * (Math.max(1, grade) - 1.0D);
        double value = base * realmFactor * gradeFactor;
        if (!Double.isFinite(value)) {
            return (int) MAX_INTERVAL;
        }
        return (int) Math.round(Math.min(Math.max(value, 1.0D), MAX_INTERVAL));
    }
}
