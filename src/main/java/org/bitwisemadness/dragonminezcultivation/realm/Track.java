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
