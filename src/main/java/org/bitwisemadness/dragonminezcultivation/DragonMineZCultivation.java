package org.bitwisemadness.dragonminezcultivation;

import com.mojang.logging.LogUtils;
//? if neoforge {
/*import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
*///?} elif forge {
import net.minecraftforge.fml.common.Mod;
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
        LOGGER.info("DragonMine Z: Cultivation initialized");
    }
     //?} else {
    /*@Override
    public void onInitialize() {
        LOGGER.info("DragonMine Z: Cultivation initialized");
    }
     *///?}
}
