//? if forge {
package org.bitwisemadness.dragonminezcultivation.focus;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import org.bitwisemadness.dragonminezcultivation.alchemy.AlchemyManager;
import org.bitwisemadness.dragonminezcultivation.meditation.MeditationYield;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The focus selector's option lists (cultivation#1's focus vocabulary,
 * the X utility menu's picking cascade): every cultivation track
 * carries its own list of valid focus options - the realm dantian
 * first (named for what it does, owner ruling: "Realm Breakthrough"),
 * then that path's aspects (body and energy), the spirit path's alchemy
 * research, form mastery and the held-item infusion (owner ruling:
 * held item lives under the spirit menu alone). The old group,
 * everything and universal-infusion entries are gone (owner rulings:
 * remove HP/STM/Ki + Regen, remove "cultivate everything").
 *
 * <p>The aspect ids mirror the plan's lists (they are DMZ's stat
 * vocabulary, not our content); the spirit list reads the loaded
 * alchemy families so a datapack's families are pickable without code
 * changes. Every kind goes through {@link FocusWriters} - group and
 * general writers stay for ids an older pick may carry, they are
 * simply no longer offered here, and the held item still waits on
 * M4.</p>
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
     * {@code hp}): the realm option reads "Realm Breakthrough", an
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
                    : "gui.dragonminez_cultivation.focus.aspect."
                    + focus.target();
            case GROUP -> groupKey(focus.target());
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
     * @param target the group id from a stored focus
     * @return that group's lang key, or null when no such group ships
     *     (the catalog answers an unknown id with an empty list)
     */
    private static String groupKey(String target) {
        List<String> members = AspectCatalog.group(target);
        if (members == null || members.isEmpty()) {
            return null;
        }
        return "gui.dragonminez_cultivation.focus.group." + target;
    }

    private static List<Option> aspects(List<String> ids) {
        List<Option> options = new ArrayList<>();
        for (String id : ids) {
            options.add(new Option("aspect:" + id,
                    "gui.dragonminez_cultivation.focus.aspect." + id));
        }
        return options;
    }
}
//?}
