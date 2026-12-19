//? if forge {
package org.bitwisemadness.dragonminezcultivation.recipe;

import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import org.bitwisemadness.dragonminezcultivation.registry.Recipes;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSources;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritRoll;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritStamps;

/**
 * The A81 machine refining recipe - OUR type, OUR serializer, OUR JEI
 * categories (owner ruling: stop riding vanilla's smelting/blasting/
 * smoking types and their furnace-icon categories). One recipe family
 * serves the three alchemy machines: {@link #TYPE} for the alchemy
 * furnace, {@link #TYPE_BLASTING} for the blast furnace,
 * {@link #TYPE_SMOKING} for the smoker - each BE looks its type up
 * through the furnace block entity's own {@code recipeType}, so a VANILLA
 * furnace can no longer refine our herbs (its SMELTING lookup never
 * sees these rows - a gating win that falls out of owning the type).
 *
 * <p>The class extends the vanilla {@link AbstractCookingRecipe} only
 * because {@code AbstractFurnaceBlockEntity} hard-bounds its recipe type
 * to that hierarchy (javap-cited: serverTick checkcasts
 * AbstractCookingRecipe) - the type, serializer, JSON shape and JEI
 * presentation are entirely ours; the cook loop stays the furnace
 * block entity's.</p>
 *
 * <p>{@link #assemble} copies the input's refinement stamps (canon A62
 * "keeping their realm") - the same key set the crafting-table
 * {@link RefineRecipe} transfers (grade retired by A97), so herb-to-essence
 * reads identically on both paths. Canon A98 made this the ONLY
 * furnace-side transfer:
 * the type-locked lookup above means every row our machines can cook is
 * this class, so the A67 burn/canBurn stamping redirects retired into
 * the recipe and the stamping mixin keeps just its merge guard.</p>
 */
public class RefiningRecipe extends AbstractCookingRecipe {

    /** The datapack serializer paths - one per machine family. */
    public static final String REFINING_PATH = "refining";
    public static final String REFINING_BLASTING_PATH = "refining_blasting";
    public static final String REFINING_SMOKING_PATH = "refining_smoking";

    /** The vanilla-side recipe types the three machines look up. */
    public static final RecipeType<RefiningRecipe> TYPE =
            machineType(REFINING_PATH);
    public static final RecipeType<RefiningRecipe> TYPE_BLASTING =
            machineType(REFINING_BLASTING_PATH);
    public static final RecipeType<RefiningRecipe> TYPE_SMOKING =
            machineType(REFINING_SMOKING_PATH);

    /**
     * The stamps refinement transfers (canon A62): realm and
     * source species plus the shared source-stamp and energy pair the
     * shipped crafting-table refine row carries - no grade (A97
     * retired it from these families) and deliberately NOT
     * {@code bloodline_class} (RefineRecipe's cited A25 rule: a
     * "Divine Liquid Essence" would contradict A62's generic name).
     */
    private static final String[] TRANSFER_KEYS = {
        SpiritStamps.REALM_STAGE,
        SpiritStamps.SOURCE_SPECIES,
        SpiritSources.STAMP,
        SpiritStamps.ENERGY_AMOUNT,
        SpiritStamps.ENERGY_DENSITY
    };

    private final RecipeType<?> type;

    /**
     * @param type the machine's recipe type
     * @param id the datapack recipe id
     * @param group the recipe group (unused by the machines)
     * @param category the recipe-book category (our rows never join the
     *     vanilla book; vanilla's own category plumbing requires one)
     * @param ingredient the single accepted input
     * @param result the un-stamped output template
     * @param experience the vanilla-style experience flag
     * @param cookingTime the cook time in ticks
     */
    public RefiningRecipe(RecipeType<?> type, ResourceLocation id,
            String group, CookingBookCategory category,
            Ingredient ingredient, ItemStack result, float experience,
            int cookingTime) {
        super(type, id, group, category, ingredient, result, experience,
                cookingTime);
        this.type = type;
    }

    /**
     * The stamped output: the input's refinement keys land on the fresh
     * result copy vanilla's assemble returns.
     *
     * @param container the machine's slot container (slot 0 = input)
     * @param registryAccess the registry access (unused)
     * @return the output carrying the input's stamps
     */
    @Override
    public ItemStack assemble(Container container, RegistryAccess registryAccess) {
        ItemStack output = super.assemble(container, registryAccess);
        ItemStack input = container.getItem(0);
        if (input.isEmpty()) {
            return output;
        }
        CompoundTag in = input.getTag();
        if (in == null) {
            return output;
        }
        CompoundTag out = output.getOrCreateTag();
        for (String key : TRANSFER_KEYS) {
            if (in.contains(key)) {
                out.put(key, in.get(key).copy());
            }
        }
        // A103.1: the refined families live in the mortal band -
        // a legacy divine-stamped input refines to realm 9.
        if (out.contains(SpiritStamps.REALM_STAGE)) {
            out.putInt(SpiritStamps.REALM_STAGE, Math.min(
                    out.getInt(SpiritStamps.REALM_STAGE),
                    SpiritRoll.MAX_REALM));
        }
        return output;
    }

    @Override
    public RecipeType<?> getType() {
        return type;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        if (type == TYPE_BLASTING) {
            return Recipes.REFINING_BLASTING.get();
        }
        if (type == TYPE_SMOKING) {
            return Recipes.REFINING_SMOKING.get();
        }
        return Recipes.REFINING.get();
    }

    /**
     * One anonymous recipe type per machine family - vanilla filters
     * recipes by type identity (the same way its special crafting
     * recipes answer RecipeType.CRAFTING while their datapack
     * {@code type} names a serializer), so no RECIPE_TYPE registry entry
     * is needed.
     *
     * @param path the datapack serializer path (also the type's toString)
     * @return the type constant
     */
    private static RecipeType<RefiningRecipe> machineType(String path) {
        String name = "dragonminez_cultivation:" + path;
        return new RecipeType<>() {
            @Override
            public String toString() {
                return name;
            }
        };
    }
}
//?}
