//? if forge {
package org.bitwisemadness.dragonminezcultivation.storage;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.CompositeEntryBase;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.LoaderAccess;

/**
 * Canon A43: zero in-world acquisition of Sophisticated Backpacks'
 * own tiers. Their chests are fed by nine Forge global loot modifiers
 * that pool {@code sophisticatedbackpacks:inject/chests/*} tables (each
 * one flat pool mixing tiers with upgrades); the seam chosen here is
 * {@link LootTableLoadEvent}, which fires for every table in the loaded
 * registry - theirs and any datapack's - so a tier entry is swapped for
 * a vanilla empty entry at load while the pool keeps its weights, rolls
 * and its non-backpack loot (upgrades) exactly as shipped. Block-drop
 * tables ({@code blocks/*}) are deliberately untouched: breaking a
 * placed backpack still returns it, matching A21's world-items-keep-
 * working stance, and without Sophisticated Backpacks the listener
 * no-ops (A9 guard).
 *
 * <p>The swap reads four vanilla fields reflectively (pools, entries,
 * children, weight/quality) - javap-verified reads only, never a write
 * to a final field; the replacement goes through the public
 * {@code EmptyLootItem} builder. A failed lookup logs once and disables
 * the strip (house log-and-skip): loot then loads unmodified rather
 * than the game crashing.</p>
 */
public final class SbpLootStrip {

    private static final String SBP_NAMESPACE = "sophisticatedbackpacks";

    /** Every backpack tier, basic included (canon A21/A43). */
    private static final Set<String> TIERS = Set.of(
            "backpack", "copper_backpack", "iron_backpack",
            "gold_backpack", "diamond_backpack", "netherite_backpack");

    private static Field poolsField;
    private static Field entriesField;
    private static Field childrenField;
    private static Field weightField;
    private static Field qualityField;
    private static Field itemField;
    private static boolean usable;
    private static boolean reported;

    static {
        try {
            poolsField = LootTable.class.getDeclaredField("pools");
            entriesField = LootPool.class.getDeclaredField("entries");
            childrenField =
                    CompositeEntryBase.class.getDeclaredField("children");
            weightField = LootPoolSingletonContainer
                    .class.getDeclaredField("weight");
            qualityField = LootPoolSingletonContainer
                    .class.getDeclaredField("quality");
            itemField = LootItem.class.getDeclaredField("item");
            poolsField.setAccessible(true);
            entriesField.setAccessible(true);
            childrenField.setAccessible(true);
            weightField.setAccessible(true);
            qualityField.setAccessible(true);
            itemField.setAccessible(true);
            usable = true;
        } catch (ReflectiveOperationException | SecurityException ex) {
            usable = false;
        }
    }

    private SbpLootStrip() {
    }

    /**
     * The loot seam (canon A43): strips every tier entry from the table
     * being loaded. No-op without Sophisticated Backpacks; on a
     * reflection failure it logs once and leaves loot untouched.
     *
     * @param event the table about to enter the registry
     */
    public static void onLootTableLoad(LootTableLoadEvent event) {
        if (!LoaderAccess.isLoaded(SBP_NAMESPACE)) {
            return;
        }
        if (!usable) {
            reportOnce("reflection unavailable - backpack tiers stay"
                    + " in loot (vanilla field layout changed?)");
            return;
        }
        try {
            strip(event.getTable());
        } catch (ReflectiveOperationException ex) {
            reportOnce("could not strip a loot table - leaving it"
                    + " unmodified: " + ex.getMessage());
        }
    }

    /**
     * Swaps every tier entry in the table for an empty entry of the
     * same weight and quality (composite children included).
     *
     * @param table the loaded loot table
     * @return how many tier entries were replaced
     * @throws ReflectiveOperationException when a vanilla field moved
     */
    public static int strip(LootTable table)
            throws ReflectiveOperationException {
        if (!usable) {
            throw new IllegalStateException(
                    "SbpLootStrip reflection never initialised");
        }
        int removed = 0;
        for (Object pool : (List<?>) poolsField.get(table)) {
            LootPoolEntryContainer[] entries =
                    (LootPoolEntryContainer[]) entriesField.get(pool);
            removed += scan(entries, SbpLootStrip::isTier, true);
        }
        return removed;
    }

    /**
     * Diagnostic for the GameTest suite: whether a loaded table still
     * carries any backpack tier.
     *
     * @param table the loaded loot table
     * @return true when a tier entry is still present
     */
    public static boolean containsTier(LootTable table) {
        return count(table, SbpLootStrip::isTier) > 0;
    }

    /**
     * Diagnostic for the GameTest suite: whether a loaded table carries
     * one exact item ({@code namespace:path}) - proves the strip is
     * precise (upgrades survive).
     *
     * @param table the loaded loot table
     * @param id the item id to look for
     * @return true when the item is still an entry
     */
    public static boolean containsItem(LootTable table, String id) {
        ResourceLocation wanted = new ResourceLocation(id);
        return count(table, item -> {
            ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
            return wanted.equals(key);
        }) > 0;
    }

    private static int count(LootTable table, Predicate<Item> match) {
        if (!usable) {
            throw new IllegalStateException(
                    "SbpLootStrip reflection never initialised");
        }
        try {
            int found = 0;
            for (Object pool : (List<?>) poolsField.get(table)) {
                LootPoolEntryContainer[] entries =
                        (LootPoolEntryContainer[]) entriesField.get(pool);
                found += scan(entries, match, false);
            }
            return found;
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(
                    "could not read a loot table: " + ex.getMessage(), ex);
        }
    }

    /**
     * @param entries the entry array being walked (mutated in place
     *                when stripping)
     * @param match which items count as a hit
     * @param strip whether hits are replaced by empty entries
     * @return the number of hits
     * @throws ReflectiveOperationException when a vanilla field moved
     */
    private static int scan(LootPoolEntryContainer[] entries,
            Predicate<Item> match, boolean strip)
            throws ReflectiveOperationException {
        int found = 0;
        for (int index = 0; index < entries.length; index++) {
            LootPoolEntryContainer entry = entries[index];
            if (entry instanceof LootItem) {
                Item item = (Item) itemField.get(entry);
                if (item != null && match.test(item)) {
                    found++;
                    if (strip) {
                        entries[index] = emptyLike(
                                (LootPoolSingletonContainer) entry);
                    }
                }
            } else if (entry instanceof CompositeEntryBase) {
                LootPoolEntryContainer[] children =
                        (LootPoolEntryContainer[]) childrenField.get(entry);
                found += scan(children, match, strip);
            }
        }
        return found;
    }

    /**
     * @param original the tier entry being replaced
     * @return an empty entry carrying the original's weight and quality
     *         (pool odds stay identical)
     * @throws ReflectiveOperationException when a vanilla field moved
     */
    private static LootPoolEntryContainer emptyLike(
            LootPoolSingletonContainer original)
            throws ReflectiveOperationException {
        int weight = weightField.getInt(original);
        int quality = qualityField.getInt(original);
        LootPoolSingletonContainer.Builder<?> builder =
                EmptyLootItem.emptyItem();
        builder.setWeight(weight);
        builder.setQuality(quality);
        return builder.build();
    }

    private static boolean isTier(Item item) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        return id != null && SBP_NAMESPACE.equals(id.getNamespace())
                && TIERS.contains(id.getPath());
    }

    private static void reportOnce(String message) {
        if (!reported) {
            reported = true;
            DragonMineZCultivation.LOGGER.warn(
                    "Spatial backpack loot strip disabled: {}", message);
        }
    }
}
//?}
