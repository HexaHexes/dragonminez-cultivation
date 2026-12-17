//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.stats;

import com.dragonminez.common.stats.character.Resources;
import net.minecraft.world.entity.player.Player;
import org.bitwisemadness.dragonminezcultivation.attribute.CultivationAttributes;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * The stamina cost seam (ruling 5 + BPR + canon A38): {@code
 * removeStamina} is DMZ's choke point for every stamina spend (form
 * drains, dashes, dodges, combat), so the A38 base scale, the
 * configured multiplier and the Blood Purity divisor all land here -
 * exactly one composition point per path, never a second redirect on
 * the site. The divisor reads this Resources' own holder, so a
 * foreign holder (a boss's own pool) reads the neutral 1.0 and stock
 * costs stand for it.
 */
@Mixin(value = Resources.class, remap = false)
public final class StaminaCostScaleMixin {

    private StaminaCostScaleMixin() {
    }

    /**
     * Scales the incoming stamina spend by the A38 base scale and
     * the configured multiplier over the holder's Blood Purity (only
     * positive spends - a refill is never a cost).
     *
     * @param value the stamina about to be spent
     * @param amount the same value as the target's argument
     * @return the scaled amount
     */
    @ModifyVariable(method = "removeStamina(F)V", at = @At("HEAD"),
            argsOnly = true, ordinal = 0)
    private float cultivation$scaleStamina(float value, float amount) {
        if (value <= 0.0F) {
            return value;
        }
        Resources self = (Resources) (Object) this;
        Player holder = self.getPlayer();
        double divisor = CultivationAttributes.effectiveDivisor(holder,
                "blood_purity");
        return (float) (value * CultivationConfig.baseCostScale()
                * CultivationConfig.staminaCostMultiplier() / divisor);
    }
}
//?}
