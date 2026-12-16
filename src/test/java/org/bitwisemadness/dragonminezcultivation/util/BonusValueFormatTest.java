package org.bitwisemadness.dragonminezcultivation.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Locale;
import org.junit.jupiter.api.Test;

/**
 * Unit suite for the flat-bonus display formatter (owner ruling: a
 * 0.34 bonus must read as 0.34, never as 0).
 */
class BonusValueFormatTest {

    @Test
    void fractionalBonusesShowTwoDecimals() {
        assertEquals("0.34", BonusValueFormat.flat(Locale.US, 0.34D),
                "the owner's example must read in full");
        assertEquals("0.05", BonusValueFormat.flat(Locale.US, 0.05D),
                "a small step must not vanish");
        assertEquals("-0.34", BonusValueFormat.flat(Locale.US, -0.34D),
                "a negative bonus keeps its sign");
        assertEquals("1.50", BonusValueFormat.flat(Locale.US, 1.5D),
                "a half keeps two decimals");
    }

    @Test
    void wholeBonusesKeepTheStockLook() {
        assertEquals("123", BonusValueFormat.flat(Locale.US, 123.0D),
                "integer bonuses must render as DMZ always did");
        assertEquals("0", BonusValueFormat.flat(Locale.US, 0.0D),
                "zero stays zero");
        assertEquals("-123", BonusValueFormat.flat(Locale.US, -123.0D),
                "negative integers keep their sign");
        assertEquals("1000000", BonusValueFormat.flat(Locale.US, 1.0E6D),
                "large integers stay ungrouped like %.0f");
    }
}
