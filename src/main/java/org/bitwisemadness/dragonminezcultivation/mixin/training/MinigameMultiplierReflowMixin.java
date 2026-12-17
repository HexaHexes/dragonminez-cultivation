//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.training;

import com.dragonminez.common.config.TpSource;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.training.MinigameSessionManager;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Canon A40.1's third TP site: the training-minigame reward multiplies
 * its per-minute payout by {@code getTpSourceMultiplier(TRAINING)}
 * inside {@code computeReward} (jar-verified: the class's only caller
 * of that figure), and that is the last place DMZ folds the multiplier
 * into TP.
 *
 * <p>The redirect returns 1.0 while our config is on, so a finished run
 * pays its raw {@code tpsPerMinute x rewardUnits x mentor bonus}; the
 * stock figure returns with the config, the supported rollback. The
 * display line is unaffected: it reads the figure through
 * {@code CharacterStatsScreen}, not through this method.</p>
 */
@Mixin(value = MinigameSessionManager.class, remap = false)
public final class MinigameMultiplierReflowMixin {

    private MinigameMultiplierReflowMixin() {
    }

    /**
     * The finished run's reward stops carrying the multiplier.
     *
     * @param data the receiver's stats
     * @param source always {@code TpSource.TRAINING} here
     * @return 1.0 while our config is on, the stock figure otherwise
     */
    @Redirect(method = "computeReward(Lcom/dragonminez/common/stats"
            + "/StatsData;Lcom/dragonminez/common/training"
            + "/MinigameSessionManager$Session;)D",
            at = @At(value = "INVOKE",
                    target = "Lcom/dragonminez/common/stats/StatsData;"
                            + "getTpSourceMultiplier(Lcom/dragonminez/common"
                            + "/config/TpSource;)D"))
    private static double cultivation$rawMinigameTp(StatsData data, TpSource source) {
        return CultivationConfig.enabled()
                ? 1.0D : data.getTpSourceMultiplier(source);
    }
}
//?}
