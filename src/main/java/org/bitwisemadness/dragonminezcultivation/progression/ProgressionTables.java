package org.bitwisemadness.dragonminezcultivation.progression;

import java.util.ArrayList;
import java.util.List;

/**
 * Java tables for the progression defaults - the datagen source for
 * {@code data/dragonminez_cultivation/progression/<kind>.json} and the
 * code-level fallback when no datapack has loaded.
 *
 * <p>Defaults: usage rate climbs from 0.5x at the first tier to 2.0x at
 * the divine top; the ceiling reaches two entry levels per cultivation
 * tier (still bounded by each entry's own max level). Packs override per
 * entry or per kind (decision 9).</p>
 */
public final class ProgressionTables {

    /** The progression kinds (one file each). */
    private static final List<String> KINDS = List.of("skills", "techniques", "forms");

    /**
     * @return the progression kinds (a fresh immutable copy)
     */
    public static List<String> kinds() {
        return List.copyOf(KINDS);
    }

    /**
     * @param kind a progression kind (file name)
     * @return true when the kind is one we ship a file for
     */
    public static boolean isKind(String kind) {
        return KINDS.contains(kind);
    }

    private static final int TIERS = 12;

    private ProgressionTables() {
    }

    /**
     * The default row every entry falls back to.
     *
     * @return the default entry modifiers
     */
    public static EntryProgress defaultEntry() {
        List<Double> rate = new ArrayList<>();
        List<Integer> ceiling = new ArrayList<>();
        for (int tier = 0; tier < TIERS; tier++) {
            rate.add(0.5D + tier * (1.5D / (TIERS - 1)));
            ceiling.add((tier + 1) * 2);
        }
        return new EntryProgress(
                org.bitwisemadness.dragonminezcultivation.realm.Track.ENERGY,
                List.copyOf(rate), List.copyOf(ceiling));
    }
}
