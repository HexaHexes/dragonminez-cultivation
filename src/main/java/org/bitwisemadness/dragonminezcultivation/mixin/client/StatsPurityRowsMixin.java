//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.client.gui.tutorial.TutorialHost;
import com.dragonminez.client.util.TextUtil;
import com.yami.dmzsparking.client.menu.MenuPaint;
import com.yami.dmzsparking.client.menu.SlantButton;
import com.yami.dmzsparking.client.menu.frame.StatsPage;
import com.yami.dmzsparking.menu.CharacterFit;
import com.yami.dmzsparking.menu.FrameRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import org.bitwisemadness.dragonminezcultivation.attribute.CultivationAttributes;
import org.bitwisemadness.dragonminezcultivation.client.PurityRows;
import org.bitwisemadness.dragonminezcultivation.client.PurityValueColour;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.focus.AspectCatalog;
import org.bitwisemadness.dragonminezcultivation.network.CultivationNetwork;
import org.bitwisemadness.dragonminezcultivation.network.IncreasePurityC2S;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The left plate's 7th and 8th stat rows (owner ruling: KPR and BPR
 * are true stats), the TP-removal gap being filled, and the AP line
 * that takes over the reclaimed room.
 *
 * <p><b>Layout (owner ruling, h=200 and h=170 both verified by
 * {@code PurityLayoutFitTest}).</b> The info section already lost
 * its TPs row ({@code StatsPageMixin.cultivation$noTpsRow}), which
 * vacates one info-row slot at the bottom of that section. The whole
 * stats block - band, buy chips, stat rows and the {@code +} buttons
 * - moves UP by exactly that slot ({@code statsInfoRow} pitch, one
 * info row) so it fills the gap; the move happens inside
 * {@code StatsPage}'s four private wrappers (not at call sites), so
 * initPage's buttons and leftPlate's rows stay aligned. Rows 6/7
 * are then drawn from the NEW anchor ({@code statsStatRow} minus the
 * same pitch), and the player's AP is drawn stock-style in the room
 * the move reclaims at the bottom (the old affordable line's
 * geometry - the only slot that clears row 7's glyphs in both plate
 * regimes).</p>
 *
 * <p><b>Cost block.</b> The remaining block - the rule, the
 * affordable dot and the affordable line - cannot coexist with rows
 * 6/7 at any pitch and cannot move down (both plate heights
 * overflow), so all three draws are dropped (research Option A).
 * Cost hover is already dead in {@link StatsPageMixin}, so nothing
 * of the block remains; its cost row survives only as this mixin's
 * injection anchor and the AP line's position.</p>
 *
 * <p><b>Purchase (owner ruling).</b> KPR and BPR are raisable with
 * pending attribute points like the six stock stats: initPage gains
 * two {@code +} buttons at rows 6/7 (same geometry as the stock
 * ones) that send {@link IncreasePurityC2S}; the minigame and DMZ
 * capsule channels stay excluded (server-side, pinned by a
 * gametest).</p>
 *
 * <p>The rows keep the loop's own drawing (label/value/hover) and
 * own their tooltip through public
 * {@code TextUtil.renderAdvancedTooltip}, because
 * {@code StatsTexts.stat(6)} AIOOBEs at its first instruction and
 * the {@code Tip} record is package-private.</p>
 */
@Mixin(value = StatsPage.class, remap = false)
public final class StatsPurityRowsMixin {

    /** The click multiplier this page's {@code +} buttons spend. */
    @Shadow
    private int multiplier;

    /**
     * The left plate captured while initPage runs (the buttons'
     * geometry), cleared at initPage's head so an early return
     * cannot reuse a previous plate. Private: mixins merge only
     * private fields (rule 6); one render thread builds one page.
     */
    private static FrameRules.Box cultivation$plate;

    private StatsPurityRowsMixin() {
    }

    /**
     * Drops the cost rule (leftPlate's third rect - the block cannot
     * stay under rows 6/7 and cannot move down).
     *
     * @param graphics the frame
     * @param x the rect x (dropped)
     * @param y the rect y (dropped)
     * @param w the rect width (dropped)
     * @param h the rect height (dropped)
     * @param colour the rect colour (dropped)
     */
    @Redirect(method = "leftPlate", at = @At(value = "INVOKE", ordinal = 2,
            target = "Lcom/yami/dmzsparking/client/menu/MenuPaint;rect(Lnet/minecraft/client/gui/GuiGraphics;FFFFI)V"))
    private void cultivation$noCostRule(GuiGraphics graphics, float x,
                                        float y, float w, float h,
                                        int colour) {
        // The cost block is removed (owner ruling, Option A).
    }

