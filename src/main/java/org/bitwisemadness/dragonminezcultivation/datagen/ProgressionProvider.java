//? if forge {
package org.bitwisemadness.dragonminezcultivation.datagen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraftforge.data.event.GatherDataEvent;
import org.bitwisemadness.dragonminezcultivation.progression.EntryProgress;
import org.bitwisemadness.dragonminezcultivation.progression.ProgressionTables;

/**
 * Writes the progression kind files (skills / techniques / forms) to
 * {@code src/generated/resources} - the shipped default row plus an empty
 * entry map packs fill per decision 9. Same runData / drift-gate flow as
 * the realm ladders.
 */
public final class ProgressionProvider implements DataProvider {

    private final PackOutput output;

    public ProgressionProvider(PackOutput output) {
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
                    new ProgressionProvider(event.getGenerator().getPackOutput()));
        }
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cachedOutput) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        for (String kind : ProgressionTables.kinds()) {
            JsonObject root = new JsonObject();
            root.add("default", encode(ProgressionTables.defaultEntry()));
            root.add("entries", new JsonObject());
            Path path = output.getOutputFolder(PackOutput.Target.DATA_PACK)
                    .resolve("dragonminez_cultivation/progression/" + kind + ".json");
            writes.add(write(cachedOutput, root, path));
        }
        return CompletableFuture.allOf(writes.toArray(new CompletableFuture<?>[0]));
    }

    private static JsonElement encode(EntryProgress entry) {
        return EntryProgress.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, entry)
                .getOrThrow(false, message -> {
                    throw new IllegalStateException(message);
                });
    }

    private static CompletableFuture<?> write(CachedOutput cachedOutput,
                                              JsonElement json, Path path) {
        return DataProvider.saveStable(cachedOutput, json, path);
    }

    @Override
    public String getName() {
        return "progression modifiers";
    }
}
//?}
