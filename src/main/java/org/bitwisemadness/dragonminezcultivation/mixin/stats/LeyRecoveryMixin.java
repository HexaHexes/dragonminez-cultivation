//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.stats;

import com.dragonminez.common.stats.StatsData;
import net.minecraft.world.entity.player.Player;
import org.bitwisemadness.dragonminezcultivation.ley.LeyInterop;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Purity scales recovery (the ley spec's second mechanic): DMZ's three
 * per-second regens - health, stamina and energy - are RETURN-injected
 * one by one (the descriptors are verified against the shipped DMZ jar:
 * {@code getHealthRegenPerSecond()D}, {@code getStaminaRegenPerSecond()D},
 * {@code getEnergyRegenPerSecond(Z)D}, all declared on {@code StatsData}
 * itself) and scaled by {@code 1 + ley.purityScale x purity} <b>only while
 * a draw is funded</b> - each regen draws {@code ley.regenDrawPerSecond x
 * field} from the reachable nexus pool once per game second through the
 * single interop seam. Empty pool, off-line spot, feature off or the mod
 * absent answer 1.0 and the stock regen runs untouched.
 *
 * <p>KiSubStatMixin discipline: the stock result is read first and scaled
 * once (never re-entered, never double-discounted - DMZ's own regen math
 * runs completely before we touch the answer), and the handler no-ops
 * unless the factor actually moved and the stock value is positive.</p>
 */
@Mixin(value = StatsData.class, remap = false)
public final class LeyRecoveryMixin {

    private LeyRecoveryMixin() {
    }

    /**
     * Scales the health regen.
     *
     * @param cir the callback - the target returns the rate, so Mixin
     *     demands the returnable form
     */
    @Inject(method = "getHealthRegenPerSecond()D", at = @At("RETURN"),
            cancellable = true)
    private void cultivation$healthRecovery(
            CallbackInfoReturnable<Double> cir) {
        cultivation$scaleRecovery(LeyInterop.Regen.HEALTH, cir);
    }

    /**
     * Scales the stamina regen.
     *
     * @param cir the callback - the target returns the rate, so Mixin
     *     demands the returnable form
     */
    @Inject(method = "getStaminaRegenPerSecond()D", at = @At("RETURN"),
            cancellable = true)
    private void cultivation$staminaRecovery(
            CallbackInfoReturnable<Double> cir) {
        cultivation$scaleRecovery(LeyInterop.Regen.STAMINA, cir);
    }

    /**
     * Scales the energy regen (the boolean is DMZ's own - which pool the
     * caller means - and is passed through untouched).
     *
     * @param full the target's argument (ignored)
     * @param cir the callback - the target returns the rate, so Mixin
     *     demands the returnable form
     */
    @Inject(method = "getEnergyRegenPerSecond(Z)D", at = @At("RETURN"),
            cancellable = true)
    private void cultivation$energyRecovery(boolean full,
            CallbackInfoReturnable<Double> cir) {
        cultivation$scaleRecovery(LeyInterop.Regen.ENERGY, cir);
    }

    /**
     * The shared scale step: stock result first, then the funded ley
     * factor, then one multiplication - and nothing at all when the
     * factor is neutral or the stock regen has nothing to boost.
     *
     * @param regen which regen is being read (funds its own window)
     * @param cir the callback holding the stock result
     */
    private void cultivation$scaleRecovery(LeyInterop.Regen regen,
            CallbackInfoReturnable<Double> cir) {
        double stock = cir.getReturnValue();
        if (!(stock > 0.0D)) {
            return;
        }
        Player player = ((StatsData) (Object) this).getPlayer();
        double factor = LeyInterop.recoveryFactor(player, regen);
        if (factor != 1.0D) {
            cir.setReturnValue(stock * factor);
        }
    }
}
//?}
