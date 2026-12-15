//? if forge {
package org.bitwisemadness.dragonminezcultivation.datagen;

import com.google.gson.JsonElement;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraftforge.data.event.GatherDataEvent;
import org.bitwisemadness.dragonminezcultivation.fengshui.FengShuiCodec;
import org.bitwisemadness.dragonminezcultivation.fengshui.FengShuiTables;

/**
 * Writes the feng-shui tables to {@code src/generated/resources} -
 * the datagen half of decision 9 (Java rows here, packs override the
 * JSON). Runs through {@code ./gradlew runData}; CI's drift gate
 * fails when the committed output is stale.
 */
public final class FengShuiProvider implements DataProvider {

    private final PackOutput output;

    public FengShuiProvider(PackOutput output) {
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
                    new FengShuiProvider(event.getGenerator().getPackOutput()));
        }
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cachedOutput) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        writes.add(write(cachedOutput, "elements",
                FengShuiCodec.ELEMENTS.encodeStart(JsonOps.INSTANCE,
                        FengShuiTables.elements())));
        writes.add(write(cachedOutput, "site",
                FengShuiCodec.TERMS.encodeStart(JsonOps.INSTANCE,
                        FengShuiTables.site())));
        return CompletableFuture.allOf(writes.toArray(new CompletableFuture<?>[0]));
    }

    /**
     * @param cachedOutput the datagen write channel
     * @param name the file name inside {@code fengshui/}
     * @param encoded the row's JSON encoding result
     * @return the write future
     */
    private CompletableFuture<?> write(CachedOutput cachedOutput, String name,
                                       DataResult<JsonElement> encoded) {
        JsonElement json = encoded.getOrThrow(false, message -> {
            throw new IllegalStateException(message);
        });
        Path path = output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("dragonminez_cultivation/fengshui/" + name + ".json");
        return DataProvider.saveStable(cachedOutput, json, path);
    }

    @Override
    public String getName() {
        return "fengshui site tables";
    }
}
//?}
