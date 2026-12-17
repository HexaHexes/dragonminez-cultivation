//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.stats;

import com.dragonminez.common.combat.SilentDamage;
import com.dragonminez.server.events.players.TickHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.bitwisemadness.dragonminezcultivation.attribute.CultivationAttributes;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The health cost seam (ruling 5 + BPR + canon A38): DMZ has no
 * single health funnel - {@code SilentDamage.apply} also carries the
 * paladin damage-redirect and the demon-eye drain - so the A38 base
 * scale, the configured multiplier and the Blood Purity divisor
 * land on the two verified player health costs in this class: the
 * active form drains (ki/stamina/health upkeep) and the human
 * ki-charge drain. Damage processing is never scaled.
 */
@Mixin(value = TickHandler.class, remap = false)
public final class HealthCostScaleMixin {

    private HealthCostScaleMixin() {
    }

    /**
     * Scales the form drain's health cost.
     *
     * @param target the drained player
     * @param amount the health about to be paid
     * @return the applied damage
     */
    @Redirect(method = "handleActiveFormDrains", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/combat/SilentDamage;apply(Lnet/minecraft/world/entity/LivingEntity;D)F"))
    private static float cultivation$formHealthCost(LivingEntity target,
                                                    double amount) {
        return HealthCostScaleMixin.cultivation$paid(target, amount);
    }

    /**
     * Scales the human ki-charge drain's health cost.
     *
     * @param target the drained player
     * @param amount the health about to be paid
     * @return the applied damage
     */
    @Redirect(method = "applyHumanKiPassiveDuringCharge",
            at = @At(value = "INVOKE",
                    target = "Lcom/dragonminez/common/combat/SilentDamage;apply(Lnet/minecraft/world/entity/LivingEntity;D)F"))
    private static float cultivation$chargeHealthCost(LivingEntity target,
                                                      double amount) {
        return HealthCostScaleMixin.cultivation$paid(target, amount);
    }

    /**
     * One health cost, scaled once (A38 base scale x the configured
     * multiplier, over the payer's Blood Purity): a non-player payer
     * reads the neutral 1.0 divisor; a non-positive amount is stock.
     *
     * @param target the payer
     * @param amount the health about to be paid
     * @return the applied damage, stock when nothing scales
     */
    private static float cultivation$paid(LivingEntity target, double amount) {
        if (amount <= 0.0D) {
            return SilentDamage.apply(target, amount);
        }
        Player player = target instanceof Player paid ? paid : null;
        double divisor = CultivationAttributes.effectiveDivisor(player,
                "blood_purity");
        double scaled = amount * CultivationConfig.baseCostScale()
                * CultivationConfig.healthCostMultiplier() / divisor;
        return SilentDamage.apply(target, scaled);
    }
}
//?}
