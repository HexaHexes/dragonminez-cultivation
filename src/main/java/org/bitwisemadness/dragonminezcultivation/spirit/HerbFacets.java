//? if forge {
package org.bitwisemadness.dragonminezcultivation.spirit;

import java.util.Map;
import org.bitwisemadness.dragonminezcultivation.focus.AspectCatalog;

/**
 * Which aspect each species' permanent eat pays (issue #2: the aspect
 * follows the herb species). The owner's reading of each crop - a
 * meteor strikes, an oozaru hauls, kaioshin fruit purifies ki - kept in
 * code beside the species table it belongs to (FLAG: candidate for the
 * eligible-species datapack file).
 */
public final class HerbFacets {

    private static final Map<String, String> FACETS = Map.ofEntries(
            Map.entry("zenkai_lotus", "vit"),
            Map.entry("aura_lily", "pwr"),
            Map.entry("hermit_fern", "ene"),
            Map.entry("kaioshin_fruit", AspectCatalog.KI_PURITY),
            Map.entry("katchin_sprout", "res"),
            Map.entry("meteor_flower", "skp"),
            Map.entry("namek_moss", AspectCatalog.BLOOD_PURITY),
            Map.entry("oozaru_root", "str"),
            Map.entry("senzu_blue", "ene"),
            Map.entry("senzu_red", "vit"),
            Map.entry("senzu_yellow", "skp"));

    private HerbFacets() {
    }

    /**
     * @param speciesId the species id ({@code zenkai_lotus})
     * @return that species' aspect id, null for an unknown species
     */
    public static String aspect(String speciesId) {
        return speciesId == null ? null : FACETS.get(speciesId);
    }
}
//?}
