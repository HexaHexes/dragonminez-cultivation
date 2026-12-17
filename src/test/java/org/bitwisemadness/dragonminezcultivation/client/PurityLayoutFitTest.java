//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import com.yami.dmzsparking.menu.CharacterFit;
import com.yami.dmzsparking.menu.FrameRules;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The left plate's owner layout ruling, verified at both plate
 * regimes: the stats block moves up exactly one info-row (into the
 * slot the removed TPs row vacated), rows 6/7 sit at that NEW
 * anchor and the stock-style AP line takes the reclaimed room below
 * row 7 - everything inside the plate at h=200 (uiHeight >= 270)
 * and h=170 (the 240 minimum), the two heights the plate formula
 * ({@code min(200, uiHeight - 70)}) produces.
 *
 * <p>Reads Sparking's own {@code CharacterFit}/{@code FrameRules}
 * (pure geometry - no Minecraft classes), so the numbers are the
 * shipped formulas, not a re-implementation. The glyph heights are
 * the DMZ font's: 9px full size for the rows, ~6px for the
 * 0.65-scaled AP line (the same scale the stock affordable line
 * used in that slot).</p>
 */
class PurityLayoutFitTest {

    /** The full-size glyph height the row text draws at. */
    private static final float ROW_GLYPH = 9.0F;

    /** The AP line's scale, matching the stock line it replaces. */
    private static final float AP_SCALE = 0.65F;

    @Test
    void rowsAndApLineFitBothPlateRegimes() {
        // uiHeight 270 -> plate h = 200; 240 (MIN_HEIGHT) -> h = 170.
        int[][] sizes = {{480, 270}, {427, 240}};
        for (int[] ui : sizes) {
            FrameRules.Box box = FrameRules.plates(ui[0], ui[1]).left();
            String at = ui[0] + "x" + ui[1] + " (h=" + box.h() + "): ";
            assertEquals(ui[1] - 70 >= 200 ? 200 : ui[1] - 70, box.h(),
                    at + "the plate must be in one of the two regimes");

            // The move: exactly one info-row pitch, so the band lands
            // on the slot the removed TPs row left vacant and still
            // clears the info row above it.
            float gap = FrameRules.pitch(11, box);
            float band = CharacterFit.statsBand(box) - gap;
            assertEquals(
                    CharacterFit.statsInfoRow(box, 3)
                            + 3.0F * CharacterFit.k(box),
                    band, 0.001F, at + "band must fill the TP gap");
            assertTrue(band >= CharacterFit.statsInfoRow(box, 2)
                            + ROW_GLYPH,
                    at + "band must clear the last info row");

            // The buy chips keep their relations to band and row 0.
            float buy = CharacterFit.statsBuyRow(box) - gap;
            assertTrue(band + 14.0F <= buy - 1.0F,
                    at + "band must clear the buy chips");
            assertTrue(buy - 1.0F + 10.0F
                            <= CharacterFit.statsStatRow(box, 0) - gap - 2.0F,
                    at + "buy chips must clear the first stat row");

            // Rows 6/7 at the new anchor: full-size glyphs fit.
            float row6 = CharacterFit.statsStatRow(box, 6) - gap;
            float row7 = CharacterFit.statsStatRow(box, 7) - gap;
            assertTrue(row7 + ROW_GLYPH <= box.bottom(),
                    at + "row 7 must fit the plate");

            // The stock-style AP line in the reclaimed room: below
            // row 7's glyphs, at the old affordable line's slot,
            // scaled like that line so it ends inside the plate.
            float apY = CharacterFit.statsCostRow(box)
                    + 9.0F * CharacterFit.k(box);
            assertTrue(apY >= row7 + ROW_GLYPH,
                    at + "AP line must clear row 7");
            assertTrue(apY + ROW_GLYPH * AP_SCALE <= box.bottom(),
                    at + "AP line must fit the plate");

            // The + buttons (stock geometry, rows 5-7 at the new
            // anchor) each clear the row below them.
            int plusH = Math.min(11,
                    Math.round(FrameRules.pitch(12, box)));
            assertTrue(Math.round(CharacterFit.statsStatRow(box, 5) - gap)
                            - 2 + plusH <= row6,
                    at + "row 5's + must clear row 6");
            assertTrue(Math.round(row6) - 2 + plusH <= row7,
                    at + "row 6's + must clear row 7");
            assertTrue(Math.round(row7) - 2 + plusH <= apY,
                    at + "row 7's + must clear the AP line");
        }
    }
}
//?}
