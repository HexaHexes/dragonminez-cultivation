package org.bitwisemadness.dragonminezcultivation.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Locale;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Unit suite for the display-precision holder (issue #4 box 4): the shipped
 * default reproduces the strings the hardcoded {@code %.3f} sites printed,
 * 0/2/4 change a fraction correctly, and whole numbers stay whole.
 */
class DisplayPrecisionTest {

    @AfterEach
    void restoreTheShippedDefault() {
        DisplayPrecision.setDecimals(DisplayPrecision.DEFAULT);
    }

    @Test
    void defaultReproducesTheShippedStrings() {
        assertEquals(3, DisplayPrecision.decimals(), "the shipped default is 3");
        assertEquals("0.345", BonusValueFormat.flat(Locale.US, 0.345D),
                "the default must read the owner's three-decimal example in full");
        assertEquals("1.500", BonusValueFormat.flat(Locale.US, 1.5D),
                "the default must keep the padded half the shipped code printed");
        assertEquals("1.015", DisplayPrecision.format(Locale.US, 1.015D),
                "the default must keep the realm step digit the stock %.2f lost");
        assertEquals("123", BonusValueFormat.flat(Locale.US, 123.0D),
                "whole numbers keep the stock look at the default");
    }

    @Test
    void precisionZeroPrintsFractionsWhole() {
        DisplayPrecision.setDecimals(0);
        assertEquals(0, DisplayPrecision.decimals());
        assertEquals("0", DisplayPrecision.format(Locale.US, 0.345D),
                "precision 0 must round a fraction away");
        assertEquals("2", DisplayPrecision.format(Locale.US, 1.5D),
                "precision 0 must round to the nearest whole number");
        assertEquals("2", BonusValueFormat.flat(Locale.US, 1.5D),
                "the flat formatter rides the same knob");
        assertEquals("123", BonusValueFormat.flat(Locale.US, 123.0D),
                "whole numbers are unchanged at precision 0");
    }

    @Test
    void precisionTwoAndFourDifferFromEachOtherAndTheDefault() {
        DisplayPrecision.setDecimals(2);
        assertEquals("0.35", DisplayPrecision.format(Locale.US, 0.345D),
                "precision 2 must stop at two decimals");
        assertEquals("0.35", BonusValueFormat.flat(Locale.US, 0.345D),
                "the flat formatter rides the same knob");
        DisplayPrecision.setDecimals(4);
        assertEquals("0.3450", DisplayPrecision.format(Locale.US, 0.345D),
                "precision 4 must add a fourth digit");
        assertEquals("1.5000", BonusValueFormat.flat(Locale.US, 1.5D),
                "the flat formatter rides the same knob");
        assertEquals("123", BonusValueFormat.flat(Locale.US, 123.0D),
                "whole numbers are unchanged at precision 4");
    }

    @Test
    void theKnobIsClampedToTheConfigRange() {
        DisplayPrecision.setDecimals(-1);
        assertEquals(DisplayPrecision.MIN, DisplayPrecision.decimals(),
                "a value below the range must clamp to 0");
        DisplayPrecision.setDecimals(9);
        assertEquals(DisplayPrecision.MAX, DisplayPrecision.decimals(),
                "a value above the range must clamp to 4");
    }
}
