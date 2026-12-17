//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import com.yami.dmzsparking.client.menu.MenuPaint;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.bitwisemadness.dragonminezcultivation.attribute.CultivationAttributes;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.realm.RealmGradeMultiplier;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.util.DisplayPrecision;

/**
 * The 7th and 8th stat rows' shared content (owner ruling: KPR and
 * BPR are true stats with their own rows on both stat screens and
 * their own octagon corners). Both screens and the octagon corners
 * build their own tooltip (the stock helpers AIOOBE at slot 6 - the
 * label/value/colour arrays are length 6 - and the {@code Tip} record
 * is package-private), so everything they need lives here: the label,
 * the whole-number value, the DMZ "modified" colour convention and
 * the title/description/extras triple both tooltip paths render.
 *
 * <p>Deliberately OUTSIDE the mixin package: Mixin rejects any
 * class in a config-owned {@code mixin.*} namespace that is not
 * itself a mixin ("cannot be referenced directly", paid for at
 * runtime). The row -&gt; aspect table and the cultivation line live
 * here for the same reason a mixin may only merge <b>private</b>
 * members into its target (rule 6): the shared, callable side of
 * the bonus-line machinery sits in this plain class and the
 * {@code StatsCultivationBonusMixin} calls <b>into</b> it.</p>
 *
 * <p><b>Decimal split (owner ruling).</b> The row VALUE is the stat
 * in whole points (0 -&gt; {@code purity.statAnchor}, the number an
 * AP purchase spends), so it renders as an integer everywhere; the
 * decimals live only in the tooltip's bonus line, three of them (the
 * live cost divisor, e.g. {@code 1.450}). Every other decimal this
 * feature prints - the realm factor - also uses three places.</p>
 *
 * <p>Text goes through {@link MenuPaint#tr} so it carries the DMZ
 * smooth font the way the stock rows do; the value turns yellow once
 * the stat leaves its neutral 0 - the exact "moved off the base"
 * pivot DMZ's own {@code statColour} uses for its six stats.</p>
 */
public final class PurityRows {

    /** The attribute slots on both stat screens (spec's row 6/7). */
    public static final int KPR = 6;
    public static final int BPR = 7;

    /**
     * The left plate's attribute rows (their {@code STATS} order):
     * the aspect whose track feeds that attribute. Slots 6/7 are the
     * 7th and 8th stats (KPR/BPR); their rows and corners read the
     * table here because their tooltip path never reaches
     * {@code stat()} (AIOOBE at 6). Private (SpotBugs
     * MS_MUTABLE_ARRAY): callers go through
     * {@link #cultivationLineFor(int)}.
     */
    private static final String[][] ATTR_ADDS = {
        {"str"}, {"skp"}, {"res"}, {"vit"}, {"pwr"}, {"ene"},
        {"ki_purity"}, {"blood_purity"}
    };

    /** The cultivation line's translation keys (the stock pair). */
    private static final String CULTIVATION_KEY =
            "gui.dragonminez_cultivation.stats.cultivation";
    private static final String REALM_KEY =
            "gui.dragonminez_cultivation.stats.realm";

    /** Row and corner label keys (the abbreviations, ruling 2). */
    private static final String LABEL_KPR =
            "gui.dragonminez_cultivation.stats.kpr";
    private static final String LABEL_BPR =
            "gui.dragonminez_cultivation.stats.bpr";

    /** The tooltip descriptions (the divisor semantics, per stat). */
    private static final String DESC_KPR =
            "gui.dragonminez_cultivation.stats.kpr.desc";
    private static final String DESC_BPR =
            "gui.dragonminez_cultivation.stats.bpr.desc";

    /**
     * The tooltip's bonus stat - the one place this feature prints a
     * decimal: the live cost divisor, three decimals (ruling 5).
     */
    private static final String BONUS_KEY =
            "gui.dragonminez_cultivation.stats.purity.bonus";

