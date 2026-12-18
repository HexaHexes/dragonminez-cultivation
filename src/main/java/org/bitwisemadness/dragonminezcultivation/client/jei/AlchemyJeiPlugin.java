//? if forge {
package org.bitwisemadness.dragonminezcultivation.client.jei;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.recipe.RefiningRecipe;
import org.bitwisemadness.dragonminezcultivation.registry.Items;

/**
 * The A81.3 JEI plugin - our OWN presentation for the machine rows
 * (owner ruling: stop reusing vanilla's cooking interfaces): three
 * categories, one per alchemy machine, each showing that machine as
 * the category icon, fed from the world's recipe manager for OUR
 * recipe types only, with each machine registered as its category's
 * catalyst. Vanilla's smelting/blasting/smoking categories no longer
 * receive our rows (they can't - the recipes aren't vanilla types).
 *
 * <p>Discovery safety without JEI installed: nothing in the mod
 * references this class; JEI's plugin loader finds it by scanning the
 * annotation on the classpath, so a boot without jei never loads it
 * (no NoClassDefFoundError surface - the same optional-mod shape as the
 * SBP/lightmans seams; proven by the no-jei dev client gate).</p>
 */
@JeiPlugin
public final class AlchemyJeiPlugin implements IModPlugin {

    private static final String NAMESPACE = DragonMineZCultivation.MOD_ID;

    /** The JEI recipe types - one per machine family. */
    static final RecipeType<RefiningRecipe> REFINE_TYPE =
            RecipeType.create(NAMESPACE, RefiningRecipe.REFINING_PATH,
                    RefiningRecipe.class);
    static final RecipeType<RefiningRecipe> REFINE_BLASTING_TYPE =
            RecipeType.create(NAMESPACE,
                    RefiningRecipe.REFINING_BLASTING_PATH,
                    RefiningRecipe.class);
    static final RecipeType<RefiningRecipe> REFINE_SMOKING_TYPE =
            RecipeType.create(NAMESPACE, RefiningRecipe.REFINING_SMOKING_PATH,
                    RefiningRecipe.class);

    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(NAMESPACE, "alchemy_machines");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new RefiningCategory(gui, REFINE_TYPE,
                        new ItemStack(Items.ALCHEMY_FURNACE.get()),
                        Component.translatable(
                                "jei.dragonminez_cultivation.category.refining")),
                new RefiningCategory(gui, REFINE_BLASTING_TYPE,
                        new ItemStack(Items.ALCHEMY_BLAST_FURNACE.get()),
                        Component.translatable("jei.dragonminez_cultivation"
                                + ".category.refining_blasting")),
                new RefiningCategory(gui, REFINE_SMOKING_TYPE,
                        new ItemStack(Items.ALCHEMY_SMOKER.get()),
                        Component.translatable("jei.dragonminez_cultivation"
                                + ".category.refining_smoking")));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        RecipeManager manager = level.getRecipeManager();
        registration.addRecipes(REFINE_TYPE,
                manager.getAllRecipesFor(RefiningRecipe.TYPE));
        registration.addRecipes(REFINE_BLASTING_TYPE,
                manager.getAllRecipesFor(RefiningRecipe.TYPE_BLASTING));
        registration.addRecipes(REFINE_SMOKING_TYPE,
                manager.getAllRecipesFor(RefiningRecipe.TYPE_SMOKING));
    }

    @Override
    public void registerRecipeCatalysts(
            IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(
                new ItemStack(Items.ALCHEMY_FURNACE.get()), REFINE_TYPE);
        registration.addRecipeCatalyst(
                new ItemStack(Items.ALCHEMY_BLAST_FURNACE.get()),
                REFINE_BLASTING_TYPE);
        registration.addRecipeCatalyst(
                new ItemStack(Items.ALCHEMY_SMOKER.get()),
                REFINE_SMOKING_TYPE);
    }
}
//?}
