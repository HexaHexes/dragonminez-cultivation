package org.bitwisemadness.dragonminezcultivation.realm;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The datapack-loaded palette overrides (canon A112), held apart from
 * {@link RealmPaletteManager} on purpose: the manager is the reload
 * seam (Minecraft classes, mirrors {@code RealmLadderManager}), while
 * this holder is pure Java so the loader-neutral {@code RealmTints}
 * façade can read it without dragging Minecraft types onto the pure
 * unit-suite path - the house keeps {@code RealmTints} free of
 * Minecraft classes ("safe to load here on servers", the A7/A57
 * precedent in {@code Effects}).
 *
 * <p>Precedence (canon A112, flagged): an override loaded from
 * {@code data/dragonminez_cultivation/colors/<track>.json} WINS;
 * absence or a malformed file leaves that track on the
 * {@link RealmPaletteTables} built-ins. Every reload pass resets the
 * holder first, so a file that disappears from the pack set on
 * /reload falls back to the built-ins immediately - palettes always
 * have a built-in to land on, unlike the ladders, which keep their
 * previous load when a file fails (a missing ladder breaks
 * progression; a missing palette only reverts presentation).</p>
 */
public final class RealmPaletteHolder {

    private static final Map<Track, RealmPalette> OVERRIDES =
            new ConcurrentHashMap<>();

    private RealmPaletteHolder() {
    }

    /**
     * @param track the cultivation path
     * @return the datapack override for that path, empty when the
     *     pack set shipped no (valid) palette file
     */
    public static Optional<RealmPalette> override(Track track) {
        return Optional.ofNullable(OVERRIDES.get(track));
    }

    /**
     * Installs one track's override (called by the manager on a
     * successful parse).
     *
     * @param track the cultivation path
     * @param palette the parsed palette
     */
    static void set(Track track, RealmPalette palette) {
        OVERRIDES.put(track, palette);
    }

    /** Drops every override (each reload pass starts from built-ins). */
    static void reset() {
        OVERRIDES.clear();
    }
}
