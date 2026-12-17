//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.wish;

import com.dragonminez.common.stats.character.Resources;
import com.dragonminez.common.wish.wishes.AttributePointsWish;
import org.bitwisemadness.dragonminezcultivation.util.MultiplierStat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Canon A40.1, second of the attribute-point grant funnels: a wish of
 * type {@code attributepoints} pays its amount through the one
 * {@code addPendingAttributePoints} call inside
 * {@code lambda$grant$0} (jar-verified - the wish's only grant, and the
 * sibling of the quest reward's funnel without sharing a call site),
 * and that call now takes the character screen's Multiplier.
 *
 * <p>The scaled amount reads the receiver's own {@code StatsData} (the
 * lambda's last argument, the same object the {@code Resources}
 * belongs to), so the figure the line shows is the figure the grant
 * pays. Config-off passes DMZ's amount through untouched, the
 * supported rollback.</p>
 */
@Mixin(value = AttributePointsWish.class, remap = false)
public final class AttributePointsWishMultiplierMixin {

    private AttributePointsWishMultiplierMixin() {
    }

    /**
     * The wish's attribute-point grant takes the multiplier.
     *
     * @param resources the receiver's resources
     * @param amount the amount the wish computed
     */
    @Redirect(method = "lambda$grant$0",
            at = @At(value = "INVOKE",
                    target = "Lcom/dragonminez/common/stats/character"
                            + "/Resources;addPendingAttributePoints(I)V"))
    private void cultivation$scaleWishAttributePoints(Resources resources,
                                                      int amount) {
        resources.addPendingAttributePoints(MultiplierStat.scaleAttributePoints(
                resources.getStatsData(), amount));
    }
}
//?}
