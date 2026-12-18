//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.client.gui.character.CharacterStatsScreen;
import com.dragonminez.client.gui.character.util.ScaledScreen;
import com.dragonminez.client.gui.tutorial.TutorialHost;
import com.dragonminez.client.util.TextUtil;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.bitwisemadness.dragonminezcultivation.client.PurityRows;
import org.bitwisemadness.dragonminezcultivation.client.PurityValueColour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The screen's 7th and 8th stat rows (owner ruling: KPR and BPR are
 * true stats on both stat screens). The stock loop is not extended -
 * its bound is a local length-6 array and its tooltip content is
 * inline - so rows 6/7 are drawn from the STATS band's own draw: the
 * band y gives the rows their place (the loop's {@code statY} is the
 * band + 18), and a HEAD note carries the mouse into the redirect
 * (redirects never see the target's other arguments).
 *
 * <p>The AP/TPC block below the loop overlaps both new rows (its
 * label sits on row 6, its x-multiplier line on row 7) and cannot be
 * moved by a few pixels - so the label and value drop into the
 * reclaimed room 24px lower (still inside the panel: the last row of
 * text ends at centerY+90, the block runs centerY+97..106, the
 * panel bottom is centerY+108), the x-multiplier line stays dropped
 * (decision 7 made TP unspendable; the line would be 8px past the
 * panel either way) and the block's hover tooltip goes with it (its
 * rect still covers row 6 - two tooltips must not stack). The +
 * buttons are untouched.</p>
 */
@Mixin(value = CharacterStatsScreen.class, remap = false)
public final class CharacterStatsPurityRowsMixin {

    /**
     * How far the AP block drops to clear rows 6/7: label/value from
     * centerY+73 to centerY+97 (statY+76 -&gt; statY+100), the last
     * text row that still ends inside the panel.
     */
    private static final int cultivation$apDrop = 24;

    /** The mouse the band redirect cannot receive (one screen at a time). */
    private static int cultivation$mouseX;
    private static int cultivation$mouseY;

    private CharacterStatsPurityRowsMixin() {
    }

    /**
     * Notes the render's mouse so the band redirect can place the
     * rows' hover and tooltip (the redirect only receives the draw's
     * own arguments).
     *
     * @param graphics the frame
     * @param mouseX the mouse x
     * @param mouseY the mouse y
     * @param ci the injection callback
     */
    @Inject(method = "renderStatsInfo", at = @At("HEAD"))
    private void cultivation$noteMouse(GuiGraphics graphics, int mouseX,
                                       int mouseY, CallbackInfo ci) {
        cultivation$mouseX = mouseX;
        cultivation$mouseY = mouseY;
    }

    /**
     * Draws the STATS band, then rows 6 (KPR) and 7 (BPR) below it at
     * the loop's own column (label x 42, value x 75, the loop's
     * hover rect) - the rows own their tooltip, because the loop's
     * tooltip content is inline and would read its local length-6
     * arrays at 6.
     *
     * @param graphics the frame
     * @param font the font
     * @param text the band title (drawn as stock)
     * @param x the band x (drawn as stock)
     * @param y the band y - the rows' anchor (statY = band + 18)
     * @param colour the band colour (drawn as stock)
     * @param shadow the band shadow flag (drawn as stock)
     */
    @Redirect(method = "renderStatsInfo", at = @At(value = "INVOKE",
            ordinal = 1,
            target = "Lcom/dragonminez/client/util/TextUtil;drawCenteredStringWithBorder(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIII)V"))
    private void cultivation$purityRows(GuiGraphics graphics, Font font,
                                        Component text, int x, int y,
                                        int colour, int shadow) {
        TextUtil.drawStringWithBorder(graphics, font, text, x, y, colour,
                shadow);
        this.cultivation$drawPurityRow(graphics, font, y + 90, PurityRows.KPR);
        this.cultivation$drawPurityRow(graphics, font, y + 102, PurityRows.BPR);
    }

    /**
     * Moves the AP/TPC label down into the reclaimed room (its stock
     * y would sit on row 6).
     *
     * @param graphics the frame
     * @param font the font
     * @param text the label (drawn 24px lower)
     * @param x the x
     * @param y the stock y (row 6's territory)
     * @param colour the colour
     * @param shadow the shadow flag
     */
    @Redirect(method = "renderStatsInfo", at = @At(value = "INVOKE",
            ordinal = 10,
            target = "Lcom/dragonminez/client/util/TextUtil;drawStringWithBorder(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIII)V"))
    private void cultivation$apLabel(GuiGraphics graphics, Font font,
                                    Component text, int x, int y, int colour,
                                    int shadow) {
        TextUtil.drawStringWithBorder(graphics, font, text, x,
                y + CharacterStatsPurityRowsMixin.cultivation$apDrop, colour,
                shadow);
    }

