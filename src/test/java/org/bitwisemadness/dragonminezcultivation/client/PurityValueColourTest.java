//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * The stats-panel VALUE colour (canon A78): stock's value rule
 * is {@code hasMult ? 0xFFFF00 : 16766891} - yellow only when
 * a total multiplier boosts the printed number (CFR
 * StatsTexts.java:228-229 / CharacterStatsScreen.java:
 * 553-554) - and purity slots have no multiplier feed, so the
 * value must sit on stock's neutral member and never on the
 * yellow that A68's wrong {@code points > 0} pivot produced on
 * every cultivated KPR/BPR row (the owner's A78 report). The
 * holder is Minecraft-free precisely so this suite can link
 * it: {@code PurityRows} reaches the client player and cannot
 * load headless.
 */
class PurityValueColourTest {

    @Test
    void valueColourIsStocksNeutralMember() {
        // The exact neutral literal stock's two value loops
        // return (StatsTexts.statColour's else-branch and the
        // character screen's hasMult ternary).
        assertEquals(16766891, PurityValueColour.statColour(),
                "the value must take stock's neutral member");
        // The composition the Sparks list row draws with its
        // alpha prefix (CFR StatsPage.java:428 ORs 0xFF000000).
        assertEquals(0xFFFFD7AB,
                0xFF000000 | PurityValueColour.statColour(),
                "the composed on-screen colour must be stock's");
        // The boosted-member yellow A68 emitted for points > 0
        // - the bug canon A78 reports (KPR/BPR rendered yellow
        // while STR..ENE rendered neutral on the same panel).
        assertNotEquals(16776960, PurityValueColour.statColour(),
                "a purity value never carries a multiplier, so "
                        + "it must never take the yellow flag");
    }
}
//?}
