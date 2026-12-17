//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.yami.dmzsparking.client.menu.frame.StatsPage;
import org.bitwisemadness.dragonminezcultivation.client.PurityRows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * The stats hexagon becomes an octagon (owner ruling 6): the corner
 * count grows 6 -> 8 everywhere in {@code hexagon} (the four data
 * arrays, the vertex/outline/label loops and the outline modulo -
 * every {@code bipush 6} in the method is that count), the corner
 * step shrinks 60 -> 45 so eight corners land at -90, -45, ... 225
 * degrees, and the angle-slot -> stat map gains its two new slots
 * (its initializer only stores 0..5, so 6/7 would default to STR).
 */
@Mixin(value = StatsPage.class, remap = false)
public final class StatsOctagonMixin {

    private StatsOctagonMixin() {
    }

    /**
     * Eight corners: arrays grow, loops run 8, the outline wraps at 8.
     *
     * @param corners the stock corner count (6)
     * @return 8
     */
    @ModifyConstant(method = "hexagon", constant = @Constant(intValue = 6))
    private int cultivation$octagonCorners(int corners) {
        return 8;
    }

    /**
     * The corner angle step for eight corners (45 x i - 90 degrees).
     *
     * @param step the stock step (60)
     * @return 45
     */
    @ModifyConstant(method = "hexagon", constant = @Constant(intValue = 60))
    private int cultivation$octagonStep(int step) {
        return 45;
    }

    /**
     * The angle-slot -> stat map gains the purity slots (6 = KPR,
     * 7 = BPR); the initializer's unrolled stores only cover 0..5.
     *
     * @param order the freshly built map (the second int[] store -
     *     the first is the base-value array)
     * @return the same map with slots 6/7 owned by the new stats
     */
    @ModifyVariable(method = "hexagon", at = @At("STORE"), ordinal = 1)
    private int[] cultivation$octagonOrder(int[] order) {
        order[PurityRows.KPR] = PurityRows.KPR;
        order[PurityRows.BPR] = PurityRows.BPR;
        return order;
    }
}
//?}
