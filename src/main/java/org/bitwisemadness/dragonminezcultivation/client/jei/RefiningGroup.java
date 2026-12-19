//? if forge {
package org.bitwisemadness.dragonminezcultivation.client.jei;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.recipe.RefiningRecipe;

/**
 * One collapsed machine row (canon A96-2): every refining row of a
 * machine that shares its OUTPUT, cooking time and experience
 * collapses into a single display whose input slot carries all of the
 * source ingredients - the owner's "one row per metal" ruling, whose
 * motivating case is the spirit-copper ladder (stone / deepslate /
 * namek variants all refining to the same ingot). Rows that differ in
 * cook time or experience stay separate (they are genuinely different
 * recipes, and a datapack edit must remain visible in JEI).
 *
 * <p>JEI shows a multi-ingredient slot as a cycling stack, so one row
 * still reveals every source on hover; the plugin feeds the groups per
 * machine type, so nothing crosses categories.</p>
 */
final class RefiningGroup {

    private final List<Ingredient> inputs;
    private final ItemStack output;

    /**
     * @param inputs the source ingredients seen so far (kept mutable
     *     while {@link #collide} folds the remaining rows in)
     * @param output the result template (copied - JEI keeps the list)
     */
    RefiningGroup(List<Ingredient> inputs, ItemStack output) {
        this.inputs = new ArrayList<>(inputs);
        this.output = output.copy();
    }

    /**
     * Collapses a machine's rows by (output, cook time, experience).
     *
     * @param recipes every row of ONE machine type
     * @return one group per distinct result+stats, inputs merged
     */
    static List<RefiningGroup> collide(
            List<? extends RefiningRecipe> recipes) {
        Map<String, RefiningGroup> groups = new LinkedHashMap<>();
        for (RefiningRecipe recipe : recipes) {
            ItemStack result = recipe.getResultItem(RegistryAccess.EMPTY);
            ResourceLocation item = ForgeRegistries.ITEMS.getKey(
                    result.getItem());
            String key = item + "@" + result.getCount() + "@"
                    + recipe.getCookingTime() + "@"
                    + recipe.getExperience();
            RefiningGroup existing = groups.get(key);
            if (existing == null) {
                groups.put(key, new RefiningGroup(
                        recipe.getIngredients(), result));
            } else {
                for (Ingredient ingredient : recipe.getIngredients()) {
                    if (!existing.contains(ingredient)) {
                        existing.addInput(ingredient);
                    }
                }
            }
        }
        return List.copyOf(groups.values());
    }

    /**
     * @return the merged source ingredients (JEI cycles them in the
     *     single input slot; copied so callers cannot mutate us)
     */
    List<Ingredient> inputs() {
        return List.copyOf(inputs);
    }

    /**
     * @return the un-stamped output template
     */
    ItemStack output() {
        return output.copy();
    }

    /**
     * @param ingredient an additional source to fold into this row
     */
    private void addInput(Ingredient ingredient) {
        inputs.add(ingredient);
    }

    /**
     * @param ingredient a source already present
     * @return true when the group already shows it
     */
    private boolean contains(Ingredient ingredient) {
        return inputs.contains(ingredient);
    }
}
//?}
