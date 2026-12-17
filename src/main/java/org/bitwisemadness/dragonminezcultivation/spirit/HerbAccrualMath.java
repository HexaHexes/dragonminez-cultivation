package org.bitwisemadness.dragonminezcultivation.spirit;

/**
 * The pure ley-accrual arithmetic (canon A54.2): the ladder steps one
 * accrual read buys from a site's energy quantity and energy purity, and
 * the joint realm/grade rung those steps climb toward the ladder's
 * ceiling. No Minecraft and no Sky's Ley Lines types - the unit suite
 * grades this with mock readings, and the block entity only fetches the
 * knobs and the site sample.
 */
public final class HerbAccrualMath {

    /**
     * The realm ceiling when no energy ladder has loaded yet: canon A20's
     * twelve realms (9 mortal + 3 divine). A loaded ladder's own tier
     * count wins, so a pack that resizes the ladder resizes the cap.
     */
    public static final int FALLBACK_REALM_CAP = 12;

    /**
     * The three accrual knobs the config ships.
     *
     * @param baseRate steps per accrual tick at quantity 1 / purity 0
     *     (0 disables accrual)
     * @param quantityExponent the curve the site's quantity (0..1) is
     *     raised to before it gates the rate
     * @param purityScale the bonus at full purity, on top of 1.0
     */
    public record Curves(double baseRate, double quantityExponent,
                         double purityScale) {
    }

    /**
     * One rung of the joint ladder.
     *
     * @param realm the energy-ladder realm, 1-based
     * @param grade the grade, 1-9
     */
    public record Ladder(int realm, int grade) {
    }

    private HerbAccrualMath() {
    }

    /**
     * The steps one accrual tick buys at this site: base rate times the
     * quantity curve times the purity bonus. An off-line quantity (0)
     * buys nothing, zero purity never taxes the rate, and a dead or
     * non-finite reading floors at zero steps - so ley off or Sky absent
     * can only ever mean "no accrual".
     *
     * @param quantity the raw quantity reading (0 off-line, 1 at a nexus)
     * @param purity the raw purity reading in [0,1]
     * @param curves the configured curves
     * @return the steps this read banks (never negative, never NaN)
     */
    public static double rate(double quantity, double purity, Curves curves) {
        double base = Math.max(0.0D, curves.baseRate());
        if (!(base > 0.0D)) {
            return 0.0D;
        }
        double quantityTerm = clamp01(quantity);
        if (!(quantityTerm > 0.0D)) {
            return 0.0D;
        }
        double exponent = Math.max(0.0D, curves.quantityExponent());
        double purityTerm = 1.0D
                + Math.max(0.0D, curves.purityScale()) * clamp01(purity);
        double rate = Math.pow(quantityTerm, exponent) * purityTerm * base;
        return rate > 0.0D && Double.isFinite(rate) ? rate : 0.0D;
    }

    /**
     * The next rung of the joint ladder (canon A54.2's step order, the
     * flagged choice): grades fill first - grade + 1 within the current
     * realm - and only a full realm steps the realm up and restarts the
     * grade at 1. A carrier already at both ceilings answers its own
     * rung, so the caller can stop banking; every other answer is one
     * rung higher, so accrual is monotonic and capped.
     *
     * @param realm the current realm
     * @param grade the current grade
     * @param realmCap the highest realm the ladder allows
     * @param gradeCap the highest grade the ladder allows
     * @return the next rung, or the current one when capped
     */
    public static Ladder step(int realm, int grade, int realmCap, int gradeCap) {
        int realmCeiling = Math.max(1, realmCap);
        int gradeCeiling = Math.max(1, gradeCap);
        int currentRealm = Math.min(Math.max(1, realm), realmCeiling);
        int currentGrade = Math.min(Math.max(1, grade), gradeCeiling);
        if (currentGrade < gradeCeiling) {
            return new Ladder(currentRealm, currentGrade + 1);
        }
        if (currentRealm < realmCeiling) {
            return new Ladder(currentRealm + 1, 1);
        }
        return new Ladder(currentRealm, currentGrade);
    }

    /**
     * The wild-start ladder (canon A54.5): the inverse of the accrual
     * shape - a site's quantity and purity map onto a fraction of the
     * whole ladder, and that rung decodes to the starting realm/grade.
     * Fraction = {@code quantity^exponent x (1 + purityScale x purity) /
     * (1 + purityScale)}, so a dead field starts at the floor (1,1) and
     * a full-strength pure nexus starts at the ceiling; the mapping is
     * monotonic in both readings. The base-rate knob deliberately does
     * NOT participate: it is a per-read RATE, not a shape (flagged).
     *
     * @param quantity the raw quantity reading (0 off-line, 1 at a nexus)
     * @param purity the raw purity reading in [0,1]
     * @param curves the configured accrual curves (shape knobs only)
     * @param realmCap the highest realm the ladder allows
     * @param gradeCap the highest grade the ladder allows
     * @return the starting rung, never below (1,1) nor above the cap
     */
    public static Ladder startLadder(double quantity, double purity, Curves curves,
                                     int realmCap, int gradeCap) {
        int realmCeiling = Math.max(1, realmCap);
        int gradeCeiling = Math.max(1, gradeCap);
        double scale = Math.max(0.0D, curves.purityScale());
        double exponent = Math.max(0.0D, curves.quantityExponent());
        double strength = Math.pow(clamp01(quantity), exponent)
                * (1.0D + scale * clamp01(purity)) / (1.0D + scale);
        if (!(strength > 0.0D) || !Double.isFinite(strength)) {
            return new Ladder(1, 1);
        }
        int rung = (int) Math.round(
                Math.min(strength, 1.0D) * rungCeiling(realmCeiling, gradeCeiling));
        return ladderAt(rung, realmCeiling, gradeCeiling);
    }

    /**
     * Decodes a ladder rung back into its realm and grade: rungs fill
     * grades first (gradeCap rungs per realm), the exact mirror of
     * {@link #step}. Out-of-range rungs clamp into the ladder, so a
     * corrupt index can never answer a position past the cap.
     *
     * @param rung the zero-based rung counted from (1,1)
     * @param realmCap the highest realm the ladder allows
     * @param gradeCap the highest grade the ladder allows
     * @return the rung's ladder position
     */
    public static Ladder ladderAt(int rung, int realmCap, int gradeCap) {
        int realmCeiling = Math.max(1, realmCap);
        int gradeCeiling = Math.max(1, gradeCap);
        int clamped = Math.min(Math.max(0, rung),
                rungCeiling(realmCeiling, gradeCeiling));
        return new Ladder(clamped / gradeCeiling + 1, clamped % gradeCeiling + 1);
    }

    /**
     * @param realmCap the highest realm the ladder allows
     * @param gradeCap the highest grade the ladder allows
     * @return how many steps separate (1,1) from the ceiling rung
     */
    private static int rungCeiling(int realmCap, int gradeCap) {
        return (realmCap - 1) * gradeCap + (gradeCap - 1);
    }

    /**
     * @param value the raw reading
     * @return the value clamped into {@code [0,1]} (NaN floors at 0)
     */
    private static double clamp01(double value) {
        if (!(value > 0.0D)) {
            return 0.0D;
        }
        return Math.min(value, 1.0D);
    }
}
