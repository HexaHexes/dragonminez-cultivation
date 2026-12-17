//? if forge {
package org.bitwisemadness.dragonminezcultivation.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraftforge.data.event.GatherDataEvent;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;

/**
 * Writes the spirit herb worldgen rows (canon A51) to
 * {@code src/generated/resources}: the configured feature, the placed
 * feature that runs it once per chunk, and the biome modifier that adds
 * it to the overworld's vegetal decoration. The feature itself holds the
 * ley logic; these rows only wire it into the datapack.
 */
public final class SpiritWorldgenProvider implements DataProvider {

    /** The feature's registry path (configured and placed rows agree). */
    public static final String FEATURE_PATH = "spirit_herbs";

    private final PackOutput output;

    public SpiritWorldgenProvider(PackOutput output) {
        this.output = output;
    }

    /**
     * Registers the provider on datagen runs (mod bus).
     *
     * @param event the gather-data event
     */
    public static void onGatherData(GatherDataEvent event) {
        if (event.includeServer()) {
            event.getGenerator().addProvider(event.includeServer(),
                    new SpiritWorldgenProvider(event.getGenerator()
                            .getPackOutput()));
        }
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cachedOutput) {
        String featureId = DragonMineZCultivation.MOD_ID + ":" + FEATURE_PATH;
        JsonObject configured = new JsonObject();
        configured.addProperty("type", featureId);
        configured.add("config", new JsonObject());

        JsonObject placed = new JsonObject();
        placed.addProperty("feature", featureId);
        placed.add("placement", new JsonArray());

        JsonObject modifier = new JsonObject();
        modifier.addProperty("type", "forge:add_features");
        modifier.addProperty("biomes", "#minecraft:is_overworld");
        modifier.addProperty("features", featureId);
        modifier.addProperty("step", "vegetal_decoration");

        Path root = output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve(DragonMineZCultivation.MOD_ID);
        return CompletableFuture.allOf(
                save(cachedOutput, configured,
                        root.resolve("worldgen/configured_feature/"
                                + FEATURE_PATH + ".json")),
                save(cachedOutput, placed,
                        root.resolve("worldgen/placed_feature/"
                                + FEATURE_PATH + ".json")),
                save(cachedOutput, modifier,
                        root.resolve("forge/biome_modifier/"
                                + FEATURE_PATH + ".json")));
    }

    /**
     * @param cachedOutput the datagen writer
     * @param json the row to persist
     * @param path the target file
     * @return the save future
     */
    private static CompletableFuture<?> save(CachedOutput cachedOutput,
                                             JsonObject json, Path path) {
        return DataProvider.saveStable(cachedOutput, json, path);
    }

    @Override
    public String getName() {
        return "spirit herb worldgen";
    }
}
//?}