    /** The full attribute names (ruling 2's two-key split). */
    private static final String NAME_KPR =
            "attribute.dragonminez_cultivation.ki_purity";
    private static final String NAME_BPR =
            "attribute.dragonminez_cultivation.blood_purity";

    /** The purity aspect ids (the attributes the rows read). */
    private static final String ASPECT_KPR = "ki_purity";
    private static final String ASPECT_BPR = "blood_purity";

    private PurityRows() {
    }

    /**
     * @param stat the attribute slot (6 = KPR, 7 = BPR)
     * @return the row and corner label ("KPR" / "BPR"), in the DMZ font
     */
    public static MutableComponent label(int stat) {
        return MenuPaint.tr(stat == BPR ? LABEL_BPR : LABEL_KPR);
    }

    /**
     * @param stat the attribute slot (6 = KPR, 7 = BPR)
     * @return the tooltip title: the full attribute name, bold - the
     *     stock corner's construction ({@code tr(...).withStyle(BOLD)}
     *     at StatsTexts.hexCorner's return, CFR StatsTexts.java:606)
     *     with the name as the swapped content (ruling 2's two-key
     *     split: the label keeps the abbreviation)
     */
    public static MutableComponent title(int stat) {
        return MenuPaint.tr(stat == BPR ? NAME_BPR : NAME_KPR)
                .withStyle(ChatFormatting.BOLD);
    }

    /**
     * @param stat the attribute slot (6 = KPR, 7 = BPR)
     * @return the tooltip description: the divisor semantics, free
     *     of figures (the bonus line carries the number)
     */
    public static List<Component> desc(int stat) {
        return List.of(MenuPaint.tr(stat == BPR ? DESC_BPR : DESC_KPR));
    }

    /**
     * The ROW tooltip's extras - the stock character-screen row
     * construction verbatim (CFR {@code StatsTexts.stat}: the AQUA
     * {@code Bonus} header at 280 and the GREEN {@code txt("  ...")}
     * entry at 283; the DMZ screen's loop mirrors it at 641/645):
     * AQUA header line, GREEN two-space-indented value entry, then
     * the row's cultivation line (the same line the six stock rows
     * append). Used by both stat screens' rows; the octagon corners
     * keep {@link #cornerExtras(int)} (their stock shape differs).
     *
     * @param stat the attribute slot (6 = KPR, 7 = BPR)
     * @return the row extras list, never null
     */
    public static List<Component> rowExtras(int stat) {
        List<Component> extras = new ArrayList<>(3);
        extras.add(MenuPaint.tr(BONUS_KEY)
                .withStyle(ChatFormatting.AQUA));
        extras.add(MenuPaint.lit("  " + bonusText(divisor(stat)))
                .withStyle(ChatFormatting.GREEN));
        Component line = cultivationLineFor(stat);
        if (line != null) {
            extras.add(line);
        }
        return List.copyOf(extras);
    }

    /**
     * The OCTAGON corner tooltip's extras - the stock
     * {@code hexCorner}'s value-line shape (CFR StatsTexts.java:595:
     * {@code tr(key).append(": ").append(txt(value)).withStyle(AQUA)}):
     * the bonus stat as an AQUA {@code Label: value} line, then the
     * row's cultivation line.
     *
     * @param stat the attribute slot (6 = KPR, 7 = BPR)
     * @return the corner extras list, never null
     */
    public static List<Component> cornerExtras(int stat) {
        List<Component> extras = new ArrayList<>(2);
        extras.add(MenuPaint.tr(BONUS_KEY)
                .append(": ")
                .append(MenuPaint.lit(bonusText(divisor(stat))))
                .withStyle(ChatFormatting.AQUA));
        Component line = cultivationLineFor(stat);
        if (line != null) {
            extras.add(line);
        }
        return List.copyOf(extras);
    }

