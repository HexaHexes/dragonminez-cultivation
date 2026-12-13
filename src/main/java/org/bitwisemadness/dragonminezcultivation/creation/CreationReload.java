//? if forge {
package org.bitwisemadness.dragonminezcultivation.creation;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.event.AddReloadListenerEvent;

/**
 * Loads {@code data/<ns>/creation/costs.json} on every datapack reload
 * and feeds {@link CreationCosts} (log-and-skip per file, decision 9).
 */
public final class CreationReload extends SimpleJsonResourceReloadListener {

    private static final Gson GSON =
            new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** The runtime listener instance. */
    public static final CreationReload INSTANCE = new CreationReload();

    private CreationReload() {
        super(GSON, "creation");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> map,
                         ResourceManager resourceManager,
                         ProfilerFiller profiler) {
        CreationCosts.INSTANCE.apply(map);
        org.bitwisemadness.dragonminezcultivation.network.PricesSyncS2C.sendAll();
    }

    /**
     * Registers the listener on server datapack reloads (game bus).
     *
     * @param event the add-reload-listeners event
     */
    public static void onAddReloadListener(AddReloadListenerEvent event) {
        event.addListener(INSTANCE);
    }
}
//?}
