//? if forge {
package org.bitwisemadness.dragonminezcultivation.trickle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Locale;

/**
 * One training minigame's trickle row - cultivation#1's minigame
 * table (each game trains a different DMZ stat: control -> ki,
 * gravity -> vitality, memory -> ki power, precision -> strength,
 * rhythm -> tempo). The mapping is datapack (decision 9: packs
 * reassign or extend it - DMZ's rhythm charts are datapack-driven
 * too), so every row names its own stat.
 *
 * <p>File shape ({@code data/<ns>/trickle/minigame_<game>.json}):
 * {@code {"id": ..., "stat": "ene", "rate": n}} - the id must match
 * the file name with the {@code minigame_} prefix, {@code stat} is
 * one of DMZ's six main stats ({@code str}, {@code skp}, {@code res},
 * {@code vit}, {@code pwr}, {@code ene} - {@code spd} and
 * {@code speed} fold onto {@code skp}, the pack's SPD), and
 * {@code rate} the stat points paid per reward unit (the post-boost
 * training points DMZ's own completion grant carries, so difficulty
 * and performance scale the payout for free).</p>
 *
 * @param source stable row id ({@code minigame_control}, ...)
 * @param stat the DMZ main stat this game trains (canonical lowercase)
 * @param rate stat points per reward unit (never negative)
 */
public record MinigameRow(String source, String stat, double rate) {

    /** The prefix that marks a trickle file as a minigame row. */
    public static final String PREFIX = "minigame_";

    /** The six DMZ main stats, plus the pack's SPD alias folded in. */
    private static final java.util.Set<String> STATS = java.util.Set.of(
            "str", "skp", "res", "vit", "pwr", "ene");

    /** The stat field resolves strictly: an unknown stat fails the file. */
    private static final Codec<String> STAT = Codec.STRING.flatXmap(
            MinigameRow::canonical,
            stat -> DataResult.success(stat));

    /** Codec for one minigame file. */
    public static final Codec<MinigameRow> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                            Codec.STRING.fieldOf("id")
                                    .forGetter(MinigameRow::source),
                            STAT.fieldOf("stat")
                                    .forGetter(MinigameRow::stat),
                            Codec.DOUBLE.fieldOf("rate")
                                    .forGetter(MinigameRow::rate)
                    ).apply(instance, MinigameRow::new));

    /**
     * @param raw the stat a datapack wrote (any case, aliases allowed)
     * @return the canonical DMZ stat key, or an error for anything else
     */
    private static DataResult<String> canonical(String raw) {
        if (raw == null) {
            return DataResult.error(() -> "stat is missing");
        }
        String key = raw.trim().toLowerCase(Locale.ROOT);
        if ("spd".equals(key) || "speed".equals(key)) {
            key = "skp";
        }
        if (!STATS.contains(key)) {
            return DataResult.error(
                    () -> "unknown stat '" + raw + "' - use one of "
                            + "str, skp (spd), res, vit, pwr, ene");
        }
        return DataResult.success(key);
    }
}
//?}
