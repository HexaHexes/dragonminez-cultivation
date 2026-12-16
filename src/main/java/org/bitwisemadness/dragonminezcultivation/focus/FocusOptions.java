//? if forge {
package org.bitwisemadness.dragonminezcultivation.focus;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraftforge.fml.ModList;
import org.bitwisemadness.dragonminezcultivation.alchemy.AlchemyManager;
import org.bitwisemadness.dragonminezcultivation.alchemy.DeGatedFamilies;
import org.bitwisemadness.dragonminezcultivation.meditation.MeditationYield;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The focus selector's option lists (cultivation#1's focus vocabulary,
 * the X utility menu's picking cascade): every cultivation track
 * carries its own list of valid focus options - the realm dantian
 * first (named for what it does, owner ruling: "Realm Breakthrough"),
 * then that path's aspects (body and energy), the spirit path's gated
 * alchemy research, form mastery and the held-item infusion (owner
 * ruling: held item lives under the spirit menu alone). The old group,
 * everything and universal-infusion entries are gone (owner rulings:
 * remove HP/STM/Ki + Regen, remove "cultivate everything"), and so are
 * the potions, charms and improvements research picks (owner ruling:
 * spirit stops gating those families).
 *
 * <p>The aspect ids mirror DMZ's stat vocabulary (not our content) -
 * six main stats plus the unified ki sub-stat, with SKP shown as SPD
 * while dragonminez-overhaul is loaded; the spirit list reads the
 * loaded alchemy families so a datapack's families are pickable
 * without code changes - minus the ruling's de-gated three
 * ({@link DeGatedFamilies}). Every kind goes through
 * {@link FocusWriters} - the general writer stays for ids an older
 * pick may carry, while a stale group id now pays nothing (groups are
 * gone), and the held item still waits on M4.</p>
 */
public final class FocusOptions {

    /**
     * One pickable focus.
     *
     * @param id the stored focus id ({@code realm:physical} ...)
     * @param labelKey the lang key for its display label
     */
    public record Option(String id, String labelKey) {
    }

    private FocusOptions() {
    }

    /**
     * The valid focus options for one cultivation track, in display
     * order: the track's realm first, then its aspects (or alchemy
     * research, form mastery and the held item on the spirit path).
     *
     * @param track the cultivation track
     * @return the track's options
     */
    public static List<Option> optionsFor(Track track) {
        List<Option> options = new ArrayList<>();
        options.add(new Option("realm:" + track.id(),
                "gui.dragonminez_cultivation.focus.realm_breakthrough"));
        switch (track) {
            case PHYSICAL -> {
                options.addAll(aspects(AspectCatalog.aspectIds(
                        Track.PHYSICAL)));
            }
            case ENERGY -> {
                options.addAll(aspects(AspectCatalog.aspectIds(
                        Track.ENERGY)));
            }
            case SPIRITUAL -> {
                for (var family : AlchemyManager.INSTANCE.families()) {
                    // Owner ruling: potions, charms and improvements
                    // lose their meditation focus (spirit stops gating
                    // them), so the picker never offers their ids.
                    if (DeGatedFamilies.contains(family.id())) {
                        continue;
                    }
                    options.add(new Option("research:" + family.id(),
                            "gui.dragonminez_cultivation.alchemy."
                                    + family.id()));
                }
                options.add(new Option("form",
                        "gui.dragonminez_cultivation.focus.form"));
                options.add(new Option("infusion",
                        "gui.dragonminez_cultivation.focus.infusion"));
            }
            default -> {
            }
        }
        return List.copyOf(options);
    }

    /**
     * @param focusId a focus id
     * @return true when the id is the default or one of the picker's
     *     offers (the server's validation for {@code FocusC2S})
     */
    public static boolean known(String focusId) {
        if (focusId == null || focusId.isEmpty() || "realm".equals(focusId)) {
            return true;
        }
        for (Track track : Track.values()) {
            for (Option option : optionsFor(track)) {
                if (option.id().equals(focusId)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * The picker's own label for a stored focus id - how the sit popup
     * and the meditation slot must state the focus (owner ruling: the
     * popup names the focus in words, never a raw id like
     * {@code str}): the realm option reads "Realm Breakthrough", an
     * aspect its stat name, a research focus its family. Ids outside
     * the current vocabulary (a stale group, a family a pack deleted)
     * fall back to the plain formatter, so a missing key never shows
     * through.
     *
     * @param focusId the stored focus id
     * @return the label component for that focus
     */
    public static Component labelFor(String focusId) {
        MeditationYield.Focus focus = MeditationYield.parseFocus(focusId);
        String key = switch (focus.kind()) {
            case REALM -> "gui.dragonminez_cultivation.focus."
                    + "realm_breakthrough";
            case ASPECT -> AspectCatalog.get(focus.target()) == null ? null
                    : aspectLabelKey(focus.target());
            case GROUP -> null;
            case GENERAL -> "gui.dragonminez_cultivation.focus.general";
            case RESEARCH -> AlchemyManager.INSTANCE.family(
                    focus.target() == null ? "" : focus.target()).isPresent()
                    ? "gui.dragonminez_cultivation.alchemy." + focus.target()
                    : null;
            case FORM -> "gui.dragonminez_cultivation.focus.form";
            case INFUSION -> "gui.dragonminez_cultivation.focus.infusion";
        };
        if (key == null) {
            return Component.literal(MeditationYield.focusLabel(focusId));
        }
        return Component.translatable(key);
    }

    /**
     * The picker's label key for one aspect: every aspect states its
     * own id, SKP included (owner ruling - dragonminez-overhaul's
     * stat rework renames strike power in place, so {@link #statLabel}
     * flips it there).
     *
     * @param id the aspect id
     * @return the lang key for that aspect's display label
     */
    public static String aspectLabelKey(String id) {
        return "gui.dragonminez_cultivation.focus.aspect." + statLabel(id);
    }

    /**
     * The aspect id as the stats page names it: SKP reads SPD while
     * dragonminez-overhaul is loaded, SKP otherwise. One source of
     * truth for the focus labels and the BonusStats entry names.
     *
     * @param id the aspect id
     * @return the id under its display spelling ({@code spd}/{@code skp})
     */
    static String statLabel(String id) {
        return "skp".equals(id)
                && ModList.get().isLoaded("dragonminez_overhaul")
                ? "spd" : id;
    }

    private static List<Option> aspects(List<String> ids) {
        List<Option> options = new ArrayList<>();
        for (String id : ids) {
            options.add(new Option("aspect:" + id, aspectLabelKey(id)));
        }
        return options;
    }
}
//?}
