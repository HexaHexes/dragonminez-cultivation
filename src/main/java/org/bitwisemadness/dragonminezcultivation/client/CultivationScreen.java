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
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.FormattedCharSequence;
import org.bitwisemadness.dragonminezcultivation.alchemy.AlchemyFamily;
import org.bitwisemadness.dragonminezcultivation.alchemy.AlchemyManager;
import org.bitwisemadness.dragonminezcultivation.alchemy.DeGatedFamilies;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.network.BreakthroughC2S;
import org.bitwisemadness.dragonminezcultivation.network.CultivationNetwork;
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
 *
 * <p>The Breakthrough button (canon A102.2 + A106, style canon
 * A110) is a real Sparking {@link SlantButton} - the same widget
 * Sparking's navigation bar (page/area looks) and the character
 * screen's stat purchase UI are built from (the buy {@code +} chips
 * are {@code Look.ACTION} at slant 2.5, scale 0.9, constructed in
 * {@code StatsPage.initPage}; javap-cited). So the button carries
 * their frame (the {@code MenuPaint.panel} slanted trapezoid), their
 * hover treatment (brighter gradient, deeper edge factor) and their
 * press treatment (the stock AbstractButton down sound the + chips
 * play) instead of a bare label; its position (left of the grade
 * line) and its action ({@link BreakthroughC2S}) are unchanged.</p>
 */
public final class CultivationScreen extends MenuFrame {

    /** The Sparking page whose slot in the character row we take. */
    private static final String APPEARANCE_KEY =
            "gui.dmzsparking.menu.page.appearance";
    /** Page-row buttons are drawn at this scale (their frame rows). */
    private static final float PAGE_SCALE = 4.0F;

    /**
     * The Breakthrough chip's label scale (style canon A110): the
     * character screen's buy-amount {@code +} chips draw their caption
     * at 0.9 ({@code StatsPage.initPage}, javap-cited) - shipped text
     * was 0.7, the reference chip's own caption wins inside the frame.
     */
    private static final float LABEL_SCALE = 0.9F;

    /**
     * The chip's corner slant - 2.5 is what both references cut into
     * their frames ({@code SlantButton} constructions in the nav bar
     * and the stats purchase UI, javap-cited).
     */
    private static final float SLANT = 2.5F;

    // The stats menu's own colours (owner ruling: same colours).
    private static final int NAME_COLOUR = -669616;
    private static final int DIVIDER_COLOUR = -12168592;
    private static final int BAND_INFO = -277220;
    private static final int BAND_STATISTICS = -450972;

    /**
     * The stats-tooltip colour every stock character-screen tooltip
     * carries (canon A45: our hovers match that visual style) - the
     * band colours above are for the band headers, not tooltips.
     */
    private static final int TIP_COLOUR = 14095410;
    private static final int LABEL_COLOUR = -3287836;
    private static final int VALUE_COLOUR = -1;
    private static final int ROW_COLOUR = -1250068;
    private static final int SMALL_COLOUR = -6906192;

    /** Opens the menu - handed to Sparking's navigation consumers. */
    public CultivationScreen() {
        super(FrameRules.Page.APPEARANCE);
    }

    /**
     * The Breakthrough buttons (canon A102.2 + A106): one per track
     * whose ladder brims AND whose gate opens at init, each carrying
     * the track its press advances. Style canon A110 turned the old
     * painted rect into real {@link SlantButton} widgets, so the
     * widget pass owns the click and this list only refreshes each
     * button's visibility as the synced state moves (every client
     * tick, {@link #tickPage}).
     */
    private final List<ReadyButton> readyButtons = new ArrayList<>();

    /**
     * One Breakthrough button: the track its press advances.
     *
     * @param button the Sparking chip (the nav/buy-button widget,
     *     style canon A110)
     * @param track the track to advance on press
     */
    private record ReadyButton(SlantButton button, Track track) {
    }

