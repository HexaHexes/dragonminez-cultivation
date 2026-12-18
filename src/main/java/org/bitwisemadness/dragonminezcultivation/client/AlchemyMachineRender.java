//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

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

/**
 * The A67 client wiring (canon A67: "vanilla models and textures,
 * overlaid with our own alchemical textures and tintable glows" - the
 * mechanism was flagged for the choice, and the layered JSON model was
 * chosen: vanilla texture quads underneath, our overlay quads 0.05
 * outside them, glow quads 0.1 outside those with {@code tintindex 0}).
 *
 * <p>Two consequences wire up here: the models carry transparent window
 * pixels, so all three blocks render on the cutout chunk layer through
 * the patched vanilla
 * {@link ItemBlockRenderTypes#setRenderLayer(net.minecraft.world.level.block.Block, RenderType)}
 * (blocks AND their block items follow that map), and the glow quads'
 * tint index resolves through the registered color handlers. The tint
 * is currently IDENTITY WHITE - the glow art ships pre-coloured - which
 * keeps the canon's "tintable" seam live (world quads and inventory
 * items both read it) as a one-constant knob; FLAG for the owner if a
 * tinted glow was intended instead.
 */
@Mod.EventBusSubscriber(modid = DragonMineZCultivation.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AlchemyMachineRender {

    /** The glow tint the block and item color handlers return (identity). */
    private static final int GLOW_TINT = 0xFFFFFF;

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
        });
    }

    @SubscribeEvent
    public static void onRegisterBlockColors(
            RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> GLOW_TINT,
                Blocks.ALCHEMY_FURNACE.get(),
                Blocks.ALCHEMY_BLAST_FURNACE.get(),
                Blocks.ALCHEMY_SMOKER.get());
    }

    @SubscribeEvent
    public static void onRegisterItemColors(
            RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> GLOW_TINT,
                Items.ALCHEMY_FURNACE.get(),
                Items.ALCHEMY_BLAST_FURNACE.get(),
                Items.ALCHEMY_SMOKER.get());
    }
}
//?}
