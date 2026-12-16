//? if forge {
package org.bitwisemadness.dragonminezcultivation.registry;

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

/**
 * The item registry (first alchemy slice) plus the mod's own creative
 * tab.
 *
 * <p>The class is deliberately minimal and additive: the spirit-variant
 * slice registers its entries into {@link #ITEMS} from its own branch,
 * and the tab's display list is built by scanning the item registry for
 * our namespace - so new items show up in the tab without anyone
 * touching the tab code. Pouches are {@link PouchItem}s (canon A3.3:
 * vanilla BundleItem subclasses); pills and oils are plain
 * {@link Item}s.</p>
 */
public final class Items {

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

    /** Body-tempering pill (plain Item, tint getPillTint). */
    public static final RegistryObject<Item> PILL_BODY =
            ITEMS.register("pill_body", Items::stackable);

    /** Ki-condensing pill (plain Item, tint getPillTint). */
    public static final RegistryObject<Item> PILL_KI =
            ITEMS.register("pill_ki", Items::stackable);

    /** Spirit pill (plain Item, tint getPillTint). */
    public static final RegistryObject<Item> PILL_SPIRIT =
            ITEMS.register("pill_spirit", Items::stackable);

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

    /** The {@code dragonminez_cultivation:cultivation} tab. */
    public static final RegistryObject<CreativeModeTab> TAB =
            TABS.register("cultivation", Items::buildCultivationTab);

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

    /** A plain 64-stack alchemy good (pill or oil). */
    private static Item stackable() {
        return new Item(new Item.Properties().stacksTo(64));
    }

    /** A pouch: one bundle per stack, default durability (canon spec). */
    private static Item pouch() {
        return new PouchItem(new Item.Properties().stacksTo(1));
    }

    /**
     * The Cultivation tab: icon = the ki-condensing pill, contents =
     * every registered item under our namespace, so the parallel
     * spirit-variant slice's items appear without touching this code.
     *
     * @return the built (not yet registered) tab
     */
    private static CreativeModeTab buildCultivationTab() {
        return CreativeModeTab.builder()
                .title(Component.translatable(
                        "itemGroup.dragonminez_cultivation.cultivation"))
                .icon(() -> new ItemStack(PILL_KI.get()))
                .displayItems((parameters, output) -> ForgeRegistries.ITEMS
                        .getEntries().stream()
                        .filter(entry -> DragonMineZCultivation.MOD_ID.equals(
                                entry.getKey().location().getNamespace()))
                        .forEach(entry -> output.accept(entry.getValue())))
                .build();
    }
}
//?}
