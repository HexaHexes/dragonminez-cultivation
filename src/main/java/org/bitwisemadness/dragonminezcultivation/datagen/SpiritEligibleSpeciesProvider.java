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
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritEligibility;

/**
 * Writes the default eligible-species list (issue #2's A51 flag) to
 * {@code src/generated/resources}: every crop species ships as the
 * {@code spirit/eligible_species.json} default, so packs edit the
 * datapack row instead of the code enumeration behind the wild scatter.
 */
public final class SpiritEligibleSpeciesProvider implements DataProvider {

    private final PackOutput output;

    public SpiritEligibleSpeciesProvider(PackOutput output) {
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
                    new SpiritEligibleSpeciesProvider(event.getGenerator()
                            .getPackOutput()));
        }
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cachedOutput) {
        JsonObject file = new JsonObject();
        JsonArray species = new JsonArray();
        for (SpiritSpecies.Entry entry : SpiritSpecies.crops()) {
            species.add(entry.id());
        }
        file.add("species", species);
        Path path = output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve(DragonMineZCultivation.MOD_ID + "/spirit/"
                        + SpiritEligibility.FILE_PATH + ".json");
        return DataProvider.saveStable(cachedOutput, file, path);
    }

    @Override
    public String getName() {
        return "spirit eligible species";
    }
}
//?}
