//? if forge {
package org.bitwisemadness.dragonminezcultivation.registry;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import net.minecraft.resources.ResourceLocation;

/**
 * The one species constant every spirit registry and command builds from:
 * the DMZ crop each spirit variant mirrors, keyed by its block id for the
 * {@code herb convert} lookup and the {@code herb place} source. The owner's
 * herb scope: eight crops, the three senzu beans and their seed items - the
 * list changes on the owner's word.
 */
public final class SpiritSpecies {

    /** Registry path prefix shared by every spirit block and item. */
    public static final String SPIRIT_PREFIX = "spirit_";

    /** Every registered species, in registration order. */
    public static final List<Entry> ALL = List.of(
            crop("zenkai_lotus"),
            crop("aura_lily"),
            crop("hermit_fern"),
            crop("kaioshin_fruit"),
            crop("katchin_sprout"),
            crop("meteor_flower"),
            crop("namek_moss"),
            crop("oozaru_root"),
            crop("senzu_blue"),
            crop("senzu_red"),
            crop("senzu_yellow"),
            seed("senzu_bean_seeds_blue", "senzu_blue"),
            seed("senzu_bean_seeds_red", "senzu_red"),
            seed("senzu_bean_seeds_yellow", "senzu_yellow"));

    /** The species ids, ready for command suggestions. */
    public static final List<String> IDS = ALL.stream().map(Entry::id).toList();

    private static final Map<ResourceLocation, Entry> BY_SOURCE_BLOCK =
            new LinkedHashMap<>();
    private static final Random RANDOM = new Random();

    /** The wild-plantable species: first mapping per source block (crops). */
    private static final List<Entry> CROPS;

    static {
        for (Entry entry : ALL) {
            // Seeds mirror their bean's crop, so the crop species is the one
            // a harvest reads back: the first mapping for a source wins.
            BY_SOURCE_BLOCK.putIfAbsent(entry.sourceBlock(), entry);
        }
        CROPS = ALL.stream()
                .filter(entry -> BY_SOURCE_BLOCK.get(entry.sourceBlock()) == entry)
                .toList();
    }

    /**
     * The crop species Liquid Essence ships art for (canons A62 + A62.1):
     * every crop EXCEPT the three senzu beans - "Senzu Beans do not
     * refine and are used directly", so the refinement recipes, the
     * model-predicate ordinals and the essence tab all walk this list
     * and senzu can never reach them. Registration order = override
     * ordinal order.
     */
    public static final List<Entry> ESSENCE_CROPS = CROPS.stream()
            .filter(entry -> !entry.id().startsWith("senzu_"))
            .toList();

    /**
     * @param speciesId the species id
     * @return that species' Liquid Essence model-predicate ordinal
     *     (canon A62: the override lists are written from
     *     {@link #ESSENCE_CROPS} in order), -1 for a species with no
     *     essence art (the senzu crops - A62.1) or no stamp at all
     */
    public static int essenceOrdinal(String speciesId) {
        if (speciesId == null) {
            return -1;
        }
        for (int i = 0; i < ESSENCE_CROPS.size(); i++) {
            if (ESSENCE_CROPS.get(i).id().equals(speciesId)) {
                return i;
            }
        }
        return -1;
    }

    private SpiritSpecies() {
    }

    /**
     * @param id the species id ({@code zenkai_lotus})
     * @return that species' constant entry, empty for an unknown id
     */
    public static Optional<Entry> byId(String id) {
        for (Entry entry : ALL) {
            if (entry.id().equals(id)) {
                return Optional.of(entry);
            }
        }
        return Optional.empty();
    }

    /**
     * @param sourceBlock the DMZ crop block id
     * @return the species that plant mirrors, empty when none does
     */
    public static Optional<Entry> bySourceBlock(ResourceLocation sourceBlock) {
        return Optional.ofNullable(BY_SOURCE_BLOCK.get(sourceBlock));
    }

    /**
     * The crop species - the edible, wild-plantable rows; the seed
     * mirrors are excluded because their source block already maps to
     * the crop entry. The copy keeps the SpotBugs rep-exposure rule
     * honest (the shared filter only exempts getInstance).
     *
     * @return every crop species, in registration order
     */
    public static List<Entry> crops() {
        return List.copyOf(CROPS);
    }

    /**
     * @return a uniformly picked registered species
     */
    public static Entry random() {
        return ALL.get(RANDOM.nextInt(ALL.size()));
    }

    /**
     * @param speciesId the species id
     * @return the shared registry path of its item
     */
    public static String spiritPath(String speciesId) {
        return SPIRIT_PREFIX + speciesId;
    }

    private static Entry crop(String id) {
        return new Entry(id, new ResourceLocation("dragonminez", id + "_crop"),
                false);
    }

    private static Entry seed(String id, String cropId) {
        return new Entry(id, new ResourceLocation("dragonminez", cropId + "_crop"),
                true);
    }

    /**
     * One species: its spirit id and the DMZ crop block it mirrors - the
     * crop both hosts the stamped block entity and names the harvest item.
     *
     * @param id the species id
     * @param sourceBlock the DMZ plant block id it mirrors
     * @param seed whether the entry is an item-only seed species (A54.4:
     *     a seed's tab row carries no realm or grade)
     */
    public record Entry(String id, ResourceLocation sourceBlock, boolean seed) {
    }
}
//?}
