//? if forge {
package org.bitwisemadness.dragonminezcultivation.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraftforge.data.event.GatherDataEvent;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.recipe.RefineRecipe;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;

/**
 * Ships the default refine recipes (canon A62 + A62.1): eight
 * herb -&gt; liquid essence rows, one per textured crop, plus the
 * spirit ore -&gt; spirit ingot row (canon A63 - same mechanism, the
 * copy carries the stamps and the {@code source} verbatim).
 *
 * <p>All rows use our {@code dragonminez_cultivation:refine}
 * serializer: vanilla crafting cannot copy NBT, so the 1:1 shapeless
 * row carries our serializer instead of
 * {@code minecraft:crafting_shapeless} and the stamp transfer lives in
 * the code. The ingredient lists name the eight crops EXPLICITLY -
 * senzu beans and the senzu spirit crops are absent by construction
 * (canon A62.1: "Senzu Beans do not refine and are used directly") -
 * and every row is a datapack file a pack can edit or remove.</p>
 *
 * <p>Writes to {@code src/generated/resources} like every other
 * provider, so CI's drift gate pins these rows to the species table.
 * House pattern: raw {@link DataProvider} JSON, same as
 * {@link RecipeRemovalProvider}.</p>
 */
public final class RefineRecipeProvider implements DataProvider {

    private final PackOutput output;

    /**
     * @param output the datagen output folder
     */
    public RefineRecipeProvider(PackOutput output) {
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
                    new RefineRecipeProvider(event.getGenerator().getPackOutput()));
        }
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cachedOutput) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        for (SpiritSpecies.Entry crop : SpiritSpecies.ESSENCE_CROPS) {
            writes.add(write(cachedOutput, "liquid_essence_" + crop.id(),
                    DragonMineZCultivation.MOD_ID + ":"
                            + SpiritSpecies.spiritPath(crop.id()),
                    DragonMineZCultivation.MOD_ID + ":liquid_essence"));
        }
        writes.add(write(cachedOutput, "spirit_ingot_from_spirit_ore",
                DragonMineZCultivation.MOD_ID + ":spirit_ore",
                DragonMineZCultivation.MOD_ID + ":spirit_ingot"));
        return CompletableFuture.allOf(writes.toArray(new CompletableFuture<?>[0]));
    }

    /**
     * One 1:1 refine row.
     *
     * @param cachedOutput the datagen write channel
     * @param recipeId the recipe path under our namespace
     * @param input the single ingredient item id
     * @param result the single output item id
     * @return the write future
     */
    private CompletableFuture<?> write(CachedOutput cachedOutput, String recipeId,
                                       String input, String result) {
        JsonObject json = new JsonObject();
        json.addProperty("type", DragonMineZCultivation.MOD_ID + ":"
                + RefineRecipe.SERIALIZER_PATH);
        JsonArray ingredients = new JsonArray();
        JsonObject only = new JsonObject();
        only.addProperty("item", input);
        ingredients.add(only);
        json.add("ingredients", ingredients);
        JsonObject output = new JsonObject();
        output.addProperty("item", result);
        json.add("result", output);
        Path path = output().resolve(recipeId + ".json");
        return DataProvider.saveStable(cachedOutput, json, path);
    }

    private Path output() {
        return this.output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("dragonminez_cultivation/recipes");
    }

    @Override
    public String getName() {
        return "liquid essence refine recipes";
    }
}
//?}
