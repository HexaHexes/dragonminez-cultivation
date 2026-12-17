//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.reward;

import com.dragonminez.common.quest.rewards.TPSReward;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.bitwisemadness.dragonminezcultivation.wish.TpApConversion;

/**
 * Canon A31: a TPS-typed quest reward (legacy world files) grants AP from
 * the derived TP-to-AP function instead of training points, and both of
 * its description overloads report the same converted AP so the reward
 * line can never promise a number the grant does not pay. Raw TP amounts
 * are recipient-independent, so grant and text share the function's
 * reference anchor ({@link TpApConversion#toAp(double)}) rather than the
 * receiver's curve - one number, wherever the line is read.
 */
@Mixin(value = TPSReward.class, remap = false)
public final class TpsRewardApMixin {

    /** Our AP-flavoured replacement for DMZ's "%s TPs." line. */
    private static final String AP_LINE = "dragonminez_cultivation.reward.tps_ap";

    private TpsRewardApMixin() {
    }

    @Inject(method = "giveReward(Lnet/minecraft/server/level/ServerPlayer;D)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void cultivation$payAp(ServerPlayer player, double scale, CallbackInfo ci) {
        int ap = TpApConversion.toAp(((TPSReward) (Object) this).scaledAmount(scale));
        if (ap > 0) {
            StatsProvider.get(StatsCapability.INSTANCE, player)
                    .ifPresent(stats -> stats.getResources().addPendingAttributePoints(ap));
        }
        ci.cancel();
    }

    @Inject(method = "getDescription()Lnet/minecraft/network/chat/Component;",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void cultivation$describe(CallbackInfoReturnable<Component> cir) {
        int ap = TpApConversion.toAp(((TPSReward) (Object) this).getAmount());
        cir.setReturnValue(Component.translatable(AP_LINE, ap));
    }

    @Inject(method = "getDescription(D)Lnet/minecraft/network/chat/Component;",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void cultivation$describeScaled(double scale,
            CallbackInfoReturnable<Component> cir) {
        int tp = ((TPSReward) (Object) this).scaledAmount(scale);
        cir.setReturnValue(Component.translatable(AP_LINE, TpApConversion.toAp(tp)));
    }
}
//?}
