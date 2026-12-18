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
import org.bitwisemadness.dragonminezcultivation.recipe.RefiningRecipe;
import org.bitwisemadness.dragonminezcultivation.recipe.RefiningRecipeSerializer;

/**
 * The recipe-serializer registry (canon A62's refining mechanism):
 * vanilla's own {@code RecipeType} for the crafting table stays in
 * play - {@link RefineRecipe} answers {@code RecipeType.CRAFTING} -
 * and since the A81 ruling ("implement our own") the three alchemy
 * machines answer THEIR OWN types too: {@code refining},
 * {@code refining_blasting} and {@code refining_smoking} each bind a
 * serializer instance to the machine's lookup type, so only our
 * serializers are registered under {@code dragonminez_cultivation} and
 * read from datapack JSON through the house pattern of registering on
 * the mod bus.
 *
 * <p>The repo had no custom recipe type before this slice (searched:
 * no RecipeSerializer/RecipeType registrations anywhere), so Refine
 * was the first - cited in the A62 report.</p>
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

    /**
     * The A81 machine refining serializers - OUR types replace the
     * vanilla smelting/blasting/smoking rows (owner ruling: own
     * crafting mechanics). One serializer instance per machine family;
     * the datapack {@code type} names the serializer, the recipe
     * answers the machine's lookup type.
     */
    public static final RegistryObject<RecipeSerializer<?>> REFINING =
            SERIALIZERS.register(RefiningRecipe.REFINING_PATH,
                    () -> new RefiningRecipeSerializer(RefiningRecipe.TYPE));

    /** The blast-furnace family's rows (ore -&gt; ingot). */
    public static final RegistryObject<RecipeSerializer<?>> REFINING_BLASTING =
            SERIALIZERS.register(RefiningRecipe.REFINING_BLASTING_PATH,
                    () -> new RefiningRecipeSerializer(
                            RefiningRecipe.TYPE_BLASTING));

    /** The smoker family's rows (herb -&gt; essence on the fast type). */
    public static final RegistryObject<RecipeSerializer<?>> REFINING_SMOKING =
            SERIALIZERS.register(RefiningRecipe.REFINING_SMOKING_PATH,
                    () -> new RefiningRecipeSerializer(
                            RefiningRecipe.TYPE_SMOKING));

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
