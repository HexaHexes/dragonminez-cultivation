//? if forge {
package org.bitwisemadness.dragonminezcultivation.recipe;

import com.google.gson.JsonObject;
import java.util.Locale;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.network.RefiningRecipeWire;

/**
 * The serializer behind {@link RefiningRecipe} - one INSTANCE per
 * machine family (the type it serves is bound at construction, since
 * the datapack {@code type} names the serializer while the recipe's own
 * {@code getType()} must answer the machine's lookup type). JSON shape:
 *
 * <pre>
 * {
 *   "type": "dragonminez_cultivation:refining",
 *   "ingredient": { "item": "dragonminez_cultivation:spirit_zenkai_lotus" },
 *   "result": "dragonminez_cultivation:liquid_essence",
 *   "experience": 0.1,
 *   "cookingtime": 200
 * }
 * </pre>
 *
 * The same shape vanilla cooking recipes use (single ingredient object,
 * string-or-object result, the two numeric flags), so pack authors read
 * familiar rows; only the {@code type} line is ours. Datapack rows stay
 * the mechanism: packs can edit or remove every machine row with no
 * code (A62's datapack-shaped default). The packet half delegates to
 * {@link RefiningRecipeWire} (network package, house wire-code rule).
 */
public class RefiningRecipeSerializer
        implements RecipeSerializer<RefiningRecipe> {

    private final RecipeType<RefiningRecipe> type;

    /**
     * @param type the machine family's recipe type this instance serves
     */
    public RefiningRecipeSerializer(RecipeType<RefiningRecipe> type) {
        this.type = type;
    }

    @Override
    public RefiningRecipe fromJson(ResourceLocation id, JsonObject json) {
        Ingredient ingredient = Ingredient.fromJson(json.get("ingredient"));
        ItemStack stack = resultFrom(json);
        if (stack.isEmpty()) {
            throw new IllegalArgumentException("refining recipe " + id
                    + " resolves to an empty result");
        }
        String group = json.has("group")
                ? json.get("group").getAsString() : "";
        float experience = json.has("experience")
                ? json.get("experience").getAsFloat() : 0.0F;
        int cookingTime = json.has("cookingtime")
                ? json.get("cookingtime").getAsInt() : 200;
        return new RefiningRecipe(type, id, group, categoryOf(json),
                ingredient, stack, experience, cookingTime);
    }

    @Override
    public RefiningRecipe fromNetwork(ResourceLocation id,
            FriendlyByteBuf buffer) {
        RefiningRecipeWire.Decoded decoded = RefiningRecipeWire.read(buffer);
        return new RefiningRecipe(type, id, decoded.group(),
                decoded.category(), decoded.ingredient(), decoded.result(),
                decoded.experience(), decoded.cookingTime());
    }

    @Override
    public void toNetwork(FriendlyByteBuf buffer, RefiningRecipe recipe) {
        RefiningRecipeWire.write(buffer, recipe.getGroup(),
                recipe.getIngredients().get(0),
                recipe.getResultItem(RegistryAccess.EMPTY),
                recipe.getExperience(), recipe.getCookingTime(),
                recipe.category());
    }

    /**
     * The result accepts vanilla's string form and the object form; an
     * unknown id reads as an empty stack, which the caller turns into a
     * datapack error.
     *
     * @param json the recipe JSON
     * @return the result stack
     */
    private static ItemStack resultFrom(JsonObject json) {
        if (json.get("result").isJsonPrimitive()) {
            Item item = ForgeRegistries.ITEMS.getValue(
                    new ResourceLocation(json.get("result").getAsString()));
            return item == null ? ItemStack.EMPTY : new ItemStack(item);
        }
        return ShapedRecipe.itemStackFromJson(json.getAsJsonObject("result"));
    }

    /**
     * @param json the recipe JSON
     * @return the optional recipe-book category, MISC when absent (our
     *     rows never join the vanilla book; the field exists because
     *     vanilla's cooking base carries one)
     */
    private static CookingBookCategory categoryOf(JsonObject json) {
        if (!json.has("category")) {
            return CookingBookCategory.MISC;
        }
        return CookingBookCategory.valueOf(
                json.get("category").getAsString().toUpperCase(Locale.ROOT));
    }
}
//?}
