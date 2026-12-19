//? if forge {
package org.bitwisemadness.dragonminezcultivation.recipe;

import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.level.Level;
import org.bitwisemadness.dragonminezcultivation.registry.Recipes;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSources;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritRoll;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritStamps;

/**
 * The NBT-transferring refine recipe (canon A62's hard part: vanilla
 * recipes cannot copy stack NBT, so "keeping realm and grade" needs a
 * custom serializer). One occupied input slot - a spirit herb, a spirit
 * ore - refines 1:1 into the shaped output, and {@link #assemble}
 * copies the input's stamps onto it.
 *
 * <p>The recipe answers {@link RecipeType#CRAFTING} from
 * {@link #getType()} while its own serializer carries the datapack
 * {@code type}: that is exactly how vanilla's own special crafting
 * recipes (banner copying, repair...) reach the crafting table -
 * {@code RecipeManager} filters by the recipe's TYPE, not by its
 * serializer - so a datapack can add, edit or remove these rows with no
 * code and they craft in a crafting table like any other shapeless row.
 * The crafting grid then consumes one input per craft (vanilla's
 * {@code ResultSlot.onTake} shrinks each occupied slot by one), so a
 * stacked input refines repeatedly.</p>
 *
 * <p>The transferred keys are the canon-named stamps (realm,
 * species/source) plus the shared energy pair - every key but
 * {@code bloodline_class}, which is deliberately NOT copied: canon A25
 * prefixes a stack's name from that stamp, and a "Divine Liquid
 * Essence" would contradict A62's single generic name (FLAG). The
 * {@code grade} key never copies either (A97: the refined families are
 * realm-only; a legacy grade-stamped input refines to a grade-less
 * output, absent rather than 0).</p>
 *
 * <p>Scope: exactly one occupied slot. Two herbs in the grid match
 * nothing (no ambiguous 2:1 reading), and a non-member input (a senzu
 * bean, cobblestone) matches nothing - A62.1's "senzu beans do not
 * refine" falls out of the per-crop ingredient list: the recipe rows
 * name the eight textured crops only.</p>
 */
public class RefineRecipe implements CraftingRecipe {

    /** The serializer's registry path - the datapack type is {@code dragonminez_cultivation:refine}. */
    public static final String SERIALIZER_PATH = "refine";

    /**
     * The stamp keys the refinement transfers: the realm the input
     * carried (A97: the grade key is retired from the refined families
     * and never copies), plus the species key that selects the art and
     * the energy pair the shared stamp vocabulary carries.
     */
    private static final String[] TRANSFER_KEYS = {
        SpiritStamps.REALM_STAGE,
        SpiritStamps.SOURCE_SPECIES,
        SpiritSources.STAMP,
        SpiritStamps.ENERGY_AMOUNT,
        SpiritStamps.ENERGY_DENSITY
    };

    private final ResourceLocation id;
    private final Ingredient ingredient;
    private final ItemStack result;

    /**
     * @param id the datapack recipe id
     * @param ingredient the single accepted input
     * @param result the un-stamped output template
     */
    public RefineRecipe(ResourceLocation id, Ingredient ingredient, ItemStack result) {
        this.id = id;
        this.ingredient = ingredient;
        this.result = result;
    }

    /**
     * Exactly one occupied slot carrying the ingredient - the 1:1
     * shape of both canon A62 (herb -&gt; essence) and A63 (ore -&gt;
     * ingot).
     *
     * @param container the crafting grid
     * @param level the level (unused)
     * @return whether this grid is one refinable input
     */
    @Override
    public boolean matches(CraftingContainer container, Level level) {
        ItemStack single = null;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (single != null) {
                return false;
            }
            single = stack;
        }
        return single != null && ingredient.test(single);
    }

    /**
     * The output with the input's stamps copied across (canon A62) -
     * every transferable key but {@code bloodline_class}, so the
     * display name stays the family's generic one.
     *
     * @param container the crafting grid holding the input
     * @param registryAccess the registry access (unused)
     * @return the stamped output
     */
    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess registryAccess) {
        ItemStack output = result.copy();
        CompoundTag inputTag = null;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (!stack.isEmpty()) {
                inputTag = stack.getTag();
                break;
            }
        }
        if (inputTag != null) {
            CompoundTag stamps = new CompoundTag();
            for (String key : TRANSFER_KEYS) {
                if (inputTag.contains(key)) {
                    stamps.put(key, inputTag.get(key));
                }
            }
            // A103.1: the refined families live in the mortal band -
            // a legacy divine-stamped input refines to realm 9.
            if (stamps.contains(SpiritStamps.REALM_STAGE)) {
                stamps.putInt(SpiritStamps.REALM_STAGE, Math.min(
                        stamps.getInt(SpiritStamps.REALM_STAGE),
                        SpiritRoll.MAX_REALM));
            }
            if (!stamps.isEmpty()) {
                output.setTag(stamps);
            }
        }
        return output;
    }

    /** The refine rows are grid-size agnostic; the match enforces 1:1. */
    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    /** The un-stamped template - the recipe book and previews show it. */
    @Override
    public ItemStack getResultItem(RegistryAccess registryAccess) {
        return result.copy();
    }

    /** The single input, for JEI-style readers and the recipe book. */
    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(ingredient);
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Recipes.REFINE.get();
    }

    /**
     * The crafting-table type (canon A62's mechanism note): the
     * datapack {@code type} names our serializer, the recipe TYPE is
     * vanilla's, which is what puts the row in front of a crafting
     * table at all.
     *
     * @return {@link RecipeType#CRAFTING}
     */
    @Override
    public RecipeType<?> getType() {
        return RecipeType.CRAFTING;
    }

    /**
     * The recipe-book category (Forge's {@code CraftingRecipe} contract):
     * a crafting-table recipe must categorize for the recipe book;
     * {@link CraftingBookCategory#MISC} fits a spirit-material
     * conversion (not building, redstone or equipment).
     *
     * @return the misc category
     */
    @Override
    public CraftingBookCategory category() {
        return CraftingBookCategory.MISC;
    }

    /**
     * @return the accepted input (the one ingredient)
     */
    public Ingredient ingredient() {
        return ingredient;
    }

    /**
     * @return the un-stamped output template
     */
    public ItemStack resultTemplate() {
        return result;
    }

    /**
     * @param stack any stack
     * @return the keys the refine recipe would copy off it (visible for tests)
     */
    public static List<String> transferKeys() {
        return List.of(TRANSFER_KEYS);
    }
}
//?}
