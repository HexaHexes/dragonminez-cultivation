//? if forge {
package org.bitwisemadness.dragonminezcultivation.util;

import com.dragonminez.common.config.TpSource;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import net.minecraft.world.entity.player.Player;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;

/**
 * The one reader of the stat DMZ's character screen labels
 * {@code Multiplier} (canon A40/A40.1): the line renders
 * {@code getTpSourceMultiplier(DISPLAYED_TP_SOURCE)} where the screen's
 * own {@code DISPLAYED_TP_SOURCE} is jar-verified {@code TpSource.KILL},
 * so every new sink of A40.1 reads the same figure the line shows -
 * one source, no second definition of "the multiplier".
 *
 * <p>A40.1 moves the figure off TP and onto cultivation and attribute
 * points; the readers below therefore answer {@code 1.0} (and the AP
 * reader the untouched amount) while our config is off, so the
 * supported rollback hands the multiplier straight back to DMZ's stock
 * TP gain. Nothing here writes state - each caller composes the value
 * it already had, at its own single seam.</p>
 */
public final class MultiplierStat {

    /**
     * The source the character screen's line reads. Jar-verified:
     * {@code CharacterStatsScreen}'s static initializer stores
     * {@code TpSource.KILL} into {@code DISPLAYED_TP_SOURCE}.
     */
    public static final TpSource DISPLAYED_SOURCE = TpSource.KILL;

    private MultiplierStat() {
    }

    /**
     * The multiplier the character screen's line shows.
     *
     * @param data the viewer's stats (null answers the neutral figure)
     * @return the figure, or {@code 1.0} while our config is off
     */
    public static double of(StatsData data) {
        if (!CultivationConfig.enabled() || data == null) {
            return 1.0D;
        }
        return data.getTpSourceMultiplier(DISPLAYED_SOURCE);
    }

    /**
     * The multiplier for a sink that only holds the player (the
     * meditation payout reaches the figure through the capability).
     *
     * @param player the player the sink pays (null answers 1.0)
     * @return the figure, or {@code 1.0} while our config is off
     */
    public static double of(Player player) {
        if (player == null) {
            return 1.0D;
        }
        return of(player.getCapability(StatsCapability.INSTANCE)
                .resolve().orElse(null));
    }

    /**
     * The attribute-point grant, scaled by the same figure (canon A40.1:
     * the multiplier pays attribute points, so a grant of 10 at a x2
     * figure lands 20). Rounding is the whole of the arithmetic - the
     * grant stays whole points - and a non-positive grant is passed
     * through untouched, refund and reset sites included.
     *
     * @param data the receiver's stats (null passes the amount through)
     * @param amount the grant DMZ computed
     * @return the scaled grant, never below zero
     */
    public static int scaleAttributePoints(StatsData data, int amount) {
        if (!CultivationConfig.enabled() || data == null || amount <= 0) {
            return amount;
        }
        return (int) Math.max(0L, Math.round(amount * of(data)));
    }
}
//?}
