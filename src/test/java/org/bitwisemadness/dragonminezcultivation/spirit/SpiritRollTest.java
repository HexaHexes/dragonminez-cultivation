package org.bitwisemadness.dragonminezcultivation.spirit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * The shared roll behind every omitted command argument: the 1-9 / five
 * class bands, the grade-to-stage mirroring issue #2 pins, and the
 * placeholder derivations that grow with both axes.
 */
class SpiritRollTest {

    @Test
    void omittedArgumentsRollInsideTheBands() {
        Random random = new Random(7L);
        for (int i = 0; i < 500; i++) {
            SpiritRoll.Roll roll = SpiritRoll.roll(null, null, random);
            assertTrue(roll.grade() >= SpiritRoll.MIN_GRADE
                            && roll.grade() <= SpiritRoll.MAX_GRADE,
                    "grade out of band: " + roll);
            assertTrue(SpiritRoll.BLOODLINE_CLASSES.contains(roll.bloodlineClass()),
                    "unknown class: " + roll);
            assertEquals(roll.grade(), roll.realmStage(), "stage must mirror the grade");
            assertTrue(roll.energyAmount() > 0.0F, "amount must be positive");
            assertTrue(roll.energyDensity() > 0.0F, "density must be positive");
        }
    }

    @Test
    void givenArgumentsSurviveAndDerivationsGrow() {
        SpiritRoll.Roll given = SpiritRoll.roll(9, "divine");
        assertEquals(9, given.grade());
        assertEquals("divine", given.bloodlineClass());
        assertEquals(9, given.realmStage());

        SpiritRoll.Roll low = SpiritRoll.roll(1, "mortal");
        SpiritRoll.Roll high = SpiritRoll.roll(9, "divine");
        assertTrue(high.energyAmount() > low.energyAmount(),
                "the placeholder amount must grow with the grade");
        assertTrue(high.energyDensity() > low.energyDensity(),
                "the placeholder density must grow with the class");
    }

    @Test
    void classValidationMatchesTheVocabulary() {
        assertTrue(SpiritRoll.isBloodlineClass("mortal"));
        assertTrue(SpiritRoll.isBloodlineClass("divine"));
        assertFalse(SpiritRoll.isBloodlineClass("legendary"));
        assertTrue(SpiritRoll.isGrade(1) && SpiritRoll.isGrade(9));
        assertFalse(SpiritRoll.isGrade(0) || SpiritRoll.isGrade(10));
        // A97.3: the carrier realm band (commands and the beast walk).
        assertTrue(SpiritRoll.isCarrierRealm(1) && SpiritRoll.isCarrierRealm(9));
        assertFalse(SpiritRoll.isCarrierRealm(0)
                || SpiritRoll.isCarrierRealm(10));
    }

    @Test
    void theEnergyStampReadsRealmAndClampsAtTheLadderTop() {
        // A97.3: 100 x realm, clamped at MAX_ENERGY_AMOUNT - a divine
        // band realm (10..12) still reads at most the top amount.
        assertEquals(SpiritRoll.AMOUNT_PER_GRADE,
                SpiritRoll.deriveAt(1, 9, "mortal").energyAmount(),
                "realm 1 reads one step");
        assertEquals(900.0F,
                SpiritRoll.deriveAt(9, 9, "mortal").energyAmount(),
                "realm 9 reads the ladder's top amount");
        assertEquals(SpiritRoll.MAX_ENERGY_AMOUNT,
                SpiritRoll.deriveAt(12, 9, "mortal").energyAmount(),
                "realm 12 clamps at MAX_ENERGY_AMOUNT (FLAG: owner-accepted)");
        assertEquals(SpiritRoll.MAX_ENERGY_AMOUNT,
                SpiritRoll.roll(9, "mortal").energyAmount(),
                "the mirrored roll reads the same top amount");
    }
}
