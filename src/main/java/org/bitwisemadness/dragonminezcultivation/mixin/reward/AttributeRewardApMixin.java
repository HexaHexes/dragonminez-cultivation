//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.reward;

import com.dragonminez.common.stats.StatsData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.bitwisemadness.dragonminezcultivation.wish.TpApConversion;

/**
 * Canon A31: the attribute reward behind every quest's ATTRIBUTES entry
 * and every attributes wish stops paying training points. DMZ's split
 * (AP share + "the TPs those Attributes would cost") becomes AP only:
 * the share is unchanged, and the TP half converts through the derived
 * function ({@link TpApConversion#attributeRewardAp}) - on the receiver's
 * own cost curve that returns the point count the half was designed to
 * buy, so the reward pays its designed attribute value - and the TP
 * write never happens.
 */
@Mixin(value = StatsData.class, remap = false)
public final class AttributeRewardApMixin {

    private AttributeRewardApMixin() {
    }

    @Inject(method = "grantAttributeReward", at = @At("HEAD"), cancellable = true,
            remap = false)
    private void cultivation$apOnly(int amount, CallbackInfo ci) {
        StatsData self = (StatsData) (Object) this;
        int ap = TpApConversion.attributeRewardAp(self, amount);
        if (ap > 0) {
            self.getResources().addPendingAttributePoints(ap);
        }
        ci.cancel();
    }
}
//?}
