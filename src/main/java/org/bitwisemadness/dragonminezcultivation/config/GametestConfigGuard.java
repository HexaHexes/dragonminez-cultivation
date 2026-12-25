//? if forge {
package org.bitwisemadness.dragonminezcultivation.config;

import com.electronwill.nightconfig.core.file.FileWatcher;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.fml.config.ConfigTracker;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

/**
 * Issue #87's in-batch half: under a {@link GameTestServer} nobody
 * edits config files by hand, so night-config's file watcher only
 * races the suite's own knob writes - a change event re-reads the
 * TOML mid-test and Forge's {@code spec.correct()} pushes that stale
 * disk state back into the live spec (the shuffled config-off test
 * ordering that fails identical trees differently). Right after Forge
 * loads the server configs this swaps every opened config's watch
 * handler for a no-op: files still save normally, they just stop
 * feeding back. Real servers keep their watcher - the guard never
 * fires outside a gametest run.
 */
public final class GametestConfigGuard {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** The replacement watch: config file changes stop reaching the spec. */
    private static final Runnable IGNORE_CHANGES = () -> { };

    private GametestConfigGuard() {
    }

    /**
     * Disables config file watching for a gametest run's lifetime.
     *
     * @param event the server-about-to-start event, posted right after
     *     Forge loads the server configs (every watch is registered)
     */
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        if (!(event.getServer() instanceof GameTestServer)) {
            return;
        }
        ConfigTracker.INSTANCE.configSets().forEach((type, configs) -> {
            for (ModConfig config : configs) {
                disarm(config);
            }
        });
    }

    /**
     * Swaps one opened config's change handler for the no-op. A config
     * that never opened (client files on a dedicated run) has no file
     * behind it yet and is skipped; server configs are all open by the
     * time this event posts, and a re-open keeps the existing watch
     * entry (night-config's {@code computeIfAbsent}), so the disarm
     * holds for the whole run.
     *
     * @param config the tracked config
     */
    private static void disarm(ModConfig config) {
        if (config.getConfigData() == null) {
            return;
        }
        try {
            FileWatcher.defaultInstance().setWatch(
                    config.getFullPath(), IGNORE_CHANGES);
            LOGGER.info("Gametest run: stopped watching config file {}",
                    config.getFileName());
        } catch (IOException | RuntimeException failure) {
            LOGGER.warn("Could not disarm the config watcher for {}: {}",
                    config.getFileName(), failure.toString());
        }
    }
}
//?}
