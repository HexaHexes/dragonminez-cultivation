//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.stats;

import com.dragonminez.common.stats.StatsData;
import org.bitwisemadness.dragonminezcultivation.attribute.CultivationAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ki efficiency discounts the form drain (owner ruling: the unified ki
 * sub-stat is "costs less"). One target: {@code StatsData}'s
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
public final class FormDrainEfficiencyMixin {

    private FormDrainEfficiencyMixin() {
    }

    /**
     * Divides the adjusted drain by the payer's ki efficiency.
     *
     * @param cir the callback - the target returns the drain, so Mixin
     *     demands the returnable form
     */
    @Inject(method = "getAdjustedEnergyDrain()D", at = @At("RETURN"),
            cancellable = true)
    private void cultivation$discountDrain(CallbackInfoReturnable<Double> cir) {
        double efficiency = CultivationAttributes.efficiency(
                (StatsData) (Object) this);
        double drain = cir.getReturnValue();
        if (efficiency != 1.0D && drain > 0.0D) {
            cir.setReturnValue(drain / efficiency);
        }
    }
}
//?}
