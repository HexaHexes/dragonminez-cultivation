//? if forge {
package org.bitwisemadness.dragonminezcultivation.creation;

import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import org.bitwisemadness.dragonminezcultivation.realm.DragonMineZNamespace;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.slf4j.Logger;

/**
 * Technique-creation prices (owner ruling on cultivation#1: creating a
 * technique consumes cultivation - realm progress on the matching track
 * plus ki or hp).
 *
 * <p>File: {@code data/<ns>/creation/costs.json} with a {@code default}
 * row and per-KiType overrides (decision 9: log-and-skip - an unknown
 * track or resource skips that row to the default, a broken file keeps
 * previous rows, foreign namespaces are ignored). The shipped default is
 * our tuning: 2.0 energy progress + 200 ki. {@code progress: 0} makes a
 * resource-only price; {@code amount: 0} a progress-only one.</p>
 */
public final class CreationCosts {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** One price: a track to drain, progress and a resource amount. */
    public record CreationCost(Track track, double progress, String resource,
                               double amount) {

        /** Codec for one cost row. */
        public static final Codec<CreationCost> CODEC = RecordCodecBuilder.create(
                instance -> instance.group(
                        Codec.STRING.<Track>comapFlatMap(
                                id -> Track.byId(id)
                                        .map(DataResult::success)
                                        .orElseGet(() -> DataResult.error(
                                                () -> "Unknown track " + id)),
                                Track::id).fieldOf("track").forGetter(CreationCost::track),
                        Codec.DOUBLE.fieldOf("progress")
                                .forGetter(CreationCost::progress),
                        Codec.STRING.fieldOf("resource")
                                .forGetter(CreationCost::resource),
                        Codec.DOUBLE.fieldOf("amount").forGetter(CreationCost::amount)
                ).apply(instance, CreationCost::new));
    }

    /** The file shape: {@code {"default": ..., "entries": {...}}}. */
    static final Codec<CostFile> FILE_CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    CreationCost.CODEC.fieldOf("default").forGetter(CostFile::defaults),
                    Codec.unboundedMap(Codec.STRING, CreationCost.CODEC)
                            .optionalFieldOf("entries", Map.of())
                            .forGetter(CostFile::entries)
            ).apply(instance, CostFile::new));

    /** Our tuning: the energy dantian must have something to give. */
    private static final CreationCost DEFAULT =
            new CreationCost(Track.ENERGY, 2.0D, "ki", 200.0D);

    /** The runtime instance the reload listener feeds. */
    public static final CreationCosts INSTANCE = new CreationCosts();

    private final Map<String, CreationCost> entries = new HashMap<>();
    private CreationCost defaults = DEFAULT;
    private boolean defaultValid = true;

    private CreationCosts() {
    }

    private record CostFile(CreationCost defaults, Map<String, CreationCost> entries) {
    }

    /**
     * Applies one reload pass (only {@code creation/costs.json} in our
     * namespace; everything else logs and skips).
     *
     * @param jsons all {@code creation/<name>.json} elements by id
     */
    public void apply(Map<ResourceLocation, JsonElement> jsons) {
        for (Map.Entry<ResourceLocation, JsonElement> entry : jsons.entrySet()) {
            ResourceLocation id = entry.getKey();
            if (!DragonMineZNamespace.isOurs(id)) {
                continue;
            }
            if (!"costs".equals(id.getPath())) {
                LOGGER.warn("Ignoring creation file with unexpected name: {}", id);
                continue;
            }
            DataResult<CostFile> result;
            try {
                result = FILE_CODEC.parse(JsonOps.INSTANCE, entry.getValue());
            } catch (RuntimeException exception) {
                LOGGER.error("Skipping creation file {}: {}", id, exception.getMessage());
                continue;
            }
            Optional<CostFile> parsed = result.result();
            if (parsed.isEmpty()) {
                LOGGER.error("Skipping creation file {}: {}", id, result.error()
                        .map(error -> error.message()).orElse("unparseable JSON"));
                continue;
            }
            CostFile file = parsed.get();
            entries.clear();
            for (Map.Entry<String, CreationCost> row : file.entries().entrySet()) {
                if (valid(row.getValue())) {
                    entries.put(row.getKey().toUpperCase(Locale.ROOT), row.getValue());
                } else {
                    LOGGER.warn("Creation entry '{}' in {} is invalid (unknown track or"
                            + " resource) - skipped (default applies)", row.getKey(), id);
                }
            }
            if (valid(file.defaults())) {
                defaults = file.defaults();
                defaultValid = true;
            } else {
                LOGGER.error("Creation file {} has an invalid default row - creation is"
                        + " denied until a pack fixes it", id);
                defaults = DEFAULT;
                defaultValid = false;
            }
            LOGGER.info("Loaded {} creation prices from {}", entries.size() + 1, id);
        }
    }

    /**
     * @param kiType the technique's KiType name (case-insensitive)
     * @return the price for creating that technique type
     */
    public Optional<CreationCost> costFor(String kiType) {
        if (!defaultValid) {
            return Optional.empty();
        }
        CreationCost row = entries.get(
                kiType == null ? "" : kiType.toUpperCase(Locale.ROOT));
        return Optional.ofNullable(row != null ? row : defaults);
    }

    /**
     * @return the loaded entry rows (sync snapshot)
     */
    public Map<String, CreationCost> entriesSnapshot() {
        return Map.copyOf(entries);
    }

    /**
     * @return the default row (sync snapshot)
     */
    public CreationCost defaultRow() {
        return defaults;
    }
    /** Drops all rows (gametest isolation). */
    public void clear() {
        entries.clear();
        defaults = DEFAULT;
        defaultValid = true;
    }

    private static boolean valid(CreationCost cost) {
        if (cost.progress() < 0.0D || cost.amount() < 0.0D) {
            return false;
        }
        String resource = cost.resource() == null
                ? "" : cost.resource().toLowerCase(Locale.ROOT);
        return "ki".equals(resource) || "hp".equals(resource);
    }
}
//?}
