//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.quest;

import com.dragonminez.common.quest.rewards.AttributePointsReward;
import com.dragonminez.common.stats.character.Resources;
import org.bitwisemadness.dragonminezcultivation.util.MultiplierStat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Canon A40.1, first of the attribute-point grant funnels: a quest's
 * {@code AttributePointsReward} pays its amount through the one
 * {@code addPendingAttributePoints} call inside
 * {@code lambda$giveReward$0} (jar-verified - the lambda is the
 * reward's only grant, reached through {@code StatsProvider.get}), and
 * that call now takes the character screen's Multiplier.
 *
 * <p>The scaled amount is computed from the receiver's own
 * {@code StatsData} (the lambda's second argument is the same object
 * the {@code Resources} belongs to), so the figure the line shows is
 * the figure the grant pays. Config-off passes DMZ's amount through
 * untouched, the supported rollback.</p>
 */
@Mixin(value = AttributePointsReward.class, remap = false)
public final class AttributePointsRewardMultiplierMixin {

    private AttributePointsRewardMultiplierMixin() {
    }

    /**
     * The quest's attribute-point grant takes the multiplier.
     *
     * @param resources the receiver's resources
     * @param amount the amount the reward computed
     */
    @Redirect(method = "lambda$giveReward$0",
            at = @At(value = "INVOKE",
                    target = "Lcom/dragonminez/common/stats/character"
                            + "/Resources;addPendingAttributePoints(I)V"))
    private static void cultivation$scaleQuestAttributePoints(Resources resources,
                                                              int amount) {
        resources.addPendingAttributePoints(MultiplierStat.scaleAttributePoints(
                resources.getStatsData(), amount));
    }
}
//?}
