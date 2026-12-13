//? if forge {
package org.bitwisemadness.dragonminezcultivation.teaching;

import com.dragonminez.common.network.StatsDeltaSync;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.realm.DragonMineZNamespace;
import org.slf4j.Logger;

/**
 * Material payment for skill teaching (decision 7's master swap, issue
 * #4 WP4-C): every skill purchase pays a datapack-priced material
 * instead of TP.
 *
 * <p>File: {@code data/<ns>/teaching/costs.json} with a {@code default}
 * row and per-entry overrides (decision 9 shape: log-and-skip - an
 * entry with an unregistered item falls back to the default, a broken
 * file keeps the previous rows, foreign namespaces are ignored). The
 * shipped default is a placeholder ({@code minecraft:nether_star} x1)
 * until #2's spirit cores/orbs exist; packs retune everything. An entry
 * with {@code count: 0} teaches for free ("some entries free" per #1).</p>
 */
public final class TeachingCosts {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** One price: an item id and how many. */
    public record MaterialCost(ResourceLocation item, int count) {

        /** Codec for one cost row. */
        public static final Codec<MaterialCost> CODEC = RecordCodecBuilder.create(instance ->
                instance.group(
                        ResourceLocation.CODEC.fieldOf("item").forGetter(MaterialCost::item),
                        Codec.INT.fieldOf("count").forGetter(MaterialCost::count)
                ).apply(instance, MaterialCost::new));
    }

    /** The file shape: {@code {"default": ..., "entries": {...}}}. */
    static final Codec<CostFile> FILE_CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    MaterialCost.CODEC.fieldOf("default").forGetter(CostFile::defaults),
                    Codec.unboundedMap(Codec.STRING, MaterialCost.CODEC)
                            .optionalFieldOf("entries", Map.of())
                            .forGetter(CostFile::entries)
            ).apply(instance, CostFile::new));

    /** The shipped placeholder price (until #2's materials exist). */
    private static final MaterialCost DEFAULT =
            new MaterialCost(new ResourceLocation("minecraft", "nether_star"), 1);

    /** The runtime instance the reload listener feeds. */
    public static final TeachingCosts INSTANCE = new TeachingCosts();

    private final Map<String, MaterialCost> entries = new HashMap<>();
    private MaterialCost defaults = DEFAULT;
    private boolean defaultValid = true;

    private TeachingCosts() {
    }

    private record CostFile(MaterialCost defaults, Map<String, MaterialCost> entries) {
    }

    /**
     * Applies one reload pass (only {@code teaching/costs.json} in our
     * namespace; everything else logs and skips).
     *
     * @param jsons all {@code teaching/<name>.json} elements by id
     */
    public void apply(Map<ResourceLocation, JsonElement> jsons) {
        for (Map.Entry<ResourceLocation, JsonElement> entry : jsons.entrySet()) {
            ResourceLocation id = entry.getKey();
            if (!DragonMineZNamespace.isOurs(id)) {
                continue;
            }
            if (!"costs".equals(id.getPath())) {
                LOGGER.warn("Ignoring teaching file with unexpected name: {}", id);
                continue;
            }
            DataResult<CostFile> result;
            try {
                result = FILE_CODEC.parse(JsonOps.INSTANCE, entry.getValue());
            } catch (RuntimeException exception) {
                LOGGER.error("Skipping teaching file {}: {}", id, exception.getMessage());
                continue;
            }
            Optional<CostFile> parsed = result.result();
            if (parsed.isEmpty()) {
                LOGGER.error("Skipping teaching file {}: {}", id, result.error()
                        .map(error -> error.message()).orElse("unparseable JSON"));
                continue;
            }
            CostFile file = parsed.get();
            entries.clear();
            for (Map.Entry<String, MaterialCost> row : file.entries().entrySet()) {
                if (isRegistered(row.getValue().item())) {
                    entries.put(row.getKey().toLowerCase(java.util.Locale.ROOT),
                            row.getValue());
                } else {
                    LOGGER.warn("Teaching entry '{}' in {} references unknown item {} - "
                            + "skipped (falls back to the default price)", row.getKey(),
                            id, row.getValue().item());
                }
            }
            if (isRegistered(file.defaults().item())) {
                defaults = file.defaults();
                defaultValid = true;
            } else {
                LOGGER.error("Teaching file {} has an unknown default item {} - purchases"
                        + " are denied until a pack fixes the row", id,
                        file.defaults().item());
                defaults = DEFAULT;
                defaultValid = false;
            }
            LOGGER.info("Loaded {} teaching prices from {}", entries.size() + 1, id);
        }
    }

    /**
     * @param skillId the skill being taught (lowercase)
     * @return the price for that skill (entry override or default)
     */
    public Optional<MaterialCost> costFor(String skillId) {
        if (!defaultValid) {
            return Optional.empty();
        }
        MaterialCost row = entries.get(skillId.toLowerCase(java.util.Locale.ROOT));
        return Optional.ofNullable(row != null ? row : defaults);
    }

    /**
     * @return the loaded entry rows (sync snapshot)
     */
    public Map<String, MaterialCost> entriesSnapshot() {
        return Map.copyOf(entries);
    }

    /**
     * @return the default row (sync snapshot)
     */
    public MaterialCost defaultRow() {
        return defaults;
    }
    /** Drops all rows (gametest isolation). */
    public void clear() {
        entries.clear();
        defaults = DEFAULT;
        defaultValid = true;
    }

    /**
     * Charges the player the teaching price for one skill.
     *
     * @param player the buyer
     * @param skillId the skill being taught
     * @return true when paid (or free) - the caller may grant the skill
     */
    public static boolean tryPay(Player player, String skillId) {
        Optional<MaterialCost> cost = INSTANCE.costFor(skillId);
        if (cost.isEmpty()) {
            deny(player, "message.dragonminez_cultivation.teaching.unavailable");
            LOGGER.error("No valid teaching price for {} - purchase denied", skillId);
            return false;
        }
        MaterialCost price = cost.get();
        if (price.count() <= 0) {
            return true;
        }
        Item item = ForgeRegistries.ITEMS.getValue(price.item());
        if (item == null || item == Items.AIR) {
            deny(player, "message.dragonminez_cultivation.teaching.unavailable");
            return false;
        }
        Inventory inventory = player.getInventory();
        if (inventory.countItem(item) < price.count()) {
            deny(player, "message.dragonminez_cultivation.teaching.cannot_afford",
                    price.count(), new ItemStack(item).getHoverName());
            return false;
        }
        int remaining = price.count();
        for (int slot = 0; slot < inventory.items.size() && remaining > 0; slot++) {
            ItemStack stack = inventory.items.get(slot);
            if (stack.is(item)) {
                int taken = Math.min(remaining, stack.getCount());
                stack.shrink(taken);
                remaining -= taken;
            }
        }
        inventory.setChanged();
        return true;
    }

    private static void deny(Player player, String key, Object... args) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(
                    net.minecraft.network.chat.Component.translatable(key, args));
            StatsDeltaSync.markDirty(serverPlayer, new String[0]);
        }
    }

    private static boolean isRegistered(ResourceLocation id) {
        return ForgeRegistries.ITEMS.containsKey(id);
    }
}
//?}
