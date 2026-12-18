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
 * inner aura reads. A52.1 adds the grade on the twin {@code
 * spirit_grade} attribute, which is what the ring's brightness ramp
 * reads - and A97.3 PINS that attribute at 9: the grade dimension is
 * gone, so the aura keeps varying via realm hue with a fixed
 * grade-9 brightness (A97.2's visual).</p>
 */
public final class SpiritBeast {

    /** The vanilla entity tag every promoted beast carries. */
    public static final String TAG = "spirit_beast";

    private SpiritBeast() {
    }

    /**
     * Tags the mob and writes the roll under our mod id, so the live state
     * survives the save and a core drop reads it back; the realm stage
     * also goes onto the syncable attribute for the client
     * aura (A52), and the twin grade attribute pins at 9 (A97.3).
     *
     * @param mob the animal being promoted
     * @param roll the realm / class roll to stamp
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
        AttributeInstance grade = mob.getAttribute(
                CultivationAttributes.SPIRIT_GRADE.get());
        if (grade != null) {
            grade.setBaseValue(SpiritRoll.MAX_REALM);
        }
        SpiritBeastGrowth.onPromote(mob);
    }

    /**
     * The tracking fix-up (A52 / A52.1 + A97.3): a beast promoted before an
     * attribute existed gets its stamp written the moment a player
     * starts watching it, so the dirty attribute flush carries realm
     * and grade to that client even for pre-existing saves. The realm
     * half reads the {@code realm_stage} stamp; the grade half PINS at
     * 9 regardless of any legacy grade NBT (A41.2: that key is never
     * read).
     *
     * @param event the tracking start
     */
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getTarget() instanceof Mob mob)
                || !mob.getTags().contains(TAG)) {
            return;
        }
        CompoundTag data = mob.getPersistentData()
                .getCompound(DragonMineZCultivation.MOD_ID);
        AttributeInstance realm = mob.getAttribute(
                CultivationAttributes.SPIRIT_REALM.get());
        if (realm != null && realm.getBaseValue() < 1.0D) {
            int stage = data.getInt(SpiritStamps.REALM_STAGE);
            if (stage >= 1) {
                realm.setBaseValue(stage);
            }
        }
        AttributeInstance grade = mob.getAttribute(
                CultivationAttributes.SPIRIT_GRADE.get());
        if (grade != null && grade.getBaseValue() < 1.0D) {
            grade.setBaseValue(SpiritRoll.MAX_REALM);
        }
    }
}
//?}
