package org.bitwisemadness.dragonminezcultivation.mixin;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * Canon A107's rename as it ships: the value every covered surface
 * renders ("Multiplier"), the two key-guarded mixins that swap to it
 * are registered, and DMZ's own key is never overridden
 * cross-namespace - A40's rule, because the bare key is shared with
 * the tutorial step title and the customization stat row, which a lang
 * override would rename too. Pure JVM: file reads only, no mixin
 * runtime; the mixins actually applying is client-side and rides the
 * runClient gate.
 */
class MultiplierLabelRenameTest {

    private static final String OUR_KEY =
            "gui.dragonminez_cultivation.character_stats.multiplier";
    private static final String DMZ_KEY =
            "gui.dragonminez.character_stats.tp_multiplier";
    private static final String LANG =
            "src/main/resources/assets/dragonminez_cultivation/lang/en_us.json";
    private static final String MIXINS =
            "src/main/templates/forge/dragonminez_cultivation.mixins.json";

    @Test
    void theLabelReadsMultiplier() {
        Pattern value = Pattern.compile(
                Pattern.quote("\"" + OUR_KEY + "\"")
                        + "\\s*:\\s*\"Multiplier\"");
        assertTrue(value.matcher(read(LANG)).find(),
                "the character screen's line must ship the value"
                        + " \"Multiplier\"");
    }

    @Test
    void theDmzKeyIsNeverOverridden() {
        assertFalse(read(LANG).contains(DMZ_KEY),
                "the shared DMZ key must stay out of our lang - a"
                        + " cross-namespace override would rename the"
                        + " tutorial step title and the customization"
                        + " stat row A40 forbids");
    }

    @Test
    void bothLabelMixinsAreRegistered() {
        String mixins = read(MIXINS);
        assertTrue(
                mixins.contains(
                        "\"client.CharacterStatsMultiplierLabelMixin\""),
                "A40's classic character screen rename must stay"
                        + " registered");
        assertTrue(
                mixins.contains(
                        "\"client.StatsTextsMultiplierLabelMixin\""),
                "A107's stats-frame rename must be registered - the"
                        + " surface A40 never covered");
    }

    /**
     * Resolves a repo-rooted path from any node working dir (the test
     * runs inside {@code versions/<node>}, the sources live at the
     * root), so the pin can never silently read nothing.
     *
     * @param relative the path from the repository root
     * @return the file's text
     */
    private static String read(String relative) {
        Path dir = Paths.get("").toAbsolutePath();
        while (dir != null) {
            Path candidate = dir.resolve(relative);
            if (Files.exists(candidate)) {
                try {
                    return Files.readString(candidate, StandardCharsets.UTF_8);
                } catch (IOException e) {
                    throw new IllegalStateException(
                            "cannot read " + candidate, e);
                }
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("cannot locate " + relative
                + " above " + Paths.get("").toAbsolutePath());
    }
}
