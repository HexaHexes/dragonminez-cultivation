//? if forge {
package org.bitwisemadness.dragonminezcultivation.fengshui;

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
 * Loads {@code data/<ns>/fengshui/<file>.json} on every datapack
 * reload and feeds {@link FengShuiManager} (which logs and skips bad
 * files - decision 9's crash-free rule).
 */
public final class FengShuiReload extends SimpleJsonResourceReloadListener {

    private static final Gson GSON =
            new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** The runtime listener instance. */
    public static final FengShuiReload INSTANCE = new FengShuiReload();

    private FengShuiReload() {
        super(GSON, "fengshui");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> map,
                         ResourceManager resourceManager,
                         ProfilerFiller profiler) {
        FengShuiManager.INSTANCE.apply(map);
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
