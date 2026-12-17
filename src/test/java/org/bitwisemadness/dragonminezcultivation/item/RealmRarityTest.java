package org.bitwisemadness.dragonminezcultivation.item;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * A16's rarity band edges as pure arithmetic: the four bands divide the
 * ladder's tier count, the ruling's 0-1 / 2-3 / 4-5 / 6+ default is this
 * same shape at an 8-tier ladder, and an unusable count reads COMMON.
 */
class RealmRarityTest {

    @Test
    void twelveTierLadderEdges() {
        assertEquals(0, RealmRarity.band(0, 12), "0 reads COMMON");
        assertEquals(0, RealmRarity.band(2, 12), "0-2 COMMON");
        assertEquals(1, RealmRarity.band(3, 12), "3-5 UNCOMMON");
        assertEquals(1, RealmRarity.band(5, 12));
        assertEquals(2, RealmRarity.band(6, 12), "6-8 RARE");
        assertEquals(2, RealmRarity.band(8, 12));
        assertEquals(3, RealmRarity.band(9, 12), "9+ EPIC");
        assertEquals(3, RealmRarity.band(11, 12));
        assertEquals(3, RealmRarity.band(12, 12), "a 1-based top stage still reads EPIC");
        assertEquals(3, RealmRarity.band(99, 12), "overflow clamps to EPIC");
        assertEquals(0, RealmRarity.band(-4, 12), "a bad stamp reads COMMON");
    }

    @Test
    void eightTierLadderMatchesTheRulingDefault() {
        assertEquals(0, RealmRarity.band(0, 8), "0-1 COMMON");
        assertEquals(0, RealmRarity.band(1, 8));
        assertEquals(1, RealmRarity.band(2, 8), "2-3 UNCOMMON");
        assertEquals(1, RealmRarity.band(3, 8));
        assertEquals(2, RealmRarity.band(4, 8), "4-5 RARE");
        assertEquals(2, RealmRarity.band(5, 8));
        assertEquals(3, RealmRarity.band(6, 8), "6+ EPIC");
        assertEquals(3, RealmRarity.band(7, 8));
    }

    @Test
    void unusableLadderReadsCommon() {
        assertEquals(0, RealmRarity.band(9, 0), "no ladder, no crash");
        assertEquals(0, RealmRarity.band(9, -3));
    }
}
