package org.bitwisemadness.dragonminezcultivation.ley;

/**
 * The ley economy's pure arithmetic (the ley spec's model): purity from a
 * local field reading, the purity-scaled rate, the pool draw clamps and the
 * raw-to-progress conversion. No Minecraft or Sky's Ley Lines types - the
 * unit suite grades this directly with fake readings.
 *
 * <p>Both site terms stay neutral off-line by construction: a reading with
 * no gathered energy answers purity 0 (rate 1, draw 0), so a plain sit is
 * exactly what it was before the ley layer existed.</p>
 */
public final class LeyMath {

    /**
     * The denominator floor of the purity ratio - a reading with no energy
     * at all divides by this instead of zero, so an off-line sit reads
     * purity 0 rather than NaN.
     */
    static final double EPSILON = 1.0E-9D;

    /**
     * What a cycle's draw becomes once the payout's fate is known: the
     * settlement the interop seam owes the pool (the ley spec's refund
     * rule). Nothing drawn means nothing owed, a landed payout owes the
     * spend, and a refused payout owes the reservation back to raw.
     */
    enum Settlement {
        /** No draw, no reservation: no ledger work at all. */
        NONE,
        /** The payout landed: the reservation is spent. */
        SPEND,
        /** The payout refused: the reservation goes back to raw. */
        RETURN
    }

    private LeyMath() {
    }

    /**
     * The gathered share of the local field: how much of the strength at
     * this spot comes from the reachable nexus rather than from a passing
     * line. A nexus-fed spot at equal strength is purer than a line-fed one
     * (the spec's ruling), the ratio is clamped to {@code [0,1]}, and an
     * off-line reading (nothing gathered) is exactly 0.
     *
     * @param naturalStrength the spot's total natural strength (0 off-line,
     *     1 at a nexus centre; both terms are already vertical-scaled)
     * @param nexusStrength the share of that strength gathered locally
     * @return the purity in {@code [0,1]} (0 for a dead reading)
     */
    public static double purity(double naturalStrength, double nexusStrength) {
        double ratio = nexusStrength / Math.max(naturalStrength, EPSILON);
        if (!(ratio > 0.0D)) {
            // Covers negatives and a NaN reading: never impure, never NaN.
            return 0.0D;
        }
        return Math.min(ratio, 1.0D);
    }

    /**
     * The improvement/recovery rate a purity buys: {@code 1 + scale x
     * purity}. Off-line (purity 0) or a disabled scale (0) answers exactly
     * 1.0, so the neutral site never moves the yield.
     *
     * @param purity the spot's purity (clamped into {@code [0,1]})
     * @param purityScale the configured bonus at full purity (floored at 0)
     * @return the rate multiplier, {@code >= 1.0}
     */
    public static double rate(double purity, double purityScale) {
        return 1.0D + Math.max(0.0D, purityScale) * clamp01(purity);
    }

    /**
     * The raw energy one draw may take: the requested amount scaled by
     * the site's energy amount - the spot's natural field strength while
     * no presence source has moved it, 0 off-line - clamped to what the
     * pool still holds: an empty pool, a dead supply or a disabled knob
     * all answer 0, and an over-draw takes exactly the pool's remainder.
     *
     * @param requested the configured amount per draw
     * @param amount the site's energy amount (0 when nothing supplies it)
     * @param poolRemaining the reachable pool's remaining raw energy
     * @return the raw amount this draw may debit (never negative)
     */
    public static double draw(double requested, double amount,
                              double poolRemaining) {
        if (!(requested > 0.0D) || !(amount > 0.0D)
                || !(poolRemaining > 0.0D)) {
            return 0.0D;
        }
        return Math.min(poolRemaining, requested * amount);
    }

    /**
     * The cultivation progress the drawn energy buys: raw drawn energy
     * converted at the configured rate. No draw buys no progress.
     *
     * @param drawn the raw energy actually debited from the pool
     * @param conversion the configured progress per raw unit (floored at 0)
     * @return the additive progress term of the cycle's yield
     */
    public static double progress(double drawn, double conversion) {
        if (!(drawn > 0.0D)) {
            return 0.0D;
        }
        return drawn * Math.max(0.0D, conversion);
    }

    /**
     * The settlement a draw owes the pool once the payout's fate is
     * known: no draw owes nothing (the neutral sites never reserve), a
     * landed payout owes the spend, and every other outcome owes the
     * reservation back to raw.
     *
     * @param drew whether this cycle reserved anything
     * @param paid whether the composed yield actually landed
     * @return the settlement the draw owes
     */
    static Settlement settlement(boolean drew, boolean paid) {
        if (!drew) {
            return Settlement.NONE;
        }
        return paid ? Settlement.SPEND : Settlement.RETURN;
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
