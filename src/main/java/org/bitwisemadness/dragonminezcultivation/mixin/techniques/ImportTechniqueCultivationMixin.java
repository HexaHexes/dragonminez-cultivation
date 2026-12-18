//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.techniques;

import com.dragonminez.common.network.C2S.ImportTechniqueC2S;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.Resources;
import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.common.stats.techniques.TechniqueType;
import net.minecraft.server.level.ServerPlayer;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.techniques.TechniqueCultivationCost;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Importing a technique costs path cultivation, never TP (canon A77:
 * the issue #4 "pending TP sink" on {@code ImportTechniqueC2S} is
 * answered as cultivation, not TP). Imports are always ki techniques
 * (the code decodes into {@link KiAttackData}), so the family price
 * drains the ENERGY track through the one
 * {@link TechniqueCultivationCost} function the learn and create
 * seams share.
 *
 * <p>The HEAD gate runs before stock charges or grants anything: the
 * stock gates (fusion, the 256-technique cap, TP) are evaluated
 * first exactly as stock would - when one of them denies, stock runs
 * its own refusal untouched and nothing is charged. When stock would
 * grant, the A77 price is charged there and a refusal cancels the
 * whole handle (nothing granted, no partial payment); success falls
 * through to stock with the TP spend redirected away, so the two
 * charges can never both land (one payment, all-or-nothing). With
 * cultivation disabled the gate stands down and stock's TP price
 * applies unchanged.</p>
 */
@Mixin(value = ImportTechniqueC2S.class, remap = false)
public final class ImportTechniqueCultivationMixin {

    private ImportTechniqueCultivationMixin() {
    }

    /**
     * The A77 payment gate: charge before stock's own gates run, or
     * cancel the handle with the refusal line when the price cannot
     * be met.
     *
     * @param player the importing player
     * @param tpCost the stock TP price of the decoded technique
     * @param imported the decoded technique (always a ki technique)
     * @param data the importer's stats
     * @param ci the callback - cancelled when the price is refused
     */
    @Inject(method = "lambda$handle$0", at = @At("HEAD"), cancellable = true)
    private static void cultivation$gateImport(ServerPlayer player, int tpCost,
                                               KiAttackData imported,
                                               StatsData data, CallbackInfo ci) {
        if (!cultivation$importAllowed(player, tpCost, data)) {
            ci.cancel();
        }
    }

    /**
     * The gate's decision, kept free of the callback so the suite can
     * grade it directly: stock's own gates decide first (a denied
     * import is stock's to refuse - nothing charged), then the A77
     * price decides whether the handle may proceed. Cultivation
     * disabled stands down entirely - stock's TP price applies.
     *
     * @param player the importing player
     * @param tpCost the stock TP price of the decoded technique
     * @param data the importer's stats
     * @return true when the stock flow may run (its price already paid)
     */
    private static boolean cultivation$importAllowed(ServerPlayer player,
                                                     int tpCost, StatsData data) {
        if (!CultivationConfig.enabled()) {
            return true;
        }
        if (!cultivation$stockWouldGrant(data, tpCost)) {
            // Stock denies this import its own way - no A77 charge.
            return true;
        }
        return TechniqueCultivationCost.tryCharge(player,
                TechniqueCultivationCost.trackForTechnique(
                        TechniqueType.KI_ATTACK));
    }

    /**
     * The stock gates, evaluated unchanged at HEAD: stock grants only
     * when the player is unfused, under the technique cap and holds
     * the TP price - the same reads its own checks perform (this
     * helper is a separate merged method, so the redirect below never
     * touches it).
     *
     * @param data the importer's stats
     * @param tpCost the stock TP price
     * @return true when the stock flow would reach the grant
     */
    private static boolean cultivation$stockWouldGrant(StatsData data, int tpCost) {
        if (data.getStatus().isFused()
                || data.getStatus().getFusionPartnerUUID() != null) {
            return false;
        }
        if (data.getTechniques().getUnlockedTechniques().size() >= 256) {
            return false;
        }
        return data.getResources().getTrainingPointsExact() >= (double) tpCost;
    }

    // Canon A77 replaces the TP price: the gate above already paid
    // the cultivation chunk, so TP is never removed; with cultivation
    // disabled the stock spend applies (the gate stood down).
    @Redirect(method = "lambda$handle$0", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/character/Resources;removeTrainingPoints(F)V"))
    private static void cultivation$neverSpendTp(Resources resources, float cost) {
        if (!CultivationConfig.enabled()) {
            resources.removeTrainingPoints(cost);
        }
    }
}
//?}
