package org.bitwisemadness.dragonminezcultivation.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Canon A52's inner-aura numbers: the ring radius reproduces DMZ's
 * own aura-scale formula at the shares that keep it inside the
 * innermost drawn layer, and the colour is the beast's realm on the
 * energy ladder (clamped like RealmTints clamps it).
 */
class BeastAuraStyleTest {

    private static final double TOLERANCE = 1.0E-9D;

    /** The DMZ base radius for a 2x2 body: 2 * 0.9 + 0.6. */
    private static final double BASE_2X2 = 2.4D;

    @Test
    void ringRadiusFollowsTheAuraScaleFormula() {
        // Equal power (ratio 1): no multiplier, just base x share.
        assertEquals(BASE_2X2 * 0.45D,
                BeastAuraStyle.ringRadius(2.0D, 2.0D, 1.0D),
                TOLERANCE);
        // Ratio 10: log10 = 1, so the multiplier is 1.5.
        assertEquals(BASE_2X2 * 1.5D * 0.45D,
                BeastAuraStyle.ringRadius(2.0D, 2.0D, 10.0D),
                TOLERANCE);
        // Ratio 1000: log10 = 3, multiplier 2.5.
        assertEquals(BASE_2X2 * 2.5D * 0.45D,
                BeastAuraStyle.ringRadius(2.0D, 2.0D, 1000.0D),
                TOLERANCE);
    }

    @Test
    void ringRadiusClampsTheMultiplierAtThree() {
        // An absurd ratio saturates at DMZ's 3x ceiling, never beyond.
        assertEquals(BASE_2X2 * 3.0D * 0.45D,
                BeastAuraStyle.ringRadius(2.0D, 2.0D, 1.0E12D),
                TOLERANCE);
        // The widest body dimension drives the base radius.
        assertEquals(1.08D, BeastAuraStyle.ringRadius(1.0D, 2.0D, 1.0D),
                TOLERANCE);
    }

    @Test
    void ringRadiusStaysInsideTheInnermostLayer() {
        // DMZ's innermost layer sits at 0.66 x scale; ours at 0.45 x.
        double scale = BeastAuraStyle.ringRadius(2.0D, 2.0D, 100.0D)
                / BeastAuraStyle.RING_SHARE;
        assertEquals(true,
                BeastAuraStyle.ringRadius(2.0D, 2.0D, 100.0D)
                        < scale * 0.66D);
    }

    @Test
    void ringColorIsTheEnergyLadder() {
        assertEquals(0x3E6FA3, BeastAuraStyle.ringColor(1));
        assertEquals(0x73E7FA, BeastAuraStyle.ringColor(12));
        // Realm 0 clamps to the first colour, overflow to the twelfth.
        assertEquals(0x3E6FA3, BeastAuraStyle.ringColor(0));
        assertEquals(0x73E7FA, BeastAuraStyle.ringColor(99));
    }
}
