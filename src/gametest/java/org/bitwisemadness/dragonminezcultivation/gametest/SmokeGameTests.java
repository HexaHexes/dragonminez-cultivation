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

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.progression.CultivationRates;
import org.bitwisemadness.dragonminezcultivation.progression.ProgressionManager;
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
        if (energy.tiers().size() != 12 || physical.tiers().size() != 12
                || spiritual.tiers().size() != 12) {
            throw new IllegalStateException("ladder sizes must be 12/12/12 (9 mortal"
                    + " + 3 divine, equal per track), got "
                    + energy.tiers().size() + "/" + physical.tiers().size() + "/"
                    + spiritual.tiers().size());
        }
        if (!"ascension".equals(energy.tier(8).id())
                || !"immortal_physique".equals(physical.tier(8).id())
                || !"primordial_spirit".equals(spiritual.tier(8).id())) {
            throw new IllegalStateException("mortal caps do not match the plan");
        }
        if (energy.tier(8).divine() || !energy.tier(9).divine()
                || !physical.tier(9).divine() || !spiritual.tier(9).divine()) {
            throw new IllegalStateException(
                    "the divine band must start at index 9 on every track");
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
        // Climb to the mortal cap, then prove the divine band stays closed.
        while (data.tier(Track.ENERGY) < 8) {
            data.addProgress(Track.ENERGY, 1000.0D);
            if (!data.tryBreakthrough(Track.ENERGY)) {
                throw new IllegalStateException(
                        "mortal climb blocked at tier " + data.tier(Track.ENERGY));
            }
        }
        data.addProgress(Track.ENERGY, 1000.0D);
        if (data.canBreakthrough(Track.ENERGY)) {
            throw new IllegalStateException(
                    "the divine band must stay closed without divinity");
        }
        data.grantDivinity();
        if (!data.tryBreakthrough(Track.ENERGY) || data.tier(Track.ENERGY) != 9) {
            throw new IllegalStateException("divinity must open the divine band");
        }
        CultivationData restored = new CultivationData();
        restored.load(data.save());
        if (restored.tier(Track.ENERGY) != 9 || !restored.isDivine()) {
            throw new IllegalStateException("NBT round trip lost the tier or divinity");
        }
        helper.succeed();
    }

    /**
     * Usage modifiers: the shipped default row (0.5x rate / level-2
     * ceiling at tier 0, growing with the realm) and per-entry overrides
     * from a datapack row.
     */
    @GameTest(template = "empty")
    public static void progression_modifiers(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        double rate0 = data.usageRate("techniques", "anything");
        int ceiling0 = data.levelCeiling("techniques", "anything");
        if (Math.abs(rate0 - 0.5D) > 1.0E-9D || ceiling0 != 2) {
            throw new IllegalStateException("default row must start at 0.5x / level 2,"
                    + " got " + rate0 + " / " + ceiling0);
        }
        while (data.tier(Track.ENERGY) < 3) {
            data.addProgress(Track.ENERGY, 1000.0D);
            if (!data.tryBreakthrough(Track.ENERGY)) {
                throw new IllegalStateException("climb blocked at " + data.tier(Track.ENERGY));
            }
        }
        double rate3 = data.usageRate("techniques", "anything");
        int ceiling3 = data.levelCeiling("techniques", "anything");
        if (rate3 <= rate0 || Math.abs(rate3 - (0.5D + 3 * (1.5D / 11.0D))) > 1.0E-9D
                || ceiling3 != 8) {
            throw new IllegalStateException("tier 3 must read 0.5 + 3*1.5/11 rate and"
                    + " ceiling 8, got " + rate3 + " / " + ceiling3);
        }
        // A synthetic datapack row overrides the default for one entry.
        JsonObject file = new JsonObject();
        JsonObject defaultRow = new JsonObject();
        defaultRow.addProperty("track", "energy");
        defaultRow.add("rate", singleArray(1.0D));
        defaultRow.add("ceiling", singleIntArray(2));
        file.add("default", defaultRow);
        JsonObject special = new JsonObject();
        special.addProperty("track", "physical");
        special.add("rate", singleArray(9.0D));
        special.add("ceiling", singleIntArray(42));
        JsonObject entries = new JsonObject();
        entries.add("special", special);
        file.add("entries", entries);
        ProgressionManager.INSTANCE.apply(Map.of(
                new ResourceLocation(DragonMineZCultivation.MOD_ID, "techniques"), file));
        if (Math.abs(data.usageRate("techniques", "special") - 9.0D) > 1.0E-9D
                || data.levelCeiling("techniques", "special") != 42) {
            throw new IllegalStateException("the entry row must beat the kind default");
        }
        ProgressionManager.INSTANCE.clear();
        helper.succeed();
    }

    private static JsonArray singleArray(double value) {
        JsonArray array = new JsonArray();
        array.add(value);
        return array;
    }

    private static JsonArray singleIntArray(int value) {
        JsonArray array = new JsonArray();
        array.add(value);
        return array;
    }

    /**
     * Technique XP scales with cultivation: the same grant returns more at
     * a higher realm. This pins the rate math and the capability plumbing;
     * the four call-site redirects themselves are proven structurally at
     * boot (a wrong target fails mixin apply under {@code require = 1} and
     * the grading greps for it). The mock player is not a ServerPlayer, so
     * DMZ's racial multiplier guard would pass the scaled input straight
     * through - expected values are exact: 100 x 0.5 = 50 at tier 0,
     * 100 x (0.5 + 3 x 1.5/11) = 91 at tier 3.
     */
    @GameTest(template = "empty")
    public static void technique_xp_rate(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        StatsData data = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
        CultivationData cultivation = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        int atTier0 = CultivationRates.scaleTechniqueXp(data, 100);
        while (cultivation.tier(Track.ENERGY) < 3) {
            cultivation.addProgress(Track.ENERGY, 1000.0D);
            if (!cultivation.tryBreakthrough(Track.ENERGY)) {
                throw new IllegalStateException(
                        "climb blocked at " + cultivation.tier(Track.ENERGY));
            }
        }
        int atTier3 = CultivationRates.scaleTechniqueXp(data, 100);
        if (atTier0 != 50 || atTier3 != 91) {
            throw new IllegalStateException("expected 50 at tier 0 and 91 at tier 3,"
                    + " got " + atTier0 + " and " + atTier3);
        }
        helper.succeed();
    }
}
//?}
