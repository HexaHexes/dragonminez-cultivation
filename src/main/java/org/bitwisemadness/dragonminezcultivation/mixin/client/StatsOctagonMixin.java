//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.common.stats.StatsData;
import com.yami.dmzsparking.client.menu.frame.StatsPage;
import org.bitwisemadness.dragonminezcultivation.client.PurityOctagonGeometry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The stats hexagon becomes an octagon (owner ruling 6): the corner
 * count grows 6 -> 8 everywhere in {@code hexagon} (the four data
 * arrays, the vertex/outline/label loops and the outline modulo -
 * every {@code bipush 6} in the method is that count), the corner
 * step shrinks 60 -> 45 so eight corners land at -90, -45, ... 225
 * degrees, and the angle-slot -> stat map gains its two new slots
 * (its initializer only stores 0..5, so 6/7 would default to STR).
 * The numbers live in {@link PurityOctagonGeometry} so the unit
 * suite pins the exact math the transformed bytecode uses (canon
 * A68).
 */
@Mixin(value = StatsPage.class, remap = false)
public final class StatsOctagonMixin {

    private StatsOctagonMixin() {
    }

    /**
     * Eight corners: arrays grow, loops run 8, the outline wraps at 8.
     * The {@code @Constant} FINDS the stock {@code 6} (the value in
     * the target); the handler RETURNS {@link
     * PurityOctagonGeometry#CORNERS} - mixing the two up makes the
     * injection miss (paid for: a client crash on the first
     * constant-wired build).
     *
     * @param corners the stock corner count (6)
     * @return 8 ({@link PurityOctagonGeometry#CORNERS})
     */
    @ModifyConstant(method = "hexagon",
            constant = @Constant(intValue =
                    PurityOctagonGeometry.STOCK_CORNERS))
    private int cultivation$octagonCorners(int corners) {
        return PurityOctagonGeometry.CORNERS;
    }

    /**
     * The corner angle step for eight corners (45 x i - 90 degrees).
     * The {@code @Constant} FINDS the stock {@code 60}; the handler
     * RETURNS {@link PurityOctagonGeometry#STEP_DEGREES}.
     *
     * @param step the stock step (60)
     * @return 45 ({@link PurityOctagonGeometry#STEP_DEGREES})
     */
    @ModifyConstant(method = "hexagon",
            constant = @Constant(intValue =
                    PurityOctagonGeometry.STOCK_STEP_DEGREES))
    private int cultivation$octagonStep(int step) {
        return PurityOctagonGeometry.STEP_DEGREES;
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
        PurityOctagonGeometry.extendOrder(order);
        return order;
    }

    /**
     * The chart value every corner's fill divides from (canon
     * A68.1): stock's six raw bases for slots 0..5 (its
     * {@code StatsTexts.base} is package-private, hence the
     * redirect), purity POINTS for 6/7 - so all eight values enter
     * the stock renderer's ONE shared reference (CFR
     * StatsPage.java:514-519) and 262 KPR fills against the same
     * scale as a 50-base stock stat instead of a purity-only
     * divisor reference.
     *
     * @param data the viewed stats
     * @param slot the angle slot (0..7)
     * @return the slot's chart value
     */
    @Redirect(method = "hexagon", at = @At(value = "INVOKE",
            target = "Lcom/yami/dmzsparking/client/menu/frame"
                    + "/StatsTexts;base(Lcom/dragonminez/common/stats"
                    + "/StatsData;I)I"))
    private int cultivation$slotValue(StatsData data, int slot) {
        return PurityOctagonGeometry.slotValue(data, slot);
    }
}
//?}
