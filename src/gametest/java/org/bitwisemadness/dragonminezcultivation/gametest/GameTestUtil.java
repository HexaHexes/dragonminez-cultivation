//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.util.MultiplierStat;
import com.mojang.authlib.GameProfile;
import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.resources.ResourceLocation;

/**
 * Helpers shared by more than one GameTest class: the fake spirit
 * player, the stamped-stack builders and the private
 * config-knob readers.
 */
final class GameTestUtil {

    private GameTestUtil() {
    }

    /**
     * Canon A107's accrual figure: the seam composes the character
     * screen's Multiplier in front of the progress add, so an exact
     * accrual pin states its raw amount and scales it here - one
     * reader ({@link MultiplierStat}), never a hard-coded copy of the
     * figure a bare player happens to carry.
     *
     * @param player the accrual's holder
     * @param raw the raw amount the seam was handed
     * @return what that holder's seam must bank for the raw amount
     */
    static double accrual(Player player, double raw) {
        return raw * MultiplierStat.of(player);
    }

    /**
     * One private config knob by its field name.
     *
     * @param name the CultivationConfig field to read
     * @return the live spec value
     */
    static ForgeConfigSpec.BooleanValue spawnBooleanKnob(
            String name) {
        try {
            Field field = CultivationConfig.class.getDeclaredField(name);
            field.setAccessible(true);
            return (ForgeConfigSpec.BooleanValue) field.get(null);
        } catch (ReflectiveOperationException broken) {
            throw new IllegalStateException(
                    "the " + name + " knob must stay reachable", broken);
        }
    }

    /**
     * One private config knob by its field name.
     *
     * @param name the CultivationConfig field to read
     * @return the live spec value
     */
    static ForgeConfigSpec.DoubleValue spawnDoubleKnob(
            String name) {
        try {
            Field field = CultivationConfig.class.getDeclaredField(name);
            field.setAccessible(true);
            return (ForgeConfigSpec.DoubleValue) field.get(null);
        } catch (ReflectiveOperationException broken) {
            throw new IllegalStateException(
                    "the " + name + " knob must stay reachable", broken);
        }
    }

    /**
     * One private config knob by its field name.
     *
     * @param name the CultivationConfig field to read
     * @return the live spec value
     */
    static ForgeConfigSpec.IntValue spawnIntKnob(String name) {
        try {
            Field field = CultivationConfig.class.getDeclaredField(name);
            field.setAccessible(true);
            return (ForgeConfigSpec.IntValue) field.get(null);
        } catch (ReflectiveOperationException broken) {
            throw new IllegalStateException(
                    "the " + name + " knob must stay reachable", broken);
        }
    }

    /**
     * One private list config knob by its field name.
     *
     * @param name the CultivationConfig field to read
     * @return the live spec value
     */
    @SuppressWarnings("unchecked")
    static ForgeConfigSpec.ConfigValue<List<? extends Double>>
            spawnListKnob(String name) {
        try {
            Field field = CultivationConfig.class.getDeclaredField(name);
            field.setAccessible(true);
            return (ForgeConfigSpec.ConfigValue<List<? extends Double>>)
                    field.get(null);
        } catch (ReflectiveOperationException broken) {
            throw new IllegalStateException(
                    "the " + name + " knob must stay reachable", broken);
        }
    }

    /**
     * @param item the pill item
     * @param key the int stamp key
     * @param value the stamped value
     * @return a one-count stack carrying that stamp
     */
    static ItemStack stampedInt(Item item, String key, int value) {
        ItemStack stack = new ItemStack(item);
        stack.getOrCreateTag().putInt(key, value);
        return stack;
    }

