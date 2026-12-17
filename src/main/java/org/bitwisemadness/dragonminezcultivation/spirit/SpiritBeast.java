//? if forge {
package org.bitwisemadness.dragonminezcultivation.spirit;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraftforge.event.entity.player.PlayerEvent;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.attribute.CultivationAttributes;

/**
 * Promotion in place (issue #2): the animal keeps its body and gains the
 * spirit tag plus the persistent stamps a core drop reads at death. No
 * rename, scale or aura yet - those are later milestones.
 *
 * <p>The realm also lands on the syncable {@code spirit_realm}
 * attribute (canon A52): the tag and the persistent NBT are
 * server-side only, while the attribute is the channel
 * {@code ServerEntity} flushes to tracking clients - the value the
 * inner aura reads.</p>
 */
public final class SpiritBeast {

    /** The vanilla entity tag every promoted beast carries. */
    public static final String TAG = "spirit_beast";

    private SpiritBeast() {
    }

    /**
     * Tags the mob and writes the roll under our mod id, so the live state
     * survives the save and a core drop reads it back; the realm stage
     * also goes onto the syncable attribute for the client aura (A52).
     *
     * @param mob the animal being promoted
     * @param roll the grade / class roll to stamp
     */
    public static void promote(Mob mob, SpiritRoll.Roll roll) {
        mob.addTag(TAG);
        CompoundTag data = mob.getPersistentData();
        data.put(DragonMineZCultivation.MOD_ID, SpiritStamps.stamps(roll));
        AttributeInstance realm = mob.getAttribute(
                CultivationAttributes.SPIRIT_REALM.get());
        if (realm != null) {
            realm.setBaseValue(roll.realmStage());
        }
        SpiritBeastGrowth.onPromote(mob);
    }

    /**
     * The tracking fix-up (A52): a beast promoted before the realm
     * attribute existed gets its stamp written the moment a player
     * starts watching it, so the dirty attribute flush carries the
     * realm to that client even for pre-existing saves.
     *
     * @param event the tracking start
     */
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getTarget() instanceof Mob mob)
                || !mob.getTags().contains(TAG)) {
            return;
        }
        AttributeInstance realm = mob.getAttribute(
                CultivationAttributes.SPIRIT_REALM.get());
        if (realm == null || realm.getBaseValue() >= 1.0D) {
            return;
        }
        CompoundTag data = mob.getPersistentData()
                .getCompound(DragonMineZCultivation.MOD_ID);
        int stage = data.getInt(SpiritStamps.REALM_STAGE);
        if (stage >= 1) {
            realm.setBaseValue(stage);
        }
    }
}
//?}
