//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.reward;

import com.dragonminez.common.stats.character.Resources;
import com.dragonminez.common.wish.wishes.TPSWish;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.bitwisemadness.dragonminezcultivation.wish.TpApConversion;

/**
 * Canon A31 (wishes stop rewarding TP): a tps-typed dragon wish pays AP
 * from the derived TP-to-AP function instead of training points - the
 * redirect sits on the wish's own TP write, so nothing else about the
 * grant changes. The wish text is rewritten to match by
 * {@code WishTextApMixin}; raw TP amounts convert on the function's
 * reference anchor, the same one the reward preview uses.
 *
 * <p>No shadow field: javac constant-folds a {@code final int} with a
 * literal initializer, which would silently convert 0 TP every time.</p>
 */
@Mixin(value = TPSWish.class, remap = false)
public final class TpsWishApMixin {

    private TpsWishApMixin() {
    }

    @Redirect(method = "lambda$grant$0", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/character/Resources;addTrainingPoints(F)V"))
    private void cultivation$payAp(Resources resources, float trainingPoints) {
        int ap = TpApConversion.toAp(trainingPoints);
        if (ap > 0) {
            resources.addPendingAttributePoints(ap);
        }
    }
}
//?}
