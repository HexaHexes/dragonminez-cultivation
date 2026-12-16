//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.purchase;

import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.network.C2S.UpdateSkillC2S;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.Resources;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.bitwisemadness.dragonminezcultivation.teaching.TeachingCosts;

/**
 * Skill purchases pay materials, never TP (decision 7, issue #4 WP4-C),
 * and form purchases charge nothing at all - no TP, no items (owner
 * rulings: "all form TP costs should be stripped" and "form purchase
 * should not require items or materials").
 *
 * <p>The packet's three actions land as: TOGGLE untouched; UPGRADE
 * refused at HEAD with a message for everything EXCEPT form ids -
 * the skills tree buys form levels through UPGRADE, so forms fall
 * through to the stock grant with every price channel shut (below),
 * while every other skill grows through usage now (the WP4-B2 ladder
 * owns level-ups); PURCHASE and the form fall-through share the stock
 * validation: the TP affordability check pretends the player is rich,
 * TP is never removed, and the last validation gate
 * ({@code isFormLocked} - the final check before the stock grant, and
 * the one call site that carries the buyer) keeps the story lock but
 * charges forms nothing, while non-form purchases pay their -1 check
 * and then {@link TeachingCosts#tryPay}. The price is recomputed
 * inside the gate because the UPGRADE branch reaches that gate BEFORE
 * the stock computes its own cost. All private statics are reached
 * through static invokers - no casts, no context fields (one packet
 * object per handle, server thread).</p>
 *
 * <p>The {@code action}/{@code skillName} shadows deliberately carry
 * NO initializer: Mixin merges a shadow field's initializer into
 * every target constructor, and the old {@code = null} overwrote the
 * caller's action with null right after it was stored - every packet
 * then died in {@code encode}'s {@code writeEnum} (the live pack
 * crash). A field without an initialiser injects nothing; the
 * shadows are annotated {@code @Final} to match the target's
 * modifiers but left non-final in Java (no initialiser is possible
 * on a final field outside a constructor) - the exact shape
 * dmzsparking's own {@code SkillPurchaseGateMixin} ships.</p>
 */
@Mixin(value = UpdateSkillC2S.class, remap = false)
public abstract class SkillPurchaseMixin {

    @Shadow
    @Final
    private UpdateSkillC2S.SkillAction action;

    @Shadow
    @Final
    private String skillName;

    /**
     * Refuses TP upgrades for everything but forms: the tree's form
     * nodes purchase levels through this action, all other skills
     * level by usage (decision 7).
     *
     * @param player the buyer
     * @param data the buyer's stats
     * @param ci the callback - cancelled for refused non-form upgrades
     */
    @Inject(method = "lambda$handle$0", at = @At("HEAD"), cancellable = true)
    private void cultivation$refuseTpUpgrades(ServerPlayer player, StatsData data,
                                              CallbackInfo ci) {
        if (action == UpdateSkillC2S.SkillAction.UPGRADE
                && !cultivation$isForm(skillName)) {
            player.sendSystemMessage(Component.translatable(
                    "message.dragonminez_cultivation.skill_upgrade.usage_driven"));
            ci.cancel();
        }
    }

    // The form test shared by the refusal and the gate: the race
    // config's form-skill list, lowercased like the stock reads it.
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
        return !TeachingCosts.tryPay(player, skillName);
    }
}
//?}
