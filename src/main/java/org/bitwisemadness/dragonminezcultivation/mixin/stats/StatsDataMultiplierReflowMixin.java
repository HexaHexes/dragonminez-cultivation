//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.stats;

import com.dragonminez.common.config.TpSource;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.Resources;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.util.MultiplierStat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Canon A40.1's two DMZ-side sinks and its one TP source, all on
 * {@code StatsData} (jar-verified call sites, one handler per site).
 *
 * <p><b>TP leaves the multiplier</b>: {@code calculateTPGain} (the
 * STORY funnel {@code TPGainEvents.onTPGain} and its one-arg overload)
 * and {@code applyTpBoosts} (the six event funnels - hit, death,
 * craft, break and the two tick paths) are the only places DMZ multiplies
 * a gain by {@code getTpSourceMultiplier}; both now read {@code 1.0}
 * while our config is on, so TP lands raw. Config-off calls the stock
 * figure through, the supported rollback.</p>
 *
 * <p><b>Attribute points take it</b>: {@code grantAttributeReward} is
 * the funnel behind the quest {@code AttributesReward} and the wish
 * {@code AttributesWish}, and its point share is the only
 * {@code addPendingAttributePoints} call in this class - scaled here,
 * once, at the call site. Its TP half ({@code estimateAttributeRewardTp}
 * -&gt; {@code addTrainingPoints}) is deliberately NOT scaled: that is
 * TP, and TP is raw now. The refund in {@code relocateStats} and the
 * wipe in {@code resetPlayerProgress} sit outside this handler on
 * purpose (flagged in the A40 report).</p>
 */
@Mixin(value = StatsData.class, remap = false)
public final class StatsDataMultiplierReflowMixin {

    private StatsDataMultiplierReflowMixin() {
    }

    /**
     * STORY/one-arg TP gains stop carrying the multiplier.
     *
     * @param data the receiver's stats
     * @param source the gain's source
     * @return 1.0 while our config is on, the stock figure otherwise
     */
    @Redirect(method = "calculateTPGain(ILcom/dragonminez/common/config"
            + "/TpSource;)I",
            at = @At(value = "INVOKE",
                    target = "Lcom/dragonminez/common/stats/StatsData;"
                            + "getTpSourceMultiplier(Lcom/dragonminez/common"
                            + "/config/TpSource;)D"))
    private double cultivation$rawStoryTpGain(StatsData data, TpSource source) {
        return CultivationConfig.enabled()
                ? 1.0D : data.getTpSourceMultiplier(source);
    }

    /**
     * The six event funnels' TP gains stop carrying the multiplier.
     *
     * @param data the receiver's stats
     * @param source the gain's source
     * @return 1.0 while our config is on, the stock figure otherwise
     */
    @Redirect(method = "applyTpBoosts(Lcom/dragonminez/common/config"
            + "/TpSource;I)I",
            at = @At(value = "INVOKE",
                    target = "Lcom/dragonminez/common/stats/StatsData;"
                            + "getTpSourceMultiplier(Lcom/dragonminez/common"
                            + "/config/TpSource;)D"))
    private double cultivation$rawEventTpBoosts(StatsData data, TpSource source) {
        return CultivationConfig.enabled()
                ? 1.0D : data.getTpSourceMultiplier(source);
    }

    /**
     * The quest/wish attribute-point share takes the multiplier; its TP
     * half below stays raw.
     *
     * @param resources the receiver's resources
     * @param amount the share DMZ computed
     */
    @Redirect(method = "grantAttributeReward(I)V",
            at = @At(value = "INVOKE",
                    target = "Lcom/dragonminez/common/stats/character"
                            + "/Resources;addPendingAttributePoints(I)V"))
    private void cultivation$scaleAttributeReward(Resources resources,
                                                         int amount) {
        resources.addPendingAttributePoints(MultiplierStat.scaleAttributePoints(
                resources.getStatsData(), amount));
    }
}
//?}
