//? if forge {
package org.bitwisemadness.dragonminezcultivation.datagen;

import com.google.gson.JsonArray;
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
import org.bitwisemadness.dragonminezcultivation.realm.RealmPalette;
import org.bitwisemadness.dragonminezcultivation.realm.RealmPaletteTables;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * Writes the colour palettes to {@code src/generated/resources} - the
 * datagen half of canon A112 (the {@link RealmPaletteTables} built-ins
 * here, packs override the JSON). Runs through {@code ./gradlew
 * runData} beside {@code RealmLadderProvider}; CI's drift gate fails
 * when the committed output is stale.
 */
public final class RealmPaletteProvider implements DataProvider {

    private final PackOutput output;

    public RealmPaletteProvider(PackOutput output) {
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
                    new RealmPaletteProvider(event.getGenerator().getPackOutput()));
        }
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cachedOutput) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        for (Track track : Track.values()) {
            RealmPalette palette = RealmPaletteTables.palette(track);
            Path path = output.getOutputFolder(PackOutput.Target.DATA_PACK)
                    .resolve("dragonminez_cultivation/colors/" + track.id() + ".json");
            writes.add(DataProvider.saveStable(cachedOutput, encode(palette), path));
        }
        return CompletableFuture.allOf(writes.toArray(new CompletableFuture<?>[0]));
    }

    private static JsonElement encode(RealmPalette palette) {
        JsonObject root = new JsonObject();
        root.add("realms", colorArray(palette.realmColors()));
        root.add("grades", colorArray(palette.gradeColors()));
        root.addProperty("floor", palette.floor());
        root.addProperty("huePush", palette.huePush());
        return root;
    }

    private static JsonArray colorArray(List<Integer> colors) {
        JsonArray array = new JsonArray();
        for (int color : colors) {
            array.add(RealmPalette.formatColor(color));
        }
        return array;
    }

    @Override
    public String getName() {
        return "color palettes";
    }
}
//?}
