//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import java.util.function.ToIntFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.pills.PillItem;
import org.bitwisemadness.dragonminezcultivation.pills.SenzuPillItem;
import org.bitwisemadness.dragonminezcultivation.registry.Items;

/**
 * The pill family's model predicates (canons A41, A41.1, A53,
 * mirroring {@link BeastCoreModelProperties}): {@code
 * dragonminez_cultivation:type} resolves to the meditation pill's
 * {@code pill_type} stamp ordinal (0-3, meditation/nourishment/senzu/
 * temporary_buff) so {@code models/item/pill.json} can override into
 * each family's art - canon A53 splits the axes: type picks the
 * texture, the path keeps the color ladder (tint/effects/names, no
 * longer part of the model chain) - and {@code
 * dragonminez_cultivation:senzu_type} resolves to the senzu pill's
 * {@code senzu_type} stamp (0-2, health/ki/stamina) for {@code
 * models/item/pill_senzu.json}.
 *
 * <p>Forge 47.4.18 has no {@code RegisterClientExtensionsEvent} /
 * {@code IClientItemExtensions#getCustomProperties} / {@code
 * IItemPropertyKey} (verified in {@link BeastCoreModelProperties}), so
 * the properties ride the vanilla {@link ItemProperties#register} hook
 * fired from client setup instead - same registration site, same
 * {@code Dist.MOD-bus} client-setup event.</p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZCultivation.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PillModelProperties {

    /** The model predicate id the overrides in pill.json key on (A53). */
    public static final ResourceLocation TYPE =
            new ResourceLocation(DragonMineZCultivation.MOD_ID, "type");

    /** The model predicate id the overrides in pill_senzu.json key on. */
    public static final ResourceLocation SENZU_TYPE =
            new ResourceLocation(DragonMineZCultivation.MOD_ID, "senzu_type");

    private PillModelProperties() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            register(Items.PILL.get(), TYPE, PillItem::typeOrdinal);
            register(Items.PILL_SENZU.get(), SENZU_TYPE,
                    SenzuPillItem::typeOrdinal);
        });
    }

    /**
     * Wires one property onto one item.
     *
     * @param item the item whose model resolves the predicate
     * @param property the predicate id the overrides key on
     * @param resolve the stamp -> ordinal resolver for a stack
     */
    public static void register(Item item, ResourceLocation property,
            ToIntFunction<ItemStack> resolve) {
        ItemProperties.register(item, property,
            (stack, level, entity, seed) -> resolve.applyAsInt(stack));
        DragonMineZCultivation.LOGGER.info(
            "Pill model predicate registered: {}", property);
    }
}
//?}
