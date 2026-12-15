//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import com.yami.dmzsparking.client.menu.MenuPaint;
import com.yami.dmzsparking.client.menu.SlantButton;
import com.yami.dmzsparking.client.menu.frame.MenuFrame;
import com.yami.dmzsparking.menu.BarLayout;
import com.yami.dmzsparking.menu.FrameRules;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.FormattedCharSequence;
import org.bitwisemadness.dragonminezcultivation.alchemy.AlchemyFamily;
import org.bitwisemadness.dragonminezcultivation.alchemy.AlchemyManager;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.focus.AspectCatalog;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadder;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadderManager;
import org.bitwisemadness.dragonminezcultivation.realm.Tier;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The cultivation menu (owner ruling: a Sparking-hub page, full move -
 * decision 8 overturned). It is built on Sparking's own
 * {@link MenuFrame} - the frame a page like the stats menu stands on -
 * so it carries the stats menu's layout: the three plates around the
 * player model, the navigation bar (page row + area bar) along the
 * bottom, and the hint line. The nav bar is theirs; this class never
 * paints over it.
 *
 * <p>Every label is drawn through {@link MenuPaint} - their
 * {@code tr}/{@code lit} helpers style text with DragonMineZ' smooth
 * font, and the colours are the stats menu's own row colours (owner
 * ruling: same font and colours as DMZ's and Sparking's menus).</p>
 *
 * <p>Content moved out of DMZ's stats menu: the three realm ladders
 * (was {@code CharacterStatsLadderMixin}) and the spiritual stat row
 * (was overhaul's {@code SpiritualStatDisplayMixin}). The left plate
 * shows each cultivation type on two lines - realm, then the grade
 * that runs 0 to 100 before the breakthrough (owner ruling) - with
 * hover tooltips for progress and what the path improves; the right
 * plate presents the alchemy families' research tiers. The meditation
 * focus picker lives in the X utility menu (owner ruling), not here.</p>
 *
 * <p>The entry button replaces Sparking's appearance button in the
 * character page row (owner styling ruling: all caps, centred); see
 * {@link #placeNavEntry}.</p>
 */
public final class CultivationScreen extends MenuFrame {

    /** The Sparking page whose slot in the character row we take. */
    private static final String APPEARANCE_KEY =
            "gui.dmzsparking.menu.page.appearance";
    /** Page-row buttons are drawn at this scale (their frame rows). */
    private static final float PAGE_SCALE = 4.0F;

    // The stats menu's own colours (owner ruling: same colours).
    private static final int NAME_COLOUR = -669616;
    private static final int DIVIDER_COLOUR = -12168592;
    private static final int BAND_INFO = -277220;
    private static final int BAND_STATISTICS = -450972;
    private static final int LABEL_COLOUR = -3287836;
    private static final int VALUE_COLOUR = -1;
    private static final int ROW_COLOUR = -1250068;
    private static final int SMALL_COLOUR = -6906192;

    /** Opens the menu - handed to Sparking's navigation consumers. */
    public CultivationScreen() {
        super(FrameRules.Page.APPEARANCE);
    }

    /**
     * Places the cultivation entry into a Sparking navigation bar they
     * already laid out. Where the character page row carries its
     * appearance slot (the frame bar, both on their pages and on this
     * one) the button takes that slot - same bounds, all caps, centred
     * (owner rulings); with their slot's chosen look it does nothing,
     * otherwise it opens this screen. Where no such slot exists (the
     * classic area bar, the page pager) the entry is appended at the
     * end of the first widget's row instead, so the menu stays
     * reachable either way.
     *
     * @param widgets the bar's widget list (modified in place)
     * @param open their screen-open consumer, or null for a direct open
     */
    public static void placeNavEntry(List<AbstractWidget> widgets,
                                     Consumer<Screen> open) {
        if (widgets == null || widgets.isEmpty()) {
            return;
        }
        for (int i = 0; i < widgets.size(); i++) {
            if (!isAppearanceSlot(widgets.get(i))) {
                continue;
            }
            SlantButton slot = (SlantButton) widgets.get(i);
            boolean chosen = slot.look() == SlantButton.Look.PAGE_CHOSEN;
            Runnable onClick = chosen ? () -> { } : open != null
                    ? () -> open.accept(new CultivationScreen())
                    : () -> Minecraft.getInstance()
                            .setScreen(new CultivationScreen());
            widgets.set(i, new SlantButton(slot.getX(), slot.getY(),
                    slot.getWidth(), slot.getHeight(), PAGE_SCALE,
                    capsLabel(), slot.look(), null, onClick).centred());
            return;
        }
        appendNavEntry(widgets, open);
    }

    /**
     * @param widget a bar widget
     * @return true when the widget is Sparking's appearance page button
     */
    private static boolean isAppearanceSlot(AbstractWidget widget) {
        return widget instanceof SlantButton
                && widget.getMessage().getContents()
                        instanceof TranslatableContents contents
                && APPEARANCE_KEY.equals(contents.getKey());
    }

    /**
     * Appends the entry at the end of the first widget's row, styled as
     * one of their area buttons, all caps and centred (owner rulings).
     *
     * @param widgets the bar's widget list (modified in place)
     * @param open their screen-open consumer, or null for a direct open
     */
    private static void appendNavEntry(List<AbstractWidget> widgets,
                                       Consumer<Screen> open) {
        AbstractWidget first = widgets.get(0);
        int rowY = first.getY();
        int endX = first.getX() + first.getWidth();
        for (AbstractWidget widget : widgets) {
            if (widget.getY() == rowY) {
                endX = Math.max(endX, widget.getX() + widget.getWidth());
            }
        }
        int width = Minecraft.getInstance().font.width(capsLabel()) + 14;
        Runnable onClick = open != null
                ? () -> open.accept(new CultivationScreen())
                : () -> Minecraft.getInstance()
                        .setScreen(new CultivationScreen());
        widgets.add(new SlantButton(endX + BarLayout.GAP, rowY, width,
                BarLayout.HEIGHT, 5.0F, capsLabel(),
                SlantButton.Look.AREA, (graphics, x, y, scale) -> { },
                onClick).centred());
    }

    /**
     * The menu title as the button caption: all caps, in their font
     * (owner rulings).
     *
     * @return the caption
     */
    private static Component capsLabel() {
        String title = Component.translatable(
                "gui.dragonminez_cultivation.menu.title").getString();
        return MenuPaint.lit(title.toUpperCase(Locale.ROOT));
    }

    /** No in-page buttons: the navigation bar carries navigation. */
    @Override
    protected void initPage() {
    }

    /** The player model stands in the middle, as on the stats menu. */
    @Override
    protected boolean hasCenterModel() {
        return true;
    }

    /** Lays the content out on the stats menu's three plates. */
    @Override
    protected void renderContent(GuiGraphics graphics, int mouseX,
                                 int mouseY, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        FrameRules.Plates plates = plates();
        int floor = getUiHeight() - 50 - 6;
        int modelScale = Math.round(75.0F * Math.min(1.0F,
                (floor - plates.top().bottom() - 6) / 135.0F));
        renderPlayer(graphics, getUiWidth() / 2, floor, modelScale,
                mouseX, mouseY, partialTick);

        int top = topOffset(partialTick);
        int left = leftOffset(partialTick);
        int right = rightOffset(partialTick);

        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, top, 0.0F);
        namePlate(graphics, plates.top(), minecraft);
        graphics.pose().popPose();

        graphics.pose().pushPose();
        graphics.pose().translate(left, 0.0F, 0.0F);
        realmPlate(graphics, plates.left(), minecraft,
                mouseX - left, mouseY, mouseX, mouseY);
        graphics.pose().popPose();

        graphics.pose().pushPose();
        graphics.pose().translate(right, 0.0F, 0.0F);
        alchemyPlate(graphics, plates.right(), minecraft,
                mouseX - right, mouseY, mouseX, mouseY);
        graphics.pose().popPose();
    }

    /**
     * The top plate: the player's name over a divider - the spot the
     * stats menu gives its battle power.
     *
     * @param graphics the frame
     * @param box the top plate
     * @param minecraft the client
     */
    private void namePlate(GuiGraphics graphics, FrameRules.Box box,
                           Minecraft minecraft) {
        MenuPaint.plate(graphics, box.x(), box.y(), box.w(), box.h(),
                200, true);
        if (minecraft.player == null) {
            return;
        }
        Component name = MenuPaint.lit(minecraft.player.getName().getString());
        FormattedCharSequence fitted = MenuPaint.fit(minecraft.font, name,
                Math.round((box.w() - 16) / 1.1F));
        float nameWidth = minecraft.font.width(fitted) * 1.1F;
        MenuPaint.text(graphics, minecraft.font, fitted,
                box.x() + (box.w() - nameWidth) / 2.0F, box.y() + 12,
                NAME_COLOUR, true, 1.1F);
        MenuPaint.rect(graphics, box.x() + 8, box.y() + 30,
                box.w() - 16, 1, DIVIDER_COLOUR);
    }

    /**
     * The left plate: each cultivation type on three lines - realm,
     * then the grade that runs 0 to 100 before the breakthrough (owner
     * ruling: no progress bar), then what this path has fed into each
     * of its stats through focus selections. Hovering a type reports
     * its progress and what the path improves; hovering the gains line
     * spells every stat out in full.
     *
     * @param graphics the frame
     * @param box the left plate
     * @param minecraft the client
     * @param mouseX the mouse, plate-local
     * @param mouseY the mouse, plate-local
     * @param tipX the tooltip anchor x (screen ui space)
     * @param tipY the tooltip anchor y (screen ui space)
     */
    private void realmPlate(GuiGraphics graphics, FrameRules.Box box,
                            Minecraft minecraft, int mouseX, int mouseY,
                            int tipX, int tipY) {
        MenuPaint.plate(graphics, box.x(), box.y(), box.w(), box.h(),
                200, true);
        float k = box.h() / 200.0F;
        float x0 = box.x() + 8;
        float x1 = box.right() - 8;
        MenuPaint.band(graphics, minecraft.font,
                box.x() + box.w() / 2.0F, box.y() + 6 * k,
                MenuPaint.tr("gui.dragonminez_cultivation.menu.realms"),
                BAND_INFO, x0, x1);
        CultivationData data = data(minecraft);
        if (data == null) {
            return;
        }
        float y = box.y() + 22 * k;
        float pitch = Math.max(24.0F, FrameRules.pitch(24, box));
        for (Track track : Track.values()) {
            RealmLadder ladder =
                    RealmLadderManager.INSTANCE.ladder(track).orElse(null);
            if (ladder == null || data.tier(track) >= ladder.tiers().size()) {
                continue;
            }
            int tierIndex = data.tier(track);
            TierView view = new TierView(track, ladder, tierIndex,
                    data.layerProgress(track));
            // The stats screen's row shape: label left, value right.
            Component trackName = MenuPaint.lit(pretty(track.id()));
            FormattedCharSequence nameFitted = MenuPaint.fit(minecraft.font,
                    trackName, Math.round((box.w() - 16) / 0.85F));
            MenuPaint.text(graphics, minecraft.font, nameFitted, x0, y,
                    LABEL_COLOUR, false, 0.85F);
            Component realmValue = MenuPaint.lit(view.tier().name());
            FormattedCharSequence realmFitted = MenuPaint.fit(minecraft.font,
                    realmValue, Math.round((box.w() - 16) / 0.85F));
            float realmWidth = minecraft.font.width(realmFitted) * 0.85F;
            MenuPaint.text(graphics, minecraft.font, realmFitted,
                    x1 - realmWidth, y, VALUE_COLOUR, false, 0.85F);
            Component grade = MenuPaint.tr(
                    "gui.dragonminez_cultivation.menu.grade_line",
                    String.valueOf(view.grade()),
                    String.valueOf(view.tier().layers()));
            float gradeWidth = minecraft.font.width(grade) * 0.7F;
            MenuPaint.text(graphics, minecraft.font, grade,
                    x1 - gradeWidth, y + 9, SMALL_COLOUR, false, 0.7F);
            // The path's contribution line: what focus has fed into
            // each of this path's stats, compact - the hover below
            // spells every figure out in full.
            List<String> aspectIds = AspectCatalog.aspectIds(track);
            if (!aspectIds.isEmpty()) {
                FormattedCharSequence gainsFitted = MenuPaint.fit(
                        minecraft.font, gainsLine(data, aspectIds),
                        Math.round((box.w() - 16) / 0.6F));
                MenuPaint.text(graphics, minecraft.font, gainsFitted,
                        x0, y + 17, SMALL_COLOUR, false, 0.6F);
            }
            Component realmTitle = MenuPaint.tr(
                    "gui.dragonminez_cultivation.menu.realm_line",
                    pretty(track.id()), view.tier().name());
            if (over(mouseX, mouseY, x0, y - 1, x1 - x0, 9)) {
                tooltip(graphics, tipX, tipY, realmTitle,
                        view.realmLines(), List.of(),
                        BAND_INFO);
            } else if (over(mouseX, mouseY, x0, y + 8, x1 - x0, 8)) {
                tooltip(graphics, tipX, tipY, grade,
                        view.gradeLines(), List.of(), BAND_INFO);
            } else if (!aspectIds.isEmpty()
                    && over(mouseX, mouseY, x0, y + 17, x1 - x0, 5)) {
                tooltip(graphics, tipX, tipY,
                        MenuPaint.tr("gui.dragonminez_cultivation.menu."
                                + "gains_line", pretty(track.id())),
                        gainLines(data, aspectIds), List.of(),
                        BAND_INFO);
            }
            y += pitch;
        }
    }

    /**
     * The right plate: the alchemy families and the research tier each
     * has unlocked - the pane the owner dedicated to alchemy (the
     * meditation pane moved here). Hovering a family reports its
     * research state, the spirit-realm ceiling and what the family
     * covers.
     *
     * @param graphics the frame
     * @param box the right plate
     * @param minecraft the client
     * @param mouseX the mouse, plate-local
     * @param mouseY the mouse, plate-local
     * @param tipX the tooltip anchor x (screen ui space)
     * @param tipY the tooltip anchor y (screen ui space)
     */
    private void alchemyPlate(GuiGraphics graphics, FrameRules.Box box,
                              Minecraft minecraft, int mouseX, int mouseY,
                              int tipX, int tipY) {
        MenuPaint.plate(graphics, box.x(), box.y(), box.w(), box.h(),
                200, true);
        float k = box.h() / 200.0F;
        float x0 = box.x() + 8;
        float x1 = box.right() - 8;
        MenuPaint.band(graphics, minecraft.font,
                box.x() + box.w() / 2.0F, box.y() + 6 * k,
                MenuPaint.tr("gui.dragonminez_cultivation.menu.alchemy"),
                BAND_STATISTICS, x0, x1);
        CultivationData data = data(minecraft);
        List<AlchemyFamily> families = AlchemyManager.INSTANCE.families();
        if (data == null || families.isEmpty()) {
            return;
        }
        float y = box.y() + 22 * k;
        float pitch = Math.max(24.0F, FrameRules.pitch(24, box));
        for (AlchemyFamily family : families) {
            int unlocked = Math.min(data.researchTier(family.id()),
                    family.tiers().size());
            Component label = MenuPaint.tr(
                    "gui.dragonminez_cultivation.alchemy." + family.id());
            FormattedCharSequence fitted = MenuPaint.fit(minecraft.font,
                    label, Math.round((box.w() - 16) / 0.85F));
            MenuPaint.text(graphics, minecraft.font, fitted, x0, y,
                    ROW_COLOUR, false, 0.85F);
            Component state = unlocked <= 0
                    ? MenuPaint.tr(
                            "gui.dragonminez_cultivation.menu.alchemy_locked")
                    : MenuPaint.lit(family.tier(unlocked - 1).name());
            MenuPaint.text(graphics, minecraft.font, state, x0, y + 9,
                    SMALL_COLOUR, false, 0.7F);
            if (over(mouseX, mouseY, x0, y - 1, x1 - x0, 18)) {
                tooltip(graphics, tipX, tipY, label,
                        familyLines(family, unlocked, minecraft),
                        List.of(), BAND_STATISTICS);
            }
            y += pitch;
        }
    }

    /**
     * One realm ladder row's view: the tier, the grade inside it (0 to
     * 100) and the hover lines that report progress and the path's
     * improvements.
     *
     * @param track the cultivation type
     * @param ladder the loaded ladder
     * @param tierIndex the current tier index
     * @param progress the fractional layer progress
     */
    private record TierView(Track track, RealmLadder ladder, int tierIndex,
                           double progress) {

        /** @return the current tier */
        Tier tier() {
            return ladder.tier(tierIndex);
        }

        /**
         * The grade the player stands in: grades run 1 through the
         * realm's grade count (the last grade while it brims).
         *
         * @return the current grade (1..layers)
         */
        int grade() {
            if (progress >= tier().layers()) {
                return tier().layers();
            }
            return (int) Math.floor(progress) + 1;
        }

        /**
         * How far the current grade has opened, 0 to 100 - the number
         * the grade tooltip reports (two decimals).
         *
         * @return the grade progress (0..100)
         */
        double gradeProgress() {
            if (progress >= tier().layers()) {
                return 100.0D;
            }
            return (progress - Math.floor(progress)) * 100.0D;
        }

        /**
         * @return the hover's realm lines: the realm's progress with
         *     two decimals, the breakthrough state, and what the path
         *     improves
         */
        List<Component> realmLines() {
            List<Component> lines = new ArrayList<>();
            lines.add(MenuPaint.tr(
                    "gui.dragonminez_cultivation.tooltip.realmProgress",
                    String.valueOf(grade()),
                    String.valueOf(tier().layers())));
            if (progress >= tier().layers()) {
                lines.add(MenuPaint.tr(
                        "gui.dragonminez_cultivation.tooltip.ready"));
            }
            if (tierIndex < ladder.lastIndex()) {
                lines.add(MenuPaint.tr(
                        "gui.dragonminez_cultivation.tooltip.next",
                        ladder.tier(tierIndex + 1).name()));
            } else {
                lines.add(MenuPaint.tr(
                        "gui.dragonminez_cultivation.tooltip.top"));
            }
            lines.add(MenuPaint.tr("gui.dragonminez_cultivation.tooltip."
                    + "improvement." + track.id()));
            return lines;
        }

        /**
         * @return the hover's grade lines: how far the grade has
         *     opened (two decimals of its hundred), the ladder's
         *     shape, and the full-grade note when it brims
         */
        List<Component> gradeLines() {
            List<Component> lines = new ArrayList<>();
            lines.add(MenuPaint.tr(
                    "gui.dragonminez_cultivation.tooltip.gradeProgress",
                    String.format(Locale.ROOT, "%.2f", gradeProgress())));
            lines.add(MenuPaint.tr(
                    "gui.dragonminez_cultivation.tooltip.gradeLadder",
                    String.valueOf(tier().layers())));
            if (gradeProgress() >= 100.0D) {
                lines.add(MenuPaint.tr(tierIndex < ladder.lastIndex()
                        ? "gui.dragonminez_cultivation.tooltip.gradeFull"
                        : "gui.dragonminez_cultivation.tooltip.ready"));
            }
            return lines;
        }
    }

    /**
     * The alchemy hover's lines: research state, the spirit-realm
     * ceiling and the family's flavour.
     *
     * @param family the alchemy family
     * @param unlocked the unlocked tier count
     * @param minecraft the client
     * @return the hover's description lines
     */
    private static List<Component> familyLines(AlchemyFamily family,
                                               int unlocked,
                                               Minecraft minecraft) {
        List<Component> lines = new ArrayList<>();
        if (unlocked <= 0) {
            lines.add(MenuPaint.tr(
                    "gui.dragonminez_cultivation.tooltip.alchemy.none"));
        } else {
            lines.add(MenuPaint.tr(
                    "gui.dragonminez_cultivation.tooltip.alchemy.progress",
                    unlocked, family.tiers().size()));
        }
        String ceiling = spiritRealmName(minecraft);
        if (ceiling != null) {
            lines.add(MenuPaint.tr(
                    "gui.dragonminez_cultivation.tooltip.alchemy.ceiling",
                    ceiling));
        }
        lines.add(MenuPaint.tr("gui.dragonminez_cultivation.tooltip.alchemy."
                + family.id()));
        return lines;
    }

    /**
     * The contribution line under a path's grade: one short entry per
     * aspect of the path - label plus the focus gain that path has
     * actually fed into it, rounded for the glance (the hover below
     * spells every figure out in full).
     *
     * @param data the cultivation state
     * @param aspectIds the path's aspects, in picker order
     * @return the compact contribution line
     */
    private static Component gainsLine(CultivationData data,
                                       List<String> aspectIds) {
        StringBuilder out = new StringBuilder();
        for (String id : aspectIds) {
            if (out.length() > 0) {
                out.append('·');
            }
            out.append(MenuPaint.tr("gui.dragonminez_cultivation.gain."
                    + id).getString());
            out.append(lineValue(data.focusGain(id)));
        }
        return MenuPaint.lit(out.toString());
    }

    /**
     * @param value the accumulated focus gain
     * @return the glance value: whole numbers from one up, two decimals
     *     below it, zero for a stat no focus has fed yet
     */
    private static String lineValue(double value) {
        if (value <= 0.0D) {
            return "0";
        }
        if (value >= 1.0D) {
            return String.valueOf(Math.round(value));
        }
        return String.format(Locale.ROOT, "%.2f", value);
    }

    /**
     * The contribution hover: the path's line, then every one of its
     * stats with its full name and exact figure.
     *
     * @param data the cultivation state
     * @param aspectIds the path's aspects, in picker order
     * @return the tooltip's description lines
     */
    private static List<Component> gainLines(CultivationData data,
                                             List<String> aspectIds) {
        List<Component> lines = new ArrayList<>();
        lines.add(MenuPaint.tr("gui.dragonminez_cultivation.tooltip.gains"));
        for (String id : aspectIds) {
            lines.add(MenuPaint.tr(
                    "gui.dragonminez_cultivation.tooltip.gains.entry",
                    MenuPaint.tr("gui.dragonminez_cultivation.focus.aspect."
                            + id),
                    String.format(Locale.ROOT, "%.2f",
                            data.focusGain(id))));
        }
        return lines;
    }

    /**
     * @param minecraft the client
     * @return the spiritual track's current realm name (the alchemy
     *     research ceiling), or null without the ladder
     */
    private static String spiritRealmName(Minecraft minecraft) {
        CultivationData data = data(minecraft);
        RealmLadder ladder = RealmLadderManager.INSTANCE
                .ladder(Track.SPIRITUAL).orElse(null);
        if (data == null || ladder == null) {
            return null;
        }
        int tier = Math.min(data.tier(Track.SPIRITUAL), ladder.lastIndex());
        return ladder.tier(tier).name();
    }

    /**
     * @param mouseX the mouse x
     * @param mouseY the mouse y
     * @param x the rect x
     * @param y the rect y
     * @param w the rect width
     * @param h the rect height
     * @return true when the mouse is inside the rect
     */
    private static boolean over(int mouseX, int mouseY, float x, float y,
                                float w, float h) {
        return mouseX >= x && mouseX <= x + w
                && mouseY >= y && mouseY <= y + h;
    }

    /**
     * @param minecraft the client
     * @return the local player's cultivation data (may be absent)
     */
    private static CultivationData data(Minecraft minecraft) {
        if (minecraft.player == null) {
            return null;
        }
        return minecraft.player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
    }

    /**
     * @param id a datapack id ({@code qi_gathering})
     * @return the id as a display label ({@code Qi Gathering})
     */
    private static String pretty(String id) {
        String[] words = id.replace('_', ' ').split(" ");
        StringBuilder out = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(word.charAt(0)))
                    .append(word.substring(1));
        }
        return out.toString();
    }
}
//?}