    /**
     * Drops the affordable dot (leftPlate's second newDot).
     *
     * @param graphics the frame
     * @param x the dot x (dropped)
     * @param y the dot y (dropped)
     */
    @Redirect(method = "leftPlate", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lcom/yami/dmzsparking/client/menu/MenuPaint;newDot(Lnet/minecraft/client/gui/GuiGraphics;FF)V"))
    private void cultivation$noAffordableDot(GuiGraphics graphics, float x,
                                             float y) {
        // The cost block is removed (owner ruling, Option A).
    }

    /**
     * Drops the affordable line (leftPlate's second 8-argument
     * FormattedCharSequence text call - the first is the info value;
     * both carry the trailing scale float).
     *
     * @param graphics the frame
     * @param font the font
     * @param text the line (dropped)
     * @param x the x (dropped)
     * @param y the y (dropped)
     * @param colour the colour (dropped)
     * @param shadow the shadow flag (dropped)
     * @param scale the text scale (dropped)
     */
    @Redirect(method = "leftPlate", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lcom/yami/dmzsparking/client/menu/MenuPaint;text(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;FFIZF)V"))
    private void cultivation$noAffordableLine(GuiGraphics graphics, Font font,
                                              FormattedCharSequence text,
                                              float x, float y, int colour,
                                              boolean shadow, float scale) {
        // The cost block is removed (owner ruling, Option A).
    }

    /**
     * The stats band moves up one info row - into the slot the
     * removed TPs row left vacant (owner layout ruling).
     *
     * @param box the left plate
     * @return the band's y, one info-row pitch higher
     */
    @Redirect(method = "statsBand", at = @At(value = "INVOKE",
            target = "Lcom/yami/dmzsparking/menu/CharacterFit;statsBand(Lcom/yami/dmzsparking/menu/FrameRules$Box;)F"))
    private float cultivation$bandUp(FrameRules.Box box) {
        return CharacterFit.statsBand(box)
                - StatsPurityRowsMixin.cultivation$gap(box);
    }

    /**
     * The buy chips row follows the band up one info row.
     *
     * @param box the left plate
     * @return the buy row's y, one info-row pitch higher
     */
    @Redirect(method = "buyRow", at = @At(value = "INVOKE",
            target = "Lcom/yami/dmzsparking/menu/CharacterFit;statsBuyRow(Lcom/yami/dmzsparking/menu/FrameRules$Box;)F"))
    private float cultivation$buyRowUp(FrameRules.Box box) {
        return CharacterFit.statsBuyRow(box) - StatsPurityRowsMixin.cultivation$gap(box);
    }

    /**
     * Every stat row (0-7) follows the band up one info row, so
     * rows 6/7 sit at the NEW anchor and the stock rows and their
     * {@code +} buttons move with them.
     *
     * @param box the left plate
     * @param row the stat row index
     * @return the row's y, one info-row pitch higher
     */
    @Redirect(method = "statRow", at = @At(value = "INVOKE",
            target = "Lcom/yami/dmzsparking/menu/CharacterFit;statsStatRow(Lcom/yami/dmzsparking/menu/FrameRules$Box;I)F"))
    private float cultivation$rowUp(FrameRules.Box box, int row) {
        return StatsPurityRowsMixin.cultivation$row(box, row);
    }

    /**
     * The gap the stats block moves up by: one info-row pitch (the
     * slot the removed TPs row occupied).
     *
     * @param box the left plate
     * @return the pitch of an info row at this plate height
     */
    private static float cultivation$gap(FrameRules.Box box) {
        return FrameRules.pitch(11, box);
    }

    /**
     * A stat row's y at the NEW anchor: the stock slot minus the
     * one-info-row move - the single formula the rows, their hover
     * rects and the {@code +} buttons all read.
     *
     * @param box the left plate
     * @param stat the attribute slot (0..7)
     * @return the row's y
     */
    private static float cultivation$row(FrameRules.Box box, int stat) {
        return CharacterFit.statsStatRow(box, stat)
                - StatsPurityRowsMixin.cultivation$gap(box);
    }

    /**
     * Notes the left plate while initPage runs so the purity
     * {@code +} buttons (added at RETURN) know their geometry;
     * initPage reads it through the buy row, which runs after the
     * stats-null guard.
     *
     * @param page the stats page
     * @param box the left plate
     * @return the stock buy row, moved up with the block
     */
    @Redirect(method = "initPage", at = @At(value = "INVOKE",
            target = "Lcom/yami/dmzsparking/client/menu/frame/StatsPage;buyRow(Lcom/yami/dmzsparking/menu/FrameRules$Box;)F"))
    private float cultivation$notePlate(StatsPage page, FrameRules.Box box) {
        StatsPurityRowsMixin.cultivation$plate = box;
        return CharacterFit.statsBuyRow(box) - StatsPurityRowsMixin.cultivation$gap(box);
    }

    /**
     * Forgets the previous plate before initPage runs, so an early
     * return (no stats) cannot add buttons from stale geometry.
     *
     * @param ci the injection callback
     */
    @Inject(method = "initPage", at = @At("HEAD"))
    private void cultivation$clearPlate(CallbackInfo ci) {
        StatsPurityRowsMixin.cultivation$plate = null;
    }

    /**
     * The KPR/BPR {@code +} buttons (owner ruling: the two purity
     * stats are purchasable with AP like the six stock ones): same
     * geometry as the stock buttons at rows 6/7 of the NEW anchor,
     * shown only while AP can actually buy, sending
     * {@link IncreasePurityC2S} on click. Fires at initPage's every
     * return; without a captured plate (the stats-null early return)
     * there is nothing to attach to.
     *
     * @param ci the injection callback
     */
    @Inject(method = "initPage", at = @At("RETURN"))
    private void cultivation$purityButtons(CallbackInfo ci) {
        FrameRules.Box box = StatsPurityRowsMixin.cultivation$plate;
        if (box == null || Minecraft.getInstance().player == null) {
            return;
        }
        int plusH = Math.min(11, Math.round(FrameRules.pitch(12, box)));
        for (int stat = PurityRows.KPR; stat <= PurityRows.BPR; stat++) {
            String aspect = stat == PurityRows.BPR
                    ? AspectCatalog.BLOOD_PURITY
                    : AspectCatalog.KI_PURITY;
            if (!StatsPurityRowsMixin.cultivation$canBuy(aspect)) {
                continue;
            }
            SlantButton button = new SlantButton(box.right() - 22,
                    Math.round(StatsPurityRowsMixin.cultivation$row(box, stat)) - 2,
                    15, plusH, 2.5F, MenuPaint.lit("+"),
                    SlantButton.Look.ACTION, null,
                    () -> {
                        org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation
                                .LOGGER.info(
                                        "[purity-buy] click {} x{} (client: points={}, AP={})",
                                        aspect, this.multiplier,
                                        CultivationAttributes.statValue(
                                                Minecraft.getInstance().player,
                                                aspect),
                                        StatsPurityRowsMixin.cultivation$ap());
                        CultivationNetwork.CHANNEL.sendToServer(
                                new IncreasePurityC2S(aspect,
                                        this.multiplier));
                    })
                    .scale(0.9F);
            ((SparkingScreenWidgets) (Object) this)
                    .cultivation$left(button);
        }
    }

    /**
     * Whether AP can buy one click of a purity stat: pending points
     * above zero and the stat below its anchor (the cap that makes
     * the anchor the full divisor benefit).
     *
     * @param aspect the purity aspect id
     * @return true when a {@code +} button should show
     */
    private static boolean cultivation$canBuy(String aspect) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return false;
        }
        StatsData stats = StatsProvider
                .get(StatsCapability.INSTANCE, minecraft.player)
                .resolve().orElse(null);
        if (stats == null || stats.getPendingAttributePoints() <= 0) {
            return false;
        }
        return CultivationAttributes.statValue(minecraft.player, aspect)
                < CultivationConfig.purityStatAnchor();
    }

