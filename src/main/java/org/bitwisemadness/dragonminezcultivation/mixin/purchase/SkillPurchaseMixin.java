//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.purchase;

import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.network.C2S.UpdateSkillC2S;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.Resources;
import java.util.Locale;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.bitwisemadness.dragonminezcultivation.teaching.TeachingCosts;
import org.bitwisemadness.dragonminezcultivation.techniques.TechniqueCultivationCost;

/**
 * Skill purchases pay materials, never TP (decision 7, issue #4 WP4-C),
 * and form purchases charge nothing at all - no TP, no items (owner
 * rulings: "all form TP costs should be stripped" and "form purchase
 * should not require items or materials").
 *
 * <p>Issue #67 split this class: the UPGRADE refusal (the WP4-B2 flow
 * gate) moved to {@link SkillUpgradeRefusalMixin}, which applies in
 * every pack. What remains is the PRICING only - and pricing is what
 * the owner ruling gives to dragonminez_lightmans while that mod
 * ships: one call site may have one {@code @Redirect} owner, so this
 * mixin applies only when lightmans is absent
 * ({@code LightmansPaymentYieldPlugin}). Cultivation-only packs keep
 * every behaviour below; packs with lightmans price the packet through
 * lightmans' payment mode instead (the material mode is requested in
 * dragonminez-lightmans' issue for #67).</p>
 *
 * <p>The PURCHASE validation: the TP affordability check pretends the
 * player is rich, TP is never removed, and the last validation gate
 * ({@code isFormLocked} - the final check before the stock grant, and
 * the one call site that carries the buyer) keeps the story lock but
 * charges forms nothing, while non-form purchases pay their -1 check
 * and then {@link TeachingCosts#tryPay}. Canon A77 rides the same
 * gate: a technique skill additionally pays its path cultivation
 * through {@link TechniqueCultivationCost} - checked before the
 * material price, charged after both passed, so the two prices
 * compose all-or-nothing (and a non-technique skill pays only the
 * materials). The price is recomputed
 * inside the gate because the UPGRADE branch reaches that gate BEFORE
 * the stock computes its own cost. All private statics are reached
 * through static invokers - no casts, no context fields (one packet
 * object per handle, server thread).</p>
 */
@Mixin(value = UpdateSkillC2S.class, remap = false)
public abstract class SkillPurchaseMixin {

    // The race config's form-skill list, lowercased like the stock
    // reads it. The refusal keeps its own copy: two mixins may not
    // merge same-named methods into one target class.
    private boolean cultivation$isForm(String skillName) {
        return ConfigManager.getSkillsConfig().getFormSkills()
                .contains(skillName.toLowerCase(Locale.ROOT));
    }

    // The purchase must not depend on the buyer's TP: the affordability
    // check passes unconditionally and nothing is ever spent.
    @Redirect(method = "lambda$handle$0", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/character/Resources;getTrainingPointsExact()D"))
    private double cultivation$pretendTpAvailable(Resources resources) {
        return Double.MAX_VALUE;
    }

    @Redirect(method = "lambda$handle$0", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/character/Resources;removeTrainingPoints(F)V"))
    private void cultivation$neverSpendTp(Resources resources, float cost) {
        // TP purchases are gone; the material gate below is the price.
    }

    // Last validation before the grant: the story lock first; forms
    // stop there (no price, no materials - owner ruling), everything
    // else pays a fresh -1 check and then the materials.
    @Redirect(method = "lambda$handle$0", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/network/C2S/UpdateSkillC2S;isFormLocked(Lnet/minecraft/server/level/ServerPlayer;Lcom/dragonminez/common/stats/StatsData;Ljava/lang/String;I)Z"))
    private boolean cultivation$gateOnMaterials(ServerPlayer player, StatsData data,
                                                String skillName, int level) {
        return cultivation$purchaseGate(player, data, skillName, level);
    }

    /**
     * The gate's decision as a plain helper (mixin renames handler
     * methods on merge; helpers keep their names, so the suite can
     * grade this seam directly): story lock, then the A77 technique
     * quote, then the material price, then the A77 spend - both
     * prices land or neither does.
     *
     * @param player the buyer
     * @param data the buyer's stats
     * @param skillName the skill being purchased
     * @param level the target level (1 on PURCHASE)
     * @return true when the purchase must be refused
     */
    private boolean cultivation$purchaseGate(ServerPlayer player, StatsData data,
                                             String skillName, int level) {
        if (UpdateSkillC2SInvoker.cultivation$isFormLocked(player, data, skillName, level)) {
            return true;
        }
        if (cultivation$isForm(skillName)) {
            return false;
        }
        // level is the target level on both branches (UPGRADE passes
        // current+1, PURCHASE passes 1), so the price of getting here
        // is the cost of level-1 - the same figure the stock reads.
        int cost = UpdateSkillC2SInvoker.cultivation$computeTpCost(
                data, skillName, level - 1);
        if (cost < 0) {
            return true;
        }
        // Canon A77: a technique learn also pays its path
        // cultivation (ki -> energy, strike -> physical) - quoted
        // before the materials, spent after both, all-or-nothing.
        double a77 = TechniqueCultivationCost.quoteOrDeny(player,
                TechniqueCultivationCost.trackForTechniqueId(skillName));
        if (a77 < 0.0D) {
            return true;
        }
        if (!TeachingCosts.tryPay(player, skillName)) {
            return true;
        }
        TechniqueCultivationCost.spend(player,
                TechniqueCultivationCost.trackForTechniqueId(skillName), a77);
        return false;
    }
}
//?}
