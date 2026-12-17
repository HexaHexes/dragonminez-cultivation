//? if forge {
package org.bitwisemadness.dragonminezcultivation.spirit;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.registry.Items;

/**
 * The natural core drop (issue #2): a spirit beast's death rolls its
 * bloodline class' chance and drops a core stamped from its LIVE state,
 * enriched by the life it lived - an old beast yields a richer core than
 * a fresh one of the same grade. Before this, cores came from commands
 * and dragon wishes only, so no kill paid one.
 */
public final class SpiritCoreDrops {

    private SpiritCoreDrops() {
    }

    /**
     * The death seam: only a promoted mob of ours rolls, and the roll is
     * the class' configured chance against the level's own random.
     *
     * @param event the death carrying the drop list
     */
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!CultivationConfig.enabled() || !CultivationConfig.beastCoreDrops()) {
            return;
        }
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide) {
            return;
        }
        CompoundTag data = readData(mob);
        int classIndex = SpiritRoll.BLOODLINE_CLASSES.indexOf(
                data.getString(SpiritStamps.BLOODLINE_CLASS));
        double chance = GrowthMath.dropChance(
                CultivationConfig.beastCoreDropChances(), classIndex);
        if (!(mob.level().getRandom().nextFloat() < chance)) {
            return;
        }
        ItemStack core = coreStack(mob, data);
        if (core.isEmpty()) {
            return;
        }
        event.getDrops().add(new ItemEntity(mob.level(), mob.getX(),
                mob.getY() + 0.5D, mob.getZ(), core));
    }

    /**
     * The core one beast yields: grade, class and realm straight from
     * its stamps, the two energy fields scaled by the richness its age
     * and progress bought.
     *
     * @param mob the dying beast
     * @return the stamped core stack, empty when the beast carries no roll
     */
    public static ItemStack coreStack(Mob mob) {
        return coreStack(mob, readData(mob));
    }

    /**
     * @param mob the dying beast
     * @param data its stamps
     * @return the stamped core stack, empty when the beast carries no roll
     */
    private static ItemStack coreStack(Mob mob, CompoundTag data) {
        int grade = data.getInt(SpiritStamps.GRADE);
        String bloodline = data.getString(SpiritStamps.BLOODLINE_CLASS);
        if (!SpiritRoll.isGrade(grade) || !SpiritRoll.isBloodlineClass(bloodline)) {
            return ItemStack.EMPTY;
        }
        int realm = data.getInt(SpiritStamps.REALM_STAGE);
        if (realm < SpiritRoll.MIN_GRADE) {
            realm = grade;
        }
        float baseAmount = data.getFloat(SpiritStamps.ENERGY_AMOUNT);
        float baseDensity = data.getFloat(SpiritStamps.ENERGY_DENSITY);
        if (baseAmount <= 0.0F || baseDensity <= 0.0F) {
            SpiritRoll.Roll derived = SpiritRoll.roll(grade, bloodline);
            baseAmount = Math.max(baseAmount, derived.energyAmount());
            baseDensity = Math.max(baseDensity, derived.energyDensity());
        }
        double richness = GrowthMath.richness(SpiritBeastGrowth.ageTicks(mob),
                SpiritBeastGrowth.progress(mob),
                CultivationConfig.beastCoreRichnessPerDay(),
                CultivationConfig.beastCoreRichnessPerProgress(),
                CultivationConfig.beastCoreRichnessCap());
        SpiritRoll.Roll roll = new SpiritRoll.Roll(grade, bloodline, realm,
                baseAmount * (float) richness,
                (float) GrowthMath.coreDensity(baseDensity, richness));
        ItemStack stack = new ItemStack(Items.BEAST_CORE.get());
        stack.setTag(SpiritStamps.stamps(roll));
        return stack;
    }

    /**
     * @param mob the dying beast
     * @return its stamps, never creating anything
     */
    private static CompoundTag readData(Mob mob) {
        return mob.getPersistentData().getCompound(DragonMineZCultivation.MOD_ID);
    }
}
//?}
