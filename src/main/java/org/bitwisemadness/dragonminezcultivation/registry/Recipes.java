//? if forge {
package org.bitwisemadness.dragonminezcultivation.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.recipe.RefineRecipe;
import org.bitwisemadness.dragonminezcultivation.recipe.RefineRecipeSerializer;

/**
 * The recipe-serializer registry (canon A62's refining mechanism):
 * vanilla's own {@code RecipeType} for the crafting table stays in
 * play - {@link RefineRecipe} answers {@code RecipeType.CRAFTING} -
 * so only the SERIALIZER is ours, registered under
 * {@code dragonminez_cultivation:refine} and read from datapack JSON
 * through the house pattern of registering on the mod bus.
 *
 * <p>The repo had no custom recipe type before this slice (searched:
 * no RecipeSerializer/RecipeType registrations anywhere), so this is
 * the first - cited in the A62 report.</p>
 */
public final class Recipes {

    /** The serializer register, bound to the mod bus by {@link #register}. */
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER,
                    DragonMineZCultivation.MOD_ID);

    /** The NBT-transferring 1:1 refine recipe (herb -&gt; essence, ore -&gt; ingot). */
    public static final RegistryObject<RecipeSerializer<?>> REFINE =
            SERIALIZERS.register(RefineRecipe.SERIALIZER_PATH,
                    RefineRecipeSerializer::new);

    private Recipes() {
    }

    /**
     * @param modBus the mod (FML) event bus
     */
    public static void register(IEventBus modBus) {
        SERIALIZERS.register(modBus);
    }
}
//?}
