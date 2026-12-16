//? if forge {
package org.bitwisemadness.dragonminezcultivation.registry;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import net.minecraft.resources.ResourceLocation;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;

/**
 * The one species constant every spirit registry and command builds from:
 * the DMZ plant each spirit variant mirrors, keyed by its block id for the
 * {@code herb convert} lookup. The owner's herb scope: eight crops, the
 * three senzu beans and their seed items - the list changes on the
 * owner's word.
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

    /** The ids that have a spirit block, for the {@code herb place} argument. */
    public static final List<String> BLOCK_IDS = ALL.stream()
            .filter(Entry::blockForm)
            .map(Entry::id)
            .toList();

    private static final Map<ResourceLocation, Entry> BY_SOURCE_BLOCK =
            new LinkedHashMap<>();
    private static final Random RANDOM = new Random();

    static {
        for (Entry entry : ALL) {
            if (entry.blockForm()) {
                BY_SOURCE_BLOCK.put(entry.sourceBlock(), entry);
            }
        }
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
     * @param sourceBlock the DMZ plant block id
     * @return the species that plant mirrors, empty when none does
     */
    public static Optional<Entry> bySourceBlock(ResourceLocation sourceBlock) {
        return Optional.ofNullable(BY_SOURCE_BLOCK.get(sourceBlock));
    }

    /**
     * @return a uniformly picked registered species
     */
    public static Entry random() {
        return ALL.get(RANDOM.nextInt(ALL.size()));
    }

    /**
     * @param speciesId the species id
     * @return the shared registry path of its block or item
     */
    public static String spiritPath(String speciesId) {
        return SPIRIT_PREFIX + speciesId;
    }

    /**
     * @param spiritId a block or item registry id of ours
     * @return the species it belongs to, empty when the id is not ours
     */
    public static Optional<String> speciesOf(ResourceLocation spiritId) {
        String path = spiritId.getPath();
        return spiritId.getNamespace().equals(DragonMineZCultivation.MOD_ID)
                && path.startsWith(SPIRIT_PREFIX)
                ? Optional.of(path.substring(SPIRIT_PREFIX.length()))
                : Optional.empty();
    }

    private static Entry crop(String id) {
        return new Entry(id, new ResourceLocation("dragonminez", id + "_crop"), true);
    }

    private static Entry seed(String id, String cropId) {
        return new Entry(id, new ResourceLocation("dragonminez", cropId + "_crop"), false);
    }

    /**
     * One species: its spirit id, the DMZ plant it mirrors, and whether a
     * spirit block form exists - the senzu seeds are items only.
     *
     * @param id the species id
     * @param sourceBlock the DMZ plant block id
     * @param blockForm true when a spirit block registers for the species
     */
    public record Entry(String id, ResourceLocation sourceBlock, boolean blockForm) {
    }
}
//?}
