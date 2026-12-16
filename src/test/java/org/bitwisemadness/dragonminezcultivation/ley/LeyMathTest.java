package org.bitwisemadness.dragonminezcultivation.ley;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Unit suite for the ley economy's pure arithmetic (the ley spec's model):
 * purity from fake field readings, the purity-scaled rate, the pool draw
 * clamps and the raw-to-progress conversion. No Minecraft and no Sky's Ley
 * Lines types - these grade the exact functions the interop seam calls.
 */
class LeyMathTest {

    private static final double EPSILON = 1.0E-9D;

    @Test
    void purityIsTheNexusShareOfTheLocalField() {
        // A nexus-fed spot: everything gathered comes from the nexus.
        assertEquals(1.0D, LeyMath.purity(0.6D, 0.6D), EPSILON,
                "a nexus supplying the whole field is fully pure");
        // A line-fed spot at the same strength gathers nothing here.
        assertEquals(0.0D, LeyMath.purity(0.6D, 0.0D), EPSILON,
                "a line-fed spot must read 0 purity at equal strength");
        // The same strength split between the two reads as its share.
        assertEquals(0.5D, LeyMath.purity(0.6D, 0.3D), EPSILON,
                "purity is the gathered share of the local field");
        // Off-line: nothing gathered, nothing pure - never NaN.
        assertEquals(0.0D, LeyMath.purity(0.0D, 0.0D), EPSILON,
                "an off-line reading must answer exactly 0, not NaN");
        // Clamps: a noisy ratio can neither exceed 1 nor go negative.
        assertEquals(1.0D, LeyMath.purity(0.2D, 0.5D), EPSILON,
                "purity clamps at 1.0");
        assertEquals(0.0D, LeyMath.purity(0.5D, -1.0D), EPSILON,
                "a negative share floors at 0");
    }

    @Test
    void rateAddsThePurityBonusOnTopOfOne() {
        assertEquals(1.0D, LeyMath.rate(0.0D, 0.5D), EPSILON,
                "an off-line sit must stay exactly neutral");
        assertEquals(1.5D, LeyMath.rate(1.0D, 0.5D), EPSILON,
                "the shipped default puts a perfect nexus at 1.5x");
        assertEquals(2.0D, LeyMath.rate(1.0D, 1.0D), EPSILON,
                "scale 1.0 is the doubling calibration point");
        assertEquals(1.25D, LeyMath.rate(0.5D, 0.5D), EPSILON,
                "half purity buys half the bonus");
        assertEquals(1.0D, LeyMath.rate(1.0D, 0.0D), EPSILON,
                "scale 0 disables the bonus without disabling the mod");
        assertEquals(1.0D, LeyMath.rate(-1.0D, 0.5D), EPSILON,
                "a bad reading floors at neutral, never below");
    }

    @Test
    void drawClampsToTheFieldAndThePool() {
        assertEquals(0.0D, LeyMath.draw(1.0D, 0.0D, 100.0D), EPSILON,
                "an off-line spot draws nothing");
        assertEquals(0.0D, LeyMath.draw(1.0D, 1.0D, 0.0D), EPSILON,
                "an empty pool draws nothing");
        assertEquals(1.0D, LeyMath.draw(1.0D, 1.0D, 100.0D), EPSILON,
                "a full field draws the requested amount");
        assertEquals(0.5D, LeyMath.draw(1.0D, 0.5D, 100.0D), EPSILON,
                "the field scales the request");
        assertEquals(0.25D, LeyMath.draw(1.0D, 1.0D, 0.25D), EPSILON,
                "an over-draw takes exactly the pool remainder");
        assertEquals(0.0D, LeyMath.draw(0.0D, 1.0D, 100.0D), EPSILON,
                "a disabled knob draws nothing");
    }

    @Test
    void progressConvertsDrawnRawAtTheConfiguredRate() {
        assertEquals(2.0D, LeyMath.progress(1.0D, 2.0D), EPSILON,
                "two progress per raw at conversion 2");
        assertEquals(1.0D, LeyMath.progress(1.0D, 1.0D), EPSILON,
                "the shipped default is one for one");
        assertEquals(0.0D, LeyMath.progress(0.0D, 1.0D), EPSILON,
                "no draw buys no progress");
        assertEquals(0.0D, LeyMath.progress(-1.0D, 1.0D), EPSILON,
                "a negative draw never pays");
        assertEquals(0.0D, LeyMath.progress(1.0D, -1.0D), EPSILON,
                "a negative conversion floors at 0");
    }

    @Test
    void settlementOwesThePoolNothingUntilThePayoutLands() {
        // Nothing drawn: the neutral sites never reserve, so they owe
        // the pool no settlement either.
        assertEquals(LeyMath.Settlement.NONE, LeyMath.settlement(false, false),
                "a refused payout with no draw settles nothing");
        assertEquals(LeyMath.Settlement.NONE, LeyMath.settlement(false, true),
                "a landed payout with no draw settles nothing");
        // The reservation commits only with the payout that landed.
        assertEquals(LeyMath.Settlement.SPEND, LeyMath.settlement(true, true),
                "a landed payout spends its reservation");
        // A refused payout owes the reservation back to raw (ley v1.1).
        assertEquals(LeyMath.Settlement.RETURN, LeyMath.settlement(true, false),
                "a refused payout returns its reservation to raw");
    }
}
