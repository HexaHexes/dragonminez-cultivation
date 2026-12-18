//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.registry.Blocks;
import org.bitwisemadness.dragonminezcultivation.registry.Items;
import org.bitwisemadness.dragonminezcultivation.registry.MenuTypes;

/**
 * The A67/A81/A84/A86/A87 client wiring.
 *
 * <p>Render layer: the panel art carries transparent glow cells, so all
 * three blocks stay on the cutout chunk layer through the patched
 * vanilla {@link ItemBlockRenderTypes#setRenderLayer} (blocks AND their
 * block items follow that map).</p>
 *
 * <p>A86: our menu types bind to the thin vanilla-style screens
 * ({@code MenuScreens.register} is the vanilla client-setup API).</p>
 *
 * <p>A84.1/A87.1 tint: ONE color per machine, consumed by BOTH the
 * block glow quads (these handlers) and the GUI flame/arrow fills
 * (baked in resourcepacks/generate_progress_bars.py from the same
 * hexes - GUI blits have no runtime tint hook, hence the mirror; FLAG:
 * two-language constant pair). Values FLAGGED for owner veto:</p>
 * <ul>
 * <li>Spirit Crucible / furnace - jade #5AE3C1 (its jade-teal art)</li>
 * <li>Spirit Forge / blast - ember gold #FFB347 (bronze + fire art)</li>
 * <li>Spirit Still / smoker - brass #E9B44C (wood + coin art)</li>
 * </ul>
 * Alternatives offered: one uniform spirit-indigo for all three, or a
 * plain warm white. The glow quads exist only in the lit (_on) models,
 * so unlit machines never tint.
 */
@Mod.EventBusSubscriber(modid = DragonMineZCultivation.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AlchemyMachineRender {

    /** A84.1/A87.1 per-machine tints (mirrored in the bars pipeline). */
    private static final int FURNACE_TINT = 0x5AE3C1;
    private static final int BLAST_TINT = 0xFFB347;
    private static final int SMOKER_TINT = 0xE9B44C;

    private AlchemyMachineRender() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(Blocks.ALCHEMY_FURNACE.get(),
                    RenderType.cutoutMipped());
            ItemBlockRenderTypes.setRenderLayer(
                    Blocks.ALCHEMY_BLAST_FURNACE.get(),
                    RenderType.cutoutMipped());
            ItemBlockRenderTypes.setRenderLayer(Blocks.ALCHEMY_SMOKER.get(),
                    RenderType.cutoutMipped());
            // A86: our menu types bind to our thin vanilla-style screens
            // (MenuScreens.register is the vanilla registration API; it
            // runs on the client during setup).
            MenuScreens.register(MenuTypes.ALCHEMY_FURNACE.get(),
                    AlchemyFurnaceScreen::new);
            MenuScreens.register(MenuTypes.ALCHEMY_BLAST_FURNACE.get(),
                    AlchemyBlastFurnaceScreen::new);
            MenuScreens.register(MenuTypes.ALCHEMY_SMOKER.get(),
                    AlchemySmokerScreen::new);
        });
    }

    @SubscribeEvent
    public static void onRegisterBlockColors(
            RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> FURNACE_TINT,
                Blocks.ALCHEMY_FURNACE.get());
        event.register((state, level, pos, tintIndex) -> BLAST_TINT,
                Blocks.ALCHEMY_BLAST_FURNACE.get());
        event.register((state, level, pos, tintIndex) -> SMOKER_TINT,
                Blocks.ALCHEMY_SMOKER.get());
    }

    @SubscribeEvent
    public static void onRegisterItemColors(
            RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> FURNACE_TINT,
                Items.ALCHEMY_FURNACE.get());
        event.register((stack, tintIndex) -> BLAST_TINT,
                Items.ALCHEMY_BLAST_FURNACE.get());
        event.register((stack, tintIndex) -> SMOKER_TINT,
                Items.ALCHEMY_SMOKER.get());
    }
}
//?}
