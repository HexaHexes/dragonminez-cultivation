//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.stats;

import com.dragonminez.common.stats.character.Resources;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * The global ki-cost increase (ruling 5 + canon A38): {@code
 * removeEnergy} is DMZ's single choke point for player ki spends
 * (research-audited - the fall-damage absorption and demon-eye drain
 * bypasses are not technique/action costs), so the configured base
 * scale (A38, default 10.0) and multiplier land here, at the funnel,
 * exactly once - KPR's discount stays at the technique/form
 * computation sites, never both ends of one path. DMZ's own surge tax
 * multiplies inside the same method (their precedent), so the factors
 * simply compose: final = raw x baseScale x costMultiplier / KPR.
 */
@Mixin(value = Resources.class, remap = false)
public final class KiCostScaleMixin {

    private KiCostScaleMixin() {
    }

    /**
     * Scales the incoming ki spend (only positive spends - a refill
     * is never a cost). The handler carries the value first, then the
     * target's own arguments (mixin-rules rule 7).
     *
     * @param value the ki about to be spent
     * @param amount the same amount as the target's first argument
     * @param drainsSurge the surge-tax flag (stock - passes through)
     * @return the scaled amount
     */
    @ModifyVariable(method = "removeEnergy(FZ)V", at = @At("HEAD"),
            argsOnly = true, ordinal = 0)
    private float cultivation$scaleKi(float value, float amount,
                                      boolean drainsSurge) {
        if (value <= 0.0F) {
            return value;
        }
        return (float) (value * CultivationConfig.baseCostScale()
                * CultivationConfig.kiCostMultiplier());
    }
}
//?}
