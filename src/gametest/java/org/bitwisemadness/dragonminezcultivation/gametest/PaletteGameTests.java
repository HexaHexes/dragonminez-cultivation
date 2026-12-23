//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.client.color.RealmTints;
import org.bitwisemadness.dragonminezcultivation.network.RealmPaletteSyncS2C;
import org.bitwisemadness.dragonminezcultivation.realm.RealmPaletteManager;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * Canon A112 headless: the colour palettes load from the datapack and
 * the precedence behaves. The FIRST test is the golden pin - the
 * gametest server's initial datapack load runs
 * {@code RealmPaletteReload} over the jar's generated
 * {@code data/dragonminez_cultivation/colors/<track>.json}, so every
 * hex read back through {@code RealmTints} here proves the shipped
 * JSON matches the code tables (a datagen drift fails exactly here).
 * The SECOND test grades the precedence seam the reload feeds
 * ({@code RealmPaletteManager.apply}): a valid file wins over the
 * built-ins, a malformed file is logged and skipped, and the reset
 * that opens every reload pass means a file removed from the pack set
 * falls back to the built-ins immediately. The true /reload round
 * trip (server.reloadResources) is not headless-friendly - the
 * apply()-seam test is the honest reachable half, flagged in the
 * report. The THIRD test covers A112's sync channel (owner ruling:
 * build it): the packet that ships the server's palettes to a remote
 * client round-trips the wire, installs through applyOverrides with
 * the datapack precedence, and drops junk rows instead of crashing.
 *
 * <p>ONE mutation body on purpose (the house rule from
 * {@code XpCurveGameTests}): the holder is shared static state, so
 * the override window opens and closes inside one synchronous method
 * with a {@code finally} restore, and the reads-heavy sibling classes
 * ({@code PouchGameTests} and friends pin exact tint values) never
 * observe it.</p>
 *
 * <p>Keep the {@code expectedTests} count in
 * {@code build.forge.gradle} in sync with the total number of
 * {@code @GameTest} methods in this package, or the harness fails.
 * </p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PaletteGameTests {

    private static final ResourceLocation PHYSICAL_ID =
            new ResourceLocation(DragonMineZCultivation.MOD_ID, "physical");
    private static final ResourceLocation ENERGY_ID =
            new ResourceLocation(DragonMineZCultivation.MOD_ID, "energy");

    private PaletteGameTests() {
    }

    /**
     * The golden pin: with ONLY the shipped datapack loaded, the
     * manager has all three tracks and {@code RealmTints} reads back
     * exactly the current hexes - all 36 realm colours, all 27 grade
     * colours, the three A57 anchors and the per-path treatment
     * floors/pushes on the neutral grey. This is the end-to-end drift
     * gate: datagen JSON in the jar -> reload -> lookup.
     *
     * @param helper the test harness
     */
    @GameTest(template = "empty")
    public static void palette_defaults_load_from_the_datapack(
            GameTestHelper helper) {
        int[][] realmHexes = {
            {0xB69472, 0x788B4B, 0xC59D59, 0xC16C33, 0x42946B, 0xDEB735,
                0xD15D1A, 0xB4222C, 0xF04419, 0xD32251, 0x7E2531, 0xF6331E},
            {0x4076B5, 0x41A0C8, 0x2FA4B1, 0x3BB085, 0x4562D9, 0x5936AB,
                0x35BCDE, 0x2ACBC0, 0x4EA3E4, 0x9551C2, 0x71C2E0, 0x86ECF3},
            {0x58439D, 0x8345BA, 0xAE54C9, 0xCE3BB1, 0x8234B7, 0xCE46CE,
                0xD0397A, 0xB16ECF, 0xCF78D9, 0xDD92D5, 0xD491BB, 0xE2657E}
        };
        int[][] gradeHexes = {
            {0x694D89, 0x865A92, 0xA2699B, 0xBC79A3, 0xD48BAB, 0xEB9DB4,
                0xFFB2BD, 0xFFC7C7, 0xFFDCD3},
            {0x8B0D46, 0xA52941, 0xBA453B, 0xC96335, 0xD28230, 0xD5A133,
                0xD2C041, 0xC8E05B, 0xB7FF81},
            {0x006AB2, 0x2878BF, 0x4E85CD, 0x6B94DA, 0x84A2E8, 0x9CB1F5,
                0xB4C0FF, 0xCAD0FF, 0xE0E0FF}
        };
        Track[] paths = {Track.PHYSICAL, Track.ENERGY, Track.SPIRITUAL};
        for (int path = 0; path < paths.length; path++) {
            for (int realm = 1; realm <= 12; realm++) {
                helper.assertTrue(
                        RealmTints.getRealmColor(paths[path], realm)
                                == realmHexes[path][realm - 1],
                        paths[path] + " realm " + realm + " must read the "
                                + "shipped palette from the datapack");
            }
            for (int grade = 1; grade <= 9; grade++) {
                helper.assertTrue(
                        RealmTints.getGradeColor(paths[path], grade)
                                == gradeHexes[path][grade - 1],
                        paths[path] + " grade " + grade + " must read the "
                                + "shipped grade ramp from the datapack");
            }
        }
        // The A57 anchors (the exact hexes other code pins).
        helper.assertTrue(RealmTints.getRealmColor(Track.PHYSICAL, 1) == 0xB69472,
                "the A57 physical anchor");
        helper.assertTrue(RealmTints.getRealmColor(Track.ENERGY, 1) == 0x4076B5,
                "the A57 energy anchor");
        helper.assertTrue(RealmTints.getRealmColor(Track.SPIRITUAL, 1) == 0x58439D,
                "the A57 spiritual anchor");
        // The treatment floors and pushes ride the JSON too (A112).
        int base = 0x646464;
        helper.assertTrue(RealmTints.applyGradeTreatment(Track.PHYSICAL, base, 1)
                        == 0x4B4B4B, "physical floor 0.75 from the JSON");
        helper.assertTrue(RealmTints.applyGradeTreatment(Track.ENERGY, base, 1)
                        == 0x484848, "energy floor 0.72 from the JSON");
        helper.assertTrue(RealmTints.applyGradeTreatment(Track.SPIRITUAL, base, 1)
                        == 0x565656, "spiritual floor 0.86 from the JSON");
        helper.assertTrue(RealmTints.applyGradeTreatment(Track.PHYSICAL, base, 9)
                        == 0x938885, "physical grade-9 push from the JSON");
        helper.assertTrue(RealmTints.applyGradeTreatment(Track.ENERGY, base, 9)
                        == 0x7A8C6C, "energy grade-9 push from the JSON");
        helper.assertTrue(RealmTints.applyGradeTreatment(Track.SPIRITUAL, base, 9)
                        == 0x75757A, "spiritual grade-9 push from the JSON");
        helper.succeed();
    }

    /**
     * The precedence seam (canon A112, flagged): a valid palette file
     * WINS - realm, grade and the treatment knobs all move together,
     * one file per track; a malformed file is skipped with the track
     * on its built-ins; and because every apply() pass resets first,
     * a file that leaves the pack set falls back immediately (the
     * /reload semantics). Restored to the built-ins in {@code finally}
     * - which equals the loaded state byte for byte while datagen is
     * drift-free.
     *
     * @param helper the test harness
     */
    @GameTest(template = "empty")
    public static void palette_datapack_override_precedence_and_fallback(
            GameTestHelper helper) {
        try {
            // A valid energy override: twelve distinct realms, nine
            // grades, floor 0.5, push 0.1 - one file, one track.
            Map<ResourceLocation, JsonElement> override = Map.of(ENERGY_ID,
                    file(hexRange(0x010101, 12), hexRange(0xF1F1F1, 9),
                            0.5D, 0.1D));
            RealmPaletteManager.apply(override);
            helper.assertTrue(
                    RealmTints.getRealmColor(Track.ENERGY, 1) == 0x010101,
                    "the datapack palette wins over the built-in (realm 1)");
            helper.assertTrue(
                    RealmTints.getRealmColor(Track.ENERGY, 12) == 0x0C0C0C,
                    "the datapack palette wins (realm 12)");
            helper.assertTrue(
                    RealmTints.getGradeColor(Track.ENERGY, 9) == 0xF9F9F9,
                    "the override's grade ramp wins (layer1)");
            helper.assertTrue(RealmTints.applyGradeTreatment(
                            Track.ENERGY, 0x646464, 1) == 0x323232,
                    "the override's floor wins (0x646464 at 0.5)");
            helper.assertTrue(
                    RealmTints.getRealmColor(Track.PHYSICAL, 1) == 0xB69472,
                    "the untouched track keeps its built-ins");

            // A malformed file: skipped with a log, track falls back -
            // AND the previous override dies with the pass, because
            // the reset models the pack set going away on /reload.
            Map<ResourceLocation, JsonElement> malformed = Map.of(PHYSICAL_ID,
                    file(jsonArray("not-a-color"), hexRange(0x5A5A5A, 9),
                            0.75D, 0.30D));
            RealmPaletteManager.apply(malformed);
            helper.assertTrue(
                    RealmTints.getRealmColor(Track.PHYSICAL, 1) == 0xB69472,
                    "a malformed palette falls back to the built-in");
            helper.assertTrue(
                    RealmTints.getRealmColor(Track.ENERGY, 1) == 0x4076B5,
                    "the dropped override falls back on the next pass");

            // The empty pass (a pack set with no colors/ folder at all).
            RealmPaletteManager.apply(Map.of());
            helper.assertTrue(
                    RealmTints.getGradeColor(Track.SPIRITUAL, 1) == 0x006AB2,
                    "no palette file at all leaves every path on built-ins");
        } finally {
            RealmPaletteManager.apply(Map.of());
        }
        helper.assertTrue(
                RealmTints.getRealmColor(Track.ENERGY, 1) == 0x4076B5,
                "the window restores the built-ins for the sibling tests");
        helper.succeed();
    }

    /**
     * The A112 sync channel (owner ruling: build it): the packet that
     * ships the server's loaded palettes to a remote client round-trips
     * the wire byte for byte, the decoded rows install through
     * {@code RealmPaletteManager.applyOverrides} with the datapack
     * precedence (overridden track moves, absent track = built-ins),
     * and junk rows - an unknown track id, a palette failing
     * validate() - drop on decode so a broken wire can never crash
     * presentation. The empty packet is the fallback half: every track
     * lands back on the shipped built-ins. Synchronous mutation body
     * with the finally restore (the house rule), so no sibling test
     * can observe the window.
     *
     * @param helper the test harness
     */
    @GameTest(template = "empty")
    public static void palette_sync_packet_roundtrip_and_fallback(
            GameTestHelper helper) {
        try {
            // Server side: no pack override - the packet carries no rows.
            RealmPaletteManager.apply(Map.of());
            helper.assertTrue(
                    RealmPaletteSyncS2C.fromState().rows().isEmpty(),
                    "with no pack override the sync packet carries no rows");

            // One installed override rides fromState() as exactly one row.
            RealmPaletteManager.apply(Map.of(ENERGY_ID,
                    file(hexRange(0x010101, 12), hexRange(0xF1F1F1, 9),
                            0.5D, 0.1D)));
            RealmPaletteSyncS2C sent = RealmPaletteSyncS2C.fromState();
            helper.assertTrue(sent.rows().size() == 1
                            && "energy".equals(sent.rows().get(0).track()),
                    "fromState must carry the overridden track, got "
                            + sent.rows());

            // The wire roundtrip: encode, decode, identical rows.
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            RealmPaletteSyncS2C.encode(sent, buffer);
            RealmPaletteSyncS2C received = RealmPaletteSyncS2C.decode(buffer);
            helper.assertTrue(received.rows().equals(sent.rows()),
                    "the wire roundtrip must preserve every row");

            // Client side: the decoded rows install - the overridden
            // track's realms, grades and treatment knobs all move, the
            // absent tracks land on the built-ins.
            RealmPaletteManager.applyOverrides(received.overrides());
            helper.assertTrue(
                    RealmTints.getRealmColor(Track.ENERGY, 1) == 0x010101,
                    "the synced override must reach the client holder");
            helper.assertTrue(
                    RealmTints.getGradeColor(Track.ENERGY, 9) == 0xF9F9F9,
                    "the synced grade ramp must reach the client holder");
            helper.assertTrue(RealmTints.applyGradeTreatment(
                            Track.ENERGY, 0x646464, 1) == 0x323232,
                    "the synced floor must reach the client holder");
            helper.assertTrue(
                    RealmTints.getRealmColor(Track.PHYSICAL, 1) == 0xB69472,
                    "a track absent from the packet lands on built-ins");
            helper.assertTrue(
                    RealmTints.getGradeColor(Track.SPIRITUAL, 1) == 0x006AB2,
                    "a track absent from the packet lands on built-ins"
                            + " (grade ramp)");

            // A broken wire drops junk rows instead of crashing: an
            // unknown track id, and a palette failing validate().
            RealmPaletteSyncS2C junk = new RealmPaletteSyncS2C(List.of(
                    new RealmPaletteSyncS2C.Row("no-such-track",
                            List.of(0x010101), List.of(0x010101),
                            0.5D, 0.1D),
                    new RealmPaletteSyncS2C.Row("physical",
                            List.of(), List.of(0x010101), 0.5D, 0.1D)));
            helper.assertTrue(junk.overrides().isEmpty(),
                    "unknown tracks and invalid palettes must drop, got "
                            + junk.overrides());

            // The fallback half: an empty packet resets every track.
            RealmPaletteManager.applyOverrides(Map.of());
            helper.assertTrue(
                    RealmTints.getRealmColor(Track.ENERGY, 1) == 0x4076B5,
                    "an empty sync packet falls every track back to"
                            + " built-ins");
        } finally {
            RealmPaletteManager.apply(Map.of());
        }
        helper.assertTrue(
                RealmTints.getRealmColor(Track.ENERGY, 1) == 0x4076B5,
                "the window restores the built-ins for the sibling tests");
        helper.succeed();
    }

    private static JsonObject file(JsonArray realms, JsonArray grades,
                                   double floor, double huePush) {
        JsonObject root = new JsonObject();
        root.add("realms", realms);
        root.add("grades", grades);
        root.addProperty("floor", floor);
        root.addProperty("huePush", huePush);
        return root;
    }

    private static JsonArray hexRange(int start, int count) {
        JsonArray array = new JsonArray();
        for (int index = 0; index < count; index++) {
            array.add(String.format("0x%06X", start + index * 0x010101));
        }
        return array;
    }

    private static JsonArray jsonArray(String... values) {
        JsonArray array = new JsonArray();
        for (String value : values) {
            array.add(value);
        }
        return array;
    }
}
//?}
