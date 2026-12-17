//? if forge {
package org.bitwisemadness.dragonminezcultivation.spirit;

import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import org.bitwisemadness.dragonminezcultivation.realm.DragonMineZNamespace;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;
import org.slf4j.Logger;

/**
 * The datapack-driven eligible-species list (issue #2's A51 flag): the
 * wild scatter picks only from {@link #eligible()}, which the
 * {@code data/<ns>/spirit/eligible_species.json} files set on reload.
 * The code default is every crop species, so worldgen works before any
 * file loads and when the file is removed.
 *
 * <p>Same forgiving shape as the realm-ladder and progression reload
 * managers (decision 9): a malformed file logs and is skipped (the current list
 * stands), foreign namespaces and unknown paths are ignored, and an
 * unknown or non-crop species id logs once and is skipped per entry.
 * Commands, item registration and wishes deliberately keep
 * {@link SpiritSpecies#ALL} - only wild worldgen eligibility reads this
 * list.</p>
 */
public final class SpiritEligibility {

    /** The one file path this list reads ({@code eligible_species.json}). */
    public static final String FILE_PATH = "eligible_species";

    /** The file shape: {@code {"species": ["zenkai_lotus", ...]}}. */
    static final Codec<EligibleFile> FILE_CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    Codec.STRING.listOf().fieldOf("species")
                            .forGetter(EligibleFile::species)
            ).apply(instance, EligibleFile::new));

    /** The runtime instance the reload listener feeds. */
    public static final SpiritEligibility INSTANCE = new SpiritEligibility();

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Null until a datapack file loads; the code default stands until then. */
    private List<SpiritSpecies.Entry> loaded;

    /**
     * Applies one reload pass over the {@code spirit/} folder's files.
     *
     * @param jsons every file element by id
     */
    public void apply(Map<ResourceLocation, JsonElement> jsons) {
        for (Map.Entry<ResourceLocation, JsonElement> file : jsons.entrySet()) {
            ResourceLocation id = file.getKey();
            if (!DragonMineZNamespace.isOurs(id)) {
                continue;
            }
            if (!FILE_PATH.equals(id.getPath())) {
                LOGGER.warn("Ignoring spirit file with unknown path: {}", id);
                continue;
            }
            DataResult<EligibleFile> result;
            try {
                result = FILE_CODEC.parse(JsonOps.INSTANCE, file.getValue());
            } catch (RuntimeException exception) {
                LOGGER.error("Skipping spirit file {}: {}", id,
                        exception.getMessage());
                continue;
            }
            Optional<EligibleFile> parsed = result.result();
            if (parsed.isEmpty()) {
                LOGGER.error("Skipping spirit file {}: {}", id, result.error()
                        .map(error -> error.message()).orElse("unparseable JSON"));
                continue;
            }
            loaded = resolve(parsed.get());
        }
    }

    /**
     * @return the species a wild scatter may pick, in file order
     */
    public List<SpiritSpecies.Entry> eligible() {
        return loaded != null ? loaded : SpiritSpecies.crops();
    }

    /** Drops the loaded list back to the code default (tests only). */
    public void clear() {
        loaded = null;
    }

    /**
     * Resolves one parsed file's ids, logging and skipping every id
     * that is unknown or a seed mirror (house rule: bad entries never
     * poison the list).
     *
     * @param file the parsed file
     * @return the resolved crop entries, in file order
     */
    private static List<SpiritSpecies.Entry> resolve(EligibleFile file) {
        ArrayList<SpiritSpecies.Entry> entries = new ArrayList<>();
        for (String id : file.species()) {
            Optional<SpiritSpecies.Entry> found = SpiritSpecies.byId(id);
            if (found.isEmpty()) {
                LOGGER.warn("Skipping unknown spirit species '{}'", id);
                continue;
            }
            SpiritSpecies.Entry entry = found.get();
            if (!SpiritSpecies.crops().contains(entry)) {
                LOGGER.warn("Skipping spirit species '{}': not a wild-plantable crop",
                        id);
                continue;
            }
            entries.add(entry);
        }
        return List.copyOf(entries);
    }

    /** One parsed file: the species ids it lists. */
    record EligibleFile(List<String> species) {
    }
}
//?}
