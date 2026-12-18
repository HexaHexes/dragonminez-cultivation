//? if forge {
package org.bitwisemadness.dragonminezcultivation.divinity;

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
 * Loads {@code data/<ns>/divine_forms/*.json} (the A93.2 divine-
 * form tag) on every datapack reload and feeds
 * {@link DivineFormTags} - the house {@code SimpleJsonResourceReloadListener}
 * pattern the realm/alchemy/progression reloaders use, so a
 * {@code /reload} re-reads the divine set with no restart.
 */
public final class DivineFormReload extends SimpleJsonResourceReloadListener {

    private static final Gson GSON =
            new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** The runtime listener instance. */
    public static final DivineFormReload INSTANCE = new DivineFormReload();

    private DivineFormReload() {
        super(GSON, "divine_forms");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> map,
                         ResourceManager resourceManager,
                         ProfilerFiller profiler) {
        DivineFormTags.INSTANCE.apply(map);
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
