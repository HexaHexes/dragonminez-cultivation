//? if forge {
package org.bitwisemadness.dragonminezcultivation.trickle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * One world-trickle source's row - decision 2's secondary cultivation
 * (cultivation#1: combat, mining, building, travel and quest activity
 * pays the dantian between sits).
 *
 * <p>File shape ({@code data/<ns>/trickle/<source>.json}):
 * {@code {"id": ..., "tracks": [...], "rate": n}} - the id must match
 * the file name, {@code tracks} names the dantian the source feeds and
 * {@code rate} the grade points (0-100 fill one grade) paid per unit of
 * that source's activity (a point of damage, a block, a quest). Packs
 * retune a source by editing its file and silence it by deleting it
 * (decision 9).</p>
 *
 * @param source stable source id ({@code combat}, ... - the file name)
 * @param tracks the dantian this source feeds (never empty)
 * @param rate grade points per activity unit (never negative)
 */
public record TrickleRow(String source, List<Track> tracks, double rate) {

    /** Track ids resolve strictly: an unknown dantian fails the file. */
    private static final Codec<Track> TRACK = Codec.STRING.flatXmap(
            id -> Track.byId(id)
                    .<DataResult<Track>>map(DataResult::success)
                    .orElseGet(() -> DataResult.error(
                            () -> "unknown track '" + id + "'")),
            track -> DataResult.success(track.id()));

    /** Codec for one source file. */
    public static final Codec<TrickleRow> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                            Codec.STRING.fieldOf("id")
                                    .forGetter(TrickleRow::source),
                            TRACK.listOf().fieldOf("tracks")
                                    .forGetter(TrickleRow::tracks),
                            Codec.DOUBLE.fieldOf("rate")
                                    .forGetter(TrickleRow::rate)
                    ).apply(instance, TrickleRow::new));
}
//?}
