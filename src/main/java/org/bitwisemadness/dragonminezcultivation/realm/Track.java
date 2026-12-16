package org.bitwisemadness.dragonminezcultivation.realm;

import java.util.Optional;

/**
 * The three cultivation tracks (the three dantian).
 *
 * <p>Track ids are the datapack vocabulary: one ladder file per track at
 * {@code data/dragonminez_cultivation/realms/<id>.json} (decision 9 -
 * fully datapackable). Pure data, no loader dependencies.</p>
 */
public enum Track {

    /** Lower dantian - flesh, bone, muscle. */
    PHYSICAL("physical"),
    /** Middle dantian - ki, techniques, forms. */
    ENERGY("energy"),
    /** Upper dantian - perception, will, the unseen. */
    SPIRITUAL("spiritual");

    private final String id;

    Track(String id) {
        this.id = id;
    }

    /** @return the datapack id of this track ({@code physical}, ... ) */
    public String id() {
        return id;
    }

    /**
     * The lang key of this track's display name - the one source for
     * "Body Path" / "Ki Path" / "Spirit Path" (owner rename ruling:
     * the display names carry no "cultivation" suffix; the datapack
     * ids stay {@code physical}/{@code energy}/{@code spiritual}).
     *
     * @return the translation key of this track's label
     */
    public String labelKey() {
        return labelKey(id);
    }

    /**
     * The lang key of a track label by raw id (for cached rows that
     * carry the id as a string).
     *
     * @param id the track id ({@code physical}, ...)
     * @return the translation key of that track's label
     */
    public static String labelKey(String id) {
        return "gui.dragonminez_cultivation.focus.track." + id;
    }

    /**
     * Resolves a datapack track id.
     *
     * @param id the id from a ladder file name
     * @return the track, or empty for an unknown id
     */
    public static Optional<Track> byId(String id) {
        for (Track track : values()) {
            if (track.id.equals(id)) {
                return Optional.of(track);
            }
        }
        return Optional.empty();
    }
}
