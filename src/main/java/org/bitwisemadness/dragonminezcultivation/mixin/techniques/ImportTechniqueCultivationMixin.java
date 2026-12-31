//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.techniques;

import com.dragonminez.common.network.C2S.ImportTechniqueC2S;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.TechniqueImportResultS2C;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.Resources;
import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.common.stats.techniques.TechniqueType;
import com.mojang.logging.LogUtils;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.creation.CreationCosts;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.techniques.TechniqueCultivationCost;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Importing a technique costs the same cultivation as creating one
 * (owner ruling on cultivation#4: {@code ImportTechniqueC2S} pays
 * {@code CreateTechniqueC2S}'s payment - realm progress plus ki or
 * hp on the datapack row's track - and TP is fully retired, no
 * exception). Imports always decode into {@link KiAttackData}, so
 * the row's key is the decoded {@link KiAttackData#getKiType()}
 * name; the canon A77/A77.2 flat chunk (the stock {@code tpCost}
 * at the meridian ratio) joins it through the one
 * {@link TechniqueCultivationCost} function the learn and create
 * seams share.
 *
 * <p>The HEAD gate runs before stock charges or grants anything: the
 * stock gates (fusion, the 256-technique cap) are evaluated first
 * exactly as stock would - when one denies, stock runs its own
 * refusal untouched and nothing is charged. When stock would grant,
 * the datapack price and the A77 chunk compose all-or-nothing:
 * every affordance is quoted before either is paid, so a denial at
 * any price changes nothing (nothing granted, no partial payment).
 * A refusal speaks the reason in chat through the creation keys and
 * answers the import status with the meridian price so the screen
 * resolves (canon A77.2 - the client keys are overridden in our
 * lang). Success falls through to stock with the TP read neutralised
 * and the TP spend redirected away, and the IMPORTED status is
 * re-sent with the meridians actually paid (datapack progress plus
 * the A77 chunk). With cultivation disabled the gate stands down and
 * stock's TP price applies unchanged (the status then carries TP
 * against the meridian wording - flagged).</p>
 */
@Mixin(value = ImportTechniqueC2S.class, remap = false)
public final class ImportTechniqueCultivationMixin {

    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * The meridians this handle's gate paid: -1 = the gate did not
     * price this import (disabled config or a refusal - stock's own
     * statuses stand), 0 = priced free, above = the paid total
     * (datapack progress plus the A77 chunk). Written and read
     * inside one synchronous handle on the server thread (reset at
     * HEAD).
     */
    private static int cultivation$paidMeridians = -1;

    private ImportTechniqueCultivationMixin() {
    }

    /**
     * The payment gate: charge before stock charges or grants, or
     * cancel the handle with the meridian status when the price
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
        if (!cultivation$importAllowed(player, tpCost, imported, data)) {
            ci.cancel();
        }
    }

    /**
     * The gate's decision, kept free of the callback so the suite can
     * grade it directly: stock's own gates decide first (a denied
     * import is stock's to refuse - nothing charged), then the
     * creation payment decides whether the handle may proceed -
     * datapack price and A77 chunk together, all-or-nothing.
     * Cultivation disabled stands down entirely - stock's TP price
     * applies. Every refusal also answers the screen with the
     * meridian status, so the import UI resolves instead of hanging.
     *
     * @param player the importing player
     * @param tpCost the stock TP price of the decoded technique
     * @param imported the decoded technique (its KiType keys the row)
     * @param data the importer's stats
     * @return true when the stock flow may run (its price already paid)
     */
    private static boolean cultivation$importAllowed(ServerPlayer player,
                                                     int tpCost,
                                                     KiAttackData imported,
                                                     StatsData data) {
        if (!CultivationConfig.enabled()) {
            return true;
        }
        if (!cultivation$stockWouldGrant(data)) {
            // Stock denies this import its own way - no charge.
            return true;
        }
        if (cultivation$payImport(player, tpCost, imported, data)) {
            return true;
        }
        NetworkHandler.sendToPlayer(new TechniqueImportResultS2C(
                TechniqueImportResultS2C.Status.NOT_ENOUGH_TP,
                (int) TechniqueCultivationCost.priceFromTp(tpCost)),
                player);
        return false;
    }

