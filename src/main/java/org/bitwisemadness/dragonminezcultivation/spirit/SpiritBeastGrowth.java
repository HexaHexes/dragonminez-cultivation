//? if forge {
package org.bitwisemadness.dragonminezcultivation.spirit;

import com.dragonminez.common.init.EntityAttributes;
import com.dragonminez.common.init.MainAttributes;
import com.dragonminez.common.init.entities.MobBattlePowerHelper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.attribute.CultivationAttributes;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.growth.AttributeWrites;

/**
 * The growth runtime (issue #2 + A97.3's realm rename): a spirit beast's
 * age accrues while it ticks, its within-realm progress promotes it when
 * a threshold fills,
 * and every pass re-derives the DMZ stat boosts from the live realm plus
 * progress - the reason two same-realm beasts read different battle
 * power. The walked axis is the retired GRADE walk renamed: realm
 * mirrored grade, so the numbers are identical and the walk caps at
 * realm 9 (A97.3); the syncable SPIRIT_GRADE attribute pins at 9 for
 * the aura's fixed brightness (grade-9 visual, A97.2/A97.3). The curves
 * live in {@link GrowthMath}; this class only carries
 * them on the mob's persistent data and writes the attributes back.
 */
public final class SpiritBeastGrowth {

    /** Ticks of life the mob's persistent data has seen. */
    public static final String AGE_TICKS = "age_ticks";
    /** Within-realm cultivation progress, 0 until the next realm fills. */
    public static final String GROWTH_PROGRESS = "growth_progress";
    /** The one modifier identity the growth stat pass owns. */
    private static final String STAT_SOURCE = "beast_growth";

    private SpiritBeastGrowth() {
    }

    /**
     * Promotion's growth half: the mob starts at age zero with an empty
     * progress bank and wears its first stat pass, so the realm it
     * spawned with already reads as power.
     *
     * @param mob the freshly promoted beast
     */
    public static void onPromote(Mob mob) {
        CompoundTag data = growthData(mob);
        if (!data.contains(AGE_TICKS)) {
            data.putLong(AGE_TICKS, 0L);
        }
        if (!data.contains(GROWTH_PROGRESS)) {
            data.putFloat(GROWTH_PROGRESS, 0.0F);
        }
        applyStats(mob);
    }

