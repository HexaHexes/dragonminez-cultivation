//? if forge {
package org.bitwisemadness.dragonminezcultivation.client.jei;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;

/**
 * The A81.3 JEI category for one machine family - OUR presentation
 * instead of riding vanilla's furnace-icon cooking categories: the
 * category ICON is this machine's own item (the tab a player clicks),
 * and the recipe card shows input -&gt; arrow -&gt; output on our own
 * recipe type. {@link AlchemyJeiPlugin} registers one instance per
 * machine (refining / blasting / smoking) with the matching catalyst,
 * so clicking an alchemy machine in JEI lists exactly its rows.
 *
 * <p>A96-2: the rows are {@link RefiningGroup} displays - the input
 * slot takes EVERY folded source ingredient and cycles them (one row
 * per metal/output instead of one per source variant).</p>
 *
 * <p>The vanilla-category icon could not have been changed from an
 * addon anyway: {@code AbstractRecipeCategory.getIcon()} is final and
 * one vanilla category mixes our rows with vanilla's - hence "implement
 * our own" (owner ruling). Layout mirrors the cooking category's
 * (input 1,1 / arrow / output right); the fuel slot is omitted as a
 * cosmetic (any vanilla fuel works; FLAG).</p>
 */
final class RefiningCategory extends AbstractRecipeCategory<RefiningGroup> {

    /** input(1,1) + arrow(25,1) + output(65,1) + slot pixel. */
    private static final int WIDTH = 84;
    private static final int HEIGHT = 20;

    /** The arrow animation ticks - one slow sweep, JEI's default feel. */
    private static final int ARROW_TICKS = 100;

    /**
     * @param gui JEI's gui helper
     * @param type this category's JEI recipe type
     * @param icon the machine item shown as the category icon
     * @param title the category title (translated)
     */
    RefiningCategory(IGuiHelper gui, RecipeType<RefiningGroup> type,
            ItemStack icon, Component title) {
        super(type, title, gui.createDrawableItemStack(icon), WIDTH, HEIGHT);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder,
            RefiningGroup group, IFocusGroup focuses) {
        var input = builder.addInputSlot(1, 1)
                .setStandardSlotBackground();
        for (Ingredient ingredient : group.inputs()) {
            input.addIngredients(ingredient);
        }
        builder.addOutputSlot(65, 1)
                .setOutputSlotBackground()
                .addItemStack(group.output());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder extras,
            RefiningGroup group, IFocusGroup focuses) {
        extras.addAnimatedRecipeArrow(ARROW_TICKS).setPosition(25, 1);
    }
}
//?}
