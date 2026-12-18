//? if forge {
package org.bitwisemadness.dragonminezcultivation.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.data.event.GatherDataEvent;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.item.ModelPredicates;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSources;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;

/**
 * Writes the A62/A63 item-model chain (client datagen, the house
 * raw-{@link DataProvider} pattern): the base model plus one override
 * model per art variant, for liquid essence (eight crop pairs,
 * {@code species} predicate) and spirit ore / spirit ingot (one metal
 * pair per source, {@code source} predicate).
 *
 * <p>The override LISTS and the stamp ordinals both derive from
 * {@link SpiritSpecies#ESSENCE_CROPS} and {@link SpiritSources#ALL},
 * so a new crop or metal lands with no hand-written JSON and the
 * predicate can never point at the wrong art.</p>
 *
 * <p>Variant models for a non-{@code minecraft:} texture ride the
 * {@code source_layers} loader instead of a bare
 * {@code item/generated} parent: that loader passes an available
 * texture through untouched and swaps an absent namespace's texture
 * for the shipped placeholder, which is what keeps Immersive
 * Engineering optional without missing-texture spam (canon A63, the
 * mechanism note in the A63 report).</p>
 *
 * <p>Writes to {@code src/generated/resources} - on the jar's asset
 * path through {@code sourceSets.main.resources.srcDir} - so CI's
 * drift gate pins the models to the tables too.</p>
 */
public final class SpiritItemModelsProvider implements DataProvider {

    /** The RESOURCE_PACK target already roots at {@code .../resources/assets}. */
    private static final String ITEM_DIR = DragonMineZCultivation.MOD_ID
            + "/models/item/";
    private static final String TEXTURE_DIR = DragonMineZCultivation.MOD_ID
            + ":item/";

    private final PackOutput output;

    /**
     * @param output the datagen output folder
     */
    public SpiritItemModelsProvider(PackOutput output) {
        this.output = output;
    }