    /**
     * The light cadence: one instanceof and one tag lookup per ticking
     * living entity, full work only on each beast's own interval - loaded
     * chunks only, which is the issue's performance rule.
     *
     * @param event the living tick
     */
    public static void onLivingTick(LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide) {
            return;
        }
        if (!mob.isAlive() || !mob.getTags().contains(SpiritBeast.TAG)) {
            return;
        }
        if (!CultivationConfig.enabled() || !CultivationConfig.beastGrowthEnabled()) {
            return;
        }
        int interval = CultivationConfig.beastAgeIntervalTicks();
        if (interval <= 0 || mob.tickCount % interval != 0) {
            return;
        }
        accrue(mob, interval);
    }

    /**
     * Ages the mob by the ticks, walks its progress at the rate the
     * current realm sets, and applies whatever the walk bought.
     *
     * @param mob the growing beast
     * @param ticks the ticks to age by
     */
    public static void accrue(Mob mob, int ticks) {
        if (ticks <= 0) {
            return;
        }
        CompoundTag data = growthData(mob);
        data.putLong(AGE_TICKS, data.getLong(AGE_TICKS) + ticks);
        GrowthMath.Advance advance = GrowthMath.advance(realm(data),
                data.getFloat(GROWTH_PROGRESS), ticks,
                CultivationConfig.beastGradeUpTicks(),
                CultivationConfig.beastGradeUpScale());
        data.putFloat(GROWTH_PROGRESS, advance.progress());
        data.putInt(SpiritStamps.REALM_STAGE, advance.realm());
        if (advance.ups() > 0) {
            regrade(mob, data, advance.realm());
        }
        applyStats(mob);
    }

    /**
     * The predation payout (issue #2's cultivates-by-devouring rule): a
     * spirit beast's kill banks the growth its victim's power pays for.
     *
     * @param event the death being processed
     */
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!CultivationConfig.enabled() || !CultivationConfig.beastGrowthEnabled()
                || !CultivationConfig.beastPredatorEnabled()) {
            return;
        }
        if (!(event.getEntity() instanceof Mob victim) || victim.level().isClientSide) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof Mob killer)
                || !killer.getTags().contains(SpiritBeast.TAG)) {
            return;
        }
        double gain = GrowthMath.predatorGain(CultivationConfig.beastPredatorGain(),
                MobBattlePowerHelper.calculate(victim),
                MobBattlePowerHelper.calculate(killer),
                CultivationConfig.beastPredatorWeakFloor(),
                CultivationConfig.beastPredatorMaxRatio());
        if (gain > 0.0D) {
            grant(killer, gain);
        }
    }

    /**
     * Banks a lump of growth (the predator's payout) and promotes on
     * every fill it buys, never past the realm cap (A97.3: 9).
     *
     * @param mob the growing beast
     * @param gain the progress points to add
     */
    public static void grant(Mob mob, double gain) {
        if (!(gain > 0.0D)) {
            return;
        }
        CompoundTag data = growthData(mob);
        GrowthMath.Advance advance = GrowthMath.consume(realm(data),
                data.getFloat(GROWTH_PROGRESS), gain);
        data.putFloat(GROWTH_PROGRESS, advance.progress());
        data.putInt(SpiritStamps.REALM_STAGE, advance.realm());
        if (advance.ups() > 0) {
            regrade(mob, data, advance.realm());
        }
        applyStats(mob);
    }

    /**
     * @param mob the beast to read
     * @return its accrued age in ticks (0 for a fresh or unread beast)
     */
    public static long ageTicks(Mob mob) {
        return readData(mob).getLong(AGE_TICKS);
    }

    /**
     * @param mob the beast to read
     * @return its within-realm progress, 0 until the next fill
     */
    public static float progress(Mob mob) {
        return readData(mob).getFloat(GROWTH_PROGRESS);
    }

    /**
     * The stat pass (issue #2's growing DMZ stats): one MULTIPLY_BASE
     * share of every battle-power attribute the beast carries, re-derived
     * from realm plus within-realm progress, so an old realm-3 reads
     * stronger than a fresh one - and a grown max health carries its own
     * hit points over.
     *
     * @param mob the beast to write
     */
    public static void applyStats(Mob mob) {
        if (!CultivationConfig.beastGrowthEnabled()) {
            return;
        }
        CompoundTag data = readData(mob);
        double growth = GrowthMath.growth(realm(data),
                data.getFloat(GROWTH_PROGRESS));
        double amount = GrowthMath.statMultiplier(
                CultivationConfig.beastStatPerGrowth(), growth);
        double before = mob.getAttributeValue(Attributes.MAX_HEALTH);
        for (Attribute attribute : growthAttributes()) {
            AttributeInstance instance = mob.getAttribute(attribute);
            if (instance != null) {
                AttributeWrites.setGain(instance, STAT_SOURCE, amount,
                        AttributeModifier.Operation.MULTIPLY_BASE);
            }
        }
        double after = mob.getAttributeValue(Attributes.MAX_HEALTH);
        if (after > before) {
            mob.setHealth(mob.getHealth() + (float) (after - before));
        }
    }

    /**
     * The realm-up stamp: the roll re-derives at the new realm (the
     * energy fields follow it), the syncable realm attribute
     * takes the stage for the client aura, and the grade attribute
     * pins at 9 (A97.3: SPIRIT_GRADE fixed - the aura keeps varying
     * via realm hue with grade brightness fixed, A97.2's grade-9
     * visual), and growth leaves a cue.
     *
     * @param mob the promoted beast
     * @param data its growth data, already carrying the new realm
     * @param realm the realm it just reached
     */
    private static void regrade(Mob mob, CompoundTag data, int realm) {
        String bloodline = data.getString(SpiritStamps.BLOODLINE_CLASS);
        if (!SpiritRoll.isBloodlineClass(bloodline)) {
            bloodline = SpiritRoll.BLOODLINE_CLASSES.get(0);
        }
        SpiritRoll.Roll roll = SpiritRoll.roll(realm, bloodline);
        data.putInt(SpiritStamps.REALM_STAGE, roll.realmStage());
        data.putFloat(SpiritStamps.ENERGY_AMOUNT, roll.energyAmount());
        data.putFloat(SpiritStamps.ENERGY_DENSITY, roll.energyDensity());
        AttributeInstance realmAttribute = mob.getAttribute(
                CultivationAttributes.SPIRIT_REALM.get());
        if (realmAttribute != null) {
            realmAttribute.setBaseValue(roll.realmStage());
        }
        AttributeInstance gradeAttribute = mob.getAttribute(
                CultivationAttributes.SPIRIT_GRADE.get());
        if (gradeAttribute != null) {
            gradeAttribute.setBaseValue(SpiritRoll.MAX_REALM);
        }
        cue(mob);
    }

    /**
     * The growth cue: a ki-coloured burst and a pickup chime at the
     * beast, sent server-side so the readable step costs no client code.
     *
     * @param mob the beast that just promoted
     */
    private static void cue(Mob mob) {
        if (!(mob.level() instanceof ServerLevel level)) {
            return;
        }
        level.sendParticles(ParticleTypes.END_ROD, mob.getX(),
                mob.getY() + mob.getBbHeight() * 0.6D, mob.getZ(),
                12, 0.3D, 0.3D, 0.3D, 0.02D);
        level.playSound(null, mob.blockPosition(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL,
                0.6F, 0.8F);
    }

    /**
     * @param data the beast's growth data
     * @return its stamped realm, or the floor realm when the stamp is
     *         missing or out of the carrier band (A97.3: 1-9; legacy
     *         saves read REALM_STAGE only - the retired GRADE key is
     *         never consulted, A41.2)
     */
    private static int realm(CompoundTag data) {
        int realm = data.getInt(SpiritStamps.REALM_STAGE);
        return SpiritRoll.isCarrierRealm(realm) ? realm
                : SpiritRoll.MIN_REALM;
    }

    /**
     * @return the battle-power attributes growth scales: vanilla's five
     *         plus DMZ's two ki damage stats where the mob carries them
     */
    private static Attribute[] growthAttributes() {
        return new Attribute[] {
            Attributes.MAX_HEALTH, Attributes.ATTACK_DAMAGE, Attributes.ARMOR,
            Attributes.ARMOR_TOUGHNESS, Attributes.MOVEMENT_SPEED,
            MainAttributes.KI_DAMAGE.get(), EntityAttributes.KI_BLAST_DAMAGE.get()};
    }

    /**
     * @param mob the beast to read
     * @return its growth data, never creating anything
     */
    private static CompoundTag readData(Mob mob) {
        return mob.getPersistentData().getCompound(
                DragonMineZCultivation.MOD_ID);
    }

    /**
     * @param mob the beast to write
     * @return its growth data, attached to the mob if it was not there
     */
    private static CompoundTag growthData(Mob mob) {
        CompoundTag parent = mob.getPersistentData();
        if (!parent.contains(DragonMineZCultivation.MOD_ID)) {
            parent.put(DragonMineZCultivation.MOD_ID, new CompoundTag());
        }
        return parent.getCompound(DragonMineZCultivation.MOD_ID);
    }
}
//?}
