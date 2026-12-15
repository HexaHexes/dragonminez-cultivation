//? if forge {
package org.bitwisemadness.dragonminezcultivation.trickle;

import java.util.List;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The default world-trickle table - decision 2's secondary sources.
 * Datagen owns this table (the datagen half of decision 9):
 * {@code TrickleProvider} writes it to {@code src/generated/resources},
 * packs override the JSON, and CI's drift gate fails when the committed
 * output is stale.
 *
 * <p>Rates are grade points per activity unit (0-100 points fill one
 * grade) - our tuning; packs retune them per source, and the
 * {@code trickle.rateMultiplier} knob scales them all at once.</p>
 */
public final class TrickleTables {

    private TrickleTables() {
    }

    /** @return every shipped source row, in stable id order */
    public static List<TrickleRow> rows() {
        return List.of(
                row("combat", List.of(Track.PHYSICAL, Track.ENERGY), 0.001D),
                row("mining", List.of(Track.PHYSICAL), 0.005D),
                row("building", List.of(Track.PHYSICAL), 0.005D),
                row("travel", List.of(Track.PHYSICAL, Track.ENERGY,
                        Track.SPIRITUAL), 0.0005D),
                row("quest", List.of(Track.PHYSICAL, Track.ENERGY,
                        Track.SPIRITUAL), 5.0D));
    }

    /**
     * @param source the source id (its file name)
     * @param tracks the dantian it feeds
     * @param rate grade points per activity unit
     * @return the row
     */
    private static TrickleRow row(String source, List<Track> tracks,
                                  double rate) {
        return new TrickleRow(source, tracks, rate);
    }
}
//?}
