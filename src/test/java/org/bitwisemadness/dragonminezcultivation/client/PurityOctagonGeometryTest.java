//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The octagon position math (canon A68): eight corners at a
 * 45-degree step from -90, every corner exactly on its circle, and
 * the order map owning slots 6/7 - the numbers the render's
 * transformed bytecode uses (the mixin feeds these constants into
 * the stock {@code toRadians(STEP * slot - 90)} formula).
 */
class PurityOctagonGeometryTest {

    @Test
    void eightCornersAtFortyFiveDegrees() {
        assertEquals(8, PurityOctagonGeometry.CORNERS);
        assertEquals(45, PurityOctagonGeometry.STEP_DEGREES);
        // The @Constant FIND side must stay the STOCK values -
        // mixing find/replace up makes the injection miss and
        // crashes the client on class load (paid for live).
        assertEquals(6, PurityOctagonGeometry.STOCK_CORNERS,
                "@Constant must find the stock corner count");
        assertEquals(60, PurityOctagonGeometry.STOCK_STEP_DEGREES,
                "@Constant must find the stock angle step");
        assertEquals(-90.0D, PurityOctagonGeometry.angleDegrees(0),
                0.0D);
        // The purity corners: slot 6 due west, slot 7 north-west
        // (screen y-down: sin < 0 is above the centre).
        assertEquals(180.0D, PurityOctagonGeometry.angleDegrees(6),
                0.0D);
        assertEquals(225.0D, PurityOctagonGeometry.angleDegrees(7),
                0.0D);

        // Regularity: every consecutive step is the same 45 degrees,
        // so the shape closes on itself (8 x 45 = 360).
        for (int slot = 0; slot < PurityOctagonGeometry.CORNERS;
                slot++) {
            double delta = PurityOctagonGeometry.angleDegrees(slot + 1)
                    - PurityOctagonGeometry.angleDegrees(slot);
            assertEquals(45.0D, delta, 0.0D,
                    "step after slot " + slot);
        }
    }

    @Test
    void cornersSitOnTheCircle() {
        float radius = 26.0F;
        for (int slot = 0; slot < PurityOctagonGeometry.CORNERS;
                slot++) {
            float[] offset = PurityOctagonGeometry.cornerOffset(slot,
                    radius);
            double length = Math.hypot(offset[0], offset[1]);
            assertEquals(radius, length, 0.001D,
                    "slot " + slot + " must sit on the circle");
        }
        // The two purity corners sit on opposite horizontal halves:
        // slot 6 pure west, slot 7 up-left.
        float[] kpr = PurityOctagonGeometry.cornerOffset(6, radius);
        float[] bpr = PurityOctagonGeometry.cornerOffset(7, radius);
        assertEquals(-radius, kpr[0], 0.001D, "KPR due west");
        assertEquals(0.0F, kpr[1], 0.001F, "KPR level with centre");
        assertTrue(bpr[0] < 0.0F && bpr[1] < 0.0F,
                "BPR must be up-left of the centre");
    }

    @Test
    void orderExtensionOwnsThePuritySlots() {
        // The stock plain-mode map (CFR StatsPage.java:534-541).
        int[] order = {0, 2, 5, 3, 4, 1};
        int[] extended = new int[8];
        System.arraycopy(order, 0, extended, 0, order.length);
        PurityOctagonGeometry.extendOrder(extended);
        assertArrayEquals(new int[]{0, 2, 5, 3, 4, 1, 6, 7}, extended,
                "the stock six slots stay put, 6/7 belong to KPR/BPR");
    }

    @Test
    void fillFollowsTheStockFormula() {
        // Canon A68.1's scenario: chart max 262 (KPR points), a
        // 50-base stock stat, cap 10000 - the stock shape is
        // max x 1.1 below the cap branch (CFR StatsPage.java:519).
        double reference = PurityOctagonGeometry.reference(262, 10000);
        assertEquals(262 * 1.1D, reference, 1.0E-9D,
                "stock reference shape: chart max x 1.1");

        double kpr = PurityOctagonGeometry.fillFraction(262, 262,
                10000);
        double stock = PurityOctagonGeometry.fillFraction(50, 262,
                10000);
        assertTrue(kpr > stock,
                "262 KPR must not render smaller than a 50 stock"
                        + " stat (the A68.1 proportion rule)");

        assertEquals(1.0D, PurityOctagonGeometry.fillFraction(300, 262,
                10000), 1.0E-9D, "fills cap at the ring");
        assertEquals(10000.0D, PurityOctagonGeometry.reference(9500,
                10000), 1.0E-9D,
                "the cap branch engages at 90% of the cap");
    }
}
//?}
