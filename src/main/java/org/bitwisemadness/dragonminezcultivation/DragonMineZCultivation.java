package org.bitwisemadness.dragonminezcultivation;

import com.mojang.logging.LogUtils;
//? if neoforge {
/*import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
*///?} elif forge {
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import org.bitwisemadness.dragonminezcultivation.alchemy.AlchemyReload;
import org.bitwisemadness.dragonminezcultivation.attribute.CultivationAttributes;
import org.bitwisemadness.dragonminezcultivation.command.CultivationCommands;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.config.GametestConfigGuard;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.datagen.AlchemyMachineRecipeProvider;
import org.bitwisemadness.dragonminezcultivation.datagen.AlchemyProvider;
import org.bitwisemadness.dragonminezcultivation.datagen.FengShuiProvider;
import org.bitwisemadness.dragonminezcultivation.datagen.ProgressionProvider;
import org.bitwisemadness.dragonminezcultivation.datagen.RecipeRemovalProvider;
import org.bitwisemadness.dragonminezcultivation.datagen.RefineRecipeProvider;
import org.bitwisemadness.dragonminezcultivation.datagen.RealmLadderProvider;
import org.bitwisemadness.dragonminezcultivation.datagen.RealmPaletteProvider;
import org.bitwisemadness.dragonminezcultivation.datagen.SpiritItemModelsProvider;
import org.bitwisemadness.dragonminezcultivation.datagen.SpiritEligibleSpeciesProvider;
import org.bitwisemadness.dragonminezcultivation.datagen.SpiritHerbTagProvider;
import org.bitwisemadness.dragonminezcultivation.datagen.SpiritWorldgenProvider;
import org.bitwisemadness.dragonminezcultivation.datagen.TrickleProvider;
import org.bitwisemadness.dragonminezcultivation.divinity.DivineFormReload;
import org.bitwisemadness.dragonminezcultivation.fengshui.FengShuiReload;
import org.bitwisemadness.dragonminezcultivation.focus.FocusReconcile;
import org.bitwisemadness.dragonminezcultivation.ley.LeyInterop;
import org.bitwisemadness.dragonminezcultivation.progression.ProgressionReload;
import org.bitwisemadness.dragonminezcultivation.progression.SkillUsageHandler;
import org.bitwisemadness.dragonminezcultivation.creation.CreationReload;
import org.bitwisemadness.dragonminezcultivation.network.CultivationNetwork;
import org.bitwisemadness.dragonminezcultivation.network.CultivationSyncS2C;
import org.bitwisemadness.dragonminezcultivation.network.PricesSyncS2C;
import org.bitwisemadness.dragonminezcultivation.network.RealmPaletteSyncS2C;
import org.bitwisemadness.dragonminezcultivation.registry.BlockEntities;
import org.bitwisemadness.dragonminezcultivation.registry.Blocks;
import org.bitwisemadness.dragonminezcultivation.registry.Effects;
import org.bitwisemadness.dragonminezcultivation.registry.MenuTypes;
import org.bitwisemadness.dragonminezcultivation.registry.Features;
import org.bitwisemadness.dragonminezcultivation.registry.Items;
import org.bitwisemadness.dragonminezcultivation.registry.Recipes;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritEligibilityReload;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritHerbEvents;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritOreDrops;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritSpawnEvents;
import org.bitwisemadness.dragonminezcultivation.teaching.TeachingReload;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadderReload;
import org.bitwisemadness.dragonminezcultivation.realm.RealmPaletteReload;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritBeast;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritBeastGrowth;
import org.bitwisemadness.dragonminezcultivation.tribulation.Tribulation;
import org.bitwisemadness.dragonminezcultivation.tribulation.TribulationBossBar;
import org.bitwisemadness.dragonminezcultivation.weather.StormWeather;
import org.bitwisemadness.dragonminezcultivation.weather.StormZones;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritCoreDrops;
import org.bitwisemadness.dragonminezcultivation.trickle.TrickleEvents;
import org.bitwisemadness.dragonminezcultivation.trickle.TrickleReload;
import org.bitwisemadness.dragonminezcultivation.trickle.TrickleTravel;
import org.bitwisemadness.dragonminezcultivation.charslots.CharacterSlotsInterop;
import org.bitwisemadness.dragonminezcultivation.storage.SpatialBackpackCapability;
import org.bitwisemadness.dragonminezcultivation.storage.SpatialBackpackCreativeHide;
import org.bitwisemadness.dragonminezcultivation.storage.SbpLootStrip;
 //?} else {
