package org.bitwisemadness.dragonminezcultivation.progression;

import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import org.bitwisemadness.dragonminezcultivation.realm.DragonMineZNamespace;
import org.slf4j.Logger;

/**
 * Holds the loaded progression rows: per kind (skills / techniques /
 * forms) a default row plus optional per-entry overrides from
 * {@code progression/<kind>.json}.
 *
 * <p>Same forgiving shape as {@code RealmLadderManager} (decision 9): a
 * malformed file logs and is skipped, a broken kind keeps its previous
 * rows, foreign namespaces are ignored, and lookups fall back to the
 * shipped default so usage modifiers never go missing.</p>
 */
public final class ProgressionManager {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** The file shape: {@code {"default": ..., "entries": {...}}}. */
    static final Codec<ProgressionFile> FILE_CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    EntryProgress.CODEC.fieldOf("default").forGetter(ProgressionFile::defaults),
                    Codec.unboundedMap(Codec.STRING, EntryProgress.CODEC)
                            .optionalFieldOf("entries", Map.of())
                            .forGetter(ProgressionFile::entries)
            ).apply(instance, ProgressionFile::new));

    /** The runtime instance the reload listener feeds. */
    public static final ProgressionManager INSTANCE = new ProgressionManager();

    private final Map<String, ProgressionFile> kinds = new HashMap<>();

    /**
     * Applies one reload pass.
     *
     * @param jsons all {@code progression/<kind>.json} elements by id
     */
    public void apply(Map<ResourceLocation, JsonElement> jsons) {
        for (Map.Entry<ResourceLocation, JsonElement> entry : jsons.entrySet()) {
            ResourceLocation id = entry.getKey();
            if (!DragonMineZNamespace.isOurs(id)) {
                continue;
            }
            if (!ProgressionTables.isKind(id.getPath())) {
                LOGGER.warn("Ignoring progression file with unknown kind: {}", id);
                continue;
            }
            DataResult<ProgressionFile> result;
            try {
                result = FILE_CODEC.parse(JsonOps.INSTANCE, entry.getValue());
            } catch (RuntimeException exception) {
                LOGGER.error("Skipping progression file {}: {}", id,
                        exception.getMessage());
                continue;
            }
            Optional<ProgressionFile> parsed = result.result();
            if (parsed.isEmpty()) {
                LOGGER.error("Skipping progression file {}: {}", id, result.error()
                        .map(error -> error.message()).orElse("unparseable JSON"));
                continue;
            }
            kinds.put(id.getPath(), parsed.get());
        }
    }

    /**
     * @param kind the progression kind (file name)
     * @param entryId the entry to look up
     * @return the entry's row, else the kind's default row, else the
     *     shipped default
     */
    public EntryProgress lookup(String kind, String entryId) {
        ProgressionFile file = kinds.get(kind);
        if (file == null) {
            return ProgressionTables.defaultEntry();
        }
        EntryProgress entry = entryId == null ? null : file.entries().get(entryId);
        return entry != null ? entry : file.defaults();
    }

    /** Drops all loaded rows (tests only). */
    public void clear() {
        kinds.clear();
    }

    /** One parsed file: its default row plus per-entry overrides. */
    record ProgressionFile(EntryProgress defaults, Map<String, EntryProgress> entries) {
    }
}
