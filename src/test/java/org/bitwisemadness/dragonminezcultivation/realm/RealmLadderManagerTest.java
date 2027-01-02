package org.bitwisemadness.dragonminezcultivation.realm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/**
 * The realm datapack schema and decision 9's crash-free reload (box
 * 30): a well-formed {@code realms/<track>.json} loads with the codec
 * defaults, while every malformed shape is logged and skipped - never
 * crashing the reload and never evicting the previously loaded ladder.
 * Foreign namespaces and unknown track ids stay out of our business.
 *
 * <p>Keys arrive folder-stripped: {@code SimpleJsonResourceReloadListener}
 * hands {@code apply} ids rebuilt without the {@code realms/} prefix, so
 * the map keys here are bare track ids - exactly what
 * {@link RealmLadderManager} dispatches on.</p>
 */
class RealmLadderManagerTest {

    private static final String NS = "dragonminez_cultivation";

    /**
     * @param full a constant {@code ns:path} string (the two-arg
     *     constructor is private on 1.21+, so every node parses)
     * @return the parsed id
     */
    private static ResourceLocation id(String full) {
        return Objects.requireNonNull(ResourceLocation.tryParse(full),
                "constant resource id must parse: " + full);
    }

    private static Map<ResourceLocation, JsonElement> file(
            String track, String json) {
        Map<ResourceLocation, JsonElement> files = new HashMap<>();
        files.put(id(NS + ":" + track), JsonParser.parseString(json));
        return files;
    }

    private static final String GOOD_PHYSICAL = "{\"tiers\":["
            + "{\"id\":\"mortal\",\"name\":\"Mortal\"},"
            + "{\"id\":\"ascendant\",\"name\":\"Ascendant\","
            + "\"tribulation\":true}]}";

    @Test
    void aWellFormedLadderLoads() {
        RealmLadderManager manager = new RealmLadderManager();
        manager.apply(file("physical", GOOD_PHYSICAL));
        RealmLadder ladder = manager.requireLadder(Track.PHYSICAL);
        assertEquals(2, ladder.tiers().size(), "both tiers parse");
        assertEquals("mortal", ladder.tier(0).id(), "ordered, lowest first");
        assertEquals(Tier.DEFAULT_LAYERS, ladder.tier(0).layers(),
                "layers defaults to the grade count");
        assertEquals(1, ladder.lastIndex(), "the breakthrough ceiling");
        assertEquals(0, ladder.indexOf("mortal"), "id lookup by tier id");
        assertEquals(-1, ladder.indexOf("nope"), "absent ids return -1");
        assertTrue(ladder.tier(1).tribulation(), "the flag parses");
    }

    @Test
    void aMalformedFileIsSkippedAndThePreviousLadderSurvives() {
        RealmLadderManager manager = new RealmLadderManager();
        manager.apply(file("physical", GOOD_PHYSICAL));
        RealmLadder before = manager.requireLadder(Track.PHYSICAL);
        // A tier without its stable id: the codec fails the whole file.
        manager.apply(file("physical",
                "{\"tiers\":[{\"name\":\"NoId\"}]}"));
        assertEquals(before, manager.requireLadder(Track.PHYSICAL),
                "log-and-skip: a bad file never evicts the loaded ladder");
    }

    @Test
    void anEmptyLadderIsSkipped() {
        RealmLadderManager manager = new RealmLadderManager();
        manager.apply(file("energy", "{\"tiers\":[]}"));
        assertTrue(manager.ladder(Track.ENERGY).isEmpty(),
                "a ladder with no tiers loads nothing");
    }

    @Test
    void foreignNamespacesAndUnknownTracksAreIgnored() {
        RealmLadderManager manager = new RealmLadderManager();
        // Right shape, wrong namespace: none of our business.
        Map<ResourceLocation, JsonElement> foreign = new HashMap<>();
        foreign.put(id("othermod:physical"),
                JsonParser.parseString(GOOD_PHYSICAL));
        manager.apply(foreign);
        assertTrue(manager.ladder(Track.PHYSICAL).isEmpty(),
                "foreign realms/ files are never read");
        // Right namespace, wrong track id: warned about, skipped.
        manager.apply(file("banana", GOOD_PHYSICAL));
        assertTrue(manager.ladder(Track.PHYSICAL).isEmpty()
                        && manager.ladder(Track.ENERGY).isEmpty()
                        && manager.ladder(Track.SPIRITUAL).isEmpty(),
                "an unknown track id loads no ladder");
    }

    @Test
    void requireLadderExplainsAMissingTrack() {
        RealmLadderManager manager = new RealmLadderManager();
        IllegalStateException failure = assertThrows(
                IllegalStateException.class,
                () -> manager.requireLadder(Track.ENERGY));
        assertTrue(failure.getMessage().contains("energy"),
                "the failure names the track that never loaded");
    }

    @Test
    void crossGatesAndDivineFlagsParse() {
        RealmLadderManager manager = new RealmLadderManager();
        manager.apply(file("spiritual", "{\"tiers\":["
                + "{\"id\":\"god\",\"name\":\"God\",\"divine\":true,"
                + "\"crossGate\":{\"track\":\"physical\","
                + "\"tier\":\"mortal\"}}]}"));
        Tier tier = manager.requireLadder(Track.SPIRITUAL).tier(0);
        assertTrue(tier.divine(), "the divine band parses");
        assertTrue(tier.crossGate().isPresent(), "the cross-gate parses");
        assertEquals("physical", tier.crossGate().get().track(),
                "the other track survives the round trip");
        assertEquals("mortal", tier.crossGate().get().tier(),
                "the required tier survives the round trip");
    }
}
