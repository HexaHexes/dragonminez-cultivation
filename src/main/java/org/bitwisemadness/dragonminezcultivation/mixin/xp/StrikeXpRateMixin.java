//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.xp;

import com.dragonminez.common.racial.RacialStatUtil;
import com.dragonminez.common.stats.StatsData;
import org.bitwisemadness.dragonminezcultivation.progression.CultivationRates;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Strike-attack technique XP (kill and hit paths) scales with cultivation.
 */
@Mixin(value = com.dragonminez.server.events.players.combat.StrikeAttackHandler.class,
        remap = false)
public final class StrikeXpRateMixin {

    private StrikeXpRateMixin() {
    }

    @Redirect(method = "lambda$grantKillXpIfNeeded$41", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/racial/RacialStatUtil;applyTechniqueXpBonus(Lcom/dragonminez/common/stats/StatsData;I)I"))
    private static int cultivation$scaleStrikeKillXp(StatsData data, int xp) {
        return RacialStatUtil.applyTechniqueXpBonus(
                data, CultivationRates.scaleTechniqueXp(data, xp));
    }

    @Redirect(method = "lambda$applyStrikeDamage$40", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/racial/RacialStatUtil;applyTechniqueXpBonus(Lcom/dragonminez/common/stats/StatsData;I)I"))
    private static int cultivation$scaleStrikeHitXp(StatsData data, int xp) {
        return RacialStatUtil.applyTechniqueXpBonus(
                data, CultivationRates.scaleTechniqueXp(data, xp));
    }
}
//?}
