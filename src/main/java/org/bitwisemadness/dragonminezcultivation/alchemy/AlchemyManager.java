package org.bitwisemadness.dragonminezcultivation.alchemy;

import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import org.bitwisemadness.dragonminezcultivation.realm.DragonMineZNamespace;
import org.slf4j.Logger;

/**
 * Holds the loaded alchemy families (one ladder per family).
 *
 * <p>The datapack reload path mirrors {@code RealmLadderManager}
 * (decision 9): a malformed family file is **logged and skipped**, never
 * crashes the server, and a family whose file fails keeps its previously
 * loaded ladder. Only files in this mod's namespace are read, and the
 * pane's order follows each family's {@code order} field (ties break by
 * id) so the display is stable across reloads.</p>
 */
public final class AlchemyManager {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Family ids are datapack path segments: lowercase, digits, underscore. */
    private static final java.util.regex.Pattern FAMILY_ID =
            java.util.regex.Pattern.compile("[a-z0-9_]+");

    /** The runtime instance the reload listener feeds. */
    public static final AlchemyManager INSTANCE = new AlchemyManager();

    private final Map<String, AlchemyFamily> families = new LinkedHashMap<>();
    private List<AlchemyFamily> ordered = List.of();

    /**
     * Applies one reload pass.
     *
     * @param jsons all {@code alchemy/<family>.json} elements by resource id
     */
    public void apply(Map<ResourceLocation, JsonElement> jsons) {
        for (Map.Entry<ResourceLocation, JsonElement> entry : jsons.entrySet()) {
            ResourceLocation id = entry.getKey();
            if (!DragonMineZNamespace.isOurs(id)) {
                continue;
            }
            String familyId = id.getPath();
            if (!FAMILY_ID.matcher(familyId).matches()) {
                LOGGER.warn("Ignoring alchemy family with unusable id: {}", id);
                continue;
            }
            DataResult<AlchemyFamily> result =
                    AlchemyFamily.CODEC.parse(JsonOps.INSTANCE, entry.getValue());
            Optional<AlchemyFamily> family = result.result();
            if (family.isEmpty()) {
                String message = result.error()
                        .map(error -> error.message())
                        .orElse("unparseable JSON");
                LOGGER.error("Skipping alchemy family {}: {}", id, message);
                continue;
            }
            if (family.get().tiers().isEmpty()) {
                LOGGER.error("Skipping alchemy family {}: ladder has no tiers", id);
                continue;
            }
            if (!family.get().id().equals(familyId)) {
                LOGGER.error("Skipping alchemy family {}: its id {} does not match "
                        + "its file name", id, family.get().id());
                continue;
            }
            families.put(familyId, family.get());
        }
        if (families.isEmpty()) {
            LOGGER.error("No alchemy families loaded - the alchemy pane stays empty "
                    + "until a valid alchemy/ datapack loads");
        }
        List<AlchemyFamily> sorted = new ArrayList<>(families.values());
        sorted.sort(Comparator.comparingInt(AlchemyFamily::order)
                .thenComparing(AlchemyFamily::id));
        ordered = List.copyOf(sorted);
    }

    /** @return every loaded family in pane display order */
    public List<AlchemyFamily> families() {
        return ordered;
    }

    /**
     * @param familyId the family id
     * @return the loaded family, empty when none has ever loaded
     */
    public Optional<AlchemyFamily> family(String familyId) {
        return Optional.ofNullable(families.get(familyId));
    }

    /** Drops all loaded families (tests only). */
    public void clear() {
        families.clear();
        ordered = List.of();
    }
}