    /** No in-page layout: the Breakthrough buttons add themselves. */
    @Override
    protected void initPage() {
        readyButtons.clear();
        Minecraft minecraft = Minecraft.getInstance();
        CultivationData data = data(minecraft);
        if (data == null) {
            return;
        }
        // The realm plate's own row walk: the same tracks, the same
        // anchor and pitch, so each chip sits exactly on the grade
        // line the plate paints for its track.
        FrameRules.Box box = plates().left();
        float k = box.h() / 200.0F;
        float pitch = Math.max(24.0F, FrameRules.pitch(24, box));
        float y = box.y() + 22 * k;
        for (Track track : Track.values()) {
            RealmLadder ladder =
                    RealmLadderManager.INSTANCE.ladder(track).orElse(null);
            if (ladder == null || data.tier(track) >= ladder.tiers().size()) {
                continue;
            }
            if (data.canBreakthrough(track)) {
                breakthroughButton(track, box, y, minecraft);
            }
            y += pitch;
        }
    }

    /**
     * One Breakthrough chip (style canon A110): Sparking's own
     * {@link SlantButton} in the character screen's buy-amount look -
     * the {@code +} chips' geometry family ({@code Look.ACTION},
     * slant 2.5, label at 0.9, the stock press sound), sized to this
     * screen's shipped slot (left of the grade line, 10 tall like the
     * shipped rect) and left-aligned at the plate's text column.
     * {@code left()} hands it to the frame's widget pass, so it slides
     * with the plate and owns its own hover and press exactly like the
     * stock purchase chips.
     *
     * @param track the track the chip advances
     * @param box the realm plate
     * @param rowY the row's plate-local y
     * @param minecraft the client
     */
    private void breakthroughButton(Track track, FrameRules.Box box,
                                    float rowY, Minecraft minecraft) {
        Component label = MenuPaint.tr(
                "gui.dragonminez_cultivation.menu.breakthrough");
        int width = Math.round(minecraft.font.width(label) * LABEL_SCALE) + 8;
        SlantButton button = new SlantButton(box.x() + 8,
                Math.round(rowY + 8), width, 10, SLANT, label,
                SlantButton.Look.ACTION, null,
                () -> CultivationNetwork.CHANNEL.sendToServer(
                        new BreakthroughC2S(track.id())))
                .scale(LABEL_SCALE);
        left(button);
        readyButtons.add(new ReadyButton(button, track));
    }

