//? if forge {
package org.bitwisemadness.dragonminezcultivation.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * The wire half of {@code RefiningRecipeSerializer} - the recipe's
 * network read/write lives in the network package because that is
 * where the shared SpotBugs exclusion covers FriendlyByteBuf's fluent
 * writes (config/spotbugs-exclude.xml rule 4: the receiver-based
 * side-effect analysis reads them as pure; the file's scope rule keeps
 * wire code in wire packages instead of widening the filter).
 */
public final class RefiningRecipeWire {

    private RefiningRecipeWire() {
    }

    /**
     * The decoded row - everything the serializer's constructor takes.
     *
     * @param group the recipe group
     * @param ingredient the single input
     * @param result the output template
     * @param experience the experience flag
     * @param cookingTime the cook time in ticks
     * @param category the recipe-book category
     */
    public record Decoded(String group, Ingredient ingredient,
            ItemStack result, float experience, int cookingTime,
            CookingBookCategory category) {
    }

    /**
     * @param buffer the packet buffer
     * @return the decoded row, in the same order {@link #write} emits
     */
    public static Decoded read(FriendlyByteBuf buffer) {
        String group = buffer.readUtf();
        Ingredient ingredient = Ingredient.fromNetwork(buffer);
        ItemStack result = buffer.readItem();
        float experience = buffer.readFloat();
        int cookingTime = buffer.readVarInt();
        CookingBookCategory category =
                buffer.readEnum(CookingBookCategory.class);
        return new Decoded(group, ingredient, result, experience,
                cookingTime, category);
    }

    /**
     * @param buffer the packet buffer
     * @param group the recipe group
     * @param ingredient the single input
     * @param result the output template
     * @param experience the experience flag
     * @param cookingTime the cook time in ticks
     * @param category the recipe-book category
     */
    public static void write(FriendlyByteBuf buffer, String group,
            Ingredient ingredient, ItemStack result, float experience,
            int cookingTime, CookingBookCategory category) {
        buffer.writeUtf(group);
        ingredient.toNetwork(buffer);
        buffer.writeItem(result);
        buffer.writeFloat(experience);
        buffer.writeVarInt(cookingTime);
        buffer.writeEnum(category);
    }
}
//?}
