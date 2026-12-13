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
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadder;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadderTables;
import org.bitwisemadness.dragonminezcultivation.realm.Tier;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * Writes the realm ladders to {@code src/generated/resources} - the
 * datagen half of decision 9 (Java tables here, packs override the JSON).
 * Runs through {@code ./gradlew runData}; CI's drift gate fails when the
 * committed output is stale.
 */
public final class RealmLadderProvider implements DataProvider {

    private final PackOutput output;

    public RealmLadderProvider(PackOutput output) {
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
                    new RealmLadderProvider(event.getGenerator().getPackOutput()));
        }
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cachedOutput) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        for (Track track : Track.values()) {
            RealmLadder ladder = RealmLadderTables.ladder(track);
            Path path = output.getOutputFolder(PackOutput.Target.DATA_PACK)
                    .resolve("dragonminez_cultivation/realms/" + track.id() + ".json");
            writes.add(DataProvider.saveStable(cachedOutput, encode(ladder.tiers()), path));
        }
        return CompletableFuture.allOf(writes.toArray(new CompletableFuture<?>[0]));
    }

    private static JsonElement encode(List<Tier> tiers) {
        return Tier.CODEC.listOf().fieldOf("tiers").codec()
                .encodeStart(com.mojang.serialization.JsonOps.INSTANCE, tiers)
                .getOrThrow(false, message -> {
                    throw new IllegalStateException(message);
                });
    }

    @Override
    public String getName() {
        return "realm ladders";
    }
}
//?}
