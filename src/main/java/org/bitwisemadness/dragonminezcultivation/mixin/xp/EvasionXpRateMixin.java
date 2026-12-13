//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.xp;

import com.dragonminez.common.racial.RacialStatUtil;
import com.dragonminez.common.stats.StatsData;
import org.bitwisemadness.dragonminezcultivation.progression.CultivationRates;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Evasion technique XP scales with cultivation (the cast path).
 */
@Mixin(value = com.dragonminez.server.events.players.combat.EvasionAttackHandler.class,
        remap = false)
public final class EvasionXpRateMixin {

    private EvasionXpRateMixin() {
    }

    @Redirect(method = "lambda$cast$0", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/racial/RacialStatUtil;applyTechniqueXpBonus(Lcom/dragonminez/common/stats/StatsData;I)I"))
    private static int cultivation$scaleEvasionXp(StatsData data, int xp) {
        return RacialStatUtil.applyTechniqueXpBonus(
                data, CultivationRates.scaleTechniqueXp(data, xp));
    }
}
//?}
