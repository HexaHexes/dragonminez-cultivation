//? if forge {
package org.bitwisemadness.dragonminezcultivation.datagen;

import com.google.gson.JsonElement;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraftforge.data.event.GatherDataEvent;
import org.bitwisemadness.dragonminezcultivation.trickle.MinigameRow;
import org.bitwisemadness.dragonminezcultivation.trickle.MinigameTables;
import org.bitwisemadness.dragonminezcultivation.trickle.TrickleRow;
import org.bitwisemadness.dragonminezcultivation.trickle.TrickleTables;

/**
 * Writes the world-trickle table to {@code src/generated/resources} -
 * the datagen half of decision 9 (Java rows here, packs override the
 * JSON): the activity rows and the training-minigame rows alike.
 * Runs through {@code ./gradlew runData}; CI's drift gate fails when
 * the committed output is stale.
 */
public final class TrickleProvider implements DataProvider {

    private final PackOutput output;

    public TrickleProvider(PackOutput output) {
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
                    new TrickleProvider(event.getGenerator().getPackOutput()));
        }
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cachedOutput) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        for (TrickleRow row : TrickleTables.rows()) {
            Path path = output.getOutputFolder(PackOutput.Target.DATA_PACK)
                    .resolve("dragonminez_cultivation/trickle/"
                            + row.source() + ".json");
            writes.add(DataProvider.saveStable(cachedOutput, encode(row), path));
        }
        for (MinigameRow row : MinigameTables.rows()) {
            Path path = output.getOutputFolder(PackOutput.Target.DATA_PACK)
                    .resolve("dragonminez_cultivation/trickle/"
                            + row.source() + ".json");
            writes.add(DataProvider.saveStable(cachedOutput, encode(row), path));
        }
        return CompletableFuture.allOf(writes.toArray(new CompletableFuture<?>[0]));
    }

    private static JsonElement encode(TrickleRow row) {
        return TrickleRow.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE,
                        row)
                .getOrThrow(false, message -> {
                    throw new IllegalStateException(message);
                });
    }

    private static JsonElement encode(MinigameRow row) {
        return MinigameRow.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE,
                        row)
                .getOrThrow(false, message -> {
                    throw new IllegalStateException(message);
                });
    }

    @Override
    public String getName() {
        return "trickle sources";
    }
}
//?}