    /**
     * The cultivation line for one left-plate slot (0..7): the same
     * line looked up through the row -&gt; aspect table, or null when
     * the slot is out of range or no realm scales it - the entry
     * point for the rows, the octagon corners and the stock
     * attribute-row mixin alike.
     *
     * @param stat the attribute slot
     * @return the cultivation line, or null when the row is plain
     */
    public static Component cultivationLineFor(int stat) {
        if (stat < 0 || stat >= ATTR_ADDS.length) {
            return null;
        }
        return cultivationLine(ATTR_ADDS[stat]);
    }

    /**
     * The row's cultivation line: its realm factor for the row's
     * track, or null when no realm scales the row - the stock shape
     * of the bonus mixin's line (moved here so both mixin and rows
     * can call it; a mixin may only merge private members). The
     * decimals follow the synced display precision - three, per the
     * decimal ruling, at the default.
     *
     * @param adds the aspects landing on this row (track lookup)
     * @return the cultivation line, or null when the row is plain
     */
    public static Component cultivationLine(String[] adds) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return null;
        }
        CultivationData data = minecraft.player.getCapability(
                CultivationData.INSTANCE).resolve().orElse(null);
        if (data == null) {
            return null;
        }
        double factor = 1.0D;
        for (String aspect : adds) {
            Track track = RealmGradeMultiplier.trackForAspect(aspect);
            if (track != null) {
                factor = RealmGradeMultiplier.factor(track, data);
                break;
            }
        }
        if (factor == 1.0D) {
            return null;
        }
        String value = DisplayPrecision.format(Locale.ROOT, factor);
        return MenuPaint.tr(CULTIVATION_KEY,
                Component.translatable(REALM_KEY, value).getString());
    }

    /**
     * The live cost divisor on the viewing client player (1.0
     * neutral) - what the octagon corner's radius reads and what the
     * tooltip's bonus line prints, falling back to the neutral 1.0
     * without a usable holder.
     *
     * @param stat the attribute slot (6 = KPR, 7 = BPR)
     * @return the divisor
     */
    public static double divisor(int stat) {
        return CultivationAttributes.purityValue(
                Minecraft.getInstance().player,
                stat == BPR ? ASPECT_BPR : ASPECT_KPR);
    }

    /**
     * The stat in whole points (ruling 4: 0 is neutral, the anchor
     * is the full divisor benefit; ruling 5: the row value is this
     * number, whole everywhere).
     *
     * @param stat the attribute slot (6 = KPR, 7 = BPR)
     * @return the points, 0 without a usable holder
     */
    public static int points(int stat) {
        return CultivationAttributes.statValue(
                Minecraft.getInstance().player,
                stat == BPR ? ASPECT_BPR : ASPECT_KPR);
    }

    /**
     * The row value as it prints: a whole number, no decimals
     * (ruling 5).
     *
     * @param points the stat in points
     * @return the row text
     */
    public static String valueText(int points) {
        return Integer.toString(points);
    }

    /**
     * The bonus stat as it prints: the live divisor at the synced
     * display precision (three decimals at the default; ruling 5:
     * decimals live only here).
     *
     * @param divisor the live cost divisor
     * @return the bonus text ({@code 1.450})
     */
    public static String bonusText(double divisor) {
        return DisplayPrecision.format(Locale.ROOT, divisor);
    }

    /**
     * DMZ's "modified" colour convention: the neutral stat (0
     * points) renders plain, any cultivation- or AP-raised value
     * renders yellow. The two constants are byte-for-byte the pair
     * the stock helpers emit - javap of {@code StatsTexts.statColour}
     * shows {@code ldc 16776960} / {@code ldc_w 16766891}, and the
     * DMZ screen's loop carries the same pair (its {@code diff}
     * branch at renderStatsInfo offset 1679/1685) - and each screen
     * composes them exactly as it composes stock's (Sparking:
     * {@code 0xFF000000 | colour}, DMZ: the raw int), so a purity
     * row's value is the same colour as STR..ENE's in every state.
     *
     * @param points the stat in points
     * @return {@code 16776960} (0xFFFF00) or {@code 16766891}
     */
    public static int colour(int points) {
        return points > 0 ? 16776960 : 16766891;
    }
}
//?}
