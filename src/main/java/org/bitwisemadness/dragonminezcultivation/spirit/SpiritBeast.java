//? if forge {
package org.bitwisemadness.dragonminezcultivation.spirit;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Mob;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;

/**
 * Promotion in place (issue #2): the animal keeps its body and gains the
 * spirit tag plus the persistent stamps a core drop reads at death. No
 * rename, scale or aura yet - those are later milestones.
 */
public final class SpiritBeast {

    /** The vanilla entity tag every promoted beast carries. */
    public static final String TAG = "spirit_beast";

    private SpiritBeast() {
    }

    /**
     * Tags the mob and writes the roll under our mod id, so the live state
     * survives the save and a core drop reads it back.
     *
     * @param mob the animal being promoted
     * @param roll the grade / class roll to stamp
     */
    public static void promote(Mob mob, SpiritRoll.Roll roll) {
        mob.addTag(TAG);
        CompoundTag data = mob.getPersistentData();
        data.put(DragonMineZCultivation.MOD_ID, SpiritStamps.stamps(roll));
    }
}
//?}
