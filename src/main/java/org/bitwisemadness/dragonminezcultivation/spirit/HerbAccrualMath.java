package org.bitwisemadness.dragonminezcultivation.spirit;

/**
 * The pure ley-accrual arithmetic (canon A54.2 + A97.1): the ladder
 * steps one accrual read buys from a site's energy quantity and energy
 * purity, and the realm rung those steps climb toward the ladder's
 * ceiling. A97 removed the grade dimension: the walk is REALM-ONLY
 * over nine rungs per realm ({@code realm = rung / 9 + 1}) - the exact
 * shape the old joint realm/grade ladder walked, so reaching a given
 * realm takes as long as it always did (A97.1's pacing constraint,
 * pinned by the old-vs-new step sweep in {@code HerbAccrualMathTest}).
 * Canon A103.1 then shortened the ladder itself: it is the MORTAL
 * band - nine realms x nine rungs = 81 rungs total - so the decode
 * ({@link #startLadder}/{@link #ladderAt}) kept for wild starts and
 * drops resolves only mortal positions: it still answers a full
 * realm+grade position, whose rung seeds the carrier's walk, and
 * divine realms are unreachable by construction ({@link
 * #MORTAL_REALM_CAP} clamps every cap a caller passes).
 * No Minecraft and no Sky's Ley Lines types - the unit suite grades
 * this with mock readings, and the block entity only fetches the
 * knobs and the site sample.
 */
public final class HerbAccrualMath {

    /**
     * The realm ceiling when no energy ladder has loaded yet: the
     * mortal band (canon A103.1 - the herb ladder is nine realms by
     * construction). A loaded ladder's own tier count wins, clamped
     * into {@link #MORTAL_REALM_CAP} by every walk entry point.
     */
    public static final int FALLBACK_REALM_CAP = 9;

    /**
     * The rungs one realm costs on the realm-only walk (canon A23's
     * nine grades per realm, A97.1's parity key): nine rungs fill a
     * realm before the realm steps up - numerically the old grade
     * band's width, which is what keeps the pacing identical.
     */
    public static final int RUNGS_PER_REALM = 9;

    /**
     * The mortal band's realm ceiling (canon A103 + A103.1): the herb
     * accrual ladder is 9 realms x 9 rungs = 81 rungs TOTAL by
     * construction - divine realms 10-12 are unreachable for these
     * families, so every realmCap a caller passes clamps to this.
     * The ruling's "no clamp needed" reading: the LADDER itself is
     * mortal-only (one seam here), not a runtime clamp on top of a
     * 107-rung walk.
     */
    public static final int MORTAL_REALM_CAP = 9;

    /**
     * @param realmCap the caller's cap (any ladder's tier count)
     * @return the cap clamped into the mortal band - the single seam
     *     that makes this ladder 81 rungs by construction
     */
    private static int mortalCap(int realmCap) {
        return Math.min(Math.max(1, realmCap), MORTAL_REALM_CAP);
    }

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
     * One rung of the ladder as the 81-rung mortal DECODE resolves it
     * (A97 kept this decode for wild starts and drops; A103.1 capped
     * it at the mortal band): the realm
     * stage plus the grade half the old joint walk used - the accrual
     * walk itself is realm-only now, and the grade half never reaches
     * an item stamp.
     *
     * @param realm the energy-ladder realm, 1-based
     * @param grade the decoded grade, 1-9 (offset/stamp input only)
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
     * One rung of the realm-only walk (canon A97.1): the rung climbs
     * by one and nine rungs fill a realm before the realm steps up -
     * the exact positions the old joint realm/grade ladder visited,
     * with the grade output dropped. A rung already at the ceiling
     * answers itself, so the caller can stop banking; every other
     * answer is one rung higher, so accrual is monotonic and capped.
     *
     * @param rung the zero-based rung counted from the floor position (1, 1)
     * @param realmCap the highest realm the ladder allows
     * @return the next rung, or the current one when capped
     */
    public static int step(int rung, int realmCap) {
        int ceiling = rungCeiling(mortalCap(realmCap), RUNGS_PER_REALM);
        return Math.min(Math.max(0, rung) + 1, ceiling);
    }

    /**
     * Decodes a rung to its realm: {@code rung / 9 + 1}, clamped into
     * the ladder - the realm half of {@link #ladderAt}'s decode,
     * kept as the walk's realm read (A97: the grade output is dropped,
     * the nine-rungs-per-realm walk is not).
     *
     * @param rung the zero-based rung counted from the floor position (1, 1)
     * @param realmCap the highest realm the ladder allows
     * @return the rung's realm stage, never past the cap
     */
    public static int realmAt(int rung, int realmCap) {
        int ceiling = mortalCap(realmCap);
        int clamped = Math.min(Math.max(0, rung),
                rungCeiling(ceiling, RUNGS_PER_REALM));
        return clamped / RUNGS_PER_REALM + 1;
    }

    /**
     * The rung a stamped realm+grade position sits at - the exact
     * inverse of the joint ladder's decode, kept so a stamp (commands
     * mirror grade onto realm; wild starts carry {@link #ladderAt}'s
     * grade half) lands on the same rung the old joint state named
     * (A97: the grade half is read for the offset only and never
     * leaves this class).
     *
     * @param realm the stamped 1-based realm
     * @param grade the grade half of the stamp (1-9), offset use only
     * @param realmCap the highest realm the ladder allows
     * @return the rung the carrier starts at, clamped into the ladder
     */
    public static int rungOf(int realm, int grade, int realmCap) {
        int ceiling = mortalCap(realmCap);
        int clampedRealm = Math.min(Math.max(1, realm), ceiling);
        int clampedGrade = Math.min(Math.max(1, grade), RUNGS_PER_REALM);
        return Math.min((clampedRealm - 1) * RUNGS_PER_REALM
                + (clampedGrade - 1), rungCeiling(ceiling, RUNGS_PER_REALM));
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
        int realmCeiling = mortalCap(realmCap);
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
     * grades first (gradeCap rungs per realm), the exact mirror of the
     * old joint walk - kept intact (A97) so wild starts and drops
     * resolve the same position they always did; {@link #realmAt} is
     * the realm-only read of the same decode. Out-of-range rungs clamp
     * into the ladder, so a corrupt index can never answer a position
     * past the cap.
     *
     * @param rung the zero-based rung counted from (1,1)
     * @param realmCap the highest realm the ladder allows
     * @param gradeCap the highest grade the ladder allows
     * @return the rung's ladder position
     */
    public static Ladder ladderAt(int rung, int realmCap, int gradeCap) {
        int realmCeiling = mortalCap(realmCap);
        int gradeCeiling = Math.max(1, gradeCap);
        int clamped = Math.min(Math.max(0, rung),
                rungCeiling(realmCeiling, gradeCeiling));
        return new Ladder(clamped / gradeCeiling + 1, clamped % gradeCeiling + 1);
    }

    /**
     * @param realmCap the highest realm the ladder allows
     * @return how many rungs separate the floor from the ceiling rung
     *     on the nine-rungs-per-realm walk
     */
    public static int rungCeiling(int realmCap) {
        return rungCeiling(mortalCap(realmCap), RUNGS_PER_REALM);
    }

    /**
     * @param realmCap the highest realm the ladder allows
     * @param gradeCap the highest grade the ladder allows (the decode's width)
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
