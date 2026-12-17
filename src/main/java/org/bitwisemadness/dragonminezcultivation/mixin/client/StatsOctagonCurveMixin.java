//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.common.stats.StatsData;
import net.minecraft.client.Minecraft;
import org.bitwisemadness.dragonminezcultivation.client.PurityRows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The purity corners' radius: {@code hexCurve} answers NaN for every
 * stat unless the overhaul custom-curve flag is on, which would send
 * slots 6/7 down the base-value path (their base reads ENE - junk).
 * Returning a real curve makes the vertex loop take ours in both
 * modes: the purity divisor against the same reference heuristic the
 * stock corners use (max-of-purity >= 90% of the 10.0 attribute cap
 * -> the cap, else max x 1.1).
 */
@Mixin(targets = "com.yami.dmzsparking.client.menu.frame.OverhaulStats",
        remap = false)
public final class StatsOctagonCurveMixin {

    private StatsOctagonCurveMixin() {
    }

    /**
     * The corner radius for the purity slots (the other slots fall
     * through to stock untouched).
     *
     * @param data the viewed stats
     * @param stat the corner's stat (6 = KPR, 7 = BPR)
     * @param share the corner's share argument (stock - unused here)
     * @param cir the injection callback (returns the curve, or leaves
     *     stock NaN in place)
     */
    @Inject(method = "hexCurve(Lcom/dragonminez/common/stats/StatsData;ID)D",
            at = @At("HEAD"), cancellable = true)
    private static void cultivation$purityCurve(StatsData data, int stat,
            double share, CallbackInfoReturnable<Double> cir) {
        if (stat != PurityRows.KPR && stat != PurityRows.BPR) {
            return;
        }
        if (Minecraft.getInstance().player == null) {
            return;
        }
        double kpr = PurityRows.divisor(PurityRows.KPR);
        double bpr = PurityRows.divisor(PurityRows.BPR);
        double highest = Math.max(kpr, bpr);
        double reference = highest >= 9.0D ? 10.0D : highest * 1.1D;
        double purity = stat == PurityRows.BPR ? bpr : kpr;
        cir.setReturnValue(Math.min(1.0D, purity / reference));
    }
}
//?}
