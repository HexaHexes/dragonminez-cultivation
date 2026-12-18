//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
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
     * Sets one double knob, retrying when the server config's file
     * save is locked by another concurrent write (the suite mutates
     * one config file from several tests).
     *
     * @param name the CultivationConfig field to set
     * @param value the value to write
     */
    static void setDoubleKnob(String name, double value) {
        ForgeConfigSpec.DoubleValue knob = spawnDoubleKnob(name);
        for (int attempt = 1; ; attempt++) {
            try {
                knob.set(value);
                return;
            } catch (RuntimeException locked) {
                if (attempt >= 3) {
                    throw locked;
                }
                try {
                    Thread.sleep(25L);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw locked;
                }
            }
        }
    }
}
//?}
