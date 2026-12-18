//? if forge {
package org.bitwisemadness.dragonminezcultivation.client.model;

import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.model.ItemLayerModel;
import net.minecraftforge.client.model.geometry.IGeometryBakingContext;
import net.minecraftforge.client.model.geometry.IUnbakedGeometry;

/**
 * The geometry {@link SourceLayersLoader} reads: the DECLARED layer
 * materials from the JSON (the always-present placeholder) plus the
 * real texture the loader derives from the model's name at bake
 * (absent namespaces already swapped for the placeholder), baked
 * through Forge's own {@link ItemLayerModel} so quads, tint indices,
 * particle sprite and render types are exactly what a vanilla
 * generated item model gets.
 *
 * <p>The only twist is the baking context: {@link ItemLayerModel}
 * pulls its layers through {@code context.getMaterial("layerN")}, so
 * this bake hands it a context whose layer answers come from the
 * resolved map while everything else (parent transforms, gui/light
 * flags, render-type hints) delegates to the real context untouched.</p>
 */
final class SourceLayersGeometry implements IUnbakedGeometry<SourceLayersGeometry> {

    private final Map<String, Material> declared;

    /**
     * @param declared the JSON-declared layer materials, keyed like the
     *     model's {@code textures} block ({@code layer0}, ...)
     */
    SourceLayersGeometry(Map<String, Material> declared) {
        this.declared = declared;
    }

    @Override
    public BakedModel bake(IGeometryBakingContext context, ModelBaker baker,
            Function<Material, TextureAtlasSprite> spriteGetter,
            ModelState modelState, ItemOverrides overrides,
            ResourceLocation modelLocation) {
        // The real art resolves from the model's name (SpiritSources);
        // the JSON-declared placeholder stays as the fallback for any
        // name this loader does not own.
        Map<String, Material> layers = new LinkedHashMap<>(declared);
        Material resolved = SourceLayersLoader.resolveLayer(
                context.getModelName());
        if (resolved != null) {
            layers.put("layer0", resolved);
        }
        IGeometryBakingContext ctx = new ResolvedLayersContext(context, layers);
        return ItemLayerModel.Loader.INSTANCE.read(new JsonObject(), null)
                .bake(ctx, baker, spriteGetter, modelState, overrides,
                        modelLocation);
    }
}
//?}
