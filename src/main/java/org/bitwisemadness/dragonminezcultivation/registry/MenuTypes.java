//? if forge {
package org.bitwisemadness.dragonminezcultivation.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.block.AlchemyBlastFurnaceMenu;
import org.bitwisemadness.dragonminezcultivation.block.AlchemyFurnaceMenu;
import org.bitwisemadness.dragonminezcultivation.block.AlchemySmokerMenu;

/**
 * The A86 menu-type registry: the machines open under OUR MenuTypes so
 * the open-screen packet names them and the client builds OUR menu
 * classes (with the measured art coordinates) - reusing
 * {@code MenuType.FURNACE} would hand the client vanilla's slot layout
 * while the server ran ours. Each factory binds the client-side
 * ghost-container constructor; the server side reaches the menu through
 * each block entity's {@code createMenu}.
 */
public final class MenuTypes {

    /** The menu-type register, bound to the mod bus by {@link #register}. */
    public static final DeferredRegister<MenuType<?>> REGISTER =
            DeferredRegister.create(Registries.MENU,
                    DragonMineZCultivation.MOD_ID);

    /** The Spirit Crucible's menu type. */
    public static final RegistryObject<MenuType<AlchemyFurnaceMenu>>
            ALCHEMY_FURNACE = REGISTER.register("alchemy_furnace",
            () -> new MenuType<>(AlchemyFurnaceMenu::new,
                    FeatureFlags.DEFAULT_FLAGS));

    /** The Spirit Forge's menu type. */
    public static final RegistryObject<MenuType<AlchemyBlastFurnaceMenu>>
            ALCHEMY_BLAST_FURNACE = REGISTER.register("alchemy_blast_furnace",
            () -> new MenuType<>(AlchemyBlastFurnaceMenu::new,
                    FeatureFlags.DEFAULT_FLAGS));

    /** The Spirit Still's menu type. */
    public static final RegistryObject<MenuType<AlchemySmokerMenu>>
            ALCHEMY_SMOKER = REGISTER.register("alchemy_smoker",
            () -> new MenuType<>(AlchemySmokerMenu::new,
                    FeatureFlags.DEFAULT_FLAGS));

    private MenuTypes() {
    }

    /**
     * @param modBus the mod (FML) event bus
     */
    public static void register(net.minecraftforge.eventbus.api.IEventBus modBus) {
        REGISTER.register(modBus);
    }
}
//?}
