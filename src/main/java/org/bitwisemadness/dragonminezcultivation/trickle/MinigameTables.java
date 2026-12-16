//? if forge {
package org.bitwisemadness.dragonminezcultivation.trickle;

import java.util.List;

/**
 * The default training-minigame trickle table (cultivation#1's
 * minigame -> stat map: control ki, gravity endurance, memory ki
 * power, precision strength, rhythm tempo - the training room covers
 * the board instead of piling onto energy). Datagen owns this table
 * (decision 9): {@code TrickleProvider} writes it to
 * {@code src/generated/resources}, packs override the JSON, and CI's
 * drift gate fails when the committed output is stale.
 *
 * <p>Rates are stat points per reward unit - our tuning; packs retune
 * them per game, and the {@code trickle.rateMultiplier} knob scales
 * them all at once.</p>
 */
public final class MinigameTables {

    private MinigameTables() {
    }

    /** @return every shipped minigame row, in stable id order */
    public static List<MinigameRow> rows() {
        return List.of(
                row("minigame_control", "ene", 0.02D),
                row("minigame_gravity", "vit", 0.02D),
                row("minigame_memory", "pwr", 0.02D),
                row("minigame_precision", "str", 0.02D),
                row("minigame_rhythm", "skp", 0.02D));
    }

    /**
     * @param source the row id (its file name)
     * @param stat the DMZ main stat the game trains
     * @param rate stat points per reward unit
     * @return the row
     */
    private static MinigameRow row(String source, String stat, double rate) {
        return new MinigameRow(source, stat, rate);
    }
}
//?}
