//? if forge {
package org.bitwisemadness.dragonminezcultivation.focus;

import java.util.ArrayList;
import java.util.List;
import org.bitwisemadness.dragonminezcultivation.alchemy.AlchemyManager;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The focus selector's option lists (cultivation#1's focus vocabulary,
 * the X utility menu's picking cascade): every cultivation track
 * carries its own list of valid focus options - the realm dantian
 * first, then that path's aspects and groups (body and energy offer
 * every kind), the spirit path's alchemy research and form mastery,
 * and the universal general and infusion targets (owner ruling: spirit
 * carries them too).
 *
 * <p>The aspect and group ids mirror the plan's lists (they are DMZ's
 * stat vocabulary, not our content); the spirit list reads the loaded
 * alchemy families so a datapack's families are pickable without code
 * changes. Only the realm foci pay out today - the other writers land
 * with M2/M4, and a picked id simply waits on the capability.</p>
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
     * order: the track's realm first, then its aspects and groups (or
     * alchemy research and form mastery on the spirit path), then the
     * universal targets.
     *
     * @param track the cultivation track
     * @return the track's options
     */
    public static List<Option> optionsFor(Track track) {
        List<Option> options = new ArrayList<>();
        options.add(new Option("realm:" + track.id(),
                "gui.dragonminez_cultivation.focus.track." + track.id()));
        switch (track) {
            case PHYSICAL -> {
                options.addAll(aspects("hp", "hp_regen", "stamina",
                        "stamina_regen", "damage", "defense", "speed"));
                options.addAll(groups("vitality", "stamina"));
            }
            case ENERGY -> {
                options.addAll(aspects("ki", "ki_regen", "ki_damage",
                        "ki_density", "ki_purity"));
                options.addAll(groups("ki"));
            }
            case SPIRITUAL -> {
                for (var family : AlchemyManager.INSTANCE.families()) {
                    options.add(new Option("research:" + family.id(),
                            "gui.dragonminez_cultivation.alchemy."
                                    + family.id()));
                }
                options.add(new Option("form",
                        "gui.dragonminez_cultivation.focus.form"));
            }
            default -> {
            }
        }
        options.add(new Option("general",
                "gui.dragonminez_cultivation.focus.general"));
        options.add(new Option("infusion",
                "gui.dragonminez_cultivation.focus.infusion"));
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

    private static List<Option> aspects(String... ids) {
        List<Option> options = new ArrayList<>();
        for (String id : ids) {
            options.add(new Option("aspect:" + id,
                    "gui.dragonminez_cultivation.focus.aspect." + id));
        }
        return options;
    }

    private static List<Option> groups(String... ids) {
        List<Option> options = new ArrayList<>();
        for (String id : ids) {
            options.add(new Option("group:" + id,
                    "gui.dragonminez_cultivation.focus.group." + id));
        }
        return options;
    }
}
//?}
