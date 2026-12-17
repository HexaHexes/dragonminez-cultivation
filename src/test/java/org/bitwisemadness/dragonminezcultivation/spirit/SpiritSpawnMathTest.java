package org.bitwisemadness.dragonminezcultivation.spirit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Unit suite for canon A51's pure curve arithmetic: mock ley readings in,
 * expected herb attempts and promotion chances out, plus the ley-off
 * fallback and the config-curve shapes. No Minecraft and no Sky's Ley
 * Lines types - these grade the exact functions the worldgen feature and
 * the spawn hook call.
 */
class SpiritSpawnMathTest {

    private static final double EPSILON = 1.0E-9D;

    private static final SpiritSpawnMath.Curves LINEAR =
            new SpiritSpawnMath.Curves(1.0D, 0.5D);

    @Test
    void quantityGatesAndPurityEnrichesTheSite() {
        SpiritSpawnMath.Factors dead = SpiritSpawnMath.factors(
                true, 0.0D, 1.0D, false, LINEAR);
        assertEquals(0.0D, dead.quantity(), EPSILON,
                "an off-line quantity must gate the site to zero");
        assertEquals(1.5D, dead.purity(), EPSILON,
                "purity still reports its bonus on a dead-quantity site");
        SpiritSpawnMath.Factors full = SpiritSpawnMath.factors(
                true, 1.0D, 1.0D, false, LINEAR);
        assertEquals(1.0D, full.quantity(), EPSILON,
                "full quantity is the un-scaled base rate");
        assertEquals(1.5D, full.purity(), EPSILON,
                "full purity buys the configured 1.5x bonus");
        SpiritSpawnMath.Factors half = SpiritSpawnMath.factors(
                true, 0.25D, 0.0D, false, LINEAR);
        assertEquals(0.25D, half.quantity(), EPSILON,
                "the linear quantity curve passes the reading through");
        assertEquals(1.0D, half.purity(), EPSILON,
                "zero purity never taxes below the base rate");
        SpiritSpawnMath.Factors lenient = SpiritSpawnMath.factors(
                true, 0.25D, 0.0D, false,
                new SpiritSpawnMath.Curves(2.0D, 0.5D));
        assertEquals(0.0625D, lenient.quantity(), EPSILON,
                "exponent 2 squares the quantity (0.25 -> 0.0625)");
    }

    @Test
    void attemptsScaleWithBothCurvesAndTheFractionRoll() {
        SpiritSpawnMath.Factors full = SpiritSpawnMath.factors(
                true, 1.0D, 1.0D, false, LINEAR);
        assertEquals(1, SpiritSpawnMath.attempts(1.0D, full, 0.5D),
                "a roll at the fraction keeps the whole count");
        assertEquals(2, SpiritSpawnMath.attempts(1.0D, full, 0.0D),
                "a roll under the fraction realizes the extra attempt");
        SpiritSpawnMath.Factors dead = SpiritSpawnMath.factors(
                true, 0.0D, 0.0D, false, LINEAR);
        assertEquals(0, SpiritSpawnMath.attempts(8.0D, dead, 0.99D),
                "a ley-free chunk plants nothing at any base rate");
        SpiritSpawnMath.Factors partial = SpiritSpawnMath.factors(
                true, 0.25D, 1.0D, false, LINEAR);
        // base 4 x 0.25 x 1.5 = 1.5 expected: one whole plus the roll.
        assertEquals(2, SpiritSpawnMath.attempts(4.0D, partial, 0.4D),
                "a roll under the fraction realizes the extra attempt");
        assertEquals(1, SpiritSpawnMath.attempts(4.0D, partial, 0.6D),
                "a roll over the fraction keeps the whole count only");
        assertEquals(0, SpiritSpawnMath.attempts(0.0D, full, 0.0D),
                "a disabled base rate plants nothing");
    }

    @Test
    void beastChanceIsTheBaseScaledByBothCurves() {
        SpiritSpawnMath.Factors full = SpiritSpawnMath.factors(
                true, 1.0D, 1.0D, false, LINEAR);
        assertEquals(0.015D, SpiritSpawnMath.beastChance(0.01D, full),
                EPSILON, "0.01 base at full site reads 0.01 x 1.5");
        SpiritSpawnMath.Factors dead = SpiritSpawnMath.factors(
                true, 0.0D, 1.0D, false, LINEAR);
        assertEquals(0.0D, SpiritSpawnMath.beastChance(0.5D, dead), EPSILON,
                "an off-line site never promotes a beast");
        SpiritSpawnMath.Factors partial = SpiritSpawnMath.factors(
                true, 0.5D, 0.0D, false, LINEAR);
        assertEquals(0.005D, SpiritSpawnMath.beastChance(0.01D, partial),
                EPSILON, "half field halves the chance");
        assertEquals(1.0D, SpiritSpawnMath.beastChance(2.0D, full), EPSILON,
                "an absurd base chance clamps at 1, never above");
        assertEquals(0.0D, SpiritSpawnMath.beastChance(0.0D, full), EPSILON,
                "a disabled chance never promotes");
    }

    @Test
    void unreadableLeyResolvesThroughTheFallbackKnob() {
        SpiritSpawnMath.Factors neutral = SpiritSpawnMath.factors(
                false, 0.0D, 0.0D, false, LINEAR);
        assertEquals(SpiritSpawnMath.Factors.DEAD, neutral,
                "ley off with the fallback down is the dead site");
        assertEquals(0, SpiritSpawnMath.attempts(4.0D, neutral, 0.9D),
                "ley off and fallback down plants no herbs");
        assertEquals(0.0D, SpiritSpawnMath.beastChance(1.0D, neutral),
                EPSILON, "ley off and fallback down promotes no beasts");
        SpiritSpawnMath.Factors stock = SpiritSpawnMath.factors(
                false, 0.0D, 0.0D, true, LINEAR);
        assertEquals(SpiritSpawnMath.Factors.STOCK, stock,
                "ley off with the fallback up is the un-scaled base");
        assertEquals(3, SpiritSpawnMath.attempts(3.0D, stock, 0.9D),
                "the stock fallback runs the base rate exactly");
        assertEquals(0.02D, SpiritSpawnMath.beastChance(0.02D, stock),
                EPSILON, "the stock fallback runs the base chance exactly");
        assertEquals(0, SpiritSpawnMath.attempts(-1.0D, stock, 0.0D),
                "a negative base rate floors at zero attempts");
    }
}
