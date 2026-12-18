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
import org.bitwisemadness.dragonminezcultivation.item.ModelPredicates;
import org.bitwisemadness.dragonminezcultivation.registry.Items;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSources;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritStamps;

/**
 * The art-selecting model predicates for the A62/A63 refined families
 * - the beast core's {@code bloodline} pattern (canon A14) generalized
 * to a string stamp (canon A63's "essence species pattern"):
 *
 * <ul>
 *   <li>{@code dragonminez_cultivation:species} on liquid essence -
 *       resolves to the ordinal of the {@code source_species} stamp in
 *       {@link SpiritSpecies#ESSENCE_CROPS}, so the eight crop art
 *       pairs switch per stack;</li>
 *   <li>{@code dragonminez_cultivation:source} on spirit ore and
 *       spirit ingot - the ordinal of the {@code source} stamp in
 *       {@link SpiritSources#ALL}, one metal art pair per source.</li>
 * </ul>
 *
 * <p>An unstamped or unknown stamp answers -1, which matches no
 * override: vanilla's {@code ItemOverrides} walk keeps the last
 * override whose value is &lt;= the property, so a negative value
 * falls through to the base model. Forge 47.4.18 has no
 * {@code IItemPropertyKey} surface - same verification as
 * {@link BeastCoreModelProperties} - so this rides the vanilla
 * {@link ItemProperties#register} hook from client setup.</p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZCultivation.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SpiritSourceModelProperties {

    /** The model predicate id the essence overrides key on. */
    public static final ResourceLocation SPECIES = new ResourceLocation(
            DragonMineZCultivation.MOD_ID, ModelPredicates.SPECIES);

    /** The model predicate id the ore/ingot overrides key on. */
    public static final ResourceLocation SOURCE = new ResourceLocation(
            DragonMineZCultivation.MOD_ID, ModelPredicates.SOURCE);

    private SpiritSourceModelProperties() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            registerSpecies(Items.LIQUID_ESSENCE.get());
            registerSource(Items.SPIRIT_ORE.get());
            registerSource(Items.SPIRIT_INGOT.get());
        });
    }

    /**
     * Wires the {@code species} property onto the essence item.
     *
     * @param item the item whose model resolves the predicate
     */
    private static void registerSpecies(Item item) {
        ItemProperties.register(item, SPECIES,
            (stack, level, entity, seed) -> SpiritSpecies.essenceOrdinal(
                    stack.hasTag()
                            ? stack.getTag().getString(SpiritStamps.SOURCE_SPECIES)
                            : null));
        DragonMineZCultivation.LOGGER.info(
                "Liquid essence model predicate registered: {}", SPECIES);
    }

    /**
     * Wires the {@code source} property onto one metal item.
     *
     * @param item the item whose model resolves the predicate
     */
    private static void registerSource(Item item) {
        ItemProperties.register(item, SOURCE,
            (stack, level, entity, seed) -> SpiritSources.ordinal(
                    stack.hasTag()
                            ? stack.getTag().getString(SpiritSources.STAMP)
                            : null));
        DragonMineZCultivation.LOGGER.info(
                "Spirit material model predicate registered: {} on {}",
                SOURCE, item);
    }
}
//?}