    /**
     * The creation payment, run for the import (owner ruling on
     * cultivation#4): the datapack price's affordances (realm
     * progress, then ki or hp) and the A77 flat chunk are quoted
     * before either is paid, so a denial at any price changes
     * nothing. The A77 chunk lands last at its pre-payment quote.
     *
     * @param player the importing player
     * @param tpCost the stock TP price the A77 chunk converts
     * @param imported the decoded technique (its KiType keys the row)
     * @param data the importer's stats
     * @return true when both prices were paid in full
     */
    private static boolean cultivation$payImport(ServerPlayer player, int tpCost,
                                                 KiAttackData imported,
                                                 StatsData data) {
        KiAttackData.KiType kiType = imported.getKiType();
        CreationCosts.CreationCost cost = CreationCosts.INSTANCE
                .costFor(kiType == null ? null : kiType.name())
                .orElse(null);
        if (cost == null) {
            deny(player, "message.dragonminez_cultivation.creation.unavailable");
            LOGGER.error("No valid creation price for type {} - import denied",
                    kiType);
            return false;
        }
        CultivationData cultivation = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElse(null);
        if (cultivation == null) {
            deny(player, "message.dragonminez_cultivation.creation.unavailable");
            return false;
        }
        if (cultivation.layerProgress(cost.track()) < cost.progress()) {
            deny(player, "message.dragonminez_cultivation.creation.no_cultivation",
                    Component.translatable(cost.track().labelKey()));
            return false;
        }
        String resource = cost.resource().toLowerCase(Locale.ROOT);
        float current = "hp".equals(resource)
                ? player.getHealth() : data.getResources().getCurrentEnergy();
        if (current < cost.amount()) {
            deny(player, "message.dragonminez_cultivation.creation.no_resource",
                    resource);
            return false;
        }
        Track family = TechniqueCultivationCost.trackForTechnique(
                TechniqueType.KI_ATTACK);
        double a77 = TechniqueCultivationCost.quoteOrDeny(player, family, tpCost);
        if (a77 < 0.0D) {
            // The quote already sent its chat line.
            return false;
        }
        cultivation.spendProgress(cost.track(), cost.progress());
        if ("hp".equals(resource)) {
            // Floored at 1: an import never kills its importer.
            player.setHealth(Math.max(1.0F,
                    player.getHealth() - (float) cost.amount()));
        } else {
            data.getResources().removeEnergy((float) cost.amount());
        }
        double spent = a77 > 0.0D
                ? TechniqueCultivationCost.spend(player, family, a77) : 0.0D;
        cultivation$paidMeridians = (int) Math.round(cost.progress() + spent);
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

    private static void deny(ServerPlayer player, String key, Object... args) {
        player.sendSystemMessage(Component.translatable(key, args));
    }

    // Canon A77.2: with cultivation on the stock TP gate never
    // decides (the gate above is the price); disabled falls through
    // to stock's own TP check.
    @Redirect(method = "lambda$handle$0", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/character/Resources;getTrainingPointsExact()D"))
    private static double cultivation$ignoreTpWhenEnabled(Resources resources) {
        return CultivationConfig.enabled()
                ? Double.MAX_VALUE : resources.getTrainingPointsExact();
    }

    // Canon A77.2 replaces the TP price: the gate above already paid
    // both prices, so TP is never removed; with cultivation disabled
    // the stock spend applies (the gate stood down).
    @Redirect(method = "lambda$handle$0", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/character/Resources;removeTrainingPoints(F)V"))
    private static void cultivation$neverSpendTp(Resources resources, float cost) {
        if (!CultivationConfig.enabled()) {
            resources.removeTrainingPoints(cost);
        }
    }

    // Canon A77.2: the IMPORTED status carries the paid total
    // (datapack progress + A77 chunk), not the stock TP figure; the
    // sentinel keeps every other status on stock's value.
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