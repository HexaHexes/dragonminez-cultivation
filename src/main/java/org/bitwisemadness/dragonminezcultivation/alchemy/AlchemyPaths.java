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

    private AlchemyPaths() {
    }

    /**
     * The spirit-herb gate shared by the alchemy furnace and the alchemy
     * smoker (canon A67, A62/A62.1): one of OUR {@code spirit_*} items,
     * excluding every {@code spirit_senzu*} path - the three senzu crop
     * items and their three seed mirrors never refine.
     *
     * @param namespace the item's registry namespace
     * @param path the item's registry path
     * @return true when the stack is a non-senzu spirit herb
     */
    public static boolean refinesHerb(String namespace, String path) {
        return DragonMineZCultivation.MOD_ID.equals(namespace)
                && path.startsWith(SpiritSpecies.SPIRIT_PREFIX)
                && !path.startsWith(SpiritSpecies.SPIRIT_PREFIX + "senzu");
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
