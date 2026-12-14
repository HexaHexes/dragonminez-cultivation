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
import org.bitwisemadness.dragonminezcultivation.alchemy.AlchemyFamily;
import org.bitwisemadness.dragonminezcultivation.alchemy.AlchemyTables;

/**
 * Writes the alchemy family ladders to {@code src/generated/resources} -
 * the datagen half of decision 9 (Java tables here, packs override the
 * JSON). Runs through {@code ./gradlew runData}; CI's drift gate fails
 * when the committed output is stale.
 */
public final class AlchemyProvider implements DataProvider {

    private final PackOutput output;

    public AlchemyProvider(PackOutput output) {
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
                    new AlchemyProvider(event.getGenerator().getPackOutput()));
        }
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cachedOutput) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        for (AlchemyFamily family : AlchemyTables.families()) {
            Path path = output.getOutputFolder(PackOutput.Target.DATA_PACK)
                    .resolve("dragonminez_cultivation/alchemy/" + family.id() + ".json");
            writes.add(DataProvider.saveStable(cachedOutput, encode(family), path));
        }
        return CompletableFuture.allOf(writes.toArray(new CompletableFuture<?>[0]));
    }

    private static JsonElement encode(AlchemyFamily family) {
        return AlchemyFamily.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE,
                        family)
                .getOrThrow(false, message -> {
                    throw new IllegalStateException(message);
                });
    }

    @Override
    public String getName() {
        return "alchemy families";
    }
}
//?}
