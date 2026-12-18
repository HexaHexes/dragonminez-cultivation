//? if forge {
package org.bitwisemadness.dragonminezcultivation.client.model;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.geometry.IGeometryLoader;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.LoaderAccess;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSources;

/**
 * The {@code dragonminez_cultivation:source_layers} item-model loader
 * (canon A63's optional-IE requirement, mechanism reworked after the
 * runClient gate caught the first design logging missing textures):
 * spirit ore and spirit ingot reuse their counterparts' art by
 * namespace reference, which is only safe while the owning mod is
 * present - Forge 1.20.1 has NO resource condition for models
 * (verified: {@code forge:conditions} covers recipes, advancements and
 * loot only), and the atlas stitches whatever a model DECLARES, so a
 * declared {@code immersiveengineering:...} path logs "Missing
 * textures" in every no-IE instance.
 *
 * <p>This loader closes both halves of that gap:</p>
 * <ul>
 *   <li>the datagen'd variant JSON declares ONLY the always-present
 *       placeholder texture - nothing foreign is ever declared, so the
 *       stitcher never sees a missing file (zero missing-texture
 *       warnings in any environment);</li>
 *   <li>at bake the loader derives the REAL texture from
 *       {@link SpiritSources} using the model's own name
 *       ({@code spirit_ore_<id>}/{@code spirit_ingot_<id>}, datagen'd
 *       from the same table) and swaps an absent namespace's texture
 *       for the placeholder, then bakes through Forge's own
 *       {@link net.minecraftforge.client.model.ItemLayerModel} so
 *       quads, tint indices and render types are exactly vanilla's
 *       generated-item behavior.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = DragonMineZCultivation.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SourceLayersLoader
        implements IGeometryLoader<SourceLayersGeometry> {

    /** The registered instance ({@code dragonminez_cultivation:source_layers}). */
    public static final SourceLayersLoader INSTANCE = new SourceLayersLoader();

    /**
     * The substitution target for a texture whose owning mod is absent
     * (see {@link SpiritSources#PLACEHOLDER}).
     */
    static final ResourceLocation PLACEHOLDER = SpiritSources.PLACEHOLDER;

    private SourceLayersLoader() {
    }

    /**
     * Registers the loader on the mod bus (client only, before any
     * model reads it).
     *
     * @param event the geometry-loader registration event
     */
    @SubscribeEvent
    public static void onRegisterGeometryLoaders(
            ModelEvent.RegisterGeometryLoaders event) {
        event.register("source_layers", INSTANCE);
        DragonMineZCultivation.LOGGER.info(
                "Source-layer model loader registered: {}",
                new ResourceLocation(DragonMineZCultivation.MOD_ID,
                        "source_layers"));
    }

    /**
     * Reads the model's {@code textures} block as the FALLBACK layer
     * set (the datagen'd placeholder); the real art resolves at bake
     * from the model name.
     *
     * @param json the model JSON
     * @param context the deserialization context (unused)
     * @return the geometry holding the declared layer materials
     */
    @Override
    public SourceLayersGeometry read(JsonObject json,
                                     JsonDeserializationContext context) {
        Map<String, Material> layers = new LinkedHashMap<>();
        if (json.has("textures")) {
            JsonObject textures = json.getAsJsonObject("textures");
            for (Map.Entry<String, JsonElement> entry : textures.entrySet()) {
                ResourceLocation texture =
                        new ResourceLocation(entry.getValue().getAsString());
                layers.put(entry.getKey(),
                        new Material(TextureAtlas.LOCATION_BLOCKS, texture));
            }
        }
        return new SourceLayersGeometry(layers);
    }

    /**
     * The layer this model really shows: derived from the model's own
     * name through {@link SpiritSources}, placeholder when the owning
     * mod is absent here.
     *
     * @param modelName the baking context's model id ({@code namespace:path})
     * @return the resolved layer0 material, empty for a name this
     *     loader does not own (the declared fallback then applies)
     */
    static Material resolveLayer(String modelName) {
        int colon = modelName.indexOf(':');
        String path = colon >= 0 ? modelName.substring(colon + 1) : modelName;
        ResourceLocation texture = SpiritSources.textureForModel(path)
                .orElse(null);
        if (texture == null) {
            return null;
        }
        String namespace = texture.getNamespace();
        if (!"minecraft".equals(namespace) && !LoaderAccess.isLoaded(namespace)) {
            DragonMineZCultivation.LOGGER.debug(
                    "source_layers: {} absent for {}, substituting {}",
                    namespace, path, PLACEHOLDER);
            texture = PLACEHOLDER;
        }
        return new Material(TextureAtlas.LOCATION_BLOCKS, texture);
    }
}
//?}
