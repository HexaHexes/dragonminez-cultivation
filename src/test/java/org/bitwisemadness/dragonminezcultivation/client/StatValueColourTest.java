//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The yellow gate (canon A91): the realm/spiritual factor must
 * not drive stock's value-yellow condition, while stock's own
 * multipliers (form/stack/effects/secondary) keep it. Stock's
 * condition is {@code |m - 1.0| > 0.01} - the {@code differs}
 * threshold at CFR StatsTexts.java:127-129, replicated here
 * because stock's helper cannot link headless.
 */
class StatValueColourTest {

    /** Stock's yellow condition (CFR StatsTexts.java:127-129). */
    private static boolean stockDiffers(double multiplier) {
        return Math.abs(multiplier - 1.0D) > 0.01D;
    }

    @Test
    void realmOnlyMultiplierReadsWhite() {
        // stock 1.0 x realm 1.5 = the infected total our
        // RETURN inject hands the display reads.
        double gated = StatValueColour.gatedMultiplier(1.5D, 1.5D);
        assertEquals(1.0D, gated, 1.0E-9D,
                "ours alone must read back as neutral");
        assertFalse(stockDiffers(gated),
                "realm-only must never take the yellow");
    }

    @Test
    void stockMultiplierKeepsItsYellow() {
        double gated = StatValueColour.gatedMultiplier(1.5D, 1.0D);
        assertEquals(1.5D, gated, 1.0E-9D,
                "no factor of ours leaves the total untouched");
        assertTrue(stockDiffers(gated),
                "a stock multiplier must keep the yellow");
    }

    @Test
    void bothTogetherReadYellowWithFullTotal() {
        // stock 1.1 x realm 1.5 = 1.65: the stock part
        // drives the yellow, so value and "modified x mult"
        // reprint keep the full truthful composite.
        double gated = StatValueColour.gatedMultiplier(1.65D, 1.5D);
        assertEquals(1.65D, gated, 1.0E-9D,
                "the composite must survive for the reprint");
        assertTrue(stockDiffers(gated),
                "stock+realm must stay yellow");
    }

    @Test
    void edgeCases() {
        // A stock-only deviation inside the threshold reads
        // neutral too - exactly what stock itself would show.
        assertEquals(1.0D,
                StatValueColour.gatedMultiplier(1.5075D, 1.5D),
                1.0E-9D,
                "inside stock's threshold the gate must not fire");
        // Degenerate factor: never divide, keep stock's read.
        assertEquals(2.0D,
                StatValueColour.gatedMultiplier(2.0D, 0.0D),
                1.0E-9D,
                "a non-positive factor must leave the total alone");
    }
}
//?}
