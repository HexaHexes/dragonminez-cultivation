package org.bitwisemadness.dragonminezcultivation.spirit;

/**
 * The pure curve arithmetic behind canon A51: how a ley site's energy
 * quantity and energy purity scale the spirit herb attempts per chunk and
 * the spirit beast promotion chance. No Minecraft and no Sky's Ley Lines
 * types - the unit suite grades this with mock readings, and the forge
 * callers only fetch the config knobs and the site sample.
 */
public final class SpiritSpawnMath {

    /**
     * The two curve knobs both rates share.
     *
     * @param quantityExponent the exponent the quantity (0..1) is raised to
     * @param purityScale the bonus at full purity, on top of 1.0
     */
    public record Curves(double quantityExponent, double purityScale) {
    }

    /**
     * One site's resolved multipliers: the quantity gate (0 when the field
     * is dead, so ley-free ground spawns nothing) times the purity bonus
     * (never below 1.0 on a readable site - purity enriches, never taxes).
     *
     * @param quantity the quantity multiplier
     * @param purity the purity multiplier
     */
    public record Factors(double quantity, double purity) {

        /** The factors of a ley-free site: no spirit spawns at all. */
        public static final Factors DEAD = new Factors(0.0D, 0.0D);

        /** The factors the stock fallback ships: the un-scaled base rates. */
        public static final Factors STOCK = new Factors(1.0D, 1.0D);
    }

    private SpiritSpawnMath() {
    }

    /**
     * Resolves one site's factors: an unreadable ley read (mod absent or
     * {@code ley.enabled=false}) answers the stock rates or the dead site
     * per the fallback knob; a readable site runs the curves, so an
     * off-line spot floors at exactly zero.
     *
     * @param leyReadable whether the field could be read at all
     * @param quantity the raw quantity reading (0 off-line, 1 at a nexus)
     * @param purity the raw purity reading in [0,1]
     * @param stockFallback what an unreadable read resolves to
     * @param curves the configured curves
     * @return the factors the base rates scale by
     */
    public static Factors factors(boolean leyReadable, double quantity,
                                  double purity, boolean stockFallback,
                                  Curves curves) {
        if (!leyReadable) {
            return stockFallback ? Factors.STOCK : Factors.DEAD;
        }
        return new Factors(quantityFactor(quantity, curves.quantityExponent()),
                purityFactor(purity, curves.purityScale()));
    }

    /**
     * The herb attempts one chunk makes: the base rate scaled by both
     * curves, with the fractional expectation realized by the caller's
     * roll so a partial count still plants over time.
     *
     * @param baseAttempts the configured attempts at full quantity
     * @param factors the site's resolved multipliers
     * @param fractionRoll a [0,1) roll deciding the fractional attempt
     * @return the attempts this chunk makes (never negative)
     */
    public static int attempts(double baseAttempts, Factors factors,
                               double fractionRoll) {
        double expected = baseAttempts * factors.quantity() * factors.purity();
        if (!(expected > 0.0D) || !Double.isFinite(expected)) {
            return 0;
        }
        int whole = (int) Math.floor(expected);
        double fraction = expected - whole;
        return fractionRoll >= 0.0D && fractionRoll < fraction
                ? whole + 1 : whole;
    }

    /**
     * The promotion chance for one natural spawn: the base chance scaled
     * by both curves and clamped into [0,1].
     *
     * @param baseChance the configured chance at full quantity
     * @param factors the site's resolved multipliers
     * @return the chance in [0,1] (0 when nothing may spawn)
     */
    public static double beastChance(double baseChance, Factors factors) {
        if (!(baseChance > 0.0D)) {
            return 0.0D;
        }
        double chance = baseChance * factors.quantity() * factors.purity();
        if (!(chance > 0.0D)) {
            return 0.0D;
        }
        return Math.min(chance, 1.0D);
    }

    /**
     * @param quantity the raw quantity reading
     * @param exponent the configured curve exponent
     * @return quantity^exponent in [0,1] (0 off-line, never NaN)
     */
    private static double quantityFactor(double quantity, double exponent) {
        double value = clamp01(quantity);
        if (!(value > 0.0D)) {
            return 0.0D;
        }
        return Math.pow(value, Math.max(0.0D, exponent));
    }

    /**
     * @param purity the raw purity reading
     * @param scale the configured bonus at full purity
     * @return the purity multiplier, >= 1.0
     */
    private static double purityFactor(double purity, double scale) {
        return 1.0D + Math.max(0.0D, scale) * clamp01(purity);
    }

    /**
     * @param value the raw reading
     * @return the value clamped into [0,1] (NaN floors at 0)
     */
    private static double clamp01(double value) {
        if (!(value > 0.0D)) {
            return 0.0D;
        }
        return Math.min(value, 1.0D);
    }
}
