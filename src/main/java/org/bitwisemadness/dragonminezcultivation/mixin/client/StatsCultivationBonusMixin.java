//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.common.stats.StatsData;
import com.yami.dmzsparking.client.menu.MenuPaint;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.realm.RealmGradeMultiplier;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The statistics rows' cultivation line - the realm factor only
 * (owner trim ruling: DMZ's native {@code Bonus:} section renders
 * our BonusStats entries itself, so the additions that used to ride
 * this line are dropped here rather than shown twice). The left
 * plate's attribute rows carry no line any more: their Bonus
 * section now states the realm factor itself (owner ruling: "shown
 * under Bonus just like the Sacred Water stats multiplier" - see
 * {@link CharacterStatsRealmBonusMixin} and
 * {@link StatsTextsRealmBonusMixin}), so keeping the line would
 * show the same factor twice in one tooltip. Only the statistics
 * list rows keep it - their tooltip has no Bonus section at all.
 *
 * <p>Each statistics row appends one line to its advanced section
 * carrying the row's realm multiplier when it moves (the owner's
 * realm/grade ruling: the multiplier reads per row, so a row whose
 * track has earned grades states it - three decimals, the owner's
 * "bump to 3 decimals everywhere": a grade is worth 0.005 by
 * default, so the third digit is the step). Rows whose track earned
 * no grades show no line. The line exists only while shift is held -
 * the section it joins is built exactly that way (their
 * {@code advancedHint} carries the "press SHIFT" note otherwise; on
 * rows where the advanced content is only ours, this mixin offers
 * that same note itself, never twice).</p>
 *
 * <p>{@code StatsTexts} is package-private, hence the string
 * {@code @Mixin} form and the fully-disambiguated {@code statistic}
 * descriptor (its one-argument overload resolves otherwise). The row
 * travels through a private static field - one render thread builds
 * one tooltip at a time - and the line joins the {@code extras}
 * list before the {@code Tip} is built, so no record type of theirs
 * is referenced.</p>
 */
@Mixin(targets = "com.yami.dmzsparking.client.menu.frame.StatsTexts",
        remap = false)
public final class StatsCultivationBonusMixin {

    /** Translation keys (their {@code P} prefix, our suffixes). */
    private static final String PREFIX =
            "gui.dragonminez_cultivation.stats.";
    private static final String CULTIVATION_KEY = PREFIX + "cultivation";
    private static final String REALM_KEY = PREFIX + "realm";

    /**
     * Their own "press SHIFT" note ({@code StatsTexts.advancedHint}),
     * offered on rows whose only advanced content is ours.
     */
    private static final String HINT_KEY =
            "gui.dragonminez.character_stats.shift_hint";

    /** The row whose tooltip is being built (client render thread). */
    private static int cultivation$row = -1;

    /**
     * The statistics rows in order (their {@code STATISTICS}): the
     * aspects whose track feeds that row, for the realm factor. RES
     * drives stamina, defense and speed, SKP the strike row (and
     * overhaul's SPD row), and ki Purity rides the ENE row - it feeds
     * no track and is skipped.
     */
    private static final String[][] ROW_ADDS = {
        {"str"}, {"skp"}, {"res"}, {"res"}, {"vit"}, {"pwr"},
        {"ene", "ki_purity"}, {"res", "skp"}
    };

    private StatsCultivationBonusMixin() {
    }

    /**
     * Notes which row's tooltip is under construction before the
     * description list is passed to the {@code Tip} record.
     *
     * @param data the viewed stats
     * @param row the statistics row
     * @param cir the injection callback (the target returns a Tip, so
     *     Mixin demands the returnable form even though we ignore it)
     */
    @Inject(method = "statistic(Lcom/dragonminez/common/stats/StatsData;I)"
            + "Lcom/yami/dmzsparking/client/menu/frame/StatsTexts$Tip;",
            at = @At("HEAD"))
    private static void cultivation$noteRow(StatsData data, int row,
            CallbackInfoReturnable<?> cir) {
        cultivation$row = row;
    }

