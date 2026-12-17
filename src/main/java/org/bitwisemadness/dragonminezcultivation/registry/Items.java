//? if forge {
package org.bitwisemadness.dragonminezcultivation.registry;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.item.PouchItem;
import org.bitwisemadness.dragonminezcultivation.pills.PillItem;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The mod's item registry and creative tabs: the alchemy slice
 * (pills, oils, pouches), the spirit-variant materials (beast core +
 * one spirit herb per species, issue #2), and three tabs -
 * Cultivation (everything under our namespace), Materials (herbs and
 * cores), and Pills (owner ruling).
 *
 * <p>The class is deliberately additive: later storage work registers
 * into {@link #ITEMS}, and every tab scans the item registry by
 * namespace plus a path predicate, so new items appear without anyone
 * touching tab code. Pouches are {@link PouchItem}s (canon A3.3:
 * vanilla BundleItem subclasses); spirit materials stack to
 * {@value #STACK_SIZE} (issue #2), everything else to its own
 * default.</p>
 */
public final class Items {

    /** Stack size of every spirit material (issue #2). */
    public static final int STACK_SIZE = 16;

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

    /** Body-tempering pill (right-click: body-path meditation boost). */
    public static final RegistryObject<Item> PILL_BODY =
            ITEMS.register("pill_body", () -> new PillItem(Track.PHYSICAL));

    /** Ki-condensing pill (right-click: ki-path meditation boost). */
    public static final RegistryObject<Item> PILL_KI =
            ITEMS.register("pill_ki", () -> new PillItem(Track.ENERGY));

    /** Spirit pill (right-click: spirit-path meditation boost). */
    public static final RegistryObject<Item> PILL_SPIRIT =
            ITEMS.register("pill_spirit", () -> new PillItem(Track.SPIRITUAL));

    /** Ki-nourishing oil (plain Item, tint getOilTint, demonic=false). */
    public static final RegistryObject<Item> OIL_KI =
            ITEMS.register("oil_ki", Items::stackable);

    /** Demonic-nourishing oil (plain Item, tint getOilTint, demonic=true). */
    public static final RegistryObject<Item> OIL_DEMONIC =
            ITEMS.register("oil_demonic", Items::stackable);

    /** Pill pouch - vanilla bundle behavior (canon A3.3). */
    public static final RegistryObject<Item> POUCH_PILL =
            ITEMS.register("pouch_pill", Items::pouch);

    /** Materials pouch - vanilla bundle behavior (canon A3.3). */
    public static final RegistryObject<Item> POUCH_MATERIALS =
            ITEMS.register("pouch_materials", Items::pouch);

    /** Gem pouch - vanilla bundle behavior (canon A3.3). */
    public static final RegistryObject<Item> POUCH_GEM =
            ITEMS.register("pouch_gem", Items::pouch);

    /** The harvestable core of a promoted spirit beast (issue #2). */
    public static final RegistryObject<Item> BEAST_CORE =
            ITEMS.register("beast_core",
                    () -> new Item(new Item.Properties()
                            .stacksTo(STACK_SIZE)));

    /** One spirit herb item per species (issue #2), by species id. */
    private static final Map<String, RegistryObject<Item>> SPIRIT =
            new LinkedHashMap<>();

    static {
        for (SpiritSpecies.Entry entry : SpiritSpecies.ALL) {
            SPIRIT.put(entry.id(),
                    ITEMS.register(SpiritSpecies.spiritPath(entry.id()),
                            () -> new Item(new Item.Properties()
                                    .stacksTo(STACK_SIZE))));
        }
    }

    /** The Cultivation tab: everything under our namespace. */
    public static final RegistryObject<CreativeModeTab> TAB =
            TABS.register("cultivation", () -> buildTab(
                    "itemGroup.dragonminez_cultivation.cultivation",
                    () -> new ItemStack(PILL_KI.get()), path -> true));

    /** The Materials tab: spirit herbs and beast cores (owner ruling). */
    public static final RegistryObject<CreativeModeTab> MATERIALS_TAB =
            TABS.register("materials", () -> buildTab(
                    "itemGroup.dragonminez_cultivation.materials",
                    () -> new ItemStack(BEAST_CORE.get()),
                    Items::isMaterialPath));

    /** The Pills tab: the alchemy pills (owner ruling). */
    public static final RegistryObject<CreativeModeTab> PILLS_TAB =
            TABS.register("pills", () -> buildTab(
                    "itemGroup.dragonminez_cultivation.pills",
                    () -> new ItemStack(PILL_KI.get()),
                    Items::isPillPath));

    private Items() {
    }

    /**
     * Binds both deferred registers to the mod event bus.
     *
     * @param modBus the mod (FML) event bus
     */
    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        TABS.register(modBus);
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
     * @return true for the pill items (senzu pills join by name later)
     */
    private static boolean isPillPath(String path) {
        return path.startsWith("pill_");
    }

    /** A plain 64-stack alchemy good (pill or oil). */
    private static Item stackable() {
        return new Item(new Item.Properties().stacksTo(64));
    }

    /** A pouch: one bundle per stack, default durability (canon spec). */
    private static Item pouch() {
        return new PouchItem(new Item.Properties().stacksTo(1));
    }

    /**
     * A namespace-scoped tab filtered by registry path, so new items
     * join every matching tab without touching this code.
     *
     * @param titleKey the tab's translation key
     * @param icon the tab icon (lazy, after item registration)
     * @param pathFilter which of our items the tab shows
     * @return the built (not yet registered) tab
     */
    private static CreativeModeTab buildTab(String titleKey,
            Supplier<ItemStack> icon, Predicate<String> pathFilter) {
        return CreativeModeTab.builder()
                .title(Component.translatable(titleKey))
                .icon(icon)
                .displayItems((parameters, output) -> ForgeRegistries.ITEMS
                        .getEntries().stream()
                        .filter(entry -> DragonMineZCultivation.MOD_ID.equals(
                                entry.getKey().location().getNamespace()))
                        .filter(entry -> pathFilter.test(
                                entry.getKey().location().getPath()))
                        .forEach(entry -> output.accept(entry.getValue())))
                .build();
    }
}
//?}
