//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.creation;

import com.dragonminez.common.network.C2S.CreateTechniqueC2S;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.Resources;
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
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Creating a technique costs cultivation, not TP (owner ruling on
 * cultivation#1, issue #4 C2): **ki techniques consume energy-realm
 * progress + ki**, strike techniques body-realm progress + hp (this
 * packet builds ki techniques only - DMZ's strike registry is consulted
 * just for the name check - so the strike half applies wherever strike
 * creation gains a seam, flagged to the owner).
 *
 * <p>The packet's last gate before the grant is the TP affordability
 * check, so it becomes the payment: with cultivation enabled the TP
 * read runs the price (realm progress first, then the resource - both
 * affordances checked before either is spent, so a denied creation
 * changes nothing), passes {@code MAX} when paid and a negative value
 * when not - the stock check then denies through its own path. TP is
 * never read for real and never spent; with cultivation disabled the
 * redirects pass straight through to stock behaviour. Canon A77 adds
 * the family's cultivation chunk through the one
 * {@link TechniqueCultivationCost} function - quoted with the other
 * affordances and paid after them, so the datapack price and the A77
 * chunk compose all-or-nothing (both are energy-track draws for this
 * ki-only packet - flagged as a deliberate double draw). The player
 * and stats ride instance fields captured at HEAD (one packet per
 * handle, server thread).</p>
 */
@Mixin(value = CreateTechniqueC2S.class, remap = false)
public abstract class CreateTechniqueCreationMixin {

    private static final Logger LOGGER = LogUtils.getLogger();

    @Shadow
    private final String type = null;

    /** Captured at HEAD for the payment gate. */
    private ServerPlayer cultivation$buyer;
    private StatsData cultivation$stats;
    private boolean cultivation$active;

    @Inject(method = "lambda$handle$0", at = @At("HEAD"))
    private void cultivation$captureContext(ServerPlayer player, StatsData data,
                                            CallbackInfo ci) {
        cultivation$buyer = player;
        cultivation$stats = data;
        cultivation$active = CultivationConfig.enabled();
    }

    // The TP affordability check is the last gate before the grant:
    // with cultivation enabled it runs our price instead of reading TP.
    @Redirect(method = "lambda$handle$0", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/character/Resources;getTrainingPointsExact()D"))
    private double cultivation$payWithCultivation(Resources resources) {
        if (!cultivation$active) {
            return resources.getTrainingPointsExact();
        }
        return tryPay() ? Double.MAX_VALUE : -1.0D;
    }

    // With cultivation enabled the price is paid above; stock must not
    // touch TP afterwards. Disabled config falls through to stock.
    @Redirect(method = "lambda$handle$0", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/character/Resources;removeTrainingPoints(F)V"))
    private void cultivation$neverSpendTp(Resources resources, float cost) {
        if (!cultivation$active) {
            resources.removeTrainingPoints(cost);
        }
    }

    /**
     * Checks both affordances first, then pays: realm progress on the
     * price's track, then ki or hp. Denied creations change nothing.
     *
     * @return true when the price was paid in full
     */
    private boolean tryPay() {
        ServerPlayer buyer = cultivation$buyer;
        StatsData stats = cultivation$stats;
        if (buyer == null || stats == null) {
            return false;
        }
        CreationCosts.CreationCost cost = CreationCosts.INSTANCE
                .costFor(type)
                .orElse(null);
        if (cost == null) {
            deny(buyer, "message.dragonminez_cultivation.creation.unavailable");
            LOGGER.error("No valid creation price for type {} - creation denied", type);
            return false;
        }
        CultivationData cultivation = buyer.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElse(null);
        if (cultivation == null) {
            return false;
        }
        // Both affordances before either payment.
        if (cultivation.layerProgress(cost.track()) < cost.progress()) {
            deny(buyer, "message.dragonminez_cultivation.creation.no_cultivation",
                    Component.translatable(cost.track().labelKey()));
            return false;
        }
        String resource = cost.resource().toLowerCase(Locale.ROOT);
        float current = "hp".equals(resource)
                ? buyer.getHealth() : stats.getResources().getCurrentEnergy();
        if (current < cost.amount()) {
            deny(buyer, "message.dragonminez_cultivation.creation.no_resource",
                    resource);
            return false;
        }
        // Canon A77's chunk, quoted with the rest before any
        // payment: this packet builds ki techniques only, so the
        // family price drains the energy track.
        Track family = TechniqueCultivationCost.trackForTechnique(
                TechniqueType.KI_ATTACK);
        double a77 = TechniqueCultivationCost.quoteOrDeny(buyer, family);
        if (a77 < 0.0D) {
            return false;
        }
        // Pay.
        cultivation.spendProgress(cost.track(), cost.progress());
        if ("hp".equals(resource)) {
            // Floored at 1: your own creation cost never kills you.
            buyer.setHealth(Math.max(1.0F, buyer.getHealth() - (float) cost.amount()));
        } else {
            stats.getResources().removeEnergy((float) cost.amount());
        }
        // A77 lands last at its pre-payment quote: every affordance
        // above already passed, so the chunk cannot fail here.
        TechniqueCultivationCost.spend(buyer, family, a77);
        return true;
    }

    private static void deny(ServerPlayer buyer, String key, Object... args) {
        buyer.sendSystemMessage(Component.translatable(key, args));
    }
}
//?}