    /**
     * Registers the provider on datagen runs (mod bus).
     *
     * @param event the gather-data event
     */
    public static void onGatherData(GatherDataEvent event) {
        if (event.includeClient()) {
            event.getGenerator().addProvider(event.includeClient(),
                    new SpiritItemModelsProvider(event.getGenerator().getPackOutput()));
        }
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cachedOutput) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        writes.addAll(essenceModels(cachedOutput));
        writes.addAll(metalModels(cachedOutput, "spirit_ore", true));
        writes.addAll(metalModels(cachedOutput, "spirit_ingot", false));
        return CompletableFuture.allOf(writes.toArray(new CompletableFuture<?>[0]));
    }

    /**
     * The essence base model plus the eight crop variants.
     *
     * @param cachedOutput the datagen write channel
     * @return the write futures
     */
    private List<CompletableFuture<?>> essenceModels(CachedOutput cachedOutput) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        String first = SpiritSpecies.ESSENCE_CROPS.get(0).id();
        JsonObject base = new JsonObject();
        base.addProperty("parent", "minecraft:item/generated");
        base.add("textures", textures(essenceTexture(first, "base"),
                essenceTexture(first, "overlay")));
        JsonArray overrides = new JsonArray();
        for (int ordinal = 0; ordinal < SpiritSpecies.ESSENCE_CROPS.size();
                ordinal++) {
            String species = SpiritSpecies.ESSENCE_CROPS.get(ordinal).id();
            overrides.add(override(ModelPredicates.SPECIES, ordinal,
                    "liquid_essence_" + species));
            JsonObject variant = new JsonObject();
            variant.addProperty("parent", "minecraft:item/generated");
            variant.add("textures", textures(essenceTexture(species, "base"),
                    essenceTexture(species, "overlay")));
            writes.add(save(cachedOutput, "liquid_essence_" + species + ".json",
                    variant));
        }
        base.add("overrides", overrides);
        writes.add(save(cachedOutput, "liquid_essence.json", base));
        return writes;
    }

    /**
     * The metal base model plus one variant per source (canon A76:
     * the textures are the RAW item and the ingot). A
     * {@code minecraft:} texture is declared directly (always present,
     * plain generated model); a foreign namespace's model declares
     * ONLY the placeholder and rides the {@code source_layers} loader,
     * which derives the real texture from {@link SpiritSources} at
     * bake - so no environment ever declares a file it lacks (the
     * runClient gate's missing-texture rule).
     *
     * @param cachedOutput the datagen write channel
     * @param path the family's registry path ({@code spirit_ore} or
     *     {@code spirit_ingot})
     * @param oreArt whether the variants take the RAW texture (false =
     *     the ingot texture)
     * @return the write futures
     */
    private List<CompletableFuture<?>> metalModels(CachedOutput cachedOutput,
                                                   String path, boolean oreArt) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        ResourceLocation first = art(SpiritSources.ALL.get(0), oreArt);
        JsonObject base = new JsonObject();
        base.addProperty("parent", "minecraft:item/generated");
        base.add("textures", textures(first.toString()));
        JsonArray overrides = new JsonArray();
        for (int ordinal = 0; ordinal < SpiritSources.ALL.size(); ordinal++) {
            SpiritSources.Entry entry = SpiritSources.ALL.get(ordinal);
            ResourceLocation texture = art(entry, oreArt);
            String model = path + "_" + entry.id();
            overrides.add(override(ModelPredicates.SOURCE, ordinal, model));
            JsonObject variant = new JsonObject();
            variant.addProperty("parent", "minecraft:item/generated");
            ResourceLocation declared = texture;
            if (!SpiritSources.plainModel(texture.getNamespace())) {
                variant.addProperty("loader", DragonMineZCultivation.MOD_ID
                        + ":source_layers");
                declared = SpiritSources.PLACEHOLDER;
            }
            variant.add("textures", textures(declared.toString()));
            writes.add(save(cachedOutput, model + ".json", variant));
        }
        base.add("overrides", overrides);
        writes.add(save(cachedOutput, path + ".json", base));
        return writes;
    }

    /**
     * @param entry the source
     * @param oreArt true for the raw texture, false for the ingot
     * @return the texture that family shows for this source
     */
    private static ResourceLocation art(SpiritSources.Entry entry, boolean oreArt) {
        return oreArt ? entry.rawTexture() : entry.ingotTexture();
    }

    /**
     * @param species the crop id
     * @param layer {@code base} or {@code overlay}
     * @return that layer's texture path
     */
    private static String essenceTexture(String species, String layer) {
        return TEXTURE_DIR + "liquid_essence_" + species + "_" + layer;
    }

    /**
     * @param key the predicate key ({@code species} or {@code source})
     * @param ordinal the property value the stamp resolves to
     * @param model the variant model path (our namespace, no prefix)
     * @return one override entry
     */
    private static JsonObject override(String key, int ordinal, String model) {
        JsonObject predicate = new JsonObject();
        predicate.addProperty(DragonMineZCultivation.MOD_ID + ":" + key, ordinal);
        JsonObject entry = new JsonObject();
        entry.add("predicate", predicate);
        entry.addProperty("model", DragonMineZCultivation.MOD_ID
                + ":item/" + model);
        return entry;
    }

    /**
     * @param layers the layer0/layer1 texture paths
     * @return a textures block
     */
    private static JsonObject textures(String... layers) {
        JsonObject textures = new JsonObject();
        for (int i = 0; i < layers.length; i++) {
            textures.addProperty("layer" + i, layers[i]);
        }
        return textures;
    }

    /**
     * @param cachedOutput the datagen write channel
     * @param fileName the model file name
     * @param json the model body
     * @return the write future
     */
    private CompletableFuture<?> save(CachedOutput cachedOutput, String fileName,
                                      JsonObject json) {
        Path path = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
                .resolve(ITEM_DIR + fileName);
        return DataProvider.saveStable(cachedOutput, json, path);
    }

    @Override
    public String getName() {
        return "spirit item models";
    }
}
//?}
