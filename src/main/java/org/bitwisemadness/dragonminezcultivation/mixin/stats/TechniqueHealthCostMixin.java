//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.stats;

import com.dragonminez.common.combat.SilentDamage;
import com.dragonminez.server.events.players.combat.KiTechniqueHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.bitwisemadness.dragonminezcultivation.attribute.CultivationAttributes;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The tri-beam follow-up's health cost (ruling 5 + BPR + canon
 * A38): each extra shot prices 10% of the firing player's max
 * health through {@code SilentDamage} - a genuine self-cost, so it
 * carries the A38 base scale, the configured multiplier over the
 * payer's Blood Purity exactly once (the same seam rule as the form
 * drains; this class has one such call, in {@code requestFollowUp}).
 */
@Mixin(value = KiTechniqueHandler.TriBeam.class, remap = false)
public final class TechniqueHealthCostMixin {

    private TechniqueHealthCostMixin() {
    }

    /**
     * Scales the follow-up's health cost (A38 base scale x the
     * configured multiplier, over the payer's Blood Purity).
     *
     * @param target the firing player
     * @param amount the health about to be paid (10% of max)
     * @param minHealth the stock floor for the applied damage
     * @return the applied damage
     */
    @Redirect(method = "requestFollowUp", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/combat/SilentDamage;apply(Lnet/minecraft/world/entity/LivingEntity;DF)F"))
    private static float cultivation$followUpHealthCost(LivingEntity target,
                                                        double amount,
                                                        float minHealth) {
        if (amount <= 0.0D) {
            return SilentDamage.apply(target, amount, minHealth);
        }
        Player player = target instanceof Player paid ? paid : null;
        double divisor = CultivationAttributes.effectiveDivisor(player,
                "blood_purity");
        double scaled = amount * CultivationConfig.baseCostScale()
                * CultivationConfig.healthCostMultiplier() / divisor;
        return SilentDamage.apply(target, scaled, minHealth);
    }
}
//?}
