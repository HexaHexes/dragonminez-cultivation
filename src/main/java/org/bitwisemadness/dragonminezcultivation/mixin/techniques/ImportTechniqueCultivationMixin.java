//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.techniques;

import com.dragonminez.common.network.C2S.ImportTechniqueC2S;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.TechniqueImportResultS2C;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.Resources;
import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.common.stats.techniques.TechniqueType;
import net.minecraft.server.level.ServerPlayer;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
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
 * seams share - canon A77.2's flat price: the stock
 * {@code technique.getTpCost()} divided by the meridian ratio.
 *
 * <p>The HEAD gate runs before stock charges or grants anything: the
 * stock gates (fusion, the 256-technique cap) are evaluated first
 * exactly as stock would - when one denies, stock runs its own
 * refusal untouched and nothing is charged. When stock would grant,
 * the A77 price is quoted and spent there; a refusal cancels the
 * whole handle (nothing granted, no partial payment) and reports the
 * meridian price through the import status so the screen speaks
 * cultivation, not TP (canon A77.2 - the client keys are overridden
 * in our lang). Success falls through to stock with the TP read
 * neutralised and the TP spend redirected away, and the IMPORTED
 * status is re-sent with the meridians actually paid. With
 * cultivation disabled the gate stands down and stock's TP price
 * applies unchanged (the status then carries TP against the
 * meridian wording - flagged).</p>
 */
@Mixin(value = ImportTechniqueC2S.class, remap = false)
public final class ImportTechniqueCultivationMixin {

    /**
     * The meridians this handle's gate paid: -1 = the gate did not
     * price this import (disabled config or a stock denial - stock's
     * own statuses stand), 0 = priced free, above = the paid chunk.
     * Written and read inside one synchronous handle on the server
     * thread (reset at HEAD).
     */
    private static int cultivation$paidMeridians = -1;

    private ImportTechniqueCultivationMixin() {
    }

    /**
     * The A77 payment gate: charge before stock charges or grants,
     * or cancel the handle with the meridian status when the price
     * cannot be met.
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
        cultivation$paidMeridians = -1;
        if (!cultivation$importAllowed(player, tpCost, data)) {
            ci.cancel();
        }
    }

    /**
     * The gate's decision, kept free of the callback so the suite can
     * grade it directly: stock's own gates decide first (a denied
     * import is stock's to refuse - nothing charged), then the A77.2
     * flat price decides whether the handle may proceed. Cultivation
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
        if (!cultivation$stockWouldGrant(data)) {
            // Stock denies this import its own way - no A77 charge.
            return true;
        }
        Track family = TechniqueCultivationCost.trackForTechnique(
                TechniqueType.KI_ATTACK);
        double price = TechniqueCultivationCost.quoteOrDeny(player, family,
                tpCost);
        if (price < 0.0D) {
            // The refusal rides the import status (the screen speaks
            // meridians through our lang override); the quote already
            // sent the chat line.
            NetworkHandler.sendToPlayer(new TechniqueImportResultS2C(
                    TechniqueImportResultS2C.Status.NOT_ENOUGH_TP,
                    (int) TechniqueCultivationCost.priceFromTp(tpCost)),
                    player);
            return false;
        }
        cultivation$paidMeridians = price > 0.0D
                ? (int) TechniqueCultivationCost.spend(player, family, price)
                : 0;
        return true;
    }

    /**
     * The stock gates, evaluated unchanged at HEAD: stock grants only
     * when the player is unfused and under the technique cap - the
     * same reads its own checks perform (this helper is a separate
     * merged method, so the redirects below never touch it). The TP
     * gate is deliberately absent: with cultivation on, TP is not the
     * price (canon A77.2), and the redirect below neutralises it.
     *
     * @param data the importer's stats
     * @return true when the stock flow would reach the grant
     */
    private static boolean cultivation$stockWouldGrant(StatsData data) {
        return !data.getStatus().isFused()
                && data.getStatus().getFusionPartnerUUID() == null
                && data.getTechniques().getUnlockedTechniques().size() < 256;
    }

    // Canon A77.2: with cultivation on the stock TP gate never
    // decides (the chunk above is the price); disabled falls through
    // to stock's own TP check.
    @Redirect(method = "lambda$handle$0", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/character/Resources;getTrainingPointsExact()D"))
    private static double cultivation$ignoreTpWhenEnabled(Resources resources) {
        return CultivationConfig.enabled()
                ? Double.MAX_VALUE : resources.getTrainingPointsExact();
    }

    // Canon A77.2 replaces the TP price: the gate above already paid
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

    // Canon A77.2: the IMPORTED status carries the meridians the
    // gate paid, not the stock TP figure; the sentinel keeps every
    // other status - and the disabled config - on stock's value.
    @Redirect(method = "lambda$handle$0", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/network/NetworkHandler;sendToPlayer(Ljava/lang/Object;Lnet/minecraft/server/level/ServerPlayer;)V"))
    private static void cultivation$meridianImportStatus(Object packet,
                                                     ServerPlayer player) {
        if (cultivation$paidMeridians >= 0
                && packet instanceof TechniqueImportResultS2C) {
            NetworkHandler.sendToPlayer(new TechniqueImportResultS2C(
                    TechniqueImportResultS2C.Status.IMPORTED,
                    cultivation$paidMeridians), player);
            return;
        }
        NetworkHandler.sendToPlayer(packet, player);
    }
}
//?}
