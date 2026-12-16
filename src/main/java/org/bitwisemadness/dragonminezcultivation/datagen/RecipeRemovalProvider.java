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

/**
 * Overrides the senzu bag and senzu bean recipes with a Forge condition
 * that can never match (canon A4.3 + A3.2; A42/A42.1 - the bag is simply
 * unobtainable, the bean recipe goes with it, and the seed recipes stay
 * loaded). A1.20.1 datapack can only OVERRIDE a
 * recipe id, never delete it, so each row below ships at DMZ's own id
 * carrying {@code "conditions": [{"type": "forge:false"}]}: Forge's
 * {@code RecipeManager} patch evaluates a recipe's top-level
 * {@code conditions} before deserializing it, so {@code false} keeps the
 * file present while the recipe never registers - the deterministic
 * 1.20.1 equivalent of removing it (there is no recipe-delete event on
 * Forge; the only other recipe event, {@code RecipesUpdatedEvent}, is
 * client-side and read-only).
 *
 * <p>An id DMZ no longer ships is a harmless no-op: nothing here reads
 * the upstream file, so an absent id can never fail the load (the
 * log-and-skip house rule by construction). Farming and drop sources
 * stay untouched, and bean-consuming recipes ({@code hermit_fern},
 * {@code vit_capsule}) are deliberately not in the list - A4.3 closes
 * senzu acquisition shortcuts, not recipes that spend beans.</p>
 */
public final class RecipeRemovalProvider implements DataProvider {

    /**
     * The jar sweep ({@code data/dragonminez/recipes/*senzu*}) plus the
     * one bean-producing recipe outside that glob - see class javadoc.
     */
    private static final List<String> REMOVED = List.of(
            "senzu_bean_bag",
            "senzu_bean_from_colors");

    private final PackOutput output;

    /**
     * @param output the datagen output folder
     */
    public RecipeRemovalProvider(PackOutput output) {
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
                    new RecipeRemovalProvider(event.getGenerator().getPackOutput()));
        }
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cachedOutput) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        for (String id : REMOVED) {
            writes.add(write(cachedOutput, id));
        }
        return CompletableFuture.allOf(writes.toArray(new CompletableFuture<?>[0]));
    }

    /**
     * One override row: condition first (Forge checks it before any
     * parsing), then a valid inert body so every reader that ignores
     * conditions still sees well-formed recipe JSON.
     *
     * @param cachedOutput the datagen write channel
     * @param id the DMZ recipe path to shadow under {@code dragonminez}
     * @return the write future
     */
    private CompletableFuture<?> write(CachedOutput cachedOutput, String id) {
        JsonObject json = new JsonObject();
        JsonArray conditions = new JsonArray();
        JsonObject never = new JsonObject();
        never.addProperty("type", "forge:false");
        conditions.add(never);
        json.add("conditions", conditions);
        json.addProperty("type", "minecraft:crafting_shapeless");
        json.add("ingredients", new JsonArray());
        JsonObject result = new JsonObject();
        result.addProperty("item", "minecraft:air");
        json.add("result", result);
        Path path = output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("dragonminez/recipes/" + id + ".json");
        return DataProvider.saveStable(cachedOutput, json, path);
    }

    @Override
    public String getName() {
        return "senzu recipe removals";
    }
}
//?}