    /**
     * A fake player standing in the test level for the command to run as.
     *
     * @param helper the running test
     * @param name the profile name to give it
     * @return the player
     */
    static FakePlayer spiritPlayer(GameTestHelper helper, String name) {
        return new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), name));
    }

    /**
     * The purity attribute under our namespace (every A69/A72
     * assertion reads the same registered instance).
     *
     * @param name the attribute name ({@code ki_purity} /
     *     {@code blood_purity})
     * @return the registered attribute
     */
    static Attribute purityAttribute(String name) {
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation(DragonMineZCultivation.MOD_ID, name));
        if (attribute == null) {
            throw new IllegalStateException(
                    name + " attribute must register");
        }
        return attribute;
    }

    /**
     * Asserts two figures agree to the suite's tolerance.
     *
     * @param actual the measured figure
     * @param expected the figure the rules demand
     * @param what the assertion's subject
     */
    static void expectNear(double actual, double expected,
                           String what) {
        if (Math.abs(actual - expected) > 1.0E-9D) {
            throw new IllegalStateException(what + ": expected " + expected
                    + ", got " + actual);
        }
    }

    /**
     * Fills a track to its breakthrough gate. Under canon A77.4
     * realms cost absolute XP (the curve's totals grow per realm),
     * so tests pay MAX instead of a flat amount.
     *
     * @param data the holder's cultivation state
     * @param track the path to fill
     */
    static void fillTrack(CultivationData data, Track track) {
        data.addProgress(track, Double.MAX_VALUE);
    }

    /**
     * Grants the holder DMZ's canonical divine-form unlock (canon
     * A93): the saiyan godforms skill at level 1 opens the godforms
     * group's first form ({@code supersaiyangod},
     * {@code unlockOnSkillLevel = 1}), so the derived
     * {@code isDivine()} reads true - the acquisition side of the
     * definition, through DMZ's own skill state rather than any
     * flag of ours.
     *
     * @param player the holder to bless with a divine form
     */
    static void unlockGodForm(Player player) {
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(
                        () -> new IllegalStateException("StatsData missing"));
        stats.getCharacter().setRace("saiyan");
        stats.getSkills().registerDefaultSkill("godforms", 4);
        stats.getSkills().setSkillLevel("godforms", 1);
        if (stats.getSkills().getSkillLevel("godforms") != 1) {
            throw new IllegalStateException(
                    "the godforms skill must take level 1");
        }
    }

    /**
     * Grants the holder DMZ's frost-demon divine form (canon A93.1:
     * Gold Frieza): the {@code frostgodforms} STACK skill at level 1
     * opens the frostgodforms group's first form ({@code golden},
     * {@code unlockOnSkillLevel = 1}), which the A93.2 tag lists as
     * divine - the frost-demon correction to the A93 boundary.
     *
     * @param player the holder to bless with Gold Frieza
     */
    static void unlockFrostGodForm(Player player) {
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(
                        () -> new IllegalStateException("StatsData missing"));
        stats.getCharacter().setRace("frostdemon");
        stats.getSkills().registerDefaultSkill("frostgodforms", 4);
        stats.getSkills().setSkillLevel("frostgodforms", 1);
        if (stats.getSkills().getSkillLevel("frostgodforms") != 1) {
            throw new IllegalStateException(
                    "the frostgodforms skill must take level 1");
        }
    }

    /**
     * The holder's DMZ stats (every A93/A94 assertion reads the
     * form-unlock state through them).
     *
     * @param player the holder
     * @return their DMZ stats
     */
    static StatsData dmzStats(Player player) {
        return player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(
                        () -> new IllegalStateException("StatsData missing"));
    }

    /**
     * Sets one double knob by its field name, retrying through the
     * config-file lock (see {@link #setKnobSticky}).
     *
     * @param name the CultivationConfig field to set
     * @param value the value to write
     */
    static void setDoubleKnob(String name, double value) {
        setKnobSticky(spawnDoubleKnob(name), value);
    }

    /**
     * Sets one double knob and verifies it STICKS. Forge's config
     * FileWatcher ({@code ConfigFileTypeHandler}, Thread-1) re-loads
     * the file on every change and can interleave a stale read over a
     * just-written value - the config-race family (a later
     * default-read then sees the window's old value, e.g.
     * breakthroughGain=0.0), and a save racing the watcher can also
     * throw the file lock. The bounded retry lets the queued watcher
     * loads drain against the corrected file.
     *
     * @param knob the live spec value
     * @param value the value that must stick
     */
    static void setKnobSticky(ForgeConfigSpec.DoubleValue knob, double value) {
        for (int attempt = 0; attempt < 25; attempt++) {
            try {
                knob.set(value);
            } catch (RuntimeException locked) {
                // The file save lost a lock race - back off and retry.
                sleepQuietly(5L);
                continue;
            }
            boolean landed = knob.get() == value;
            sleepQuietly(landed ? 10L : 5L);
            if (landed && knob.get() == value) {
                return;
            }
        }
        throw new IllegalStateException("config knob would not stick at "
                + value + " (config watcher race)");
    }

    /**
     * Sets one boolean knob and verifies it STICKS (the same
     * FileWatcher race as the double overload).
     *
     * @param knob the live spec value
     * @param value the value that must stick
     */
    static void setKnobSticky(ForgeConfigSpec.BooleanValue knob,
                              boolean value) {
        for (int attempt = 0; attempt < 25; attempt++) {
            try {
                knob.set(value);
            } catch (RuntimeException locked) {
                sleepQuietly(5L);
                continue;
            }
            boolean landed = knob.get() == value;
            sleepQuietly(landed ? 10L : 5L);
            if (landed && knob.get() == value) {
                return;
            }
        }
        throw new IllegalStateException("config knob would not stick at "
                + value + " (config watcher race)");
    }

    /**
     * Sets one int knob and verifies it STICKS (the same FileWatcher
     * race as the double overload; added for A77's
     * {@code meridianTpRatio} writes). The extra drain phase watches
     * past the landing: a queued watcher load that read the OLD file
     * can still apply after the write returns (observed once at
     * rebase - a stale ratio=25 landed after the restore to 10 and
     * priced five later tests wrong), so the value must hold through
     * the watcher's window before this returns.
     *
     * @param knob the live spec value
     * @param value the value that must stick
     */
    static void setKnobSticky(ForgeConfigSpec.IntValue knob, int value) {
        for (int attempt = 0; attempt < 25; attempt++) {
            try {
                knob.set(value);
            } catch (RuntimeException locked) {
                sleepQuietly(5L);
                continue;
            }
            if (knob.get() != value) {
                sleepQuietly(5L);
                continue;
            }
            boolean stable = true;
            for (int watch = 0; watch < 15; watch++) {
                sleepQuietly(10L);
                if (knob.get() != value) {
                    stable = false;
                    break;
                }
            }
            if (stable) {
                return;
            }
        }
        throw new IllegalStateException("config knob would not stick at "
                + value + " (config watcher race)");
    }

    /**
     * A bounded sleep that never fails a test on interrupt.
     *
     * @param millis the milliseconds to wait
     */
    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}
//?}
