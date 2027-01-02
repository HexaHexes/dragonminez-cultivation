//? if forge {
package org.bitwisemadness.dragonminezcultivation.progression;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * The skill ladder's min math (issue #4, box 30): the reachable rung is
 * {@code min(entry max level, cultivation ceiling)} - a max-level-3
 * skill stops at three regardless of realm - and levels pop while
 * banked XP covers them, with the remainder kept so XP banks past the
 * rung and the backlog pops the moment cultivation grows the ceiling.
 * Pure numbers, so the suite runs without a player or a loader.
 */
class SkillProgressTest {

    private static final double EPSILON = 1.0E-9D;

    @Test
    void theRungIsTheLowerOfEntryMaxAndCeiling() {
        assertEquals(3, SkillProgress.reachableRung(3, 10),
                "the entry's own max pins a max-level-3 skill");
        assertEquals(5, SkillProgress.reachableRung(10, 5),
                "the cultivation ceiling pins below the entry max");
        assertEquals(7, SkillProgress.reachableRung(7, 7),
                "equal bounds pass through untouched");
    }

    @Test
    void levelsPopWhileBankedXpCoversThem() {
        SkillProgress.LevelPop pop = SkillProgress.pop(0, 10, 25.0D, 10.0D);
        assertEquals(2, pop.level(), "two thresholds banked = two levels");
        assertEquals(5.0D, pop.banked(), EPSILON,
                "the remainder stays banked for the next grant");
    }

    @Test
    void bankedXpPilesUpAtTheRung() {
        SkillProgress.LevelPop pop = SkillProgress.pop(2, 3, 999.0D, 10.0D);
        assertEquals(3, pop.level(), "the rung stops the climb");
        assertEquals(999.0D - 10.0D, pop.banked(), EPSILON,
                "XP keeps banking past the rung instead of vanishing");
    }

    @Test
    void subThresholdXpNeverLevels() {
        SkillProgress.LevelPop pop = SkillProgress.pop(4, 9, 9.999D, 10.0D);
        assertEquals(4, pop.level(), "one threshold short is no level");
        assertEquals(9.999D, pop.banked(), EPSILON,
                "nothing is consumed below the threshold");
    }

    @Test
    void theBacklogPopsWhenTheCeilingGrows() {
        SkillProgress.LevelPop stalled =
                SkillProgress.pop(3, 3, 35.0D, 10.0D);
        assertEquals(3, stalled.level(), "banked at the rung: no levels");
        assertEquals(35.0D, stalled.banked(), EPSILON,
                "the full backlog is kept while stalled");
        SkillProgress.LevelPop resumed =
                SkillProgress.pop(stalled.level(), 7, stalled.banked(), 10.0D);
        assertEquals(6, resumed.level(),
                "the same backlog pops the levels the grown rung covers");
        assertEquals(5.0D, resumed.banked(), EPSILON,
                "35 banked covers three levels and leaves 5");
    }
}
//?}