    /**
     * The viewer's pending attribute points (the AP line's value).
     *
     * @return the AP on hand, 0 without a holder
     */
    private static int cultivation$ap() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return 0;
        }
        StatsData stats = StatsProvider
                .get(StatsCapability.INSTANCE, minecraft.player)
                .resolve().orElse(null);
        return stats == null ? 0 : stats.getPendingAttributePoints();
    }

    /**
     * Draws rows 6 (KPR) and 7 (BPR) at their NEW anchor and, below
     * them, the stock-style AP line in the reclaimed room - so they
     * are the last things leftPlate paints and their tooltip renders
     * on top.
     *
     * @param graphics the frame
     * @param box the left plate
     * @param mouseX the mouse x (already pose-local, like the loop's)
     * @param mouseY the mouse y (already pose-local)
     * @param ci the injection callback
     */
    @Inject(method = "leftPlate", at = @At(value = "INVOKE",
            target = "Lcom/yami/dmzsparking/client/menu/frame/StatsPage;costRow(Lcom/yami/dmzsparking/menu/FrameRules$Box;)F"))
    private void cultivation$purityRows(GuiGraphics graphics, FrameRules.Box box,
                                        int mouseX, int mouseY, CallbackInfo ci) {
        Font font = Minecraft.getInstance().font;
        this.cultivation$drawPurityRow(graphics, font, box, mouseX, mouseY,
                PurityRows.KPR);
        this.cultivation$drawPurityRow(graphics, font, box, mouseX, mouseY,
                PurityRows.BPR);
        this.cultivation$drawApLine(graphics, font, box);
    }

    /**
     * One row: label and value exactly like the loop's rows (the
     * plate's x+8 column, the right-aligned value column, the loop's
     * label colour), then the hover rect and tooltip when the cursor
     * is inside it. The value is the stat in whole points (ruling 5).
     *
     * @param graphics the frame
     * @param font the font
     * @param box the left plate
     * @param mouseX the mouse x (pose-local)
     * @param mouseY the mouse y (pose-local)
     * @param stat the attribute slot (6 = KPR, 7 = BPR)
     */
    private void cultivation$drawPurityRow(GuiGraphics graphics, Font font,
                                           FrameRules.Box box, int mouseX,
                                           int mouseY, int stat) {
        float y = StatsPurityRowsMixin.cultivation$row(box, stat);
        float x0 = box.x() + 8.0F;
        Component label = PurityRows.label(stat);
        MenuPaint.text(graphics, font, label, x0, y, -2681806, true);
        int points = PurityRows.points(stat);
        MutableComponent value = MenuPaint.lit(PurityRows.valueText(points));
        MenuPaint.text(graphics, font, value,
                box.right() - 26 - font.width(value), y,
                0xFF000000 | PurityValueColour.statColour(), false);
        float width = Math.max(25, font.width(label));
        if (mouseX >= x0 && mouseX <= x0 + width
                && mouseY >= y && mouseY <= y + 8.0F) {
            TutorialHost host = (TutorialHost) (Object) this;
            TextUtil.renderAdvancedTooltip(graphics, font, mouseX, mouseY,
                    host.tutorialWidth(), host.tutorialHeight(),
                    PurityRows.title(stat), PurityRows.desc(stat),
                    PurityRows.rowExtras(stat), 14095410);
        }
    }

    /**
     * The player's AP, stock-style (the removed cost line's own
     * drawing: label left, value right, the stock AP colours), in
     * the room the stats move reclaims - the old affordable line's
     * slot, scaled the same way so it clears row 7 in both plate
     * regimes.
     *
     * @param graphics the frame
     * @param font the font
     * @param box the left plate
     */
    private void cultivation$drawApLine(GuiGraphics graphics, Font font,
                                        FrameRules.Box box) {
        int ap = StatsPurityRowsMixin.cultivation$ap();
        float y = CharacterFit.statsCostRow(box) + 9.0F * CharacterFit.k(box);
        float x0 = box.x() + 8.0F;
        float x1 = box.right() - 8.0F;
        Component label = MenuPaint.tr(
                "gui.dragonminez.character_stats.ap");
        MutableComponent value = MenuPaint.lit(Integer.toString(ap));
        MenuPaint.text(graphics, font, label, x0, y,
                ap > 0 ? -5018625 : -13893662, false, 0.65F);
        MenuPaint.text(graphics, font, value,
                x1 - font.width(value) * 0.65F, y,
                ap > 0 ? -256 : -12735, false, 0.65F);
    }
}
//?}
