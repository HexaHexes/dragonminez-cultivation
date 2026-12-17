//? if forge {
package org.bitwisemadness.dragonminezcultivation.meditation;

import com.yami.dmzsparking.meditation.MeditationRules;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;

/**
 * The "already training" zone gate (canons A75/A75.1): Sparking's
 * {@code Meditation.cycle} computes a training-zone flag
 * (gravity above 1, the Hyperbolic Time Chamber dimension or the
 * Whis staff dimension) and passes it to
 * {@code MeditationRules.pays(Budget, int, int, boolean)}, which
 * answers <b>false</b> for it - no TP, no stat points, and no
 * focus-directed cultivation yield, with the session reporting the
 * unpaid reason as {@code "training"}. The payout mixin redirects
 * that one call site through this helper, so the whole decision
 * lives in one testable place:
 *
 * <ul>
 *   <li>knob ON (default, A75.1) - the flag is ignored and the
 *       budget rules alone decide, so meditation pays inside the
 *       chamber while the daily/session budgets still hold;</li>
 *   <li>knob OFF - the flag passes straight through, byte-for-byte
 *       Sparking's stock block.</li>
 * </ul>
 *
 * <p>The chamber's dimension bonus is a SEPARATE mechanism and is
 * never touched here: DMZ's {@code getTpHTCMultiplier}
 * ({@code gameplay.htcTpMultiplier}, default 1.75) rides the TP
 * source multiplier, and the payout redirect composes it onto the
 * now-unblocked yield (A75.1 - keep the bonus).</p>
 */
public final class TrainingZones {

    private TrainingZones() {
    }

    /**
     * Whether a cycle in the given zone may pay.
     *
     * @param budget the session's budget (Sparking's own)
     * @param dailySeconds the configured daily limit
     * @param sessionSeconds the configured session limit
     * @param trainingZone true when the cycle ran inside a
     *     "already training" zone (gravity &gt; 1, time chamber, Whis
     *     staff dimension)
     * @return true when the payout block does not stand
     */
    public static boolean pays(MeditationRules.Budget budget,
                               int dailySeconds, int sessionSeconds,
                               boolean trainingZone) {
        boolean blocked = trainingZone
                && !CultivationConfig.meditationAllowTrainingZones();
        return MeditationRules.pays(budget, dailySeconds, sessionSeconds,
                blocked);
    }
}
//?}
