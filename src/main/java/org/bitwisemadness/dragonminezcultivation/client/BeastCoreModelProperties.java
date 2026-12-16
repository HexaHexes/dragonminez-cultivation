//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.client.color.BeastCoreTintHelper;
import org.bitwisemadness.dragonminezcultivation.registry.Items;

/**
 * The beast core's bloodline model predicate (canon A14, owner ruling:
 * one item, five art pairs). The {@code dragonminez_cultivation:bloodline}
 * property resolves to the stack's {@code bloodline_class} stamp ordinal
 * (0-4, MORTAL through DIVINE) so {@code models/item/beast_core.json}
 * can override into each bloodline's art pair.
 *
 * <p>Forge 47.4.18 has no {@code RegisterClientExtensionsEvent} /
 * {@code IClientItemExtensions#getCustomProperties} / {@code IItemPropertyKey}
 * (verified against the 47.4.18 jars), so the property rides the vanilla
 * {@link ItemProperties#register} hook fired from client setup instead.
 * </p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZCultivation.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BeastCoreModelProperties {

    /** The model predicate id the overrides in beast_core.json key on. */
    public static final ResourceLocation BLOODLINE =
            new ResourceLocation(DragonMineZCultivation.MOD_ID, "bloodline");

    private BeastCoreModelProperties() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> register(Items.BEAST_CORE.get()));
    }

    /**
     * Wires the bloodline property onto one item.
     *
     * @param item the item whose model resolves the predicate
     */
    public static void register(Item item) {
        ItemProperties.register(item, BLOODLINE,
            (stack, level, entity, seed) ->
                BeastCoreTintHelper.bloodlineFromNbt(stack).ordinal());
        DragonMineZCultivation.LOGGER.info(
            "Beast core model predicate registered: {}", BLOODLINE);
    }
}
//?}
