//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.xp;

import com.dragonminez.common.racial.RacialStatUtil;
import com.dragonminez.common.stats.StatsData;
import org.bitwisemadness.dragonminezcultivation.progression.CultivationRates;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Technique kill XP scales with cultivation (StatsEvents' kill path).
 */
@Mixin(value = com.dragonminez.server.events.players.StatsEvents.class, remap = false)
public final class StatsEventsXpRateMixin {

    private StatsEventsXpRateMixin() {
    }

    @Redirect(method = "grantTechniqueKillXp", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/racial/RacialStatUtil;applyTechniqueXpBonus(Lcom/dragonminez/common/stats/StatsData;I)I"))
    private static int cultivation$scaleKillXp(StatsData data, int xp) {
        return RacialStatUtil.applyTechniqueXpBonus(
                data, CultivationRates.scaleTechniqueXp(data, xp));
    }
}
//?}
