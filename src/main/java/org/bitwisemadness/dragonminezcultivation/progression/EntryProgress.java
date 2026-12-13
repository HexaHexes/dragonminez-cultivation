package org.bitwisemadness.dragonminezcultivation.progression;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * One entry's cultivation modifiers: which track's realm drives it, and
 * how cultivation changes usage progress (decision 7: usage drives the
 * ladder, cultivation sets rate and ceiling).
 *
 * <p>Both curves are indexed by the player's tier on {@code track}
 * (clamped to the array), so a pack row is two small arrays - owner-
 * tunable, datapackable (decision 9).</p>
 *
 * @param track the cultivation track whose realm indexes the curves
 * @param rate per-tier multiplier applied to usage progress gained
 * @param ceiling per-tier highest entry level reachable (still bounded
 *     by the entry's own max level)
 */
public record EntryProgress(Track track, List<Double> rate, List<Integer> ceiling) {

    /** Codec for one entry's row. */
    public static final Codec<EntryProgress> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.STRING.<Track>comapFlatMap(
                            id -> Track.byId(id)
                                    .map(DataResult::success)
                                    .orElseGet(() -> DataResult.error(
                                            () -> "Unknown track " + id)),
                            Track::id).fieldOf("track").forGetter(EntryProgress::track),
                    Codec.DOUBLE.listOf().fieldOf("rate").forGetter(EntryProgress::rate),
                    Codec.INT.listOf().fieldOf("ceiling").forGetter(EntryProgress::ceiling)
            ).apply(instance, EntryProgress::new));

    /**
     * @param tier the player's tier on this row's track
     * @return the rate multiplier at that tier (array clamped)
     */
    public double rateAt(int tier) {
        if (rate.isEmpty()) {
            return 1.0D;
        }
        return rate.get(clamp(tier, rate.size()));
    }

    /**
     * @param tier the player's tier on this row's track
     * @return the ceiling rung at that tier (array clamped)
     */
    public int ceilingAt(int tier) {
        if (ceiling.isEmpty()) {
            return Integer.MAX_VALUE;
        }
        return ceiling.get(clamp(tier, ceiling.size()));
    }

    private static int clamp(int tier, int size) {
        return Math.max(0, Math.min(tier, size - 1));
    }
}
