//? if forge {
package org.bitwisemadness.dragonminezcultivation.registry;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.LoaderAccess;
import org.bitwisemadness.dragonminezcultivation.item.OilItem;
import org.bitwisemadness.dragonminezcultivation.item.PouchItem;
import org.bitwisemadness.dragonminezcultivation.item.PouchKind;
import org.bitwisemadness.dragonminezcultivation.item.SpiritHerbItem;
import org.bitwisemadness.dragonminezcultivation.item.SpiritMaterialItem;
import org.bitwisemadness.dragonminezcultivation.item.SpatialBackpackItem;
import org.bitwisemadness.dragonminezcultivation.item.StampedItem;
import org.bitwisemadness.dragonminezcultivation.item.TabMatrix;
import org.bitwisemadness.dragonminezcultivation.pills.PillItem;
import org.bitwisemadness.dragonminezcultivation.pills.SenzuPillItem;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.storage.SbpGate;

/**
 * The mod's item registry and creative tabs: the alchemy slice
 * (pills, oils, pouches), the spirit-variant materials (beast core +
 * one spirit herb per species, issue #2), and the category tab chain
 * A55 started (discarding the old Cultivation | Materials | Pills
 * chain) - Beast Cores, Spirit Herbs, Pills, Oils, Pouches, chained in
 * that order.
 *
 * <p>The class is deliberately additive: later storage work registers
 * into {@link #ITEMS}, and every tab scans the item registry by
 * namespace plus a path predicate, so new items appear without anyone
 * touching tab code. Each tab then appends its canonical matrix of
 * stamped stacks (canon A11/A12 - {@link TabMatrix}); the Spirit
 * Herbs tab shows the SpiritSpecies set only (A61 reversed the
 * pack-crop expansion), and the old catch-all role for unclassified
 * items is retired with the Cultivation tab - an item matching no
 * category tab shows nowhere (FLAG for the owner). The A55 chain now
 * carries EIGHT tabs (A63): Beast Cores | Spirit Herbs | Pills |
 * Oils | Liquid Essence | Spirit Ores | Spirit Ingots | Pouches.
 * Pouches are {@link PouchItem}s (canon A3.3: vanilla BundleItem
 * subclasses); spirit materials stack to {@value #STACK_SIZE}
 * (issue #2), everything else to its own default.</p>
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
     * is loaded (A9.1/A82 - without the mod the integration does not
     * exist), so every consumer reads it through the optional. The
     * gate runs through {@code SbpGate} so the headless suite pins it
     * (A82); the probe is the house {@code LoaderAccess} seam.
     */
    public static final Optional<RegistryObject<Item>> SPATIAL_BACKPACK =
            SbpGate.sbpPresent(LoaderAccess::isLoaded)
                    ? Optional.of(ITEMS.register("spatial_backpack",
                            Items::spatialBackpack))
                    : Optional.empty();

    /** The harvestable core of a promoted spirit beast (issue #2), realm-stamped (A16/A24). */
    public static final RegistryObject<Item> BEAST_CORE =
            ITEMS.register("beast_core",
                    () -> new StampedItem(new Item.Properties()
                            .stacksTo(STACK_SIZE), Track.ENERGY));

    /**
     * Liquid Essence (canon A62): ONE item carrying the refined herb's
     * stamps - realm + grade + {@code source_species}, which the model
     * predicate turns into one of the eight crop art pairs. 16-stack
     * like every other spirit material (issue #2's STACK_SIZE; FLAG:
     * 64 was the alternative - medicines/oils stack to 64).
     */
    public static final RegistryObject<Item> LIQUID_ESSENCE =
            ITEMS.register("liquid_essence",
                    () -> new StampedItem(new Item.Properties()
                            .stacksTo(STACK_SIZE), Track.ENERGY));

    /**
     * Spirit Ore (canon A63, source set corrected by A76): one item
     * holding the RAW material's stamps - the {@code source} stamp
     * picks the raw item's art (raw iron, raw lead, ...), the display
     * name is the counterpart's verbatim string (A76), and it drops
     * from mining the source ore at a configurable chance with
     * ley-derived realm/grade (A66). Untinted (A76).
     */
    public static final RegistryObject<Item> SPIRIT_ORE =
            ITEMS.register("spirit_ore",
                    () -> new SpiritMaterialItem(new Item.Properties()
                            .stacksTo(STACK_SIZE)));

    /**
     * Spirit Ingot (canon A63, A76): the refine target of spirit ore -
     * the same {@code source} stamp, so it shows the same metal's
     * ingot art and the ingot's verbatim name. Untinted (A76).
     */
    public static final RegistryObject<Item> SPIRIT_INGOT =
            ITEMS.register("spirit_ingot",
                    () -> new SpiritMaterialItem(new Item.Properties()
                            .stacksTo(STACK_SIZE)));

    /**
     * The three A67 refining machines, as block items (canon A67). Their
     * tab home is the Spirit Herbs tab as PLAIN rows - the id tiebreak
     * sorts them ahead of the seed rows (FLAG: the canon rules no tab
     * for them and A63's tab chain belongs to the parallel branch -
     * revisit on merge).
     */
    public static final RegistryObject<Item> ALCHEMY_FURNACE =
            ITEMS.register("alchemy_furnace", () -> new BlockItem(
                    Blocks.ALCHEMY_FURNACE.get(), new Item.Properties()));

    /** The blast furnace machine item (canon A67), refining spirit ore. */
    public static final RegistryObject<Item> ALCHEMY_BLAST_FURNACE =
            ITEMS.register("alchemy_blast_furnace", () -> new BlockItem(
                    Blocks.ALCHEMY_BLAST_FURNACE.get(), new Item.Properties()));

    /** The smoker machine item (canon A67 - FLAG: purpose proposal). */
    public static final RegistryObject<Item> ALCHEMY_SMOKER =
            ITEMS.register("alchemy_smoker", () -> new BlockItem(
                    Blocks.ALCHEMY_SMOKER.get(), new Item.Properties()));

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

    /** The tab keys the A55 five-tab chain reads (Beast Cores | Spirit Herbs | Pills | Oils | Pouches). */
    private static final ResourceKey<CreativeModeTab> BEAST_CORES_KEY =
            tabKey("beast_cores");
    private static final ResourceKey<CreativeModeTab> SPIRIT_HERBS_KEY =
            tabKey("spirit_herbs");
    private static final ResourceKey<CreativeModeTab> PILLS_KEY = tabKey("pills");
    private static final ResourceKey<CreativeModeTab> OILS_KEY = tabKey("oils");
    /** A63's three new tab keys (see the chain note on the tabs below). */
    private static final ResourceKey<CreativeModeTab> LIQUID_ESSENCE_KEY =
            tabKey("liquid_essence");
    private static final ResourceKey<CreativeModeTab> SPIRIT_ORES_KEY =
            tabKey("spirit_ores");
    private static final ResourceKey<CreativeModeTab> SPIRIT_INGOTS_KEY =
            tabKey("spirit_ingots");

    /** The Beast Cores tab (A55): the core matrix only. */
    public static final RegistryObject<CreativeModeTab> BEAST_CORES_TAB =
            TABS.register("beast_cores", () -> buildTab(
                    "itemGroup.dragonminez_cultivation.beast_cores",
                    () -> new ItemStack(BEAST_CORE.get()),
                    Items::isCorePath, Items::coreMatrix, null,
                    TabMatrix.CORES_ORDER, null));

    /**
     * The Spirit Herbs tab (A55): every spirit item's matrix - the
     * SpiritSpecies set only (A61 reversed the pack-crop expansion).
     */
    public static final RegistryObject<CreativeModeTab> SPIRIT_HERBS_TAB =
            TABS.register("spirit_herbs", () -> buildTab(
                    "itemGroup.dragonminez_cultivation.spirit_herbs",
                    Items::spiritHerbIcon,
                    Items::isHerbPath, Items::herbMatrix,
                    Items::appendAlchemyMachines,
                    TabMatrix.HERBS_ORDER,
                    BEAST_CORES_KEY));

    /** The Pills tab (A55): the single pill item's rows, blank row kept (A24). */
    public static final RegistryObject<CreativeModeTab> PILLS_TAB =
            TABS.register("pills", () -> buildTab(
                    "itemGroup.dragonminez_cultivation.pills",
                    () -> new ItemStack(PILL.get()),
                    Items::isPillPath, Items::pillMatrix, null,
                    TabMatrix.PILL_ORDER, SPIRIT_HERBS_KEY));

    /** The Oils tab (A55): both oils' stamped rows (A24: never blank). */
    public static final RegistryObject<CreativeModeTab> OILS_TAB =
            TABS.register("oils", () -> buildTab(
                    "itemGroup.dragonminez_cultivation.oils",
                    () -> new ItemStack(OIL_KI.get()),
                    Items::isOilPath, Items::oilMatrix, null,
                    TabMatrix.OILS_ORDER, PILLS_KEY));

    /**
     * The Liquid Essence tab (canon A63 supersedes A62's "Oils tab"
     * default): all eight crop variants as stamped ladders. Chain
     * position FLAGGED in the report - shipped after Oils (the A63
     * brief's stated default) with the two new material families
     * following it, Pouches staying the storage tail.
     */
    public static final RegistryObject<CreativeModeTab> LIQUID_ESSENCE_TAB =
            TABS.register("liquid_essence", () -> buildTab(
                    "itemGroup.dragonminez_cultivation.liquid_essence",
                    () -> new ItemStack(LIQUID_ESSENCE.get()),
                    Items::isEssencePath, Items::essenceMatrix, null,
                    TabMatrix.ESSENCE_ORDER, OILS_KEY));

    /**
     * The Spirit Ores tab (canon A63): every source this environment
     * carries x the full ladder - an absent optional mod (IE) simply
     * has no rows here.
     */
    public static final RegistryObject<CreativeModeTab> SPIRIT_ORES_TAB =
            TABS.register("spirit_ores", () -> buildTab(
                    "itemGroup.dragonminez_cultivation.spirit_ores",
                    () -> new ItemStack(SPIRIT_ORE.get()),
                    Items::isOrePath, Items::oreMatrix, null,
                    TabMatrix.ORES_ORDER, LIQUID_ESSENCE_KEY));

    /** The Spirit Ingots tab (canon A63): the ore ladder's refine half. */
    public static final RegistryObject<CreativeModeTab> SPIRIT_INGOTS_TAB =
            TABS.register("spirit_ingots", () -> buildTab(
                    "itemGroup.dragonminez_cultivation.spirit_ingots",
                    () -> new ItemStack(SPIRIT_INGOT.get()),
                    Items::isIngotPath, Items::ingotMatrix, null,
                    TabMatrix.INGOTS_ORDER, SPIRIT_ORES_KEY));

    /** The Pouches tab (A55): every pouch's matrix plus the backpack spread (A60.2). */
    public static final RegistryObject<CreativeModeTab> POUCHES_TAB =
            TABS.register("pouches", () -> buildTab(
                    "itemGroup.dragonminez_cultivation.pouches",
                    () -> new ItemStack(POUCH_PILL.get()),
                    Items::isPouchPath, Items::pouchMatrix,
                    Items::appendSpatialBackpack, TabMatrix.POUCHES_ORDER,
                    SPIRIT_INGOTS_KEY));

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
     * @return true for the beast core (A55: its own tab)
     */
    private static boolean isCorePath(String path) {
        return "beast_core".equals(path);
    }

    /**
     * @param path the registry path (namespace already filtered)
     * @return true for every spirit HERB - the {@code spirit_} prefix
     *     only counts when the species table owns it (canon A63 added
     *     {@code spirit_ore}/{@code spirit_ingot}, which share the
     *     prefix and are no species' herb)
     */
    private static boolean isHerbPath(String path) {
        return path.startsWith("spirit_")
                && SpiritSpecies.byId(path.substring("spirit_".length()))
                        .isPresent();
    }

    /**
     * @param path the registry path (namespace already filtered)
     * @return true for the single Liquid Essence item (A62)
     */
    private static boolean isEssencePath(String path) {
        return "liquid_essence".equals(path);
    }

    /**
     * @param path the registry path (namespace already filtered)
     * @return true for the single spirit ore item (A63)
     */
    private static boolean isOrePath(String path) {
        return "spirit_ore".equals(path);
    }

    /**
     * @param path the registry path (namespace already filtered)
     * @return true for the single spirit ingot item (A63)
     */
    private static boolean isIngotPath(String path) {
        return "spirit_ingot".equals(path);
    }

    /**
     * @param path the registry path (namespace already filtered)
     * @return true for the meditation pill and the senzu pill (A55
     *     split the oils off into their own tab)
     */
    private static boolean isPillPath(String path) {
        return "pill".equals(path) || path.startsWith("pill_");
    }

    /**
     * @param path the registry path (namespace already filtered)
     * @return true for both oils (A55: its own tab)
     */
    private static boolean isOilPath(String path) {
        return path.startsWith("oil_");
    }

    /**
     * @param path the registry path (namespace already filtered)
     * @return true for every pouch (A55: its own tab)
     */
    private static boolean isPouchPath(String path) {
        return path.startsWith("pouch_");
    }

    /**
     * The Pills tab matrix (canon A11, A55): the single pill item
     * expands across all three path ladders x the full grade band.
     *
     * @param item the item offered to the matrix
     * @param output the tab sink
     */
    public static void pillMatrix(Item item, CreativeModeTab.Output output) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        if (id == null || !isPillPath(id.getPath())) {
            return;
        }
        acceptRows(TabMatrix.pills(), item, output);
    }

    /**
     * The Beast Cores tab matrix (canon A12, A55): the core expands
     * across the energy ladder x the full grade band, five bloodline
     * variants per cell.
     *
     * @param item the item offered to the matrix
     * @param output the tab sink
     */
    public static void coreMatrix(Item item, CreativeModeTab.Output output) {
        acceptRows(TabMatrix.cores(), item, output);
    }

    /**
     * The Spirit Herbs tab matrix (canon A12, A55, A61): every spirit
     * item expands across the energy ladder x the full grade band -
     * seed rows stay plain (A54.4) and only the SpiritSpecies set
     * appears (A61).
     *
     * @param item the item offered to the matrix
     * @param output the tab sink
     */
    public static void herbMatrix(Item item, CreativeModeTab.Output output) {
        acceptRows(TabMatrix.herbs(), item, output);
    }

    /**
     * The Liquid Essence tab matrix (canon A63): all eight crop
     * variants across the energy ladder x the full grade band.
     *
     * @param item the item offered to the matrix
     * @param output the tab sink
     */
    public static void essenceMatrix(Item item, CreativeModeTab.Output output) {
        acceptRows(TabMatrix.essence(), item, output);
    }

    /**
     * The Spirit Ores tab matrix (canon A63): every available source
     * across the same ladder - IE's rows exist only when IE does.
     *
     * @param item the item offered to the matrix
     * @param output the tab sink
     */
    public static void oreMatrix(Item item, CreativeModeTab.Output output) {
        acceptRows(TabMatrix.spiritOres(), item, output);
    }

    /**
     * The Spirit Ingots tab matrix (canon A63): the ore ladder's
     * refine half, same sources, same stamps.
     *
     * @param item the item offered to the matrix
     * @param output the tab sink
     */
    public static void ingotMatrix(Item item, CreativeModeTab.Output output) {
        acceptRows(TabMatrix.spiritIngots(), item, output);
    }

    /**
     * The Oils tab matrix (canon A11, A55): both oils expand across
     * their ladders x the full grade band at purity 1.0.
     *
     * @param item the item offered to the matrix
     * @param output the tab sink
     */
    public static void oilMatrix(Item item, CreativeModeTab.Output output) {
        acceptRows(TabMatrix.oils(), item, output);
    }

    /**
     * The Pouches tab matrix (canon A12, A55): every pouch expands
     * into both infusion currencies x the full grade band.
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
        return new OilItem(new Item.Properties().stacksTo(64), track);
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
     * The Pouches tab's spatial-backpack tail (A21 follow-up, A60.2):
     * the full path x realm x grade spread instead of the old plain
     * row - stamped with the pouch tint's keys. SBP-conditional like
     * its registration: without the mod the item never registers, so
     * the scan finds nothing. No {@code max_storage} stamp - that is
     * M4b's station craft (flagged); the wrapper keeps Sophisticated
     * Backpacks' own sizing until then (BackpackSize.UNSTAMPED).
     *
     * @param output the tab sink
     */
    public static void appendSpatialBackpack(CreativeModeTab.Output output) {
        TabMatrix.spatialBackpackRows().forEach(output::accept);
    }

    /**
     * The Spirit Herbs tab's A67 rows: the three refining machines as
     * plain stacks, sorted by the herbs comparator's id tiebreak ahead
     * of the seed rows (FLAG: the canon rules no tab for them, and
     * A63's tab chain belongs to the parallel branch - revisit on
     * merge). They carry no stamps, so the herbs comparator reads 0/0
     * for them ({@link TabMatrix#HERBS_ORDER}: absent tags read 0).
     *
     * @param output the tab sink
     */
    public static void appendAlchemyMachines(CreativeModeTab.Output output) {
        output.accept(new ItemStack(ALCHEMY_FURNACE.get()));
        output.accept(new ItemStack(ALCHEMY_BLAST_FURNACE.get()));
        output.accept(new ItemStack(ALCHEMY_SMOKER.get()));
    }

    /**
     * @param path the registry path (namespace already filtered)
     * @return false for the families that never show an unstamped row
     *     (canon A24's four - oils, cores, herbs, pouches - plus the
     *     A62/A63 refined trio: an unstamped essence/ore/ingot is
     *     unobtainable - and pills since A101.3 revoked A24's
     *     asymmetry: no blank pill cells either)
     */
    private static boolean showsBlankRow(String path) {
        return !isOilPath(path) && !isPouchPath(path)
                && !isCorePath(path) && !isHerbPath(path)
                && !isEssencePath(path) && !isOrePath(path)
                && !isIngotPath(path) && !isPillPath(path);
    }

    /**
     * @return the first spirit herb as the Spirit Herbs tab icon (A55)
     */
    private static ItemStack spiritHerbIcon() {
        return new ItemStack(Items.spiritItem(SpiritSpecies.ALL.get(0).id())
                .orElse(BEAST_CORE.get()));
    }

    /**
     * The spatial backpack: one per stack; its storage lives on
     * Sophisticated Backpacks' wrapper capability, attached by
     * {@code SpatialBackpackCapability} (canon A21). The item class
     * exists only on this gated path and carries the A82 infusion
     * tooltip line.
     */
    private static Item spatialBackpack() {
        return new SpatialBackpackItem(new Item.Properties().stacksTo(1));
    }

    /**
     * A namespace-scoped tab filtered by registry path, so new items
     * join every matching tab without touching this code. The plain
     * scan comes first, then each shown item's canonical matrix of
     * stamped stacks (canon A12), sorted into the family's order, then
     * the optional extra sink - the Pouches tab's backpack spread
     * (A60.2).
     *
     * @param titleKey the tab's translation key
     * @param icon the tab icon (lazy, after item registration)
     * @param pathFilter which of our items the tab shows
     * @param matrix the stamped variants that item contributes
     * @param extra rows appended after the scan, null when the tab is scan-only
     * @param order the family's row sort (A60.1), null to keep scan order
     * @param tabBefore chains this tab directly after that key (A55
     *     five-tab chain), null for the chain's first tab
     * @return the built (not yet registered) tab
     */
    private static CreativeModeTab buildTab(String titleKey,
            Supplier<ItemStack> icon, Predicate<String> pathFilter,
            BiConsumer<Item, CreativeModeTab.Output> matrix,
            Consumer<CreativeModeTab.Output> extra,
            Comparator<ItemStack> order,
            ResourceKey<CreativeModeTab> tabBefore) {
        CreativeModeTab.Builder builder = CreativeModeTab.builder()
                .title(Component.translatable(titleKey))
                .icon(icon);
        if (tabBefore != null) {
            builder.withTabsBefore(tabBefore);
        }
        return builder.displayItems((parameters, output) -> {
            List<ItemStack> plain = new ArrayList<>();
            List<ItemStack> rows = new ArrayList<>();
            CreativeModeTab.Output collect = (stack, visibility) -> rows.add(stack);
            ForgeRegistries.ITEMS.getEntries().stream()
                    .filter(entry -> DragonMineZCultivation.MOD_ID.equals(
                            entry.getKey().location().getNamespace()))
                    .filter(entry -> pathFilter.test(
                            entry.getKey().location().getPath()))
                    .forEach(entry -> {
                        // A24: the blank-excluded families show stamped rows only.
                        if (showsBlankRow(entry.getKey().location().getPath())) {
                            plain.add(new ItemStack(entry.getValue()));
                        }
                        matrix.accept(entry.getValue(), collect);
                    });
            if (extra != null) {
                extra.accept(collect);
            }
            // A60.1: plain rows carry no sort keys and stay first, then
            // the stamped matrix in the family's order (stable sort -
            // equal keys keep insertion order, so the run is deterministic).
            plain.forEach(output::accept);
            if (order != null) {
                rows.sort(order);
            }
            rows.forEach(output::accept);
        }).build();
    }

    private static ResourceKey<CreativeModeTab> tabKey(String path) {
        return ResourceKey.create(Registries.CREATIVE_MODE_TAB,
                new ResourceLocation(DragonMineZCultivation.MOD_ID, path));
    }
}
//?}
