//? if forge {
package org.bitwisemadness.dragonminezcultivation.charslots;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import com.inmopx.dmzcharacterslots.api.CharacterSlotApi;
import com.inmopx.dmzcharacterslots.api.CharacterSlotService;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;

/**
 * The one class in this mod that imports Character Slots' classes
 * (canon A117; the A9 optional-dep discipline): the interop guard in
 * {@link CharacterSlotsInterop} only reaches this class after
 * {@code ModList.isLoaded("dmzcharacterslots")} passes, so the probe -
 * and the whole {@code com.inmopx} graph under it - never classloads in
 * a pack without the mod.
 *
 * <p>The probe reads, never writes: the mod's own
 * create/rename/delete/switch flows stay its alone. The API call
 * resolves through the mod's {@code PlayerSlotManager.loadOrCreate},
 * which is a disk read under a per-player lock - callers must be
 * event-driven, never per-tick (the design doc's S2 seam).</p>
 */
public final class CharacterSlotProbe {

    private CharacterSlotProbe() {
    }

    /**
     * Resolves the account's active character id (canon A117), or empty
     * when the account has not selected one (fresh accounts pre-GUI,
     * single-player worlds that never opened the menu). File-level
     * failures degrade to empty with a log line - a broken save file
     * must never break a name event.
     *
     * @param player the online player whose character resolves
     * @return the active character id, empty when none
     */
    public static Optional<UUID> activeCharacter(ServerPlayer player) {
        try {
            CharacterSlotService service = CharacterSlotApi.get();
            return service.getActiveCharacter(player)
                    .map(profile -> profile.characterId);
        } catch (RuntimeException failed) {
            DragonMineZCultivation.LOGGER.warn(
                    "Character Slots: active-character lookup failed for {}",
                    player != null ? player.getGameProfile().getName() : "?",
                    failed);
            return Optional.empty();
        }
    }

    /**
     * Account-level variant of {@link #activeCharacter(ServerPlayer)} -
     * the service's own overload. Exists so the headless GameTest graph
     * can exercise the real {@code CharacterSlotService} without a
     * connected player (a fresh account resolves empty); the online
     * overload above stays the production entry point.
     *
     * @param playerId the account id
     * @param server the running server
     * @return the active character id, empty when the account has none
     */
    public static Optional<UUID> activeCharacter(UUID playerId,
                                                 MinecraftServer server) {
        try {
            CharacterSlotService service = CharacterSlotApi.get();
            return service.getActiveCharacter(playerId, server)
                    .map(profile -> profile.characterId);
        } catch (RuntimeException failed) {
            DragonMineZCultivation.LOGGER.warn(
                    "Character Slots: active-character lookup failed for {}",
                    playerId, failed);
            return Optional.empty();
        }
    }
}
//?}
