package org.bitwisemadness.dragonminezcultivation.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * The dynamic-size math behind the A39 resize: the stamp clamped by
 * the config ceiling is the size, and a persisted size only ever grows
 * at construction - shrinking waits for the occupancy-aware live pass.
 */
class BackpackSizeTest {

    @Test
    void effectiveClampsTheStampByTheConfigCeiling() {
        assertEquals(27, BackpackSize.effective(40, 27),
                "a stamp above the config ceiling must clamp down");
        assertEquals(10, BackpackSize.effective(10, 27),
                "a stamp under the ceiling stands");
        assertEquals(40, BackpackSize.effective(40, 50),
                "raising the ceiling leaves an under-ceiling stamp at"
                        + " its stamped size");
    }

    @Test
    void absentStampStaysUnstamped() {
        assertEquals(BackpackSize.UNSTAMPED, BackpackSize.effective(-1, 27),
                "no stamp means Sophisticated Backpacks' own sizing runs");
    }

    @Test
    void constructionGrowsNowButNeverShrinks() {
        assertEquals(20, BackpackSize.constructionSize(20, -1),
                "no persisted size means the stamp builds directly");
        assertEquals(20, BackpackSize.constructionSize(20, 10),
                "a raised stamp grows the fresh wrapper immediately");
        assertEquals(20, BackpackSize.constructionSize(10, 20),
                "a lowered ceiling holds the persisted size at construction"
                        + " - the live pass shrinks it into empty space");
    }
}
