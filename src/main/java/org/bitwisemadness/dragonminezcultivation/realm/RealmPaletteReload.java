//? if forge {
package org.bitwisemadness.dragonminezcultivation.realm;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraftforge.event.AddReloadListenerEvent;

/**
 * Loads {@code data/<ns>/colors/<track>.json} on every datapack reload
 * and feeds {@link RealmPaletteManager} (which logs and skips bad
 * files - decision 9's crash-free rule, canon A112's fallback). The
 * reload seam mirrors {@link RealmLadderReload}: a server datapack
 * reload (/reload or world load), not a client resource reload.
 *
 * <p>FLAG (canon A112's sync question): the palettes are per-CLIENT
 * presentation but {@code data/} is server-side data. Single player -
 * the owner's environment, and this mod's dev/gametest runs - shares
 * one JVM, so the holder this listener feeds is the one the client's
 * {@code RealmTints} reads and /reload moves the live view. On a
 * dedicated server the client never receives the server's data packs,
 * so a remote client keeps the shipped built-ins (correct, never a
 * crash or a desync - presentation only). Shipping a pack's palettes
 * to remote clients needs a sync channel or a client resource pack;
 * not built here, flagged for the owner.</p>
 */
public final class RealmPaletteReload extends SimpleJsonResourceReloadListener {

    private static final Gson GSON =
            new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** The runtime listener instance. */
    public static final RealmPaletteReload INSTANCE = new RealmPaletteReload();

    private RealmPaletteReload() {
        super(GSON, "colors");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> map,
                         ResourceManager resourceManager,
                         ProfilerFiller profiler) {
        RealmPaletteManager.apply(map);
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
