//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.reward;

import com.dragonminez.common.quest.rewards.AttributesReward;
import com.dragonminez.common.stats.StatsData;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.bitwisemadness.dragonminezcultivation.wish.TpApConversion;

/**
 * Canon A31.1: the reward/wish breakdown line no longer advertises TP.
 * DMZ's static helper (shared by the quest tooltip and the wish
 * tooltip) is rebuilt with our own keys: the AP share plus the TP half
 * converted on the receiver's own cost curve (the same anchor the grant
 * uses, so the two numbers can never disagree), and a second line naming
 * the raw TP that was converted - the numbers match the grant exactly.
 */
@Mixin(value = AttributesReward.class, remap = false)
public final class AttributesBreakdownMixin {

    /** "%1$s Attribute Points + %2$s AP converted from TPs". */
    private static final String SPLIT_LINE =
            "dragonminez_cultivation.reward.attributes_split";

    /** "↳ %1$s TPs at your current cost, converted to AP". */
    private static final String CONVERTED_LINE =
            "dragonminez_cultivation.reward.tp_converted";

    private AttributesBreakdownMixin() {
    }

    @Inject(method = "breakdown", at = @At("HEAD"), cancellable = true, remap = false)
    private static void cultivation$apBreakdown(Component description, int amount,
            StatsData stats, CallbackInfoReturnable<List<Component>> cir) {
        List<Component> lines = new ArrayList<>();
        lines.add(description);
        if (stats == null || amount <= 0) {
            cir.setReturnValue(List.copyOf(lines));
            return;
        }
        int share = stats.attributeRewardPointShare(amount);
        double tp = stats.estimateAttributeRewardTp(amount);
        int converted = TpApConversion.toAp(tp, stats, share);
        lines.add(Component.translatable(SPLIT_LINE, share, converted)
                .withStyle(ChatFormatting.GRAY));
        if (converted > 0) {
            lines.add(Component.translatable(CONVERTED_LINE, Math.round(tp))
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        cir.setReturnValue(List.copyOf(lines));
    }
}
//?}
