//? if neoforge {
/*package org.bitwisemadness.dragonminezcultivation.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;

/^*
 * Smoke test: proves the mod loads and the GameTest harness runs.
 *
 * <p>Keep the {@code expectedTests} count in the node's build script in sync
 * with the number of {@code @GameTest} methods here, or the harness fails
 * the run.</p>
 ^/
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SmokeGameTests {

    private SmokeGameTests() {
    }

    /^* The mod is loaded and the empty structure template resolves. ^/
    @GameTest(template = "empty")
    public static void mod_loads(GameTestHelper helper) {
        helper.succeed();
    }
}
*///?}
//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadder;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadderManager;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * Smoke test (forge variant): proves the mod loads and the GameTest harness
 * runs on the pack's loader, with DragonMine Z and its mandatory
 * dependencies on the classpath.
 *
 * <p>Keep the {@code expectedTests} count in {@code build.forge.gradle} in
 * sync with the number of {@code @GameTest} methods here, or the harness
 * fails the run.</p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SmokeGameTests {

    private SmokeGameTests() {
    }

    /** The mod is loaded and the empty structure template resolves. */
    @GameTest(template = "empty")
    public static void mod_loads(GameTestHelper helper) {
        helper.succeed();
    }

    /**
     * The realm ladders load from the jar's generated datapack: counts
     * from the plan (9/8/8) and tribulation flags on the top three tiers.
     */
    @GameTest(template = "empty")
    public static void realm_ladders_load(GameTestHelper helper) {
        RealmLadder energy = RealmLadderManager.INSTANCE.requireLadder(Track.ENERGY);
        RealmLadder physical = RealmLadderManager.INSTANCE.requireLadder(Track.PHYSICAL);
        RealmLadder spiritual = RealmLadderManager.INSTANCE.requireLadder(Track.SPIRITUAL);
        if (energy.tiers().size() != 9 || physical.tiers().size() != 8
                || spiritual.tiers().size() != 8) {
            throw new IllegalStateException("ladder sizes must be 9/8/8, got "
                    + energy.tiers().size() + "/" + physical.tiers().size() + "/"
                    + spiritual.tiers().size());
        }
        if (!"ascension".equals(energy.tier(8).id())
                || !"immortal_physique".equals(physical.tier(7).id())
                || !"primordial_spirit".equals(spiritual.tier(7).id())) {
            throw new IllegalStateException("ladder tops do not match the plan");
        }
        for (Track track : Track.values()) {
            RealmLadder ladder = RealmLadderManager.INSTANCE.requireLadder(track);
            for (int i = 0; i < ladder.tiers().size(); i++) {
                boolean expected = i >= ladder.tiers().size() - 3;
                if (ladder.tier(i).tribulation() != expected) {
                    throw new IllegalStateException("tribulation flags must sit on the"
                            + " top three tiers of " + track.id() + ", wrong at " + i);
                }
            }
        }
        helper.succeed();
    }

    /**
     * CultivationData progresses, clamps at the tier ceiling, breaks
     * through, and survives an NBT round trip.
     */
    @GameTest(template = "empty")
    public static void cultivation_data_progresses(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        double added = data.addProgress(Track.ENERGY, 5.0D);
        if (Math.abs(added - 5.0D) > 1.0E-6D) {
            throw new IllegalStateException("expected 5.0 at rate 1.0, got " + added);
        }
        double saturating = data.addProgress(Track.ENERGY, 1000.0D);
        if (Math.abs(data.layerProgress(Track.ENERGY) - 9.0D) > 1.0E-6D
                || Math.abs(saturating - 4.0D) > 1.0E-6D) {
            throw new IllegalStateException("progress must clamp at the tier's 9 layers"
                    + " (progress " + data.layerProgress(Track.ENERGY)
                    + ", applied " + saturating + ")");
        }
        if (!data.canBreakthrough(Track.ENERGY) || !data.tryBreakthrough(Track.ENERGY)) {
            throw new IllegalStateException("a filled tier must break through");
        }
        if (data.tier(Track.ENERGY) != 1 || data.layerProgress(Track.ENERGY) != 0.0D) {
            throw new IllegalStateException("breakthrough must advance the tier and reset");
        }
        CultivationData restored = new CultivationData();
        restored.load(data.save());
        if (restored.tier(Track.ENERGY) != 1) {
            throw new IllegalStateException("NBT round trip lost the tier");
        }
        helper.succeed();
    }
}
//?}