    /**
     * The line joins the row's **advanced** section - the owner
     * ruling: bonus stats from cultivation belong under the
     * descriptions that show when hovering a statistic with shift
     * pressed. Their extras list only carries that section's content
     * while {@link Screen#hasShiftDown()} (otherwise it carries the
     * "press SHIFT" hint), so the line rides shift; without shift the
     * row still offers their hint whenever THIS row's bonus is the
     * reason the section exists (owner ruling: the hint must appear
     * when cultivation has boosted the value) - and never twice, their
     * {@code advancedHint} may already have added it.
     *
     * @param extras the row's advanced-description lines
     * @return the same list, with the line or the offer appended
     */
    @ModifyArg(method = "statistic(Lcom/dragonminez/common/stats/StatsData;I)"
            + "Lcom/yami/dmzsparking/client/menu/frame/StatsTexts$Tip;",
            at = @At(value = "INVOKE",
                    target = "Lcom/yami/dmzsparking/client/menu/frame"
                            + "/StatsTexts$Tip;<init>(Lnet/minecraft/network"
                            + "/chat/Component;Ljava/util/List;Ljava/util/"
                            + "List;I)V"),
            index = 2)
    private static List<Component> cultivation$cultivationBonus(
            List<Component> extras) {
        int row = cultivation$row;
        if (row < 0 || row >= ROW_ADDS.length) {
            return extras;
        }
        cultivation$place(extras, cultivation$line(ROW_ADDS[row]));
        return extras;
    }

    /**
     * Places the row's bonus: the line itself while shift is held,
     * their "press SHIFT" hint otherwise (skipped when they already
     * carry it), and nothing when the row has no bonus at all.
     *
     * @param extras the row's advanced-description lines
     * @param line the bonus line, or null when nothing was gained
     */
    private static void cultivation$place(List<Component> extras,
                                          Component line) {
        if (line == null) {
            return;
        }
        if (Screen.hasShiftDown()) {
            extras.add(line);
            return;
        }
        for (Component extra : extras) {
            if (extra.getContents() instanceof TranslatableContents contents
                    && HINT_KEY.equals(contents.getKey())) {
                return;
            }
        }
        extras.add(Component.translatable(HINT_KEY)
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    /**
     * The row's cultivation line: its realm factor for the row's
     * track, or null when no realm scales the row (the additions
     * live in DMZ's native {@code Bonus:} section now - owner trim
     * ruling).
     *
     * @param adds the aspects landing on this row (track lookup)
     * @return the cultivation line, or null when the row is plain
     */
    private static Component cultivation$line(String[] adds) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return null;
        }
        CultivationData data = minecraft.player.getCapability(
                CultivationData.INSTANCE).resolve().orElse(null);
        if (data == null) {
            return null;
        }
        double factor = cultivation$realmFactor(data, adds);
        if (factor == 1.0D) {
            return null;
        }
        StringBuilder entries = new StringBuilder();
        cultivation$appendRealm(entries, factor);
        return MenuPaint.tr(CULTIVATION_KEY, entries.toString());
    }

    /**
     * The realm factor behind this row: the track its aspects feed
     * (one track per row - ki Purity feeds none and is skipped).
     *
     * @param data the viewed player's cultivation state
     * @param adds the aspects landing on this row
     * @return the multiplier, 1.0 when no realm scales the row
     */
    private static double cultivation$realmFactor(CultivationData data,
                                                  String[] adds) {
        for (String aspect : adds) {
            Track track = RealmGradeMultiplier.trackForAspect(aspect);
            if (track != null) {
                return RealmGradeMultiplier.factor(track, data);
            }
        }
        return 1.0D;
    }

    /**
     * Adds the realm entry: three decimals (owner bump - the
     * two-decimal render plus its 1.00 fallback is gone; a grade is
     * worth 0.005 by default, so the third digit carries the step).
     *
     * @param entries the list built so far
     * @param factor the realm multiplier to state
     */
    private static void cultivation$appendRealm(StringBuilder entries,
                                                double factor) {
        String value = String.format(Locale.ROOT, "%.3f", factor);
        entries.append(Component.translatable(REALM_KEY, value).getString());
    }
}
//?}
