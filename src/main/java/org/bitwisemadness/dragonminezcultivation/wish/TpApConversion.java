//? if forge {
package org.bitwisemadness.dragonminezcultivation.wish;

import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.config.GeneralServerConfig;
import com.dragonminez.common.stats.StatsData;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;

/**
 * Canon A31.2: the TP-to-AP conversion is a FUNCTION of the reward's TP
 * magnitude, not a flat ratio. AP is "the stat points that TP would buy
 * on DMZ's own rising stat-cost curve" ({@code StatsData#getSingleStatCost}:
 * {@code max(minTPCost, (minTPCost + 1.25 x statIndex) x mult - discount)},
 * floored at {@code minTPCost} below the discount's reach), so a big haul
 * faces the rising curve instead of a fixed {@code x 1/16}:
 *
 * <p>{@code ap(tp) = max n : sum(cost(anchor + i), i in 0..n-1) <= tp},
 * floored, times {@link CultivationConfig#apConversionScale()}.</p>
 *
 * <p>Two anchors, one function:</p>
 * <ul>
 *   <li><b>Recipient curve</b> ({@link #toAp(double, StatsData)}): the
 *       walk starts at the receiver's next stat point. DMZ prices its own
 *       ATTRIBUTES rewards at exactly that curve ({@code
 *       estimateAttributeRewardTp}), so walking it back returns the reward's
 *       designed point count - an attribute reward of N pays N AP by
 *       construction, at every magnitude.</li>
 *   <li><b>Reference curve</b> ({@link #toAp(double)}): raw TP amounts
 *       (legacy TPS quest rewards, TPS wishes) are recipient-independent by
 *       design - a raw TP grant is spent later, wherever the buyer stands.
 *       Their grant and their preview text therefore share ONE documented
 *       anchor (a fresh stat index, DMZ's shipped config) so the number the
 *       reward line promises can never differ from the number paid.</li>
 * </ul>
 */
public final class TpApConversion {

    /** DMZ's shipped {@code minTPCost} - the curve's floor. */
    private static final int SHIPPED_MIN_TP_COST = 16;

    /** DMZ's shipped {@code maxTPDiscount} - the discount's reach. */
    private static final int SHIPPED_MAX_TP_DISCOUNT = 140;

    /** DMZ's shipped {@code globalTPCostMultiplier}. */
    private static final double SHIPPED_TP_COST_MULTIPLIER = 1.0D;

    /** DMZ's shipped {@code maxValue} - the stat-cap input. */
    private static final int SHIPPED_MAX_VALUE = 1000000;

    private TpApConversion() {
    }

    /**
     * The recipient-curve form: how many stat points {@code trainingPoints}
     * buys for this receiver right now (their next stat point first).
     *
     * @param trainingPoints the TP about to be granted
     * @param stats the receiver's stats (null converts nothing)
     * @return the floored AP, 0 for a non-positive input
     */
    public static int toAp(double trainingPoints, StatsData stats) {
        return toAp(trainingPoints, stats, 0);
    }

    /**
     * The recipient-curve form with an anchor offset: the walk starts
     * {@code anchorOffset} points further along the curve - the share an
     * ATTRIBUTES reward hands out first lands before its TP half is spent,
     * which is exactly how DMZ prices that half.
     *
     * @param trainingPoints the TP about to be granted
     * @param stats the receiver's stats (null converts nothing)
     * @param anchorOffset stat points already counted ahead of the walk
     * @return the floored AP, 0 for a non-positive input
     */
    public static int toAp(double trainingPoints, StatsData stats, int anchorOffset) {
        if (!(trainingPoints > 0.0D) || stats == null || anchorOffset < 0) {
            return 0;
        }
        return scaled(pointsAffordable(trainingPoints, stats, anchorOffset));
    }

    /**
     * The reference-curve form for player-less callers (a reward's preview
     * text has no receiver in hand): the same walk on a fresh stat index
     * priced with DMZ's shipped server config.
     *
     * @param trainingPoints the TP about to be granted
     * @return the floored AP, 0 for a non-positive input
     */
    public static int toAp(double trainingPoints) {
        if (!(trainingPoints > 0.0D)) {
            return 0;
        }
        return scaled(referencePoints(trainingPoints));
    }

