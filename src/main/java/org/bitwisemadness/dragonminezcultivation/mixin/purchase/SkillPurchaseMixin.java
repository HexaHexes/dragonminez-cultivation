//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.purchase;

import com.dragonminez.common.network.C2S.UpdateSkillC2S;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.Resources;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.bitwisemadness.dragonminezcultivation.teaching.TeachingCosts;

/**
 * Skill purchases pay materials, never TP (decision 7, issue #4 WP4-C).
 *
 * <p>The packet's three actions land as: TOGGLE untouched; UPGRADE
 * refused at HEAD with a message (usage drives skill levels now - the
 * WP4-B2 ladder owns level-ups); PURCHASE keeps every stock validation
 * and swaps its price: the TP affordability check pretends the player
 * is rich, TP is never removed, and the last validation gate
 * ({@code isFormLocked} - the final check before the stock grant, and
 * the one call site that carries the buyer) becomes the material
 * payment: locked/can't-pay denies through the stock's own path, so a
 * declined payment never reaches the grant or the technique unlock.
 * The TP cost is captured before the gate so a "not purchasable" (-1)
 * result denies before any material changes hands. All private statics
 * are reached through static invokers - no casts, no context fields
 * (one packet object per handle, server thread).</p>
 */
@Mixin(value = UpdateSkillC2S.class, remap = false)
public abstract class SkillPurchaseMixin {

    @Shadow
    private final UpdateSkillC2S.SkillAction action = null;

    /** The captured TP cost, checked before any payment happens. */
    private int cultivation$pendingCost;

    @Inject(method = "lambda$handle$0", at = @At("HEAD"), cancellable = true)
    private void cultivation$refuseTpUpgrades(ServerPlayer player, StatsData data,
                                              CallbackInfo ci) {
        if (action == UpdateSkillC2S.SkillAction.UPGRADE) {
            player.sendSystemMessage(Component.translatable(
                    "message.dragonminez_cultivation.skill_upgrade.usage_driven"));
            ci.cancel();
        }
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

    // Capture the stock cost before the gate: -1 means "not
    // purchasable" and must deny before any material changes hands.
    @Redirect(method = "lambda$handle$0", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/network/C2S/UpdateSkillC2S;computeTpCost(Lcom/dragonminez/common/stats/StatsData;Ljava/lang/String;I)I"))
    private int cultivation$captureCost(StatsData data, String skillName, int level) {
        int cost = UpdateSkillC2SInvoker.cultivation$computeTpCost(data, skillName, level);
        cultivation$pendingCost = cost;
        return cost;
    }

    // The last validation before the stock grant - and the one call
    // site carrying the buyer. Original form-lock first (story gates
    // stay enforced), then the not-purchasable check, then the price.
    @Redirect(method = "lambda$handle$0", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/network/C2S/UpdateSkillC2S;isFormLocked(Lnet/minecraft/server/level/ServerPlayer;Lcom/dragonminez/common/stats/StatsData;Ljava/lang/String;I)Z"))
    private boolean cultivation$gateOnMaterials(ServerPlayer player, StatsData data,
                                                String skillName, int level) {
        if (UpdateSkillC2SInvoker.cultivation$isFormLocked(player, data, skillName, level)) {
            return true;
        }
        if (cultivation$pendingCost < 0) {
            return true;
        }
        return !TeachingCosts.tryPay(player, skillName);
    }
}
//?}
