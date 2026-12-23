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
import org.bitwisemadness.dragonminezcultivation.network.RealmPaletteSyncS2C;

/**
 * Loads {@code data/<ns>/colors/<track>.json} on every datapack reload
 * and feeds {@link RealmPaletteManager} (which logs and skips bad
 * files - decision 9's crash-free rule, canon A112's fallback). The
 * reload seam mirrors {@link RealmLadderReload}: a server datapack
 * reload (/reload or world load), not a client resource reload.
 *
 * <p>Canon A112's sync question (owner ruling: BUILD the channel):
 * the palettes are per-CLIENT presentation but {@code data/} is
 * server-side data. Single player - the owner's environment, and this
 * mod's dev/gametest runs - shares one JVM, so the holder this
 * listener feeds is the one the client's {@code RealmTints} reads and
 * /reload moves the live view. On a dedicated server the client never
 * receives the server's data packs, so every pass now pushes
 * {@link RealmPaletteSyncS2C#sendAll()} - the server's current
 * per-track palettes ride the login handshake and every reload to
 * each connected client, which applies them through
 * {@code RealmPaletteManager.applyOverrides}.</p>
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
        // A112 (owner ruling): push the freshly applied palettes to
        // every connected client - single-player is a no-op (the
        // shared holder is already the client's view).
        RealmPaletteSyncS2C.sendAll();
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
