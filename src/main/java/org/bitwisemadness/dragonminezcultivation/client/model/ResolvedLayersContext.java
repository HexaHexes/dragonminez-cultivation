//? if forge {
package org.bitwisemadness.dragonminezcultivation.client.model;

import com.mojang.math.Transformation;
import java.util.Map;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.model.geometry.IGeometryBakingContext;

/**
 * The baking context {@link SourceLayersGeometry} bakes through: every
 * layer answer comes from the loader's RESOLVED material map (a
 * missing namespace's texture already swapped for the placeholder),
 * everything else - model name, gui/light flags, parent transforms,
 * root transform, render-type hints, visibility - delegates to the
 * real context so the model behaves exactly like the
 * {@code item/generated} parent it declares.
 */
final class ResolvedLayersContext implements IGeometryBakingContext {

    private final IGeometryBakingContext delegate;
    private final Map<String, Material> layers;

    /**
     * @param delegate the real baking context (parent chain included)
     * @param layers the resolved layer materials
     */
    ResolvedLayersContext(IGeometryBakingContext delegate,
                          Map<String, Material> layers) {
        this.delegate = delegate;
        this.layers = layers;
    }

    @Override
    public String getModelName() {
        return delegate.getModelName();
    }

    @Override
    public boolean hasMaterial(String name) {
        return layers.containsKey(name) || delegate.hasMaterial(name);
    }

    @Override
    public Material getMaterial(String name) {
        Material resolved = layers.get(name);
        return resolved != null ? resolved : delegate.getMaterial(name);
    }

    @Override
    public boolean isGui3d() {
        return delegate.isGui3d();
    }

    @Override
    public boolean useBlockLight() {
        return delegate.useBlockLight();
    }

    @Override
    public boolean useAmbientOcclusion() {
        return delegate.useAmbientOcclusion();
    }

    @Override
    public ItemTransforms getTransforms() {
        return delegate.getTransforms();
    }

    @Override
    public Transformation getRootTransform() {
        return delegate.getRootTransform();
    }

    @Override
    public ResourceLocation getRenderTypeHint() {
        return delegate.getRenderTypeHint();
    }

    @Override
    public boolean isComponentVisible(String component, boolean fallback) {
        return delegate.isComponentVisible(component, fallback);
    }
}
//?}