/*import net.fabricmc.api.ModInitializer;
 *///?}
import org.slf4j.Logger;

/**
 * DragonMine Z: Cultivation mod entry point.
 *
 * <p>The loader differences live in the versioned comments above and below:
 * NeoForge injects the mod event bus into the constructor, Forge takes none,
 * and Fabric uses a {@code ModInitializer} entrypoint declared in
 * {@code fabric.mod.json} (the per-loader templates in
 * {@code src/main/templates/<loader>} carry each loader's metadata file).
 * {@link #MOD_ID} must match {@code mod_id} in {@code gradle.properties}.</p>
 */
//? if neoforge {
/*@Mod(DragonMineZCultivation.MOD_ID)
public final class DragonMineZCultivation {
*///?} elif forge {
@Mod(DragonMineZCultivation.MOD_ID)
public final class DragonMineZCultivation {
//?} else {
/*public final class DragonMineZCultivation implements ModInitializer {
 *///?}

    public static final String MOD_ID = "dragonminez_cultivation";
    public static final Logger LOGGER = LogUtils.getLogger();

    //? if neoforge {
    /*public DragonMineZCultivation(IEventBus modBus) {
        LOGGER.info("DragonMine Z: Cultivation initialized");
    }
    *///?} elif forge {
    public DragonMineZCultivation() {
        CultivationConfig.register();
        CultivationAttributes.register(
                FMLJavaModLoadingContext.get().getModEventBus());
        Items.register(FMLJavaModLoadingContext.get().getModEventBus());
        // Canon A62: the NBT-transferring refine recipe's serializer.
        Recipes.register(FMLJavaModLoadingContext.get().getModEventBus());
        Blocks.REGISTER.register(FMLJavaModLoadingContext.get().getModEventBus());
        // A86: the machines' own menu types (art-matched slot layouts).
        MenuTypes.register(FMLJavaModLoadingContext.get().getModEventBus());
        Effects.register(FMLJavaModLoadingContext.get().getModEventBus());
        BlockEntities.REGISTER.register(FMLJavaModLoadingContext.get().getModEventBus());
        Features.REGISTER.register(FMLJavaModLoadingContext.get().getModEventBus());
        CultivationNetwork.register();
        FMLJavaModLoadingContext.get().getModEventBus()
                .addListener(CultivationData::onRegisterCapabilities);
        // The display knob rides Forge's server-config sync: this event fires
        // on the joining client when the handshake applies the server's file.
        FMLJavaModLoadingContext.get().getModEventBus()
                .addListener(CultivationConfig::onConfigEvent);
        // Issue #87: a gametest run has no hands on the config files, so
        // the night-config watcher only races our own knob writes.
        MinecraftForge.EVENT_BUS.addListener(
                GametestConfigGuard::onServerAboutToStart);
        // The ley currency opens with the paradigm catalogue (guarded
        // inside: without Sky's Ley Lines no API class is resolved).
        FMLJavaModLoadingContext.get().getModEventBus()
                .addListener(LeyInterop::onCommonSetup);
        FMLJavaModLoadingContext.get().getModEventBus()
                .addListener(RealmLadderProvider::onGatherData);
        // Canon A112: the colour palettes ship as generated JSON too.
        FMLJavaModLoadingContext.get().getModEventBus()
                .addListener(RealmPaletteProvider::onGatherData);
        FMLJavaModLoadingContext.get().getModEventBus()
                .addListener(SpiritHerbTagProvider::onGatherData);
        FMLJavaModLoadingContext.get().getModEventBus()
                .addListener(SpiritWorldgenProvider::onGatherData);
        FMLJavaModLoadingContext.get().getModEventBus()
                .addListener(SpiritEligibleSpeciesProvider::onGatherData);
        FMLJavaModLoadingContext.get().getModEventBus()
                .addListener(AlchemyProvider::onGatherData);
        FMLJavaModLoadingContext.get().getModEventBus()
                .addListener(AlchemyMachineRecipeProvider::onGatherData);
        FMLJavaModLoadingContext.get().getModEventBus()
                .addListener(ProgressionProvider::onGatherData);
        FMLJavaModLoadingContext.get().getModEventBus()
                .addListener(TrickleProvider::onGatherData);
        FMLJavaModLoadingContext.get().getModEventBus()
                .addListener(FengShuiProvider::onGatherData);
        FMLJavaModLoadingContext.get().getModEventBus()
                .addListener(RecipeRemovalProvider::onGatherData);
        // Canon A62/A63: the refine recipe rows and the refined-family
        // item models both derive from their Java tables (datagen).
        FMLJavaModLoadingContext.get().getModEventBus()
                .addListener(RefineRecipeProvider::onGatherData);
        FMLJavaModLoadingContext.get().getModEventBus()
                .addListener(SpiritItemModelsProvider::onGatherData);
        MinecraftForge.EVENT_BUS.addGenericListener(
                Entity.class, CultivationData::onAttachCapabilities);
        // Spatial backpack (canon A21): the wrapper capability rides our
        // item's stacks; this listener never touches SBP classes itself.
        MinecraftForge.EVENT_BUS.addGenericListener(
                ItemStack.class, SpatialBackpackCapability::onAttach);
        // Canon A21: SBP's own tiers leave the creative screen while
        // their registrations stay for existing world items.
        FMLJavaModLoadingContext.get().getModEventBus()
                .addListener(SpatialBackpackCreativeHide::onBuildTabContents);
        // Canon A43: SBP backpack tiers leave every loaded loot table
        // (their chest injections and any datapack's entries).
        MinecraftForge.EVENT_BUS.addListener(SbpLootStrip::onLootTableLoad);
        MinecraftForge.EVENT_BUS.addListener(CultivationData::onPlayerClone);
        MinecraftForge.EVENT_BUS.addListener(CultivationCommands::onRegisterCommands);
        MinecraftForge.EVENT_BUS.addListener(LeyInterop::onPlayerLoggedOut);
        MinecraftForge.EVENT_BUS.addListener(SpiritBeast::onStartTracking);
        MinecraftForge.EVENT_BUS.addListener(SpiritBeastGrowth::onLivingTick);
        MinecraftForge.EVENT_BUS.addListener(SpiritBeastGrowth::onLivingDeath);
        MinecraftForge.EVENT_BUS.addListener(Tribulation::onServerTick);
        MinecraftForge.EVENT_BUS.addListener(Tribulation::onLivingDeath);
        // Canon A115 + A111: the bar, the lock and the pose ride the
        // tribulation's own seams - the logout DROPS the attempt (the
        // flagged login re-add retired); tables clear at the stop.
        MinecraftForge.EVENT_BUS.addListener(Tribulation::onPlayerLoggedOut);
        MinecraftForge.EVENT_BUS.addListener(Tribulation::onPlayerTick);
        MinecraftForge.EVENT_BUS.addListener(Tribulation::onStartTracking);
        MinecraftForge.EVENT_BUS.addListener(Tribulation::onServerStopped);
        MinecraftForge.EVENT_BUS.addListener(TribulationBossBar::onServerStopped);
        // Canon A108: the summon's thunderstorm on the shared seam;
        // it ends from DragonWishDespawnMixin (no despawn event).
        MinecraftForge.EVENT_BUS.addListener(StormWeather::onDragonSummoned);
        MinecraftForge.EVENT_BUS.addListener(StormWeather::onServerTick);
        MinecraftForge.EVENT_BUS.addListener(StormWeather::onServerStopped);
        // Canon A111 follow-up: the tribulation zones ride the
        // global list - login ships it, stop drops it.
        MinecraftForge.EVENT_BUS.addListener(StormZones::onPlayerLoggedIn);
        MinecraftForge.EVENT_BUS.addListener(StormZones::onServerStopped);
        MinecraftForge.EVENT_BUS.addListener(SpiritCoreDrops::onLivingDrops);
        MinecraftForge.EVENT_BUS.addListener(LeyInterop::onServerTick);
        MinecraftForge.EVENT_BUS.addListener(LeyInterop::onLevelLoad);
        MinecraftForge.EVENT_BUS.addListener(LeyInterop::onLevelUnload);
        MinecraftForge.EVENT_BUS.addListener(SpiritSpawnEvents::onFinalizeSpawn);
        // Canon A66: the spirit-ore mining drop. LOWEST so a break
        // another mod already cancelled can never yield one.
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST,
                SpiritOreDrops::onBlockBreak);
        // Canon A54: the herb growth throttle and the plant-at-floor stamp.
        MinecraftForge.EVENT_BUS.addListener(SpiritHerbEvents::onCropGrowPre);
        MinecraftForge.EVENT_BUS.addListener(SpiritHerbEvents::onBlockPlace);
        MinecraftForge.EVENT_BUS.addListener(RealmLadderReload::onAddReloadListener);
        // Canon A112: the colour palettes ride the same /reload seam.
        MinecraftForge.EVENT_BUS.addListener(RealmPaletteReload::onAddReloadListener);
        MinecraftForge.EVENT_BUS.addListener(AlchemyReload::onAddReloadListener);
        MinecraftForge.EVENT_BUS.addListener(ProgressionReload::onAddReloadListener);
        MinecraftForge.EVENT_BUS.addListener(TrickleReload::onAddReloadListener);
        MinecraftForge.EVENT_BUS.addListener(FengShuiReload::onAddReloadListener);
        MinecraftForge.EVENT_BUS.addListener(SpiritEligibilityReload::onAddReloadListener);
        MinecraftForge.EVENT_BUS.addListener(DivineFormReload::onAddReloadListener);
        MinecraftForge.EVENT_BUS.addListener(TrickleEvents::onDamageDealt);
        MinecraftForge.EVENT_BUS.addListener(TrickleEvents::onDamageMitigated);
        MinecraftForge.EVENT_BUS.addListener(TrickleEvents::onBlockBreak);
        MinecraftForge.EVENT_BUS.addListener(TrickleEvents::onBlockPlace);
        MinecraftForge.EVENT_BUS.addListener(TrickleEvents::onQuestCompleted);
        MinecraftForge.EVENT_BUS.addListener(TrickleEvents::onPlayerLoggedOut);
        MinecraftForge.EVENT_BUS.addListener(TrickleTravel::onPlayerTick);
        MinecraftForge.EVENT_BUS.addListener(TrickleTravel::onPlayerLoggedOut);
        MinecraftForge.EVENT_BUS.addListener(SkillUsageHandler::onPlayerTick);
        MinecraftForge.EVENT_BUS.addListener(TeachingReload::onAddReloadListener);
        MinecraftForge.EVENT_BUS.addListener(CreationReload::onAddReloadListener);
        MinecraftForge.EVENT_BUS.addListener(PricesSyncS2C::onPlayerLoggedIn);
        MinecraftForge.EVENT_BUS.addListener(CultivationSyncS2C::onPlayerLoggedIn);
        MinecraftForge.EVENT_BUS.addListener(RealmPaletteSyncS2C::onPlayerLoggedIn);
        MinecraftForge.EVENT_BUS.addListener(FocusReconcile::onPlayerLoggedIn);
        MinecraftForge.EVENT_BUS.addListener(CultivationSyncS2C::onPlayerTick);
        // Canon A117: Character Slots interop - the switch reaction rides
        // the NameFormat the mod fires at every switch's end (no switch
        // event exists); the guard no-ops without the mod (A9 discipline).
        MinecraftForge.EVENT_BUS.addListener(CharacterSlotsInterop::onNameFormat);
        MinecraftForge.EVENT_BUS.addListener(
                CharacterSlotsInterop::onPlayerLoggedOut);
        LOGGER.info("DragonMine Z: Cultivation initialized");
    }
     //?} else {
    /*@Override
    public void onInitialize() {
        LOGGER.info("DragonMine Z: Cultivation initialized");
    }
     *///?}
}
