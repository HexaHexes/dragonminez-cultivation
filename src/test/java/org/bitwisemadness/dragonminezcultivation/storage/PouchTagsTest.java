//? if forge {
package org.bitwisemadness.dragonminezcultivation.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.junit.jupiter.api.Test;

/**
 * A37/A37.1's infusion-to-path map as pure string logic: demonic is
 * the PHYSICAL (body) path, ki - and anything unstamped or unknown,
 * which the pouch tint colours ki - is the ENERGY path; the spiritual
 * path is never reached (A37.1). The tooltip line and the client tint
 * both read this rule, so the pin keeps them agreeing. Guarded with
 * its forge-only subject {@code PouchTags} (house guard, CI: the
 * fabric/neoforge nodes compile no forge-guarded subjects).
 */
class PouchTagsTest {

    @Test
    void demonicReadsBodyAndKiReadsKi() {
        assertEquals(Track.PHYSICAL, PouchTags.pathOf("DEMONIC"),
                "demonic infusion maps to the body path");
        assertEquals(Track.ENERGY, PouchTags.pathOf("KI"),
                "ki infusion maps to the ki path");
    }

    @Test
    void unstampedAndUnknownReadKiLikeTheTintDoes() {
        assertEquals(Track.ENERGY, PouchTags.pathOf(""),
                "an empty stamp reads ki - the tint's default");
        assertEquals(Track.ENERGY, PouchTags.pathOf(null),
                "a missing stamp reads ki, never crashes");
        assertEquals(Track.ENERGY, PouchTags.pathOf("bogus"),
                "an unknown currency falls back to ki, never crashes");
    }
}
//?}
