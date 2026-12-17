package org.bitwisemadness.dragonminezcultivation.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bitwisemadness.dragonminezcultivation.client.color.RealmTints;
import org.junit.jupiter.api.Test;

/**
 * Canon A52's inner-aura numbers: the ring radius reproduces DMZ's
 * own aura-scale formula at the shares that keep it inside the
 * innermost drawn layer, and the colour is the beast's realm on the
 * energy ladder (clamped like RealmTints clamps it), brightened by
 * its grade (A52.1).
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
        // A70 re-picked the ladder: realm 1/12 pins follow the palette.
        assertEquals(0x4076B5, BeastAuraStyle.ringColor(1));
        assertEquals(0x86ECF3, BeastAuraStyle.ringColor(12));
        // Realm 0 clamps to the first colour, overflow to the twelfth.
        assertEquals(0x4076B5, BeastAuraStyle.ringColor(0));
        assertEquals(0x86ECF3, BeastAuraStyle.ringColor(99));
    }

    @Test
    void ringColorBrightensWithGrade() {
        int plain = BeastAuraStyle.ringColor(4);
        // Grade 9 is full brightness: exactly the plain realm colour.
        assertEquals(plain, BeastAuraStyle.ringColor(4, 9));
        // Grade 1 is A35's 75% floor; an unstamped grade stays plain.
        assertEquals(RealmTints.applyGradeIntensity(plain, 1),
                BeastAuraStyle.ringColor(4, 1));
        assertEquals(plain, BeastAuraStyle.ringColor(4, 0));
        assertEquals(plain, BeastAuraStyle.ringColor(4, -3));

        // The ramp climbs with the grade and never overshoots full.
        int previous = -1;
        for (int grade = 1; grade <= 9; grade++) {
            int colour = BeastAuraStyle.ringColor(4, grade);
            int brightness = (colour >> 16 & 0xFF) + (colour >> 8 & 0xFF)
                    + (colour & 0xFF);
            assertTrue(brightness >= previous,
                    "grade " + grade + " must not dim the ring");
            previous = brightness;
        }
        int dim = (BeastAuraStyle.ringColor(4, 1) >> 16 & 0xFF)
                + (BeastAuraStyle.ringColor(4, 1) >> 8 & 0xFF)
                + (BeastAuraStyle.ringColor(4, 1) & 0xFF);
        int bright = (plain >> 16 & 0xFF) + (plain >> 8 & 0xFF)
                + (plain & 0xFF);
        assertTrue(dim < bright, "grade 1 must read visibly dimmer"
                + " than grade 9");
    }
}