    /**
     * The live refresh: each chip shows only while its track's gate
     * opens (the shipped per-frame rule, A106), now evaluated per
     * client tick - the frame's own state seam ({@link #signature()}
     * only tracks Sparking's menu state, not our sync).
     */
    @Override
    protected void tickPage() {
        CultivationData data = data(Minecraft.getInstance());
        for (ReadyButton ready : readyButtons) {
            ready.button().visible =
                    data != null && data.canBreakthrough(ready.track());
        }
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
     * The left plate: each cultivation type on two lines - realm,
     * then the grade that runs 0 to 100 before the breakthrough (owner
     * ruling: no progress bar). Hovering the type or the band below
     * its grade reports the track's own tooltip - progress, the
     * threshold beyond it and what the path improves (owner ruling:
     * the contribution line is gone, its hover stays as the track's).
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
                    data.layerProgress(track), data);
            // The stats screen's row shape: label left, value right.
            Component trackName = MenuPaint.tr(track.labelKey());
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
            // A102.2 + A106: the Breakthrough chip sits LEFT of the
            // grade text - a widget now (A110), built in initPage.
            Component realmTitle = MenuPaint.tr(
                    "gui.dragonminez_cultivation.menu.realm_line",
                    MenuPaint.tr(track.labelKey()), view.tier().name())
                    .withStyle(ChatFormatting.BOLD);
            if (over(mouseX, mouseY, x0, y - 1, x1 - x0, 9)) {
                tooltip(graphics, tipX, tipY, realmTitle,
                        view.realmLines(),
                        List.of(view.realmProgressLine()),
                        TIP_COLOUR);
            } else if (over(mouseX, mouseY, x0, y + 8, x1 - x0, 8)) {
                tooltip(graphics, tipX, tipY,
                        MenuPaint.tr(
                                "gui.dragonminez_cultivation.menu.grade_line",
                                String.valueOf(view.grade()),
                                String.valueOf(view.tier().layers()))
                                .withStyle(ChatFormatting.BOLD),
                        view.gradeLines(),
                        List.of(view.gradeProgressLine()),
                        TIP_COLOUR);
            } else if (over(mouseX, mouseY, x0, y + 17, x1 - x0, 5)) {
                // The contribution line is gone (owner ruling); its
                // hover stays, now carrying the track's own tooltip.
                tooltip(graphics, tipX, tipY, realmTitle,
                        view.realmLines(),
                        List.of(view.realmProgressLine()),
                        TIP_COLOUR);
            }
            y += pitch;
        }
    }

    /**
     * The right plate: the alchemy families and the research tier each
     * has unlocked - the pane the owner dedicated to alchemy (the
     * meditation pane moved here). Hovering a family reports its
     * research state, the spirit-realm ceiling (gated families only -
     * the ruling's de-gated three read as fully unlocked) and what the
     * family covers.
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
            // The ruling's de-gated families carry no spirit gate, so
            // their ladder reads as fully unlocked whatever the save
            // holds (research unlocks nothing else today - M4).
            int unlocked = DeGatedFamilies.contains(family.id())
                    ? family.tiers().size()
                    : Math.min(data.researchTier(family.id()),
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
                tooltip(graphics, tipX, tipY,
                        MenuPaint.tr("gui.dragonminez_cultivation.alchemy."
                                + family.id())
                                .withStyle(ChatFormatting.BOLD),
                        familyLines(family, unlocked),
                        familyValueLines(family, unlocked, minecraft),
                        TIP_COLOUR);
            }
            y += pitch;
        }
    }

    /**
     * One realm ladder row's view: the tier, the grade inside it and
     * the hover lines that report progress and the path's
     * improvements. Progress is raw meridians (canon A77.4): a grade
     * costs {@code xpForGrade} meridians, so the grade line reports
     * "X of Y" through A79's live display accessors
     * ({@code xpIntoGrade}/{@code gradeXpTarget} - evaluated from
     * live state, never cached).
     *
     * @param track the cultivation type
     * @param ladder the loaded ladder
     * @param tierIndex the current tier index
     * @param progress the raw meridian progress inside the realm
     * @param data the cultivation state the accessors read
     */
    private record TierView(Track track, RealmLadder ladder, int tierIndex,
                           double progress, CultivationData data) {

        /** @return the current tier */
        Tier tier() {
            return ladder.tier(tierIndex);
        }

        /**
         * The grade the player stands in: grades run 1 through the
         * realm's grade count (the last grade while it brims),
         * resolved from A79's curve-derived grade index (canon
         * A77.4).
         *
         * @return the current grade (1..layers)
         */
        int grade() {
            return data.gradeIndex(track) + 1;
        }

        /**
         * The meridians this grade has opened - A79's display X,
         * evaluated from live state (canon A77.4, no fixed 100).
         *
         * @return the meridians opened in the current grade
         */
        double gradeOpened() {
            return data.xpIntoGrade(track);
        }

        /**
         * The current grade's actual requirement - A79's display Y,
         * re-priced from the curve on every read (the no-cache
         * constraint: a spend that drops grade or realm re-prices
         * immediately).
         *
         * @return the meridians the current grade needs
         */
        double gradeRequirement() {
            return data.gradeXpTarget(track);
        }

        /**
         * @return the hover's narrative lines: the breakthrough
         *     state, what lies beyond and what the path improves
         *     (plain, the stock desc style - the number lives in
         *     {@link #realmProgressLine()}, the stock AQUA value
         *     convention)
         */
        List<Component> realmLines() {
            List<Component> lines = new ArrayList<>();
            if (progress >= data.realmXpTotal(track)) {
                lines.add(MenuPaint.tr(
                        "gui.dragonminez_cultivation.tooltip.ready"));
            }
            // A102.2 + A106: the ready state states its action - the
            // Breakthrough button beside this row sends it (the gate
            // may still hold it shut at the divine band).
            if (data.canBreakthrough(track)) {
                lines.add(MenuPaint.tr(
                        "gui.dragonminez_cultivation.tooltip.ready_click"));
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
         * @return the hover's value line (the grade's place in the
         *     tier), AQUA like the stock stats tooltips' value lines
         */
        Component realmProgressLine() {
            return MenuPaint.tr(
                    "gui.dragonminez_cultivation.tooltip.realmProgress",
                    String.valueOf(grade()),
                    String.valueOf(tier().layers()))
                    .withStyle(ChatFormatting.AQUA);
        }

        /**
         * @return the hover's narrative lines: the ladder's shape
         *     and the full-grade note (plain, the stock desc style -
         *     the number lives in {@link #gradeProgressLine()})
         */
        List<Component> gradeLines() {
            List<Component> lines = new ArrayList<>();
            lines.add(MenuPaint.tr(
                    "gui.dragonminez_cultivation.tooltip.gradeLadder",
                    String.valueOf(tier().layers())));
            if (gradeOpened() >= gradeRequirement()) {
                lines.add(MenuPaint.tr(tierIndex < ladder.lastIndex()
                        ? "gui.dragonminez_cultivation.tooltip.gradeFull"
                        : "gui.dragonminez_cultivation.tooltip.ready"));
            }
            return lines;
        }

        /**
         * @return the hover's value line: meridians opened X of the
         *     grade's live requirement Y (canon A77.4), AQUA like the
         *     stock stats tooltips' value lines
         */
        Component gradeProgressLine() {
            return MenuPaint.tr(
                    "gui.dragonminez_cultivation.tooltip.gradeProgress",
                    String.format(Locale.ROOT, "%.2f", gradeOpened()),
                    String.format(Locale.ROOT, "%.2f", gradeRequirement()))
                    .withStyle(ChatFormatting.AQUA);
        }
    }

    /**
     * The alchemy hover's narrative lines: research state and the
     * family's flavour (plain, the stock desc style - the numbers
     * live in {@link #familyValueLines}, the stock AQUA value
     * convention).
     *
     * @param family the alchemy family
     * @param unlocked the unlocked tier count
     * @return the hover's description lines
     */
    private static List<Component> familyLines(AlchemyFamily family,
                                               int unlocked) {
        List<Component> lines = new ArrayList<>();
        if (unlocked <= 0) {
            lines.add(MenuPaint.tr(
                    "gui.dragonminez_cultivation.tooltip.alchemy.none"));
        }
        lines.add(MenuPaint.tr("gui.dragonminez_cultivation.tooltip.alchemy."
                + family.id()));
        return lines;
    }

    /**
     * The alchemy hover's value lines: tiers unlocked and the
     * spirit-realm ceiling when the family is gated (AQUA, the
     * stock stats tooltips' value-line style).
     *
     * @param family the alchemy family
     * @param unlocked the unlocked tier count
     * @param minecraft the client
     * @return the hover's extras entries
     */
    private static List<Component> familyValueLines(AlchemyFamily family,
                                                    int unlocked,
                                                    Minecraft minecraft) {
        List<Component> lines = new ArrayList<>();
        if (unlocked > 0) {
            lines.add(MenuPaint.tr(
                    "gui.dragonminez_cultivation.tooltip.alchemy.progress",
                    unlocked, family.tiers().size())
                    .withStyle(ChatFormatting.AQUA));
        }
        // The ruling's de-gated families never report a spirit ceiling.
        String ceiling = DeGatedFamilies.contains(family.id())
                ? null : spiritRealmName(minecraft);
        if (ceiling != null) {
            lines.add(MenuPaint.tr(
                    "gui.dragonminez_cultivation.tooltip.alchemy.ceiling",
                    ceiling)
                    .withStyle(ChatFormatting.AQUA));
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
}
//?}
