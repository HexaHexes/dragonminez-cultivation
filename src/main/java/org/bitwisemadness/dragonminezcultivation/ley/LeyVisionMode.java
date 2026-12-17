package org.bitwisemadness.dragonminezcultivation.ley;

/**
 * The Ki Sense ley visualisation modes (canon A28): the shift-chord
 * cycles them client-side while the server only ever sees the wire
 * ordinal, which it decodes through {@link #of(int)}.
 */
public enum LeyVisionMode {

    /** Nothing draws and no geometry is requested. */
    OFF,

    /** Only the synced ley line polylines draw. */
    LINES,

    /** Only the synced nexus markers draw. */
    NEXUS,

    /** Both halves of the synced geometry draw. */
    BOTH;

    /**
     * @return the next mode in the cycle, wrapping back to {@link #OFF}
     */
    public LeyVisionMode next() {
        LeyVisionMode[] modes = values();
        return modes[(ordinal() + 1) % modes.length];
    }

    /**
     * @param id the wire ordinal a packet carried
     * @return the decoded mode; anything out of range answers {@link #OFF}
     */
    public static LeyVisionMode of(int id) {
        LeyVisionMode[] modes = values();
        return id >= 0 && id < modes.length ? modes[id] : OFF;
    }
}
