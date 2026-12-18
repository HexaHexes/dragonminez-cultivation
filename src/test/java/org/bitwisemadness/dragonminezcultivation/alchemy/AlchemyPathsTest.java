//? if forge {
package org.bitwisemadness.dragonminezcultivation.alchemy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The A67 refining gates as pure string logic (canons A62, A62.1, A63,
 * A67): which registry ids the alchemy furnace and smoker accept - the
 * eight non-senzu spirit herbs and nothing else - what the blast
 * furnace's spirit-ore id matches, and the three result constants the
 * parallel-branch recipes hang off. No game runtime needed: both gates
 * receive namespace and path as strings, and the two cross-branch ids
 * stay plain strings so this branch compiles and tests without them.
 */
class AlchemyPathsTest {

    private static final String MOD = "dragonminez_cultivation";

    @Test
    void furnaceGateAcceptsTheEightNonSenzuHerbs() {
        String[] herbs = {"zenkai_lotus", "aura_lily", "hermit_fern",
                "kaioshin_fruit", "katchin_sprout", "meteor_flower",
                "namek_moss", "oozaru_root"};
        for (String herb : herbs) {
            assertTrue(AlchemyPaths.refinesHerb(MOD, "spirit_" + herb),
                    herb + " must refine (A62)");
        }
    }

    @Test
    void senzuCropsAndTheirSeedMirrorsNeverRefine() {
        String[] excluded = {"spirit_senzu_blue", "spirit_senzu_red",
                "spirit_senzu_yellow", "spirit_senzu_bean_seeds_blue",
                "spirit_senzu_bean_seeds_red",
                "spirit_senzu_bean_seeds_yellow"};
        for (String path : excluded) {
            assertFalse(AlchemyPaths.refinesHerb(MOD, path),
                    path + " never refines (A62.1)");
        }
    }

    @Test
    void theHerbGateRejectsForeignAndNonHerbPaths() {
        assertFalse(AlchemyPaths.refinesHerb("dragonminez",
                "spirit_zenkai_lotus"), "foreign namespace");
        assertFalse(AlchemyPaths.refinesHerb(MOD, "beast_core"),
                "cores are not herbs");
        assertFalse(AlchemyPaths.refinesHerb(MOD, "oil_ki"),
                "oils are not herbs");
        assertFalse(AlchemyPaths.refinesHerb(MOD, "cobblestone"),
                "vanilla stacks never enter");
        assertFalse(AlchemyPaths.refinesHerb("", ""),
                "unregistered stacks never enter");
        // The spirit materials share the spirit_ prefix (A62/A63): the
        // gate is species membership, so neither can slip in as a herb.
        assertFalse(AlchemyPaths.refinesHerb(MOD, "spirit_ore"),
                "spirit ore refines in the blast furnace only");
        assertFalse(AlchemyPaths.refinesHerb(MOD, "spirit_ingot"),
                "ingots are outputs, never inputs");
        assertFalse(AlchemyPaths.refinesHerb(MOD, "spirit_not_a_species"),
                "prefix alone must not open the gate");
    }

    @Test
    void theBlastGateMatchesExactlyOneStringId() {
        assertTrue(AlchemyPaths.refinesSpiritOre(MOD, "spirit_ore"),
                "the parallel branch's ore refines (A63/A67)");
        assertFalse(AlchemyPaths.refinesSpiritOre(MOD, "spirit_ingot"),
                "ingots are outputs, not inputs");
        assertFalse(AlchemyPaths.refinesSpiritOre(MOD,
                "spirit_zenkai_lotus"), "herbs belong to the furnace");
        assertFalse(AlchemyPaths.refinesSpiritOre("othermod", "spirit_ore"),
                "foreign namespace");
        assertFalse(AlchemyPaths.refinesSpiritOre(MOD, "spirit_ore_chunk"),
                "near ids must not match");
    }

    @Test
    void theResultIdsStayTheCanonConstants() {
        assertEquals("dragonminez_cultivation:liquid_essence",
                AlchemyPaths.LIQUID_ESSENCE_ID);
        assertEquals("dragonminez_cultivation:spirit_ore",
                AlchemyPaths.SPIRIT_ORE_ID);
        assertEquals("dragonminez_cultivation:spirit_ingot",
                AlchemyPaths.SPIRIT_INGOT_ID);
    }
}
//?}