    /**
     * What an attribute reward pays after A31: its AP share unchanged,
     * plus its TP half converted on the receiver's own curve - which
     * returns the point count that half was designed to buy, so the whole
     * reward pays its designed attribute value.
     *
     * @param stats the receiver's stats (supplies the share and TP estimate)
     * @param amount the reward's attribute amount
     * @return the total pending AP the reward grants
     */
    public static int attributeRewardAp(StatsData stats, int amount) {
        if (stats == null || amount <= 0) {
            return 0;
        }
        int share = stats.attributeRewardPointShare(amount);
        int converted = toAp(stats.estimateAttributeRewardTp(amount), stats, share);
        long total = (long) share + converted;
        return total >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) total;
    }

    /**
     * The stat points DMZ's own cost loop would buy for the receiver: the
     * mirror of {@code calculateTpForPoints} (positive costs only, stops on
     * DMZ's {@code Integer.MAX_VALUE} "no purchases" sentinel and at the
     * receiver's assignable-stat ceiling).
     *
     * @param trainingPoints the TP to spend
     * @param stats the receiver's stats
     * @param anchorOffset stat points already counted ahead of the walk
     * @return the affordable point count
     */
    private static int pointsAffordable(double trainingPoints, StatsData stats,
                                        int anchorOffset) {
        int anchor = stats.getTpCostTotalStats()
                + Math.max(0, stats.getPendingAttributePoints()) + anchorOffset;
        int ceiling = Math.max(0, stats.getRemainingAssignableStats() - anchorOffset);
        long spent = 0L;
        int points = 0;
        while (points < ceiling) {
            int cost = stats.getSingleStatCost(anchor + points);
            if (cost <= 0 || cost == Integer.MAX_VALUE || spent + cost > trainingPoints) {
                break;
            }
            spent += cost;
            points++;
        }
        return points;
    }

    /**
     * The reference walk: a fresh stat index priced by DMZ's shipped
     * server config (the mirror of {@code getSingleStatCost} - race
     * multiplier held at 1.0 because a preview has no race to read).
     *
     * @param trainingPoints the TP to spend
     * @return the affordable point count
     */
    private static int referencePoints(double trainingPoints) {
        int minCost = SHIPPED_MIN_TP_COST;
        int maxDiscount = SHIPPED_MAX_TP_DISCOUNT;
        double costMultiplier = SHIPPED_TP_COST_MULTIPLIER;
        double attributeMultiplier = 1.0D;
        boolean purchasesEnabled = true;
        double statCap = SHIPPED_MAX_VALUE * 6.0D;
        try {
            GeneralServerConfig config = ConfigManager.getServerConfig();
            if (config != null) {
                minCost = config.getGameplay().getMinTPCost();
                maxDiscount = config.getGameplay().getMaxTPDiscount();
                costMultiplier = config.getGameplay().getGlobalTpCostMultiplier();
                attributeMultiplier =
                        config.getDynamicGrowth().getAttributeTpCostMultiplier();
                purchasesEnabled =
                        config.getDynamicGrowth().isManualTpPurchasesEnabled();
                statCap = config.getGameplay().getMaxValue() * 6.0D;
            }
        } catch (RuntimeException unreadable) {
            // DMZ's config is not readable here (preview on a bare client):
            // the shipped defaults still price the curve, never a crash.
        }
        if (!purchasesEnabled) {
            return 0;
        }
        // DMZ's knee sits at 5% of the stat cap (getConfiguredMaxTotalStats
        // = maxValue x 6); the shipped cap puts it far past any real reward.
        double kneeCap = statCap * 0.05D;
        long spent = 0L;
        int points = 0;
        int hardCeiling = statCap > Integer.MAX_VALUE
                ? Integer.MAX_VALUE : (int) statCap;
        while (points < hardCeiling) {
            int cost = referenceCost(points, kneeCap, minCost, maxDiscount,
                    costMultiplier, attributeMultiplier);
            if (cost <= 0 || spent + cost > trainingPoints) {
                break;
            }
            spent += cost;
            points++;
        }
        return points;
    }

    /**
     * DMZ's stat-point price, read from its own bytecode shape
     * ({@code StatsData#getSingleStatCost}): variable component, then
     * {@code (min + variable) x mult} truncated, then the level discount,
     * then the {@code min} floor, then the optional attribute multiplier.
     *
     * @param statIndex how many stat points are already bought (0 = fresh)
     * @param kneeCap 5% of the stat cap - where the curve bends
     * @param minCost DMZ's {@code minTPCost}
     * @param maxDiscount DMZ's {@code maxTPDiscount}
     * @param costMultiplier DMZ's global TP cost multiplier (race held at 1)
     * @param attributeMultiplier DMZ's attribute TP cost multiplier
     * @return the TP one more stat point costs
     */
    private static int referenceCost(int statIndex, double kneeCap, int minCost,
                                     int maxDiscount, double costMultiplier,
                                     double attributeMultiplier) {
        double variable;
        if (kneeCap > 0.0D && statIndex > kneeCap) {
            double knee = kneeCap * 1.25D;
            variable = knee + (knee / 0.7D)
                    * (Math.pow(statIndex / kneeCap, 0.7D) - 1.0D);
        } else {
            variable = statIndex * 1.25D;
        }
        int cost = (int) ((minCost + variable) * costMultiplier)
                - Math.max(0, maxDiscount - statIndex);
        cost = Math.max(minCost, cost);
        if (attributeMultiplier > 1.0D) {
            double raised = Math.ceil(cost * attributeMultiplier);
            return raised >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) raised;
        }
        return cost;
    }

    /**
     * The one configurable nudge on top of the derived function: the
     * point count times {@link CultivationConfig#apConversionScale()},
     * floored, never a fractional point.
     *
     * @param points the affordable stat points
     * @return the floored AP
     */
    private static int scaled(int points) {
        double scale = CultivationConfig.apConversionScale();
        if (points <= 0 || !(scale > 0.0D)) {
            return 0;
        }
        double ap = Math.floor(points * scale);
        return ap >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) ap;
    }
}
//?}
