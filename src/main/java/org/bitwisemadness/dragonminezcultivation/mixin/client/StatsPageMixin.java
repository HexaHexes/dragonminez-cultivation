//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.common.stats.StatsData;
import com.yami.dmzsparking.client.menu.frame.StatsPage;
import com.yami.dmzsparking.menu.CharacterFit;
import com.yami.dmzsparking.menu.FrameRules;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The stats menu speaks AP only (decision 7: TP can no longer buy
 * attributes - {@code StatTpBanMixin} collapses the packet's TP path),
 * so its display must agree: the TPC/AP cost line is removed from the
 * left plate (owner ruling), the per-stat "can buy" bits read pending
 * attribute points instead of the client's unspendable training
 * points, and the affordable count drops its TP term.
 *
 * <p>Without this the menu shows "can buy" from TP the server would
 * refuse - the exact mismatch the owner reported.</p>
 */
@Mixin(value = StatsPage.class, remap = false)
public final class StatsPageMixin {

    private StatsPageMixin() {
    }

    /**
     * Removes the TPC/AP cost label (leftPlate's third seven-argument
     * text call - the stat rows keep theirs).
     *
     * @param graphics the frame
     * @param font the font
     * @param text the label (dropped)
     * @param x the x
     * @param y the y
     * @param colour the colour
     * @param shadow the shadow flag
     */
    @Redirect(method = "leftPlate", at = @At(value = "INVOKE", ordinal = 2,
            target = "Lcom/yami/dmzsparking/client/menu/MenuPaint;text(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;FFIZ)V"))
    private void cultivation$noTpcLabel(GuiGraphics graphics, Font font,
                                        Component text, float x, float y,
                                        int colour, boolean shadow) {
        // The TPC line is removed (owner ruling).
    }

    /**
     * Removes the TPC/AP cost value (leftPlate's fourth seven-argument
     * text call).
     *
     * @param graphics the frame
     * @param font the font
     * @param text the value (dropped)
     * @param x the x
     * @param y the y
     * @param colour the colour
     * @param shadow the shadow flag
     */
    @Redirect(method = "leftPlate", at = @At(value = "INVOKE", ordinal = 3,
            target = "Lcom/yami/dmzsparking/client/menu/MenuPaint;text(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;FFIZ)V"))
    private void cultivation$noTpcValue(GuiGraphics graphics, Font font,
                                        Component text, float x, float y,
                                        int colour, boolean shadow) {
        // The TPC line is removed (owner ruling).
    }

    /**
     * Drops the hover tooltip of the removed cost line: the fourth
     * hover rect in {@code leftPlate} is the cost row's (jar-verified
     * against dmzsparking-1.5.1: ordinal 0 = TPS, 1 = form/mastery,
     * 2 = the stat rows, 3 = cost - the previous build redirected
     * ordinal 1, which silenced the still-visible mastery row's
     * tooltip instead and left the invisible cost line's TPC tooltip
     * alive; re-verify the ordinals on any Sparking update). With the
     * line gone, hovering its rect must stay silent (the affordable
     * row below keeps its own tooltip-free text).
     *
     * @param page the stats page
     * @param mouseX the mouse x
     * @param mouseY the mouse y
     * @param x the rect x
     * @param y the rect y
     * @param w the rect width
     * @param h the rect height
     * @return false - never hover the removed line
     */
    @Redirect(method = "leftPlate", at = @At(value = "INVOKE", ordinal = 3,
            target = "Lcom/yami/dmzsparking/client/menu/frame/StatsPage;over(IIFFFF)Z"))
    private boolean cultivation$noCostHover(StatsPage page, int mouseX,
                                            int mouseY, float x, float y,
                                            float w, float h) {
        return false;
    }

    /**
     * The per-stat "can buy" bits read pending attribute points only:
     * the TP half of the preview would light buttons the server refuses
     * ({@code StatTpBanMixin}).
     *
     * @param data the buyer's stats
     * @param stat the stat id
     * @param multiplier the click multiplier
     * @return {@code {1, 0}} when AP can buy the click, else {@code {0, 0}}
     */
    @Redirect(method = "refresh", at = @At(value = "INVOKE",
            target = "Lcom/yami/dmzsparking/client/menu/frame/StatsTexts;preview(Lcom/dragonminez/common/stats/StatsData;Ljava/lang/String;I)[I"))
    private int[] cultivation$apOnlyCanBuy(StatsData data, String stat,
                                           int multiplier) {
        int allowed = data.getMaxAllowedIncreaseForStat(stat, multiplier);
        int ap = Math.min(data.getPendingAttributePoints(), allowed);
        return new int[]{ap > 0 ? 1 : 0, 0};
    }

    /**
     * Removes the TPs line from the information section (owner
     * ruling): the second info row is pushed off the plate and the
     * rows below shift up one slot, leaving level, form and class.
     *
     * @param page the stats page
     * @param box the info plate
     * @param row the requested row
     * @return the row's y - off-plate for the removed TPs row
     */
    @Redirect(method = "leftPlate", at = @At(value = "INVOKE",
            target = "Lcom/yami/dmzsparking/client/menu/frame/StatsPage;infoRow(Lcom/yami/dmzsparking/menu/FrameRules$Box;I)F"))
    private float cultivation$noTpsRow(StatsPage page, FrameRules.Box box,
                                       int row) {
        if (row == 1) {
            return -1000.0F;
        }
        return CharacterFit.statsInfoRow(box, row == 0 ? 0 : row - 1);
    }

    /**
     * The affordable count drops its TP term: {@code ap + 0} - only
     * pending attribute points can be spent (decision 7).
     *
     * @param data the buyer's stats
     * @param room the assignable room left
     * @param trainingPoints the (now unspendable) TP - ignored
     * @param maxValue the stat cap - unused
     * @return 0 - the TP half contributes nothing
     */
    @Redirect(method = "refresh", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/StatsData;calculateStatIncrease(IDI)I"))
    private int cultivation$apOnlyAffordable(StatsData data, int room,
                                             double trainingPoints,
                                             int maxValue) {
        return 0;
    }
}
//?}
