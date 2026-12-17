//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.stats;

import com.dragonminez.common.stats.StatsData;
import org.bitwisemadness.dragonminezcultivation.attribute.CultivationAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ki Purity discounts the form drain (owner ruling: the xianxia name
 * is Ki Purity, the job is discounting ki prices - a 1.0 neutral
 * divisor, minimum 1.0). One target: {@code StatsData}'s
 * {@code getAdjustedEnergyDrain}, the base both the instant-transform
 * activation price and the dominant form-upkeep term read - so the UI
 * (which reaches it through {@code getEffectiveEnergyDrain} and
 * {@code getDisplayedEnergyDrain}) shows the same discounted number
 * combat charges.
 *
 * <p>{@code getEffectiveEnergyDrain} is deliberately NOT injected: it
 * calls this method, so scaling both would double-discount, and
 * {@code Resources.removeEnergy} is never touched either - a discount
 * there would fight the affordability checks. RETURN injection - the
 * stock computation runs first and we scale its result, only while the
 * divisor actually moves and the drain is positive.</p>
 */
@Mixin(value = StatsData.class, remap = false)
public final class FormDrainPurityMixin {

    private FormDrainPurityMixin() {
    }

    /**
     * Divides the adjusted drain by the payer's ki Purity.
     *
     * @param cir the callback - the target returns the drain, so Mixin
     *     demands the returnable form
     */
    @Inject(method = "getAdjustedEnergyDrain()D", at = @At("RETURN"),
            cancellable = true)
    private void cultivation$discountDrain(CallbackInfoReturnable<Double> cir) {
        double divisor = CultivationAttributes.effectiveCostDivisor(
                (StatsData) (Object) this);
        double drain = cir.getReturnValue();
        if (divisor != 1.0D && drain > 0.0D) {
            cir.setReturnValue(drain / divisor);
        }
    }
}
//?}
