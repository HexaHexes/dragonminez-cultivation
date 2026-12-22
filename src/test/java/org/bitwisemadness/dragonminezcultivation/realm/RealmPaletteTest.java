package org.bitwisemadness.dragonminezcultivation.realm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.bitwisemadness.dragonminezcultivation.client.color.RealmTints;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Canon A112's palette VALUE and PRECEDENCE, pure-Java side: the hex
 * literal parsing (0x/#/bare, six digits exactly), the validation that
 * sends a malformed file to the logged-fallback path, the clamp
 * semantics the lookups always had, and the holder's precedence - a
 * loaded override WINS over the shipped built-ins, a reset (every
 * reload pass starts from one) falls back to them. The JSON-reload
 * half (codec, folder, /reload) is the gametest suite's
 * {@code PaletteGameTests}; the manager needs Minecraft classes, this
 * suite stays Minecraft-free like the rest of the unit package.
 */
class RealmPaletteTest {

    private static final List<Integer> REALMS =
            List.of(0x111111, 0x222222, 0x333333);
    private static final List<Integer> GRADES =
            List.of(0xAAAAAA, 0xBBBBBB, 0xCCCCCC);

    @AfterEach
    void dropOverrides() {
        RealmPaletteHolder.reset();
    }

    @Test
    void colorLiteralsParseInAllThreeShapes() {
        assertEquals(Optional.of(0xB69472), RealmPalette.parseColor("0xB69472"));
        assertEquals(Optional.of(0xB69472), RealmPalette.parseColor("#B69472"));
        assertEquals(Optional.of(0xB69472), RealmPalette.parseColor("B69472"));
        assertEquals(Optional.of(0xB69472), RealmPalette.parseColor("0xb69472"));
        assertTrue(RealmPalette.parseColor("B6947").isEmpty(), "five digits");
        assertTrue(RealmPalette.parseColor("B694722").isEmpty(), "seven digits");
        assertTrue(RealmPalette.parseColor("xyzxyz").isEmpty(), "not hex");
        assertTrue(RealmPalette.parseColor("").isEmpty(), "empty");
    }

    @Test
    void formattedColorsRoundTripThroughTheParser() {
        for (Track path : Track.values()) {
            RealmPalette palette = RealmPaletteTables.palette(path);
            for (int color : palette.realmColors()) {
                assertEquals(Optional.of(color), RealmPalette.parseColor(
                        RealmPalette.formatColor(color)));
            }
            for (int color : palette.gradeColors()) {
                assertEquals(Optional.of(color), RealmPalette.parseColor(
                        RealmPalette.formatColor(color)));
            }
        }
    }

    @Test
    void malformedPalettesAreRejectedWithTheReason() {
        assertEquals(Optional.of("palette has no realm colors"),
                new RealmPalette(List.of(), GRADES, 0.5D, 0.2D).validate());
        assertEquals(Optional.of("palette has no grade colors"),
                new RealmPalette(REALMS, List.of(), 0.5D, 0.2D).validate());
        // Arrays.asList, not List.of: the null placeholder IS the fixture
        // (an unparseable literal decodes to null) and List.of rejects it.
        assertTrue(new RealmPalette(
                Arrays.asList(0x111111, null, 0x333333), GRADES, 0.5D, 0.2D).validate()
                .orElse("").startsWith("realm color 2 is not a valid hex"),
                "an unparseable literal names its 1-based row");
        assertTrue(new RealmPalette(
                REALMS, Arrays.asList(0xAAAAAA, null), 0.5D, 0.2D).validate()
                .orElse("").startsWith("grade color 2 is not a valid hex"),
                "an unparseable grade literal names its row too");
        assertTrue(new RealmPalette(REALMS, GRADES, 1.5D, 0.2D).validate()
                .orElse("").contains("floor"));
        assertTrue(new RealmPalette(REALMS, GRADES, -0.1D, 0.2D).validate()
                .orElse("").contains("floor"));
        assertTrue(new RealmPalette(REALMS, GRADES, 0.75D, 2.0D).validate()
                .orElse("").contains("huePush"));
        assertTrue(new RealmPalette(REALMS, GRADES, 0.75D, 0.30D).validate()
                .isEmpty(), "the built-in shape validates clean");
    }

    @Test
    void lookupsClampExactlyLikeTheCodeTablesAlwaysDid() {
        RealmPalette palette = new RealmPalette(REALMS, GRADES, 0.75D, 0.30D);
        assertEquals(0x111111, palette.realmColor(1));
        assertEquals(0x111111, palette.realmColor(0), "realm 0 reads the floor");
        assertEquals(0x111111, palette.realmColor(-3), "bad stamps never crash");
        assertEquals(0x333333, palette.realmColor(99), "overflow clamps high");
        assertEquals(0xAAAAAA, palette.gradeColor(1));
        assertEquals(0xAAAAAA, palette.gradeColor(0), "grade 0 clamps to the floor");
        assertEquals(0xAAAAAA, palette.gradeColor(-4));
        assertEquals(0xCCCCCC, palette.gradeColor(99), "overflow clamps to the top");
    }

    /**
     * Canon A112's explicit precedence: the loaded datapack palette
     * WINS over the built-ins, and a reset (what every reload pass
     * runs first) falls back to them - a pack that drops its palette
     * file on /reload reverts the path immediately.
     */
    @Test
    void loadedOverrideWinsAndResetFallsBackToBuiltins() {
        int builtin = RealmTints.getRealmColor(Track.ENERGY, 1);
        assertEquals(0x4076B5, builtin, "the built-in table is the no-pack answer");

        RealmPalette override =
                new RealmPalette(REALMS, GRADES, 0.5D, 0.1D);
        RealmPaletteHolder.set(Track.ENERGY, override);
        assertEquals(Optional.of(override), RealmPaletteHolder.override(Track.ENERGY));
        assertEquals(0x111111, RealmTints.getRealmColor(Track.ENERGY, 1),
                "the datapack palette wins over the built-in");
        assertEquals(0xB69472, RealmTints.getRealmColor(Track.PHYSICAL, 1),
                "the other paths stay on their built-ins");
        // The treatment reads the override's own knobs: 0x111111 at floor
        // 0.5, grade 5 = intensity 0.75 -> 0x0D0D0D, then a 0.05 push
        // (0.1 * 4/8) toward the clamp-top swatch 0xCCCCCC = 0x171717.
        assertEquals(0x171717, RealmTints.getRealmColor(Track.ENERGY, 1, 5),
                "the grade treatment reads the override too");
        assertNotEquals(RealmTints.getRealmColor(Track.ENERGY, 1),
                RealmTints.getRealmColor(Track.ENERGY, 2),
                "the override's own ladder still varies");

        RealmPaletteHolder.reset();
        assertEquals(builtin, RealmTints.getRealmColor(Track.ENERGY, 1),
                "the reset falls back to the built-in (missing file case)");
        assertTrue(RealmPaletteHolder.override(Track.ENERGY).isEmpty());
    }

    /**
     * A partial-length override keeps the old clamp behaviour against
     * its own length: realm/grade lookups never crash on a pack that
     * ships fewer colours than the unified ladder's twelve/nine.
     */
    @Test
    void shortOverridesClampIntoTheirOwnLength() {
        RealmPalette shortOverride = new RealmPalette(
                List.of(0x0F0F0F), List.of(0xF0F0F0), 0.9D, 0.0D);
        RealmPaletteHolder.set(Track.SPIRITUAL, shortOverride);
        assertEquals(0x0F0F0F, RealmTints.getRealmColor(Track.SPIRITUAL, 1));
        assertEquals(0x0F0F0F, RealmTints.getRealmColor(Track.SPIRITUAL, 12),
                "overflow clamps into the override's last colour");
        assertEquals(0xF0F0F0, RealmTints.getGradeColor(Track.SPIRITUAL, 9));
        assertEquals(0xF0F0F0, RealmTints.getGradeColor(Track.SPIRITUAL, 1));
    }
}
