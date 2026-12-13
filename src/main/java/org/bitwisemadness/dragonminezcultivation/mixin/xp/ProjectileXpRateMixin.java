//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.xp;

import com.dragonminez.common.racial.RacialStatUtil;
import com.dragonminez.common.stats.StatsData;
import org.bitwisemadness.dragonminezcultivation.progression.CultivationRates;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Ki-projectile technique XP scales with cultivation - both the
 * fractional direct-hit grant and the integer kill grant.
 */
@Mixin(value = com.dragonminez.common.init.entities.ki.AbstractKiProjectile.class,
        remap = false)
public final class ProjectileXpRateMixin {

    @Redirect(method = "lambda$onSuccessfulHit$2", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/racial/RacialStatUtil;applyTechniqueXpBonus(Lcom/dragonminez/common/stats/StatsData;F)F"))
    private float cultivation$scaleFractionalXp(StatsData data, float xp) {
        return RacialStatUtil.applyTechniqueXpBonus(
                data, CultivationRates.scaleTechniqueXp(data, xp));
    }

    @Redirect(method = "lambda$onSuccessfulHit$2", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/racial/RacialStatUtil;applyTechniqueXpBonus(Lcom/dragonminez/common/stats/StatsData;I)I"))
    private int cultivation$scaleProjectileKillXp(StatsData data, int xp) {
        return RacialStatUtil.applyTechniqueXpBonus(
                data, CultivationRates.scaleTechniqueXp(data, xp));
    }
}
//?}
