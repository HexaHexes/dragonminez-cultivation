//? if forge {
package org.bitwisemadness.dragonminezcultivation.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraftforge.data.event.GatherDataEvent;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;

/**
 * Writes the spirit-herb item tag (canon A20.1) to
 * {@code src/generated/resources} - the Materials pouch's herb filter
 * reads {@code #dragonminez_cultivation:spirit_herbs} at insert time, so
 * packs extend the herb set through the datapack instead of code. The
 * values derive from {@link SpiritSpecies}, the same table the herb
 * items register from, so a new species lands in the tag with no edit
 * here.
 */
public final class SpiritHerbTagProvider implements DataProvider {

    /** The tag path the filter reads ({@code #dragonminez_cultivation:spirit_herbs}). */
    public static final String TAG_PATH = "spirit_herbs";

    private final PackOutput output;

    public SpiritHerbTagProvider(PackOutput output) {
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
                    new SpiritHerbTagProvider(event.getGenerator().getPackOutput()));
        }
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cachedOutput) {
        JsonObject tag = new JsonObject();
        tag.addProperty("replace", false);
        JsonArray values = new JsonArray();
        for (SpiritSpecies.Entry entry : SpiritSpecies.ALL) {
            values.add(DragonMineZCultivation.MOD_ID + ":"
                    + SpiritSpecies.spiritPath(entry.id()));
        }
        tag.add("values", values);
        Path path = output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("dragonminez_cultivation/tags/items/" + TAG_PATH + ".json");
        return DataProvider.saveStable(cachedOutput, tag, path);
    }

    @Override
    public String getName() {
        return "spirit herb tag";
    }
}
//?}
