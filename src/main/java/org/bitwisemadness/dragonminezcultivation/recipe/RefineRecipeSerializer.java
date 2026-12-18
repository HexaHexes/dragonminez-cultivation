//? if forge {
package org.bitwisemadness.dragonminezcultivation.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;

/**
 * The serializer behind {@link RefineRecipe} - datapack JSON in,
 * network sync out, so a pack can ship, edit or remove refine rows
 * (canon A62's datapack-shaped default). The JSON shape mirrors the
 * vanilla shapeless recipe so it reads as familiar as possible:
 *
 * <pre>
 * {
 *   "type": "dragonminez_cultivation:refine",
 *   "ingredients": [ { "item": "dragonminez_cultivation:spirit_zenkai_lotus" } ],
 *   "result": { "item": "dragonminez_cultivation:liquid_essence" }
 * }
 * </pre>
 *
 * Exactly ONE ingredient: the recipe is 1:1 by contract (a second
 * ingredient would read as a multi-input recipe the match never
 * accepts), so a pack wanting a different input edits the row.
 */
public class RefineRecipeSerializer implements RecipeSerializer<RefineRecipe> {

    @Override
    public RefineRecipe fromJson(ResourceLocation id, JsonObject json) {
        JsonArray ingredients = json.getAsJsonArray("ingredients");
        if (ingredients == null || ingredients.size() != 1) {
            throw new IllegalArgumentException("refine recipe " + id
                    + " needs exactly one ingredient (1:1 refining), got "
                    + (ingredients == null ? "none" : ingredients.size()));
        }
        JsonElement only = ingredients.get(0);
        Ingredient ingredient = Ingredient.fromJson(only);
        JsonObject result = json.getAsJsonObject("result");
        if (result == null) {
            throw new IllegalArgumentException("refine recipe " + id + " has no result");
        }
        ItemStack stack = ShapedRecipe.itemStackFromJson(result);
        if (stack.isEmpty()) {
            throw new IllegalArgumentException("refine recipe " + id
                    + " resolves to an empty result");
        }
        return new RefineRecipe(id, ingredient, stack);
    }

    @Override
    public RefineRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
        Ingredient ingredient = Ingredient.fromNetwork(buffer);
        ItemStack result = buffer.readItem();
        return new RefineRecipe(id, ingredient, result);
    }

    @Override
    public void toNetwork(FriendlyByteBuf buffer, RefineRecipe recipe) {
        recipe.ingredient().toNetwork(buffer);
        buffer.writeItem(recipe.resultTemplate());
    }

    /**
     * @return the datapack type id ({@code dragonminez_cultivation:refine})
     */
    public static ResourceLocation typeId() {
        return new ResourceLocation(DragonMineZCultivation.MOD_ID,
                RefineRecipe.SERIALIZER_PATH);
    }
}
//?}
