//? if forge {
package org.bitwisemadness.dragonminezcultivation.alchemy;

import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;

/**
 * The A67 refining gates as PURE string predicates - which registry ids
 * each alchemy machine accepts (canon A67: "only the intended families
 * refine"). The furnace and smoker take the eight non-senzu spirit herbs
 * (A62/A62.1: senzu beans never refine, and their seed mirrors share the
 * senzu path prefix), the blast furnace takes the parallel branch's spirit
 * ore. No Minecraft classes load here, so the unit suite pins the matrix
 * directly; the block entities pass the stack's registry id through.
 *
 * <p>The two parallel-branch ids (spirit ore / ingot) and the liquid
 * essence result are matched as plain strings, exactly like A64's pouch
 * constants: the items may not exist on this branch, and an unregistered
 * id simply never matches (FLAG dependency on feature/liquid-essence).</p>
 */
public final class AlchemyPaths {

    /** The parallel branch's spirit ore item (A63/A66, string-id constant). */
    public static final String SPIRIT_ORE_ID = "dragonminez_cultivation:spirit_ore";

    /** The parallel branch's spirit ingot item (A63, string-id constant). */
    public static final String SPIRIT_INGOT_ID = "dragonminez_cultivation:spirit_ingot";

    /** The refined essence result (A62, string-id constant). */
    public static final String LIQUID_ESSENCE_ID = "dragonminez_cultivation:liquid_essence";

    /**
     * The eight species that refine (A62/A62.1), as plain strings -
     * see {@link #refinesHerb} for why this cannot read
     * {@link SpiritSpecies} at runtime.
     */
    private static final java.util.Set<String> REFINABLE_HERBS =
            java.util.Set.of("zenkai_lotus", "aura_lily", "hermit_fern",
                    "kaioshin_fruit", "katchin_sprout", "meteor_flower",
                    "namek_moss", "oozaru_root");

    private AlchemyPaths() {
    }

    /**
     * The spirit-herb gate shared by the alchemy furnace and the alchemy
     * smoker (canon A67, A62/A62.1): one of OUR {@code spirit_*} items
     * whose species is one of the eight refining crops. Membership, not
     * bare prefix: once the spirit materials shipped, {@code spirit_ore}
     * /{@code spirit_ingot} shared the prefix and slipped through. The
     * set is duplicated as plain strings on purpose - the unit suite has
     * no Minecraft on its runtime classpath, so {@link SpiritSpecies}
     * cannot load here (its entries carry {@code ResourceLocation});
     * drift is pinned from both sides: the unit test asserts these eight
     * refine, and the furnace gametest walks {@code SpiritSpecies.ALL}
     * expecting every non-senzu entry to refine, so a species added to
     * the registry without this set fails the gametest.
     *
     * @param namespace the item's registry namespace
     * @param path the item's registry path
     * @return true when the stack is one of the eight refining herbs
     */
    public static boolean refinesHerb(String namespace, String path) {
        return DragonMineZCultivation.MOD_ID.equals(namespace)
                && path.startsWith(SpiritSpecies.SPIRIT_PREFIX)
                && REFINABLE_HERBS.contains(
                        path.substring(SpiritSpecies.SPIRIT_PREFIX.length()));
    }

    /**
     * The spirit-ore gate of the alchemy blast furnace (canon A67):
     * the exact id, so the gate compiles and tests without the parallel
     * branch and an absent item can never match.
     *
     * @param namespace the item's registry namespace
     * @param path the item's registry path
     * @return true when the stack is the spirit ore id
     */
    public static boolean refinesSpiritOre(String namespace, String path) {
        return SPIRIT_ORE_ID.equals(namespace + ":" + path);
    }
}
//?}
