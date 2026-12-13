//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.purchase;

import com.dragonminez.common.network.C2S.IncreaseStatC2S;
import com.dragonminez.common.stats.character.Resources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * TP can no longer buy attributes (decision 7, issue #4 WP4-C).
 *
 * <p>The stat packet has two funding paths: pending attribute points
 * (level-up grants - kept; the plan gates them by physical tier later)
 * and training points at the recursive cost curve. Redirecting the
 * single {@code getTrainingPointsExact} read to 0 collapses the TP path
 * (the affordability check short-circuits and the buy branch is
 * skipped) while pending points flow exactly as before - no stock
 * behaviour is duplicated.</p>
 */
@Mixin(value = IncreaseStatC2S.class, remap = false)
public final class StatTpBanMixin {

    private StatTpBanMixin() {
    }

    @Redirect(method = "lambda$handle$0", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/character/Resources;getTrainingPointsExact()D"))
    private static double cultivation$noTpForStats(Resources resources) {
        return 0.0D;
    }
}
//?}
