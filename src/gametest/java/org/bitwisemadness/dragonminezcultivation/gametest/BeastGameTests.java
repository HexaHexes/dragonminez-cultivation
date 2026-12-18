//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import com.dragonminez.common.init.entities.MobBattlePowerHelper;
import java.util.ArrayList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.registry.Items;
import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import org.bitwisemadness.dragonminezcultivation.attribute.CultivationAttributes;
import org.bitwisemadness.dragonminezcultivation.spirit.GrowthMath;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritBeast;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritBeastGrowth;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritCoreDrops;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritRoll;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritStamps;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import org.bitwisemadness.dragonminezcultivation.client.BeastAuraStyle;
import net.minecraftforge.event.entity.player.PlayerEvent;
import org.bitwisemadness.dragonminezcultivation.client.color.RealmTints;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * Spirit beasts: realm-attribute stamps (with SPIRIT_GRADE pinned at 9,
 * A97.3), age and realm power
 * splits, predator feeding and core drops (realm-only stamps, A97).
 *
 * <p>Keep the {@code expectedTests} count in
 * {@code build.forge.gradle} in sync with the total number of
 * {@code @GameTest} methods in this package, or the harness fails.
 * </p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BeastGameTests {

    private BeastGameTests() {
    }

    /**
     * Canon A52.1 + A83 + A97.3: the grade rides the twin syncable
     * attribute, so the client's grade treatment has a channel to read -
     * the
     * supplier carries it for every non-player type, a promotion
     * writes the PINNED grade-9 value (A97.3: the grade dimension is
     * gone; the aura varies via realm hue with fixed brightness), an
     * unpromoted mob stays 0, and the StartTracking
     * fix-up stamps both slots for a beast saved before either
     * existed - the realm from its realm_stage stamp, the grade as the
     * same 9 pin (legacy grade NBT never read, A41.2). The ring colour
     * proves the treatment itself: grade 9
     * wears the energy path's own grade colour (never the plain realm
     * colour), grade 1 lands on that path's floor.
     *
     * @param helper the test harness
     */
    @GameTest(template = "empty")
    public static void spirit_beast_stamps_grade_attribute(
            GameTestHelper helper) {
        AttributeSupplier cowSupplier =
                DefaultAttributes.getSupplier(EntityType.COW);
        helper.assertTrue(cowSupplier != null,
                "the cow type has a supplier at all");
        helper.assertTrue(
                cowSupplier.hasAttribute(CultivationAttributes.SPIRIT_GRADE.get()),
                "the cow supplier carries spirit_grade from the"
                        + " attribute-modification event");
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        Sheep sheep = helper.spawn(EntityType.SHEEP, new BlockPos(3, 1, 1));
        SpiritRoll.Roll roll = SpiritRoll.roll(7, "spirit");
        SpiritBeast.promote(cow, roll);
        helper.assertTrue(cow.getAttributeValue(
                        CultivationAttributes.SPIRIT_GRADE.get())
                        == SpiritRoll.MAX_REALM,
                "the promoted beast must carry the pinned grade-9"
                        + " (A97.3), got " + cow.getAttributeValue(
                        CultivationAttributes.SPIRIT_GRADE.get()));
        helper.assertTrue(sheep.getAttributeValue(
                        CultivationAttributes.SPIRIT_GRADE.get()) == 0.0D,
                "an unstamped mob stays at grade 0");

        // The per-path grade treatment the synced grade feeds
        // (A52.1 + A83: grade 9 wears the energy path's own colour).
        int plain = BeastAuraStyle.ringColor(4);
        int full = BeastAuraStyle.ringColor(4, 9);
        int floor = BeastAuraStyle.ringColor(4, 1);
        if (full == plain) {
            throw new IllegalStateException("grade 9 must wear the energy"
                    + " path's grade colour, not the plain realm colour (A83)");
        }
        if (floor == full
                || (RealmTints.applyGradeTreatment(Track.ENERGY, plain, 1)
                        != floor)) {
            throw new IllegalStateException("grade 1 must land on the energy"
                    + " path's own grade floor (A83)");
        }

        // The tracking fix-up: realm from realm_stage, grade pinned
        // at 9 regardless of the legacy grade 6 in its NBT
        // (A97.3 + A41.2: never read).
        Cow legacy = helper.spawn(EntityType.COW, new BlockPos(5, 1, 1));
        legacy.addTag(SpiritBeast.TAG);
        CompoundTag stamps = new CompoundTag();
        stamps.putInt(SpiritStamps.GRADE, 6);
        stamps.putInt(SpiritStamps.REALM_STAGE, 9);
        legacy.getPersistentData()
                .put(DragonMineZCultivation.MOD_ID, stamps);
        SpiritBeast.onStartTracking(new PlayerEvent.StartTracking(
                helper.makeMockPlayer(), legacy));
        helper.assertTrue(legacy.getAttributeValue(
                        CultivationAttributes.SPIRIT_GRADE.get())
                        == SpiritRoll.MAX_REALM,
                "the StartTracking fix-up must pin the grade at 9, got "
                        + legacy.getAttributeValue(
                        CultivationAttributes.SPIRIT_GRADE.get()));
        helper.assertTrue(legacy.getAttributeValue(
                        CultivationAttributes.SPIRIT_REALM.get()) == 9.0D,
                "the StartTracking fix-up must stamp the realm too");
        helper.succeed();
    }

    /**
     * Canon A52: promotion stamps the syncable spirit_realm attribute
     * the client aura reads - the channel the vanilla tag and the
     * persistent NBT never travel on - and an unpromoted mob stays 0.
     *
     * @param helper the test harness
     */
    @GameTest(template = "empty")
    public static void spirit_beast_stamps_realm_attribute(
            GameTestHelper helper) {
        AttributeSupplier cowSupplier =
                DefaultAttributes.getSupplier(EntityType.COW);
        helper.assertTrue(cowSupplier != null,
                "the cow type has a supplier at all");
        helper.assertTrue(
                cowSupplier.hasAttribute(CultivationAttributes.SPIRIT_REALM.get()),
                "the cow supplier carries spirit_realm from the"
                        + " attribute-modification event");
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        Sheep sheep = helper.spawn(EntityType.SHEEP, new BlockPos(3, 1, 1));
        SpiritRoll.Roll roll = SpiritRoll.roll(4, "spirit");
        SpiritBeast.promote(cow, roll);
        helper.assertTrue(cow.getAttributeValue(
                        CultivationAttributes.SPIRIT_REALM.get())
                        == roll.realmStage(),
                "the promoted beast carries its realm stage");
        helper.assertTrue(sheep.getAttributeValue(
                        CultivationAttributes.SPIRIT_REALM.get()) == 0.0D,
                "an unpromoted mob stays unstamped");
        helper.succeed();
    }

    /**
     * Issue #2's age box (A97.3 realm rename): two beasts of one
     * realm diverge with age - the
     * older one's DMZ battle power (what ki sense reads) and its health
     * climb while the realm stamp stays exactly where it was.
     *
     * @param helper the test harness
     */
    @GameTest(template = "empty")
    public static void beast_age_splits_same_grade_power(
            GameTestHelper helper) {
        Cow fresh = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        Cow aged = helper.spawn(EntityType.COW, new BlockPos(3, 1, 1));
        SpiritRoll.Roll roll = SpiritRoll.roll(3, "spirit");
        SpiritBeast.promote(fresh, roll);
        SpiritBeast.promote(aged, roll);
        SpiritBeastGrowth.accrue(aged, 40000);

        helper.assertTrue(SpiritBeastGrowth.ageTicks(aged) == 40000L,
                "the aged beast must bank every tick it aged");
        helper.assertTrue(SpiritBeastGrowth.ageTicks(fresh) == 0L,
                "the fresh beast must start at zero");
        helper.assertTrue(beastRealm(aged) == 3 && beastRealm(fresh) == 3,
                "age alone must not tip the realm (realm 3 costs 54000)");
        int freshPower = MobBattlePowerHelper.calculate(fresh);
        int agedPower = MobBattlePowerHelper.calculate(aged);
        helper.assertTrue(agedPower > freshPower,
                "the older same-realm beast must read stronger ("
                        + freshPower + " then " + agedPower + ")");
        helper.assertTrue(aged.getAttributeValue(Attributes.MAX_HEALTH)
                        > fresh.getAttributeValue(Attributes.MAX_HEALTH),
                "its health must grow with the age");
        helper.succeed();
    }

    /**
     * Issue #2's growth box (A97.3 realm rename): the step lands
     * exactly at the configured threshold, the syncable realm
     * attribute the client aura reads follows it, the grade attribute
     * stays pinned at 9, and battle power rises
     * with the re-derived stats.
     *
     * @param helper the test harness
     */
    @GameTest(template = "empty")
    public static void beast_grade_up_at_threshold_raises_stats(
            GameTestHelper helper) {
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        SpiritBeast.promote(cow, SpiritRoll.roll(1, "mortal"));
        int before = MobBattlePowerHelper.calculate(cow);
        double threshold = GrowthMath.realmUpTicks(
                CultivationConfig.beastGradeUpTicks(),
                CultivationConfig.beastGradeUpScale(), 1);
        SpiritBeastGrowth.accrue(cow, (int) threshold - 20);
        helper.assertTrue(beastRealm(cow) == 1,
                "just short of the threshold must hold realm 1");
        SpiritBeastGrowth.accrue(cow, 40);
        helper.assertTrue(beastRealm(cow) == 2,
                "crossing the threshold must promote to realm 2");

        CompoundTag data = cow.getPersistentData()
                .getCompound(DragonMineZCultivation.MOD_ID);
        helper.assertTrue(data.getInt(SpiritStamps.REALM_STAGE) == 2,
                "the realm stage must read the new realm");
        helper.assertTrue(cow.getAttributeValue(
                        CultivationAttributes.SPIRIT_REALM.get()) == 2.0D,
                "the syncable realm attribute must follow for the aura");
        helper.assertTrue(cow.getAttributeValue(
                        CultivationAttributes.SPIRIT_GRADE.get())
                        == SpiritRoll.MAX_REALM,
                "the grade attribute must stay pinned at 9 (A97.3)");
        helper.assertTrue(SpiritBeastGrowth.progress(cow) < 1.0F,
                "the fill must be consumed, not banked");
        int after = MobBattlePowerHelper.calculate(cow);
        helper.assertTrue(after > before,
                "the realm step must raise battle power (" + before
                        + " then " + after + ")");
        helper.succeed();
    }

    /**
     * Issue #2's predation box: a spirit beast's kill banks growth, a
     * stronger victim banks more than a weaker one, a death no beast
     * caused banks nothing, and enough kills tip the realm.
     *
     * @param helper the test harness
     */
    @GameTest(template = "empty")
    public static void beast_predator_kills_feed_the_grade(
            GameTestHelper helper) {
        Cow killer = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        SpiritBeast.promote(killer, SpiritRoll.roll(1, "mortal"));
        Cow weak = helper.spawn(EntityType.COW, new BlockPos(3, 1, 1));
        Cow strong = helper.spawn(EntityType.COW, new BlockPos(5, 1, 1));
        strong.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0D);

        SpiritBeastGrowth.onLivingDeath(new LivingDeathEvent(weak,
                helper.getLevel().damageSources().mobAttack(killer)));
        float weakGain = SpiritBeastGrowth.progress(killer);
        helper.assertTrue(weakGain > 0.0F, "a kill must bank growth");

        SpiritBeastGrowth.onLivingDeath(new LivingDeathEvent(strong,
                helper.getLevel().damageSources().mobAttack(killer)));
        float strongGain = SpiritBeastGrowth.progress(killer) - weakGain;
        helper.assertTrue(strongGain > weakGain,
                "the stronger victim must pay more than the weaker one");

        float beforeStranger = SpiritBeastGrowth.progress(killer);
        SpiritBeastGrowth.onLivingDeath(new LivingDeathEvent(strong,
                helper.getLevel().damageSources().generic()));
        helper.assertTrue(SpiritBeastGrowth.progress(killer) == beforeStranger,
                "a death no spirit beast caused must bank nothing");

        int kills = 0;
        while (beastRealm(killer) == SpiritRoll.MIN_REALM && kills < 60) {
            SpiritBeastGrowth.onLivingDeath(new LivingDeathEvent(weak,
                    helper.getLevel().damageSources().mobAttack(killer)));
            kills++;
        }
        helper.assertTrue(beastRealm(killer) > SpiritRoll.MIN_REALM,
                "predation must climb the realm (kills so far: " + kills + ")");
        helper.succeed();
    }

    /**
     * Issue #2's core box (A97: realm-only stamps): the natural drop
     * exists (a real kill pays a
     * core), both beasts keep their realm, and the one that lived longer
     * yields the richer core of the same realm.
     *
     * @param helper the test harness
     */
    @GameTest(template = "empty")
    public static void beast_core_drop_riches_with_age(
            GameTestHelper helper) {
        ForgeConfigSpec.ConfigValue<List<? extends Double>> chances =
                GameTestUtil.spawnListKnob("BEAST_CORE_CHANCES");
        List<? extends Double> wasChances = chances.get();
        try {
            chances.set(List.of(1.0D, 1.0D, 1.0D, 1.0D, 1.0D));
            Cow fresh = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
            Cow old = helper.spawn(EntityType.COW, new BlockPos(3, 1, 1));
            Cow plain = helper.spawn(EntityType.COW, new BlockPos(5, 1, 1));
            SpiritRoll.Roll roll = SpiritRoll.roll(3, "mortal");
            SpiritBeast.promote(fresh, roll);
            SpiritBeast.promote(old, roll);
            SpiritBeastGrowth.accrue(old, 40000);

            CompoundTag freshStamp = onlyCoreDrop(helper, fresh);
            CompoundTag oldStamp = onlyCoreDrop(helper, old);
            helper.assertTrue(freshStamp.getInt(SpiritStamps.REALM_STAGE) == 3
                            && oldStamp.getInt(SpiritStamps.REALM_STAGE) == 3,
                    "both cores keep the realm the beast died at");
            helper.assertTrue(!freshStamp.contains(SpiritStamps.GRADE)
                            && !oldStamp.contains(SpiritStamps.GRADE),
                    "A97: core stamps carry no grade key at all, fresh="
                            + freshStamp + " old=" + oldStamp);
            helper.assertTrue(oldStamp.getFloat(SpiritStamps.ENERGY_AMOUNT)
                            > freshStamp.getFloat(SpiritStamps.ENERGY_AMOUNT),
                    "the old beast's core must carry more energy");
            helper.assertTrue(oldStamp.getFloat(SpiritStamps.ENERGY_DENSITY)
                            > freshStamp.getFloat(SpiritStamps.ENERGY_DENSITY),
                    "the old beast's core must be denser");

            ArrayList<ItemEntity> plainDrops = new ArrayList<>();
            SpiritCoreDrops.onLivingDrops(new LivingDropsEvent(plain,
                    helper.getLevel().damageSources().generic(), plainDrops,
                    0, false));
            helper.assertTrue(plainDrops.isEmpty(),
                    "an unpromoted animal must drop no core");

            chances.set(List.of(0.0D, 0.0D, 0.0D, 0.0D, 0.0D));
            ArrayList<ItemEntity> denied = new ArrayList<>();
            SpiritCoreDrops.onLivingDrops(new LivingDropsEvent(fresh,
                    helper.getLevel().damageSources().generic(), denied,
                    0, false));
            helper.assertTrue(denied.isEmpty(),
                    "a zero chance must drop nothing");

            chances.set(List.of(1.0D, 1.0D, 1.0D, 1.0D, 1.0D));
            Cow hunted = helper.spawn(EntityType.COW, new BlockPos(7, 1, 1));
            SpiritBeast.promote(hunted, roll);
            hunted.hurt(helper.getLevel().damageSources().generic(), 1000.0F);
            AABB box = new AABB(hunted.position().add(4.0D, 4.0D, 4.0D),
                    hunted.position().subtract(4.0D, 4.0D, 4.0D));
            boolean natural = false;
            for (ItemEntity entity : helper.getLevel()
                    .getEntitiesOfClass(ItemEntity.class, box)) {
                if (entity.getItem().is(Items.BEAST_CORE.get())) {
                    natural = true;
                }
            }
            helper.assertTrue(natural,
                    "a real kill must pay a core through the loot path");
        } finally {
            chances.set(wasChances);
        }
        helper.succeed();
    }

    /**
     * @param helper the test harness
     * @param mob the beast dying
     * @return the stamps of the one core the drop seam produced
     */
    private static CompoundTag onlyCoreDrop(GameTestHelper helper, Mob mob) {
        ArrayList<ItemEntity> drops = new ArrayList<>();
        SpiritCoreDrops.onLivingDrops(new LivingDropsEvent(mob,
                helper.getLevel().damageSources().generic(), drops, 0, false));
        if (drops.size() != 1 || drops.get(0).getItem().getTag() == null) {
            throw new IllegalStateException(
                    "expected exactly one stamped core, got " + drops.size());
        }
        return drops.get(0).getItem().getTag();
    }

    /**
     * @param mob the beast to read
     * @return its stamped realm from the persistent data (A97: the
     *     retired GRADE key is never read - A41.2)
     */
    private static int beastRealm(Mob mob) {
        return mob.getPersistentData()
                .getCompound(DragonMineZCultivation.MOD_ID)
                .getInt(SpiritStamps.REALM_STAGE);
    }
}
//?}
