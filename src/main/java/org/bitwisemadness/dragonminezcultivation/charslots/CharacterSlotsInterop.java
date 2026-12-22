//? if forge {
package org.bitwisemadness.dragonminezcultivation.charslots;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.ModList;

/**
 * Detects Character Slots character switches (canon A117) and runs the
 * {@link CharacterSwitchReaction}.
 *
 * <p><strong>Why this shape.</strong> The mod fires NO custom events and
 * its switch flow is closed ({@code CharacterSwitchService.switchTo} is
 * public, but calling it is theirs, not ours). The one observable seam
 * it leaves at the end of every switch and login-load is
 * {@code CharacterDisplayNameHandler.refreshFor} →
 * {@code player.refreshDisplayName()} → a server-side
 * {@link PlayerEvent.NameFormat}. This class listens to that event:
 * each fire resolves the active character once (a single disk-backed
 * lookup - the event fires on name recomputes, never per tick) and a
 * changed id runs the reaction. The guard makes the whole listener a
 * no-op in packs without the mod, and the charslots-importing
 * {@link CharacterSlotProbe} classloads only behind that guard (the A9
 * optional-dep discipline).</p>
 *
 * <p>Ordering is safe in both directions against the mod's own login
 * listener: if the restore runs first, the reaction re-syncs restored
 * state; if our login sync ran first, the reaction's forced push
 * supersedes it. The reaction is idempotent either way.</p>
 */
public final class CharacterSlotsInterop {

    /** The mod id the guard probes (the shipped jar's mods.toml). */
    private static final String MOD_ID = "dmzcharacterslots";

    /** Player id -> the last character id seen for it (empty Optional
     * records a known no-character state so a fresh account's first
     * character creation still reads as a change). Server thread only
     * except the map itself, which the NameFormat event also touches
     * from client name recomputes filtered out by the instanceof. */
    private static final Map<UUID, Optional<UUID>> SEEN =
            new ConcurrentHashMap<>();

    private CharacterSlotsInterop() {
    }

    /**
     * Whether the integration can run at all (canon A9 discipline: the
     * mod is an optional dependency, absent in foreign packs).
     *
     * @return true when Character Slots is loaded
     */
    public static boolean active() {
        return ModList.get().isLoaded(MOD_ID);
    }

    /**
     * The switch detector (game bus): fires on every server-side name
     * recompute, resolves the active character once, and reacts only on
     * a change - including the first sighting, which covers the
     * listener-order case where the mod's restore ran after our login
     * sync (see the class doc).
     *
     * @param event the name format event
     */
    public static void onNameFormat(PlayerEvent.NameFormat event) {
        if (!active() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Optional<UUID> character;
        try {
            character = CharacterSlotProbe.activeCharacter(player);
        } catch (RuntimeException probeFailed) {
            // The probe logs its own failures; a broken lookup must
            // never break a name event.
            return;
        }
        if (noteCharacter(player.getUUID(), character)) {
            CharacterSwitchReaction.onSwitch(player);
        }
    }

    /**
     * Drops the seen-character cache on logout (game bus): the next
     * login re-detects the restored character and re-syncs - the same
     * fresh-start rule the mod's own {@code loadActiveOnLogin} follows.
     *
     * @param event the logout event
     */
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        SEEN.remove(event.getEntity().getUUID());
    }

    /**
     * Records one sighting and reports whether it changed the state
     * (the pure decision seam the GameTest suite drives): a player
     * never seen before, or whose active character id differs from the
     * last sighting.
     *
     * @param playerId the account
     * @param character the character id seen now (empty = none active)
     * @return true when this is a first sighting or a character change
     */
    public static boolean noteCharacter(UUID playerId, Optional<UUID> character) {
        Optional<UUID> previous = SEEN.put(playerId, character);
        return previous == null || !previous.equals(character);
    }
}
//?}
