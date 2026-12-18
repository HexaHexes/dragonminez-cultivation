//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.stats;

import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.techniques.EvasionAttackData;
import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.common.stats.techniques.StrikeAttackData;
import org.bitwisemadness.dragonminezcultivation.attribute.CultivationAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ki Purity discounts every technique's ki price (owner ruling: the
 * xianxia name is Ki Purity, the job is discounting ki prices - a
 * 1.0 neutral divisor, minimum 1.0; density and purity are gone).
 * The three targets are the concrete
 * {@code TechniqueData.getCalculatedCost(StatsData)} overrides (the
 * base method is abstract, so it cannot be injected): ki charge, ki
 * fire, strikes and evasions, and every technique cost line in the
 * skills, masters and creator screens for free - they all call the
 * same method. {@code ReviveTechniqueData} is not targeted: it returns
 * 0.0, there is nothing to discount.
 *
 * <p>RETURN injection - the stock computation runs first and we scale
 * its result (no recursion, no duplicated math), only while the
 * divisor actually moves and the price is positive. The divisor read
 * never throws: no player, no attribute or a non-finite value answers
 * 1.0.</p>
 *
 * <p><b>Canon A92: this is a USAGE discount, kept.</b> The call
 * graph (CFR/javap-audited) shows {@code getCalculatedCost} prices
 * the ki CAST/CHARGE only - {@code StrikeAttackHandler} and
 * {@code EvasionAttackHandler} charge it into {@code removeEnergy}
 * per cast, {@code TickHandler} meters the charge and the fire cost,
 * and the skills/masters/shop/creator screens print it as the
 * {@code technique.energy_cost} row. The five progression purchases
 * (skill/technique/form levelling, creation, acquisition, import)
 * never reach this method: they charge TP
 * ({@code UpdateSkillC2S.computeTpCost}), technique XP
 * ({@code UpgradeTechniqueC2S.getUpgradeXpCost}), raw ki at the
 * undiscounted {@code removeEnergy} choke, or meridians
 * ({@code TechniqueCultivationCost}) - no purity divisor touches
 * any of them (A92 audit table).</p>
 */
@Mixin(value = {KiAttackData.class, StrikeAttackData.class,
        EvasionAttackData.class}, remap = false)
public final class KiCostPurityMixin {

    private KiCostPurityMixin() {
    }

    /**
     * Divides the computed price by the payer's ki Purity.
     *
     * @param stats the payer's stats (carries the player)
     * @param cir the callback - the target returns the cost, so Mixin
     *     demands the returnable form
     */
    @Inject(method = "getCalculatedCost", at = @At("RETURN"),
            cancellable = true)
    private void cultivation$discountCost(StatsData stats,
            CallbackInfoReturnable<Double> cir) {
        double divisor = CultivationAttributes.effectiveCostDivisor(stats);
        double cost = cir.getReturnValue();
        if (divisor != 1.0D && cost > 0.0D) {
            cir.setReturnValue(cost / divisor);
        }
    }
}
//?}
