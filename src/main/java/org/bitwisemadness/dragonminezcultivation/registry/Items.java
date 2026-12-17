//? if forge {
package org.bitwisemadness.dragonminezcultivation.registry;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.LoaderAccess;
import org.bitwisemadness.dragonminezcultivation.item.PouchItem;
import org.bitwisemadness.dragonminezcultivation.item.PouchKind;
import org.bitwisemadness.dragonminezcultivation.item.SpiritHerbItem;
import org.bitwisemadness.dragonminezcultivation.item.StampedItem;
import org.bitwisemadness.dragonminezcultivation.item.TabMatrix;
import org.bitwisemadness.dragonminezcultivation.pills.PillItem;
import org.bitwisemadness.dragonminezcultivation.pills.SenzuPillItem;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The mod's item registry and creative tabs: the alchemy slice
 * (pills, oils, pouches), the spirit-variant materials (beast core +
 * one spirit herb per species, issue #2), and three tabs -
 * Cultivation (everything under our namespace), Materials (herbs and
 * cores), and Pills (pills and oils, owner ruling).
 *
 * <p>The class is deliberately additive: later storage work registers
 * into {@link #ITEMS}, and every tab scans the item registry by
 * namespace plus a path predicate, so new items appear without anyone
 * touching tab code. Each tab then appends its canonical matrix of
 * stamped stacks (canon A11/A12 - {@link TabMatrix}). Pouches are
 * {@link PouchItem}s (canon A3.3: vanilla BundleItem subclasses);
 * spirit materials stack to {@value #STACK_SIZE} (issue #2),
 * everything else to its own default.</p>
 */
public final class Items {

    /** Stack size of every spirit material (issue #2). */
    public static final int STACK_SIZE = 16;

    /** Eating a spirit herb: light fare - the grade-banded payout is the point. */
    private static final FoodProperties HERB_FOOD = new FoodProperties.Builder()
            .nutrition(2).saturationMod(0.3F).build();

    /** Item registration under the {@code dragonminez_cultivation} namespace. */
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS,
                    DragonMineZCultivation.MOD_ID);

    /**
     * Creative-tab registration. 1.20.1 tabs are registry-backed:
     * {@code Registries.CREATIVE_MODE_TAB} is a vanilla built-in
     * registry filled through Forge's {@code RegisterEvent} (mod bus),
     * which {@link DeferredRegister} hooks.
     */
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB,
                    DragonMineZCultivation.MOD_ID);

    /**
     * The pill item (canons A41 + A53.1): ONE registry item on two
     * axes - {@code pill_path} (body/ki/spirit) drives the texture
     * ({@code path} model predicate over the three original art
     * sets), the tint, the effects, the display name and the consume,
     * while {@code pill_type} (meditation/nourishment/senzu/
     * temporary_buff) is semantic family data outside the model
     * chain; blank row kept (A24), tint getPillTint.
     */
    public static final RegistryObject<Item> PILL =
            ITEMS.register("pill", () -> new PillItem());

    /**
     * The senzu pill (canon A41.1): ONE item, the variant lives in the
     * {@code senzu_type} stamp (health/ki/stamina) that drives the
     * model predicate and the display name.
     */
    public static final RegistryObject<Item> PILL_SENZU =
            ITEMS.register("pill_senzu", () -> new SenzuPillItem());

    /** Ki-nourishing oil (stamped rows only, tint getOilTint, demonic=false). */
    public static final RegistryObject<Item> OIL_KI =
            ITEMS.register("oil_ki", () -> oil(Track.ENERGY));

    /** Demonic-nourishing oil (stamped rows only, tint getOilTint, demonic=true; A37.1: physical path). */
    public static final RegistryObject<Item> OIL_DEMONIC =
            ITEMS.register("oil_demonic", () -> oil(Track.PHYSICAL));

    /** Pill pouch - vanilla bundle behavior (canon A3.3). */
    public static final RegistryObject<Item> POUCH_PILL =
            ITEMS.register("pouch_pill", Items::pouch);

    /** Materials pouch - vanilla bundle behavior (canon A3.3). */
    public static final RegistryObject<Item> POUCH_MATERIALS =
            ITEMS.register("pouch_materials", Items::pouch);

    /**
     * Apotheosis-only items (canon A9.1): this register joins the mod
     * bus only while Apotheosis is loaded, so without the mod the gem
     * pouch never registers and the tab scan never sees it.
     */
    public static final DeferredRegister<Item> APO_THEOSIS_ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS,
                    DragonMineZCultivation.MOD_ID);

    /** Gem pouch - vanilla bundle behavior (canon A3.3), Apotheosis-only (A9.1). */
    public static final RegistryObject<Item> POUCH_GEM =
            APO_THEOSIS_ITEMS.register("pouch_gem", Items::pouch);

    /**
     * Spatial storage backpack (canon A21): our own item running on
     * Sophisticated Backpacks' storage system. Registers only when SBP
     * is loaded (A9.1 - without the mod the integration does not
     * exist), so every consumer reads it through the optional.
     */
    public static final Optional<RegistryObject<Item>> SPATIAL_BACKPACK =
            LoaderAccess.isLoaded("sophisticatedbackpacks")
                    ? Optional.of(ITEMS.register("spatial_backpack",
                            Items::spatialBackpack))
                    : Optional.empty();

    /** The harvestable core of a promoted spirit beast (issue #2), realm-stamped (A16/A24). */
    public static final RegistryObject<Item> BEAST_CORE =
            ITEMS.register("beast_core",
                    () -> new StampedItem(new Item.Properties()
                            .stacksTo(STACK_SIZE), Track.ENERGY));

    /** One spirit herb item per species (issue #2), by species id. */
    private static final Map<String, RegistryObject<Item>> SPIRIT =
            new LinkedHashMap<>();

    static {
        for (SpiritSpecies.Entry entry : SpiritSpecies.ALL) {
            SPIRIT.put(entry.id(),
                    ITEMS.register(SpiritSpecies.spiritPath(entry.id()),
                            () -> spirit(entry)));
        }
    }

    /**
     * One spirit species' item: the crops are edible and run the
     * grade-banded eat payout; the seed mirrors stay plain stamped.
     *
     * @param entry the species to register for
     * @return the item
     */
    private static Item spirit(SpiritSpecies.Entry entry) {
        Item.Properties properties = new Item.Properties().stacksTo(STACK_SIZE);
        if (SpiritSpecies.crops().contains(entry)) {
            properties.food(HERB_FOOD);
            return new SpiritHerbItem(properties);
        }
        return new StampedItem(properties, Track.ENERGY);
    }

    /** The tab keys the A23 grouping chain reads (Cultivation | Materials | Pills). */
    private static final ResourceKey<CreativeModeTab> CULTIVATION_KEY =
            tabKey("cultivation");
    private static final ResourceKey<CreativeModeTab> MATERIALS_KEY = tabKey("materials");

    /** The Cultivation tab: pouches plus whatever neither sibling tab claims (canon A23). */
    public static final RegistryObject<CreativeModeTab> TAB =
            TABS.register("cultivation", () -> buildTab(
                    "itemGroup.dragonminez_cultivation.cultivation",
                    () -> new ItemStack(PILL.get()), Items::isCultivationPath,
                    Items::pouchMatrix, null));

    /** The Materials tab: spirit herbs and beast cores, plus the material matrix. */
    public static final RegistryObject<CreativeModeTab> MATERIALS_TAB =
            TABS.register("materials", () -> buildTab(
                    "itemGroup.dragonminez_cultivation.materials",
                    () -> new ItemStack(BEAST_CORE.get()),
                    Items::isMaterialPath, Items::materialMatrix, CULTIVATION_KEY));

    /** The Pills tab: pills and oils, plus both alchemy matrices. */
    public static final RegistryObject<CreativeModeTab> PILLS_TAB =
            TABS.register("pills", () -> buildTab(
                    "itemGroup.dragonminez_cultivation.pills",
                    () -> new ItemStack(PILL.get()),
                    Items::isPillPath, Items::pillMatrix, MATERIALS_KEY));

    private Items() {
    }

    /**
     * Binds both deferred registers to the mod event bus; the gem
     * pouch's register joins only while Apotheosis is present (A9.1).
     *
     * @param modBus the mod (FML) event bus
     */
    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        TABS.register(modBus);
        if (PouchKind.registers(PouchKind.GEM, LoaderAccess::isLoaded)) {
            APO_THEOSIS_ITEMS.register(modBus);
        }
    }

    /**
     * @param speciesId the species id
     * @return that species' spirit herb item, empty for an unknown species
     */
    public static Optional<Item> spiritItem(String speciesId) {
        RegistryObject<Item> object = SPIRIT.get(speciesId);
        return object == null ? Optional.empty() : Optional.of(object.get());
    }

    /**
     * @param path the registry path (namespace already filtered)
     * @return true for beast cores and every spirit herb item
     */
    private static boolean isMaterialPath(String path) {
        return "beast_core".equals(path) || path.startsWith("spirit_");
    }

    /**
     * @param path the registry path (namespace already filtered)
     * @return true for the meditation pill, the senzu pill, every
     *         {@code pill_}-prefixed item and the oils
     */
    private static boolean isPillPath(String path) {
        return "pill".equals(path) || path.startsWith("pill_")
                || path.startsWith("oil_");
    }

    /**
     * @param path the registry path (namespace already filtered)
     * @return true for pouches and whatever neither sibling tab claims
     *     (canon A23: no item shows on two of our tabs)
     */
    private static boolean isCultivationPath(String path) {
        return !isPillPath(path) && !isMaterialPath(path);
    }

    /**
     * The Pills tab matrix (canon A11): every mapped pill and oil
     * expands into its ladder's realm x grade cells at purity 1.0.
     *
     * @param item the item offered to the matrix
     * @param output the tab sink
     */
    public static void pillMatrix(Item item, CreativeModeTab.Output output) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        if (id == null || !isPillPath(id.getPath())) {
            return;
        }
        acceptRows(id.getPath().startsWith("oil_") ? TabMatrix.oils()
                : TabMatrix.pills(), item, output);
    }

    /**
     * The Materials tab matrix (canon A12): the beast core and every
     * spirit herb expand across the energy ladder's realm x grade cells
     * with issue #2's stamps.
     *
     * @param item the item offered to the matrix
     * @param output the tab sink
     */
    public static void materialMatrix(Item item, CreativeModeTab.Output output) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        if (id == null || !isMaterialPath(id.getPath())) {
            return;
        }
        acceptRows(TabMatrix.materials(), item, output);
    }

    /**
     * The Cultivation tab matrix (canon A12): every pouch expands into
     * both infusion currencies; the catch-all scan shows the rest plain.
     *
     * @param item the item offered to the matrix
     * @param output the tab sink
     */
    public static void pouchMatrix(Item item, CreativeModeTab.Output output) {
        if (item instanceof PouchItem) {
            acceptRows(TabMatrix.pouches(), item, output);
        }
    }

    /**
     * @param rows every row a matrix produced
     * @param item the item whose rows the tab shows
     * @param output the tab sink
     */
    private static void acceptRows(List<ItemStack> rows, Item item,
            CreativeModeTab.Output output) {
        for (ItemStack row : rows) {
            if (row.getItem() == item) {
                output.accept(row);
            }
        }
    }

    /** A plain 64-stack pill (blank row kept by canon A24; no realm lines). */
    private static Item stackable() {
        return new StampedItem(new Item.Properties().stacksTo(64));
    }

    /**
     * A nourishing oil: 64-stack stamped with its realm for the name,
     * tooltip and rarity lines (canons A11/A16/A24).
     *
     * @param track the ladder its {@code pill_realm} axis reads
     * @return the oil item
     */
    private static Item oil(Track track) {
        return new StampedItem(new Item.Properties().stacksTo(64), track);
    }

    /**
     * A pouch: one bundle per stack, default durability (canon spec).
     * Realm-stamped rarity rides the shared helper - pouches stay
     * BundleItems (canon A3.3), so they cannot extend StampedItem (A16).
     */
    private static Item pouch() {
        return new PouchItem(new Item.Properties().stacksTo(1));
    }

    /**
     * @param path the registry path (namespace already filtered)
     * @return false for the four families that never show an unstamped
     *     row (canon A24: oils, materials, pouches - pills keep theirs)
     */
    private static boolean showsBlankRow(String path) {
        return !path.startsWith("oil_") && !path.startsWith("pouch_")
                && !isMaterialPath(path);
    }

    /**
     * The spatial backpack: one per stack; its storage lives on
     * Sophisticated Backpacks' wrapper capability, attached by
     * {@code SpatialBackpackCapability} (canon A21).
     */
    private static Item spatialBackpack() {
        return new Item(new Item.Properties().stacksTo(1));
    }

    /**
     * A namespace-scoped tab filtered by registry path, so new items
     * join every matching tab without touching this code. The plain
     * scan comes first, then each shown item's canonical matrix of
     * stamped stacks (canon A12).
     *
     * @param titleKey the tab's translation key
     * @param icon the tab icon (lazy, after item registration)
     * @param pathFilter which of our items the tab shows
     * @param matrix the stamped variants that item contributes
     * @param tabBefore chains this tab directly after that key (canon A23
     *     grouping), null for the chain's first tab
     * @return the built (not yet registered) tab
     */
    private static CreativeModeTab buildTab(String titleKey,
            Supplier<ItemStack> icon, Predicate<String> pathFilter,
            BiConsumer<Item, CreativeModeTab.Output> matrix,
            ResourceKey<CreativeModeTab> tabBefore) {
        CreativeModeTab.Builder builder = CreativeModeTab.builder()
                .title(Component.translatable(titleKey))
                .icon(icon);
        if (tabBefore != null) {
            builder.withTabsBefore(tabBefore);
        }
        return builder.displayItems((parameters, output) -> ForgeRegistries.ITEMS
                .getEntries().stream()
                .filter(entry -> DragonMineZCultivation.MOD_ID.equals(
                        entry.getKey().location().getNamespace()))
                .filter(entry -> pathFilter.test(
                        entry.getKey().location().getPath()))
                .forEach(entry -> {
                    // A24: the blank-excluded families show stamped rows only.
                    if (showsBlankRow(entry.getKey().location().getPath())) {
                        output.accept(entry.getValue());
                    }
                    matrix.accept(entry.getValue(), output);
                })).build();
    }

    private static ResourceKey<CreativeModeTab> tabKey(String path) {
        return ResourceKey.create(Registries.CREATIVE_MODE_TAB,
                new ResourceLocation(DragonMineZCultivation.MOD_ID, path));
    }
}
//?}
