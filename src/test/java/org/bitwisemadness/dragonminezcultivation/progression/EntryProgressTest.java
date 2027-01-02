package org.bitwisemadness.dragonminezcultivation.progression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.List;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.junit.jupiter.api.Test;

/**
 * One entry's ladder rows (decision 7: cultivation sets rate and
 * ceiling, box 30's min math): both curves are indexed by the player's
 * tier and clamped to the array, an empty row means "neutral rate /
 * uncapped", and the codec accepts a pack row or rejects a foreign
 * track instead of guessing.
 */
class EntryProgressTest {

    private static final double EPSILON = 1.0E-9D;

    @Test
    void curvesClampToTheArrayEnds() {
        EntryProgress row = new EntryProgress(Track.ENERGY,
                List.of(1.0D, 1.5D, 2.0D), List.of(3, 5, 8));
        assertEquals(1.0D, row.rateAt(-4), EPSILON,
                "below zero clamps to the first tier");
        assertEquals(1.0D, row.rateAt(0), EPSILON, "tier zero reads index 0");
        assertEquals(1.5D, row.rateAt(1), EPSILON, "tier one reads index 1");
        assertEquals(2.0D, row.rateAt(99), EPSILON,
                "past the end clamps to the last tier");
        assertEquals(3, row.ceilingAt(-1),
                "the ceiling clamps the same way");
        assertEquals(8, row.ceilingAt(42),
                "past the end clamps to the last tier");
    }

    @Test
    void emptyRowsMeanNeutralRateAndNoCeiling() {
        EntryProgress row = new EntryProgress(Track.PHYSICAL,
                List.of(), List.of());
        assertEquals(1.0D, row.rateAt(5), EPSILON,
                "no rate row leaves usage progress unchanged");
        assertEquals(Integer.MAX_VALUE, row.ceilingAt(5),
                "no ceiling row leaves cultivation unable to cap");
    }

    @Test
    void theCodecReadsAPackRow() {
        var json = JsonParser.parseString("{\"track\":\"spiritual\","
                + "\"rate\":[1.0,1.25],\"ceiling\":[2,4]}");
        EntryProgress parsed = EntryProgress.CODEC
                .parse(JsonOps.INSTANCE, json)
                .result()
                .orElseThrow(() -> new AssertionError(
                        "a well-formed pack row must parse"));
        assertEquals(Track.SPIRITUAL, parsed.track(),
                "the track id resolves to its enum");
        assertEquals(1.25D, parsed.rateAt(1), EPSILON,
                "the rate curve survives the round trip");
        assertEquals(4, parsed.ceilingAt(1),
                "the ceiling curve survives the round trip");
    }

    @Test
    void theCodecRejectsAnUnknownTrack() {
        var json = JsonParser.parseString(
                "{\"track\":\"banana\",\"rate\":[],\"ceiling\":[]}");
        assertTrue(EntryProgress.CODEC.parse(JsonOps.INSTANCE, json)
                        .error().isPresent(),
                "an unknown track fails the row instead of guessing");
    }
}
