//? if forge {
package org.bitwisemadness.dragonminezcultivation.divinity;

import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.config.FormConfig;
import com.dragonminez.common.racial.impl.GlindDivinity;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.util.TransformationsHelper;
import com.dragonminez.server.storage.StorageManager;
import com.yami.dmzsparking.form.GodKiRules;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.ModList;
import org.bitwisemadness.dragonminezcultivation.LoaderAccess;

/**
 * Canon A93's definition seam, A93.1's frost-demon correction and
 * A93.2's data ruling in one walk: divinity IS having a divine
 * form unlocked in DMZ, and WHICH forms are divine comes from the
 * {@link DivineFormTags} datapack tag - never from code.
 *
 * <p>The read walks the holder's race form groups AND DMZ's stack
 * form groups; a group counts when the tag lists it whole, a form
 * counts when the tag lists its {@code group.form} row - and the
 * unlock itself is DMZ's own oracle,
 * {@link TransformationsHelper#getUnlockedForms} /
 * {@link TransformationsHelper#getUnlockedStackForms} (the same
 * lists DMZ's radial and skills menus present as "unlocked"). The
 * unlocked list is only computed for TAGGED groups, so an untagged
 * group costs one set lookup.</p>
 *
 * <p>Canons A93.3 + A93.3.1 add a second, non-form source: divine
 * KI counts as divinity - the Glind RACIAL divine ki (DMZ core's
 * {@link GlindDivinity#hasDivineKi}, which flips with the holder's
 * race and DMZ's racial-skill configs) and the generic
 * {@code divineki} skill (read by DMZ Sparking's
 * {@code GodKiRules.learned}, behind {@link LoaderAccess} because
 * Sparking is a foreign class). The form walk stays fully
 * tag-driven.</p>
 *
 * <p>The pre-A93.2 formType heuristic ("god"/"divine" in the
 * group's type) is retired as a code path: its output now ships as
 * the tag's default rows, so behavior is unchanged out of the box
 * while every boundary decision - including the A93.1 frost-demon
 * rows and any future flip - is a data edit. Missing tag file =
 * empty tag = no FORM divine (the divine-ki half still answers);
 * vanilla missing-tag semantics.</p>
 *
 * <p>The read is a handful of map lookups and integer skill-level
 * compares, cheap enough to answer live per read; no cache layer
 * is needed. The one asynchronous corner is DMZ's own login load -
 * while {@link StorageManager#isLoadPending} says the stats are
 * still arriving the answer is "not answerable yet", and the
 * caller falls back to the synced carrier instead of reading a
 * half-loaded skill map as "no divine form".</p>
 */
public final class DivineForms {

    private DivineForms() {
    }

    /**
     * One derivation answer: whether the question could be answered
     * at all ({@code answerable} - false while DMZ's stats are
     * loading, absent or the mod is missing) and the derived
     * divinity when it could. A nullable {@code Boolean} return
     * would trip SpotBugs' {@code NP_BOOLEAN_RETURN_NULL}, so the
     * "cannot answer" state rides the record instead.
     *
     * @param answerable whether DMZ's form state was readable now
     * @param divine the derived divinity (only meaningful when
     *     {@code answerable})
     */
    public record Derivation(boolean answerable, boolean divine) {
    }

    /**
     * Derives the holder's divinity from DMZ's form-unlock state
     * against the divine-form tag, plus the divine-ki sources of
     * canons A93.3 (Glind racial divine ki) and A93.3.1 (the
     * generic {@code divineki} skill).
     *
     * @param player the player holding the cultivation state
     * @return the derivation; {@code answerable} is false when the
     *     question cannot be answered yet (client side, DMZ absent,
     *     DMZ stats still loading or missing) and the caller then
     *     falls back to the synced carrier
     */
    public static Derivation derive(Player player) {
        if (player == null || player.level().isClientSide
                || !ModList.get().isLoaded("dragonminez")) {
            return new Derivation(false, false);
        }
        if (player instanceof ServerPlayer serverPlayer
                && StorageManager.isLoadPending(serverPlayer)) {
            return new Derivation(false, false);
        }
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElse(null);
        if (stats == null) {
            return new Derivation(false, false);
        }
        DivineFormTags tags = DivineFormTags.INSTANCE;
        String race = stats.getCharacter().getRaceName();
        boolean raceDivine = DivineForms.divineAmong(
                ConfigManager.getAllFormsForRace(race),
                group -> TransformationsHelper.getUnlockedForms(
                        stats, race, group),
                tags);
        if (raceDivine) {
            return new Derivation(true, true);
        }
        boolean stackDivine = DivineForms.divineAmong(
                ConfigManager.getAllStackForms(),
                group -> TransformationsHelper.getUnlockedStackForms(
                        stats, group),
                tags);
        return new Derivation(true,
                stackDivine || DivineForms.holdsDivineKi(stats));
    }

    /**
     * Canons A93.3 + A93.3.1: divine KI counts as divinity from
     * both sources. The Glind RACIAL divine ki is DMZ core
     * ({@link GlindDivinity#hasDivineKi}: racial skills enabled,
     * the glind racial skill enabled, divineKi config on, holder's
     * race carrying the "glind" racial skill) and answers even
     * without Sparking; the generic {@code divineki} skill is read
     * by DMZ Sparking's own detector {@code GodKiRules.learned}
     * (skill level {@code > 0} OR the same racial half), so that
     * half sits behind the {@link LoaderAccess} guard the house
     * pattern mandates for foreign classes.
     *
     * @param stats the holder's DMZ stats
     * @return true when either divine-ki source is held
     */
    private static boolean holdsDivineKi(StatsData stats) {
        return GlindDivinity.hasDivineKi(stats)
                || (LoaderAccess.isLoaded("dmzsparking")
                        && GodKiRules.learned(stats));
    }

    /**
     * One group map's share of the answer: a whole-group row
     * matches as soon as the tag's list of unlocked forms is
     * non-empty, a {@code group.form} row matches when that exact
     * form is unlocked. Untagged groups are skipped before the
     * unlock list is computed.
     *
     * @param groups the form groups to walk (race or stack)
     * @param unlocked DMZ's unlock oracle for one group
     * @param tags the divine-form tag
     * @return true when one tagged form is unlocked
     */
    private static boolean divineAmong(
            Map<String, FormConfig> groups,
            Function<String, List<FormConfig.FormData>> unlocked,
            DivineFormTags tags) {
        if (groups == null || groups.isEmpty()) {
            return false;
        }
        for (String group : groups.keySet()) {
            if (group == null) {
                continue;
            }
            boolean wholeGroup = tags.isDivineGroup(group);
            Set<String> formRows = tags.formRows(group);
            if (!wholeGroup && formRows.isEmpty()) {
                continue;
            }
            List<FormConfig.FormData> list = unlocked.apply(group);
            if (list == null || list.isEmpty()) {
                continue;
            }
            if (wholeGroup) {
                return true;
            }
            for (FormConfig.FormData form : list) {
                if (form != null && form.getName() != null
                        && formRows.contains(form.getName()
                                .toLowerCase(Locale.ROOT))) {
                    return true;
                }
            }
        }
        return false;
    }
}
//?}
