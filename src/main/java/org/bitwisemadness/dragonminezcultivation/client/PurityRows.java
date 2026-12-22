//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import com.dragonminez.common.config.ConfigManager;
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
import org.bitwisemadness.dragonminezcultivation.focus.AspectCatalog;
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
     * @return the tooltip title: the stat's own label, bold - the
     *     stock convention on BOTH surfaces ({@code StatsTexts.stat}
     *     titles with {@code tr(statKey(i)).withStyle(BOLD)} at CFR
     *     StatsTexts.java:287 and {@code hexCorner} the same at 606,
     *     the same key their row labels draw, so title == label for
     *     every stock stat). Canon A68 supersedes ruling 2's
     *     full-name title: the naming convention must match stock.
     */
    public static MutableComponent title(int stat) {
        return MenuPaint.tr(stat == BPR ? LABEL_BPR : LABEL_KPR)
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
     * {@code Bonus:} header at 280 and the GREEN {@code txt("  name:
     * op value")} entry at 283; the DMZ screen's loop mirrors it at
     * 641/645): AQUA header line, GREEN two-space-indented
     * {@code KPR: x1.450}-shaped entry (stock always names the entry
     * after its stat and prefixes the op), the row's
     * {@code Cultivation: +X.XX} gain entry (canon A95 - the same
     * line DMZ's own bonus loop draws for the six main stats, which
     * these rows never reach), then the row's cultivation line. Used
     * by both stat screens' rows; the octagon corners keep
     * {@link #cornerExtras(int)} (their stock shape differs, and
     * stock's {@code hexCorner} renders no bonus entries for any
     * stat - javap: {@code StatsTexts} has exactly two
     * {@code getBonuses} calls, both inside {@code stat}).
     *
     * @param stat the attribute slot (6 = KPR, 7 = BPR)
     * @return the row extras list, never null
     */
    public static List<Component> rowExtras(int stat) {
        List<Component> extras = new ArrayList<>(6);
        extras.add(MenuPaint.tr(BONUS_KEY)
                .withStyle(ChatFormatting.AQUA));
        Component gain = gainLine(stat);
        if (gain != null) {
            extras.add(gain);
        }
        Component line = cultivationLineFor(stat);
        if (line != null) {
            extras.add(line);
        }
        extras.addAll(dynamicGrowthExtras(stat));
        return List.copyOf(extras);
    }

    /**
     * The Dynamic Growth section, the way Sparking's own stat tooltips
     * carry it (javap on the pinned 9657085 jar: an AQUA
     * {@code dynamicgrowth.dragonminez.title} line then the progress
     * entry, gated on DMZ's server-side DynamicGrowth toggle - the
     * same gate, stock text): the row's track lives in the same
     * meridian economy as the six main stats, so the section carries
     * the grade's live meridian progress - the cultivation screen's
     * own A77.4 display figures. KPR/BPR are not members of
     * Sparking's {@code DynamicGrowthStat} enum (its {@code valueOf}
     * throws), which is why the stock section never reached these
     * rows.
     *
     * @param stat the attribute slot (6 = KPR, 7 = BPR)
     * @return the section's lines, empty when the growth is off or no
     *     realm scales the row
     */
    private static List<Component> dynamicGrowthExtras(int stat) {
        if (stat < 0 || stat >= ATTR_ADDS.length) {
            return List.of();
        }
        if (!ConfigManager.getServerConfig().getDynamicGrowth()
                .isEnabled()) {
            return List.of();
        }
        Track track = trackFor(ATTR_ADDS[stat]);
        if (track == null) {
            return List.of();
        }
        CultivationData data = holderData();
        if (data == null) {
            return List.of();
        }
        List<Component> extras = new ArrayList<>(2);
        extras.add(MenuPaint.tr("dynamicgrowth.dragonminez.title")
                .withStyle(ChatFormatting.AQUA));
        extras.add(MenuPaint.lit("  " + MenuPaint.tr(
                        "gui.dragonminez_cultivation.tooltip.gradeProgress",
                        String.format(Locale.ROOT, "%.2f",
                                data.xpIntoGrade(track)),
                        String.format(Locale.ROOT, "%.2f",
                                data.gradeXpTarget(track))).getString())
                .withStyle(ChatFormatting.GREEN));
        return List.copyOf(extras);
    }

    /**
     * The row's meditation gain line (canon A95): the same
     * {@code Cultivation: +X.XX} entry DMZ's bonus loop draws for
     * the six main stats, built here from the focus ledger because
     * the purity rows hand-build their extras (stock's helpers
     * AIOOBE at slot 6). The text comes from
     * {@link AspectCatalog#gainLineText(double)}; no line shows while the row
     * has earned nothing, exactly like an absent bonus entry.
     *
     * @param stat the attribute slot (6 = KPR, 7 = BPR)
     * @return the gain line, or null when this row has earned none
     */
    public static Component gainLine(int stat) {
        if (stat < 0 || stat >= ATTR_ADDS.length) {
            return null;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return null;
        }
        CultivationData data = minecraft.player.getCapability(
                CultivationData.INSTANCE).resolve().orElse(null);
        if (data == null) {
            return null;
        }
        double total = data.focusGain(ATTR_ADDS[stat][0]);
        if (total <= 0.0D) {
            return null;
        }
        return MenuPaint.lit(AspectCatalog.gainLineText(total))
                .withStyle(ChatFormatting.GREEN);
    }

    /**
     * The OCTAGON corner tooltip's extras - the stock
     * {@code hexCorner}'s value-line shape (CFR StatsTexts.java:595
     * / the multiplier-line pattern at 250: {@code tr(key)} +
     * {@code ": x"} + {@code txt(value)}, AQUA): the divisor as a
     * {@code KPR: x1.450} line named after the stat (stock names
     * every corner line after its stat - "Max Ki: 20"), then the
     * row's cultivation line.
     *
     * @param stat the attribute slot (6 = KPR, 7 = BPR)
     * @return the corner extras list, never null
     */
    public static List<Component> cornerExtras(int stat) {
        List<Component> extras = new ArrayList<>(2);
        extras.add(MenuPaint.tr(stat == BPR ? LABEL_BPR : LABEL_KPR)
                .append(": x")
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
     * track, or null when no realm scales the row (canon A65: ONE
     * shared builder for every panel - the text comes from
     * {@link RealmGradeMultiplier#realmLine}, byte-for-byte the
     * Bonus section's entry wording, and the component wraps it the
     * way the stock entry prints: the DMZ font through
     * {@link MenuPaint#lit} and GREEN). The decimals follow the
     * synced display precision - three, per the decimal ruling, at
     * the default.
     *
     * @param adds the aspects landing on this row (track lookup)
     * @return the cultivation line, or null when the row is plain
     */
    public static Component cultivationLine(String[] adds) {
        CultivationData data = holderData();
        if (data == null) {
            return null;
        }
        Track track = trackFor(adds);
        if (track == null) {
            return null;
        }
        double factor = RealmGradeMultiplier.factor(track, data);
        String text = RealmGradeMultiplier.realmLine(track, factor);
        if (text == null) {
            return null;
        }
        return MenuPaint.lit("  " + text).withStyle(ChatFormatting.GREEN);
    }

    /**
     * The viewing client holder's cultivation data, or null without a
     * usable holder (the menus' null-safety shape).
     *
     * @return the capability data, or null
     */
    private static CultivationData holderData() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return null;
        }
        return minecraft.player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
    }

    /**
     * The one track a row's aspects land on (canon A69's mapping), or
     * null when no realm scales the row.
     *
     * @param adds the aspects landing on the row
     * @return the track, or null
     */
    private static Track trackFor(String[] adds) {
        for (String aspect : adds) {
            Track track = RealmGradeMultiplier.trackForAspect(aspect);
            if (track != null) {
                return track;
            }
        }
        return null;
    }

    /**
     * The live cost divisor on the viewing client player (1.0
     * neutral) - what the octagon corner's radius reads and what the
     * corner tooltip's bonus line prints, falling back to the neutral
     * 1.0 without a usable holder.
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
}
//?}