    /**
     * Moves the AP/TPC value down with its label (both were drawn at
     * the same stock y).
     *
     * @param graphics the frame
     * @param font the font
     * @param text the value (drawn 24px lower)
     * @param x the x
     * @param y the stock y (row 6's territory)
     * @param colour the colour
     * @param shadow the shadow flag
     */
    @Redirect(method = "renderStatsInfo", at = @At(value = "INVOKE",
            ordinal = 11,
            target = "Lcom/dragonminez/client/util/TextUtil;drawStringWithBorder(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIII)V"))
    private void cultivation$apValue(GuiGraphics graphics, Font font,
                                    Component text, int x, int y, int colour,
                                    int shadow) {
        TextUtil.drawStringWithBorder(graphics, font, text, x,
                y + CharacterStatsPurityRowsMixin.cultivation$apDrop, colour,
                shadow);
    }

    /**
     * Drops the x{tpMultiplier} line (decision 7 made TP
     * unspendable; the line also sits on row 7, and moved down it
     * would end 8px past the panel bottom).
     *
     * @param graphics the frame
     * @param font the font
     * @param text the line (dropped)
     * @param x the x (dropped)
     * @param y the y (dropped)
     * @param colour the colour (dropped)
     * @param shadow the shadow flag (dropped)
     */
    @Redirect(method = "renderStatsInfo", at = @At(value = "INVOKE",
            ordinal = 12,
            target = "Lcom/dragonminez/client/util/TextUtil;drawStringWithBorder(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIII)V"))
    private void cultivation$noTpMultiplier(GuiGraphics graphics, Font font,
                                            Component text, int x, int y,
                                            int colour, int shadow) {
        // The TP multiplier line is dead (decision 7).
    }

    /**
     * Drops the AP/TPC hover tooltip (the fourth advanced tooltip in
     * the method) - its rect still covers row 6, and two tooltips
     * would stack on the same cursor.
     *
     * @param graphics the frame
     * @param font the font
     * @param mouseX the mouse x
     * @param mouseY the mouse y
     * @param maxWidth the bound width
     * @param maxHeight the bound height
     * @param title the title (dropped)
     * @param desc the description (dropped)
     * @param extras the extras (dropped)
     * @param colour the tooltip colour (dropped)
     */
    @Redirect(method = "renderStatsInfo", at = @At(value = "INVOKE",
            ordinal = 3,
            target = "Lcom/dragonminez/client/util/TextUtil;renderAdvancedTooltip(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;IIIILnet/minecraft/network/chat/Component;Ljava/util/List;Ljava/util/List;I)V"))
    private void cultivation$noApHover(GuiGraphics graphics, Font font,
                                       int mouseX, int mouseY, int maxWidth,
                                       int maxHeight, Component title,
                                       List<Component> desc,
                                       List<Component> extras,
                                       int colour) {
        // The block's tooltip rect still covers row 6 - never stack.
    }

    /**
     * One row at the loop's column: bold label (the loop bolds its
     * labels through their style transform), the stat in whole
     * points as the value (ruling 5), the loop's hover rect and the
     * row's own tooltip.
     *
     * @param graphics the frame
     * @param font the font
     * @param y the row's y
     * @param stat the attribute slot (6 = KPR, 7 = BPR)
     */
    private void cultivation$drawPurityRow(GuiGraphics graphics, Font font,
                                           int y, int stat) {
        ScaledScreen screen = (ScaledScreen) (Object) this;
        MutableComponent label = PurityRows.label(stat)
                .withStyle(ChatFormatting.BOLD);
        TextUtil.drawStringWithBorder(graphics, font, label, 42, y, 14095410,
                0);
        int points = PurityRows.points(stat);
        TextUtil.drawStringWithBorder(graphics, font,
                screen.txt(PurityRows.valueText(points)), 75, y,
                PurityValueColour.statColour(), 0);
        int mouseX = cultivation$mouseX;
        int mouseY = cultivation$mouseY;
        if (mouseX >= 42 && mouseX <= 67 && mouseY >= y && mouseY <= y + 9) {
            TutorialHost host = (TutorialHost) (Object) this;
            TextUtil.renderAdvancedTooltip(graphics, font, mouseX, mouseY,
                    host.tutorialWidth(), host.tutorialHeight(),
                    PurityRows.title(stat), PurityRows.desc(stat),
                    PurityRows.rowExtras(stat), 14095410);
        }
    }
}
//?}
