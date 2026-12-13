package org.bitwisemadness.dragonminezcultivation.realm;

import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

/**
 * Holds the loaded realm ladders (one per {@link Track}).
 *
 * <p>The datapack reload path is deliberately forgiving (decision 9): a
 * malformed ladder file is **logged and skipped**, never crashes the
 * server, and a track whose file fails keeps its previously loaded
 * ladder. Only files in this mod's namespace are read - foreign
 * {@code realms/} files are none of our business.</p>
 */
public final class RealmLadderManager {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** The file shape: {@code {"tiers": [...]}} - mirrors the provider. */
    private static final Codec<List<Tier>> LADDER_CODEC =
            Tier.CODEC.listOf().fieldOf("tiers").codec();

    /** The runtime instance the reload listener feeds. */
    public static final RealmLadderManager INSTANCE = new RealmLadderManager();

    private final Map<Track, RealmLadder> ladders = new EnumMap<>(Track.class);

    /**
     * Applies one reload pass.
     *
     * @param jsons all {@code realms/<track>.json} elements by resource id
     */
    public void apply(Map<ResourceLocation, JsonElement> jsons) {
        for (Map.Entry<ResourceLocation, JsonElement> entry : jsons.entrySet()) {
            ResourceLocation id = entry.getKey();
            if (!DragonMineZNamespace.isOurs(id)) {
                continue;
            }
            Optional<Track> track = Track.byId(id.getPath());
            if (track.isEmpty()) {
                LOGGER.warn("Ignoring realm ladder with unknown track id: {}", id);
                continue;
            }
            DataResult<List<Tier>> result =
                    LADDER_CODEC.parse(JsonOps.INSTANCE, entry.getValue());
            Optional<List<Tier>> tiers = result.result();
            if (tiers.isEmpty()) {
                String message = result.error()
                        .map(error -> error.message())
                        .orElse("unparseable JSON");
                LOGGER.error("Skipping realm ladder {}: {}", id, message);
                continue;
            }
            if (tiers.get().isEmpty()) {
                LOGGER.error("Skipping realm ladder {}: ladder has no tiers", id);
                continue;
            }
            ladders.put(track.get(), new RealmLadder(track.get(), List.copyOf(tiers.get())));
        }
        if (ladders.isEmpty()) {
            LOGGER.error("No realm ladders loaded - realm progression is inert until a "
                    + "valid realms/ datapack loads");
        }
    }

    /**
     * @param track the track to look up
     * @return the loaded ladder, empty when none has ever loaded
     */
    public Optional<RealmLadder> ladder(Track track) {
        return Optional.ofNullable(ladders.get(track));
    }

    /**
     * @param track the track to look up
     * @return the loaded ladder
     * @throws IllegalStateException when no ladder loaded for the track
     */
    public RealmLadder requireLadder(Track track) {
        RealmLadder ladder = ladders.get(track);
        if (ladder == null) {
            throw new IllegalStateException("No realm ladder loaded for track " + track.id());
        }
        return ladder;
    }

    /** Drops all loaded ladders (tests only). */
    public void clear() {
        ladders.clear();
    }
}
