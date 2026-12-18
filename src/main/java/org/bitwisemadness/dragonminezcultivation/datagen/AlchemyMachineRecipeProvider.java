//? if forge {
package org.bitwisemadness.dragonminezcultivation.datagen;

import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.alchemy.AlchemyPaths;
import org.bitwisemadness.dragonminezcultivation.recipe.RefiningRecipe;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;

/**
 * The A67/A81 refining recipes (canon A62/A63/A67 + the A81 ruling to
 * own the mechanics): every non-senzu spirit herb refines into liquid
 * essence in the alchemy furnace and on the smoker's faster type, and
 * spirit ore refines into spirit ingot in the blast furnace - all under
 * OUR recipe types ({@code dragonminez_cultivation:refining},
 * {@code refining_smoking}, {@code refining_blasting}) so vanilla
 * furnaces can never run our rows and JEI shows our own categories
 * with our own machine icons (stock cook times kept: 200t smelting,
 * 100t blasting and smoking; FLAG XP defaults: 0.1 herbs, 0.7 ore in
 * vanilla-metal style).
 *
 * <p>Every recipe is conditional on its RESULT item existing, and both
 * result families are string-id constants of the parallel
 * feature/liquid-essence branch (A64's pattern): on a branch without
 * them the provider emits NOTHING, so {@code runData} drift stays 0,
 * and on the merged branch the same code emits the full ladder with no
 * edit here (FLAG dependency). The stamping proof does not depend on
 * these recipes - the gametest suite ships its own test-only row.</p>
 */
public final class AlchemyMachineRecipeProvider implements DataProvider {

    /** Herb-to-essence experience per smelt (FLAG: owner knob). */
    private static final float HERB_EXPERIENCE = 0.1F;

    /** Spirit-ore blasting experience, vanilla-metal style (FLAG: knob). */
    private static final float ORE_EXPERIENCE = 0.7F;

    /** Stock cooking times (FLAG: kept vanilla - see the class doc). */
    private static final int SMELTING_TIME = 200;
    private static final int FAST_TIME = 100;

    private final PackOutput output;

    public AlchemyMachineRecipeProvider(PackOutput output) {
        this.output = output;
    }

    /**
     * Registers the provider on datagen runs (mod bus).
     *
     * @param event the gather-data event
     */
    public static void onGatherData(GatherDataEvent event) {
        if (event.includeServer()) {
            event.getGenerator().addProvider(event.includeServer(),
                    new AlchemyMachineRecipeProvider(
                            event.getGenerator().getPackOutput()));
        }
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cachedOutput) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        if (registered(AlchemyPaths.LIQUID_ESSENCE_ID)) {
            for (SpiritSpecies.Entry entry : SpiritSpecies.ALL) {
                String path = SpiritSpecies.spiritPath(entry.id());
                String input = DragonMineZCultivation.MOD_ID + ":" + path;
                if (AlchemyPaths.refinesHerb(
                        DragonMineZCultivation.MOD_ID, path)
                        && registered(input)) {
                    writes.add(recipe(cachedOutput, "furnace_" + entry.id(),
                            cooking(DragonMineZCultivation.MOD_ID + ":" + RefiningRecipe.REFINING_PATH, input,
                                    AlchemyPaths.LIQUID_ESSENCE_ID,
                                    HERB_EXPERIENCE, SMELTING_TIME)));
                    writes.add(recipe(cachedOutput, "smoker_" + entry.id(),
                            cooking(DragonMineZCultivation.MOD_ID + ":" + RefiningRecipe.REFINING_SMOKING_PATH, input,
                                    AlchemyPaths.LIQUID_ESSENCE_ID,
                                    HERB_EXPERIENCE, FAST_TIME)));
                }
            }
        }
        if (registered(AlchemyPaths.SPIRIT_ORE_ID)
                && registered(AlchemyPaths.SPIRIT_INGOT_ID)) {
            writes.add(recipe(cachedOutput, "blast_spirit_ore",
                    cooking(DragonMineZCultivation.MOD_ID + ":" + RefiningRecipe.REFINING_BLASTING_PATH,
                            AlchemyPaths.SPIRIT_ORE_ID,
                            AlchemyPaths.SPIRIT_INGOT_ID,
                            ORE_EXPERIENCE, FAST_TIME)));
        }
        return CompletableFuture.allOf(
                writes.toArray(new CompletableFuture<?>[0]));
    }

    /**
     * @param id a full {@code namespace:path} item id
     * @return true when the item exists in the item registry (the house
     *     presence check - gametest precedent; getValue is not a
     *     presence probe here)
     */
    private static boolean registered(String id) {
        return ForgeRegistries.ITEMS.containsKey(new ResourceLocation(id));
    }

    /**
     * @param type the vanilla cooking recipe type
     * @param input the ingredient item id
     * @param result the output item id
     * @param experience the vanilla-style experience flag
     * @param cookingtime the cooking time in ticks
     * @return the recipe JSON
     */
    private static JsonObject cooking(String type, String input,
            String result, float experience, int cookingtime) {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", type);
        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("item", input);
        recipe.add("ingredient", ingredient);
        recipe.addProperty("result", result);
        recipe.addProperty("experience", experience);
        recipe.addProperty("cookingtime", cookingtime);
        return recipe;
    }

    private CompletableFuture<?> recipe(CachedOutput cachedOutput,
            String name, JsonObject recipe) {
        Path path = output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("dragonminez_cultivation/recipes/alchemy/"
                        + name + ".json");
        return DataProvider.saveStable(cachedOutput, recipe, path);
    }

    @Override
    public String getName() {
        return "alchemy machine recipes";
    }
}
//?}
