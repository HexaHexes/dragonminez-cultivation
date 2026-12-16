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
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.Map;
import java.util.Optional;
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
import org.bitwisemadness.dragonminezcultivation.progression.SkillProgress;
import org.bitwisemadness.dragonminezcultivation.teaching.TeachingCosts;
import org.bitwisemadness.dragonminezcultivation.creation.CreationCosts;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.bitwisemadness.dragonminezcultivation.network.PricesSyncS2C;
import org.bitwisemadness.dragonminezcultivation.network.CultivationSyncS2C;
import org.bitwisemadness.dragonminezcultivation.meditation.SitGain;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadder;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadderManager;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.yami.dmzsparking.meditation.Meditation;
import java.util.List;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import org.bitwisemadness.dragonminezcultivation.alchemy.AlchemyFamily;
import org.bitwisemadness.dragonminezcultivation.alchemy.AlchemyManager;
import org.bitwisemadness.dragonminezcultivation.focus.FocusOptions;
import org.bitwisemadness.dragonminezcultivation.focus.FocusWriters;
import org.bitwisemadness.dragonminezcultivation.meditation.MeditationYield;
import org.bitwisemadness.dragonminezcultivation.trickle.TrickleManager;
import org.bitwisemadness.dragonminezcultivation.fengshui.FengShuiCodec;
import org.bitwisemadness.dragonminezcultivation.fengshui.FengShuiElements;
import org.bitwisemadness.dragonminezcultivation.fengshui.FengShuiManager;
import org.bitwisemadness.dragonminezcultivation.fengshui.FengShuiSite;
import org.bitwisemadness.dragonminezcultivation.fengshui.FengShuiTerms;
import com.mojang.serialization.JsonOps;
import java.util.HashMap;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.attribute.CultivationAttributes;
import org.bitwisemadness.dragonminezcultivation.growth.AttributeWrites;
import org.bitwisemadness.dragonminezcultivation.growth.BreakthroughGains;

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
        if (!data.canBreakthrough(Track.ENERGY) || !data.tryBreakthrough(player, Track.ENERGY)) {
            throw new IllegalStateException("a filled tier must break through");
        }
        if (data.tier(Track.ENERGY) != 1 || data.layerProgress(Track.ENERGY) != 0.0D) {
            throw new IllegalStateException("breakthrough must advance the tier and reset");
        }
        // Climb to the mortal cap, then prove the divine band stays closed.
        while (data.tier(Track.ENERGY) < 8) {
            data.addProgress(Track.ENERGY, 1000.0D);
            if (!data.tryBreakthrough(player, Track.ENERGY)) {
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
        if (!data.tryBreakthrough(player, Track.ENERGY) || data.tier(Track.ENERGY) != 9) {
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
            if (!data.tryBreakthrough(player, Track.ENERGY)) {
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
            if (!cultivation.tryBreakthrough(player, Track.ENERGY)) {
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

    /**
     * Form mastery scales with cultivation through the gainMastery HEAD
     * mixin - called end-to-end (not through the helper) so the mixin's
     * application is proven, not just its math: 40 raw grants bank 20 at
     * tier 0 (0.5x) and 36.36... at tier 3 (0.5 + 3 x 1.5/11). The mock
     * player is not a ServerPlayer, so DMZ's racial mastery multiplier
     * guard passes the scaled input straight through (the same guard the
     * technique test relies on); grants stay under the stock 100 cap for
     * unconfigured forms so no clamp hides a regression.
     */
    @GameTest(template = "empty")
    public static void forms_mastery_rate(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
        CultivationData cultivation = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        com.dragonminez.common.stats.character.Character character = stats.getCharacter();
        character.gainMastery("super", "ssj", 40.0D);
        double atTier0 = character.getFormMasteries().getMastery("super", "ssj");
        while (cultivation.tier(Track.ENERGY) < 3) {
            cultivation.addProgress(Track.ENERGY, 1000.0D);
            if (!cultivation.tryBreakthrough(player, Track.ENERGY)) {
                throw new IllegalStateException(
                        "climb blocked at " + cultivation.tier(Track.ENERGY));
            }
        }
        character.gainMastery("super", "ssj", 40.0D);
        double atTier3 = character.getFormMasteries().getMastery("super", "ssj");
        double expectedTier3 = 20.0D + 40.0D * (0.5D + 3 * (1.5D / 11.0D));
        if (Math.abs(atTier0 - 20.0D) > 1.0E-9D
                || Math.abs(atTier3 - expectedTier3) > 1.0E-6D) {
            throw new IllegalStateException("expected 20 at tier 0 and "
                    + expectedTier3 + " at tier 3, got " + atTier0 + " and " + atTier3);
        }
        helper.succeed();
    }

    /**
     * The skill ladder: usage banks rate-scaled XP, levels pop while banked
     * XP covers one (threshold 100), the rung is min(entry max level,
     * cultivation ceiling) - 2 at tier 0 (default row) even though this
     * skill's own max is 3 - XP banks past the rung (Option A), pops the
     * backlog when cultivation grows, and the skill's own max level stops
     * it for good. Survives an NBT round trip.
     */
    @GameTest(template = "empty")
    public static void skill_xp_levels(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
        CultivationData cultivation = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        stats.getSkills().registerDefaultSkill("wp4b2_test", 3);

        // Tier 0, rate 0.5: 100 base -> 50 banked, below the 100 threshold.
        SkillProgress.grant(player, "wp4b2_test", 100.0D);
        if (stats.getSkills().getSkillLevel("wp4b2_test") != 0
                || Math.abs(cultivation.skillXp("wp4b2_test") - 50.0D) > 1.0E-9D) {
            throw new IllegalStateException("expected level 0 with 50 banked, got level "
                    + stats.getSkills().getSkillLevel("wp4b2_test") + " with "
                    + cultivation.skillXp("wp4b2_test"));
        }
        // Another 50 banked pops exactly one level (100 covers one).
        SkillProgress.grant(player, "wp4b2_test", 100.0D);
        if (stats.getSkills().getSkillLevel("wp4b2_test") != 1
                || Math.abs(cultivation.skillXp("wp4b2_test")) > 1.0E-9D) {
            throw new IllegalStateException("expected level 1 with an empty bank, got level "
                    + stats.getSkills().getSkillLevel("wp4b2_test") + " with "
                    + cultivation.skillXp("wp4b2_test"));
        }
        // 500 banked stops at the tier-0 ceiling rung 2 (not max level 3)
        // with 400 still banked for later.
        SkillProgress.grant(player, "wp4b2_test", 1000.0D);
        if (stats.getSkills().getSkillLevel("wp4b2_test") != 2
                || Math.abs(cultivation.skillXp("wp4b2_test") - 400.0D) > 1.0E-9D) {
            throw new IllegalStateException("expected level 2 at the ceiling rung with"
                    + " 400 banked, got level "
                    + stats.getSkills().getSkillLevel("wp4b2_test") + " with "
                    + cultivation.skillXp("wp4b2_test"));
        }
        // Growing cultivation raises the rung to the skill's own max (3):
        // the backlog pops immediately on the next grant.
        while (cultivation.tier(Track.ENERGY) < 3) {
            cultivation.addProgress(Track.ENERGY, 1000.0D);
            if (!cultivation.tryBreakthrough(player, Track.ENERGY)) {
                throw new IllegalStateException(
                        "climb blocked at " + cultivation.tier(Track.ENERGY));
            }
        }
        SkillProgress.grant(player, "wp4b2_test", 1.0D);
        double expectedBank = 300.0D + 1.0D * (0.5D + 3 * (1.5D / 11.0D));
        if (stats.getSkills().getSkillLevel("wp4b2_test") != 3
                || Math.abs(cultivation.skillXp("wp4b2_test") - expectedBank) > 1.0E-6D) {
            throw new IllegalStateException("expected level 3 (own max) with "
                    + expectedBank + " banked, got level "
                    + stats.getSkills().getSkillLevel("wp4b2_test") + " with "
                    + cultivation.skillXp("wp4b2_test"));
        }
        CultivationData restored = new CultivationData();
        restored.load(cultivation.save());
        if (Math.abs(restored.skillXp("wp4b2_test") - expectedBank) > 1.0E-6D) {
            throw new IllegalStateException("NBT round trip lost the banked skill XP");
        }
        helper.succeed();
    }
    /**
     * Teaching prices: datapack rows with log-and-skip (unknown item
     * entries fall back to the default), the shipped placeholder default,
     * and the material payment round trip - pay removes exactly the
     * priced count, an empty wallet is refused, count 0 teaches free.
     */
    @GameTest(template = "empty")
    public static void teaching_costs(GameTestHelper helper) {
        JsonObject file = new JsonObject();
        JsonObject defaultRow = new JsonObject();
        defaultRow.addProperty("item", "minecraft:nether_star");
        defaultRow.addProperty("count", 2);
        file.add("default", defaultRow);
        JsonObject entries = new JsonObject();
        JsonObject special = new JsonObject();
        special.addProperty("item", "minecraft:diamond");
        special.addProperty("count", 1);
        entries.add("special", special);
        JsonObject broken = new JsonObject();
        broken.addProperty("item", "minecraft:not_a_real_item");
        broken.addProperty("count", 9);
        entries.add("broken", broken);
        JsonObject free = new JsonObject();
        free.addProperty("item", "minecraft:dirt");
        free.addProperty("count", 0);
        entries.add("free", free);
        file.add("entries", entries);
        TeachingCosts.INSTANCE.apply(Map.of(
                new ResourceLocation(DragonMineZCultivation.MOD_ID, "costs"),
                file));

        TeachingCosts.MaterialCost fallback = TeachingCosts.INSTANCE.costFor("anything")
                .orElseThrow(() -> new IllegalStateException("default price missing"));
        if (!fallback.item().toString().equals("minecraft:nether_star")
                || fallback.count() != 2) {
            throw new IllegalStateException("default price must be nether_star x2, got "
                    + fallback);
        }
        TeachingCosts.MaterialCost specialCost = TeachingCosts.INSTANCE
                .costFor("special")
                .orElseThrow(() -> new IllegalStateException("special price missing"));
        if (!specialCost.item().toString().equals("minecraft:diamond")
                || specialCost.count() != 1) {
            throw new IllegalStateException("entry override must win, got " + specialCost);
        }
        TeachingCosts.MaterialCost brokenCost = TeachingCosts.INSTANCE.costFor("broken")
                .orElseThrow(() -> new IllegalStateException(
                        "broken entry must fall back to the default"));
        if (brokenCost.count() != 2) {
            throw new IllegalStateException(
                    "unknown-item entry must be skipped (default applies), got "
                            + brokenCost);
        }
        if (TeachingCosts.INSTANCE.costFor("free").orElseThrow().count() != 0) {
            throw new IllegalStateException("count 0 must survive as a free entry");
        }

        // Payment round trip: 3 stars, price 2 -> 1 left; empty wallet refused.
        Player rich = helper.makeMockPlayer();
        rich.getInventory().add(new net.minecraft.world.item.ItemStack(
                net.minecraft.world.item.Items.NETHER_STAR, 3));
        if (!TeachingCosts.tryPay(rich, "anything")) {
            throw new IllegalStateException("a funded payment must succeed");
        }
        if (rich.getInventory().countItem(net.minecraft.world.item.Items.NETHER_STAR)
                != 1) {
            throw new IllegalStateException("payment must remove exactly the priced"
                    + " count, left "
                    + rich.getInventory().countItem(net.minecraft.world.item.Items.NETHER_STAR));
        }
        Player poor = helper.makeMockPlayer();
        if (TeachingCosts.tryPay(poor, "anything")) {
            throw new IllegalStateException("an empty wallet must be refused");
        }
        TeachingCosts.INSTANCE.clear();
        helper.succeed();
    }
    /**
     * Technique creation prices (C2 ruling): datapack rows keyed by
     * KiType with log-and-skip (invalid rows fall back to the default),
     * and CultivationData.spendProgress draining the current tier's
     * progress - exact when funded, floored at zero when not.
     */
    @GameTest(template = "empty")
    public static void creation_costs(GameTestHelper helper) {
        JsonObject file = new JsonObject();
        JsonObject defaultRow = new JsonObject();
        defaultRow.addProperty("track", "energy");
        defaultRow.addProperty("progress", 2.0D);
        defaultRow.addProperty("resource", "ki");
        defaultRow.addProperty("amount", 200.0D);
        file.add("default", defaultRow);
        JsonObject entries = new JsonObject();
        JsonObject beam = new JsonObject();
        beam.addProperty("track", "physical");
        beam.addProperty("progress", 1.0D);
        beam.addProperty("resource", "hp");
        beam.addProperty("amount", 50.0D);
        entries.add("BEAM", beam);
        JsonObject bad = new JsonObject();
        bad.addProperty("track", "energy");
        bad.addProperty("progress", 1.0D);
        bad.addProperty("resource", "stamina");
        bad.addProperty("amount", 10.0D);
        entries.add("bad", bad);
        file.add("entries", entries);
        CreationCosts.INSTANCE.apply(Map.of(
                new ResourceLocation(DragonMineZCultivation.MOD_ID, "costs"), file));

        CreationCosts.CreationCost fallback = CreationCosts.INSTANCE
                .costFor("SMALL_BALL")
                .orElseThrow(() -> new IllegalStateException("default price missing"));
        if (fallback.track() != Track.ENERGY || fallback.progress() != 2.0D
                || !"ki".equals(fallback.resource()) || fallback.amount() != 200.0D) {
            throw new IllegalStateException("default price must be energy/2.0/ki/200,"
                    + " got " + fallback);
        }
        CreationCosts.CreationCost beamCost = CreationCosts.INSTANCE.costFor("beam")
                .orElseThrow(() -> new IllegalStateException("beam price missing"));
        if (beamCost.track() != Track.PHYSICAL || beamCost.amount() != 50.0D) {
            throw new IllegalStateException("KiType entry override must win (keys are"
                    + " uppercased), got " + beamCost);
        }
        if (CreationCosts.INSTANCE.costFor("bad").orElseThrow().progress() != 2.0D) {
            throw new IllegalStateException("invalid-resource entry must be skipped"
                    + " (default applies)");
        }

        // spendProgress: funded draw is exact, overdraw floors at zero.
        Player player = helper.makeMockPlayer();
        CultivationData cultivation = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        cultivation.addProgress(Track.ENERGY, 5.0D);
        double spent = cultivation.spendProgress(Track.ENERGY, 2.0D);
        if (Math.abs(spent - 2.0D) > 1.0E-9D
                || Math.abs(cultivation.layerProgress(Track.ENERGY) - 3.0D) > 1.0E-9D) {
            throw new IllegalStateException("funded spend must be exact (2 of 5), got"
                    + " spent=" + spent + " left="
                    + cultivation.layerProgress(Track.ENERGY));
        }
        double overdraw = cultivation.spendProgress(Track.ENERGY, 10.0D);
        if (Math.abs(overdraw - 3.0D) > 1.0E-9D
                || cultivation.layerProgress(Track.ENERGY) != 0.0D) {
            throw new IllegalStateException("overdraw must floor at the available"
                    + " progress, got spent=" + overdraw + " left="
                    + cultivation.layerProgress(Track.ENERGY));
        }
        CreationCosts.INSTANCE.clear();
        helper.succeed();
    }
    /**
     * WP4-D2 price sync: the wire round-trips exactly - teaching rows,
     * the teaching default, creation rows and the creation default all
     * survive encode/decode byte-for-byte (the client cache builds its
     * lookup semantics from this packet).
     */
    @GameTest(template = "empty")
    public static void prices_sync(GameTestHelper helper) {
        JsonObject teachFile = new JsonObject();
        JsonObject teachDefault = new JsonObject();
        teachDefault.addProperty("item", "minecraft:nether_star");
        teachDefault.addProperty("count", 3);
        teachFile.add("default", teachDefault);
        JsonObject teachEntries = new JsonObject();
        JsonObject heal = new JsonObject();
        heal.addProperty("item", "minecraft:golden_apple");
        heal.addProperty("count", 2);
        teachEntries.add("heal", heal);
        teachFile.add("entries", teachEntries);
        TeachingCosts.INSTANCE.apply(Map.of(
                new ResourceLocation(DragonMineZCultivation.MOD_ID, "costs"),
                teachFile));

        JsonObject createFile = new JsonObject();
        JsonObject createDefault = new JsonObject();
        createDefault.addProperty("track", "energy");
        createDefault.addProperty("progress", 4.5D);
        createDefault.addProperty("resource", "ki");
        createDefault.addProperty("amount", 150.0D);
        createFile.add("default", createDefault);
        createFile.add("entries", new JsonObject());
        CreationCosts.INSTANCE.apply(Map.of(
                new ResourceLocation(DragonMineZCultivation.MOD_ID, "costs"),
                createFile));

        PricesSyncS2C original = PricesSyncS2C.fromManagers();
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        PricesSyncS2C.encode(original, buffer);
        PricesSyncS2C decoded = PricesSyncS2C.decode(buffer);

        if (decoded.teachingEntries().size() != 1) {
            throw new IllegalStateException("expected one teaching entry, got "
                    + decoded.teachingEntries().size());
        }
        PricesSyncS2C.TeachingRow entry = decoded.teachingEntries().get(0);
        if (!"heal".equals(entry.key())
                || !"minecraft:golden_apple".equals(entry.item())
                || entry.count() != 2) {
            throw new IllegalStateException("teaching entry must round-trip, got " + entry);
        }
        if (!"minecraft:nether_star".equals(decoded.teachingDefault().item())
                || decoded.teachingDefault().count() != 3) {
            throw new IllegalStateException("teaching default must round-trip, got "
                    + decoded.teachingDefault());
        }
        PricesSyncS2C.CreationRow creation = decoded.creationDefault();
        if (!"energy".equals(creation.track())
                || Math.abs(creation.progress() - 4.5D) > 1.0E-9D
                || !"ki".equals(creation.resource())
                || Math.abs(creation.amount() - 150.0D) > 1.0E-9D) {
            throw new IllegalStateException("creation default must round-trip, got "
                    + creation);
        }
        if (!decoded.creationEntries().isEmpty()) {
            throw new IllegalStateException("no creation entries were loaded");
        }
        TeachingCosts.INSTANCE.clear();
        CreationCosts.INSTANCE.clear();
        helper.succeed();
    }
    /**
     * Cultivation state sync (foundation for D2's lock and D3b's
     * ladders): mutators mark the state dirty, the packet round-trips
     * tiers/progress/divinity byte-for-byte, and applySync overwrites
     * a client copy and clears the flag - never re-marking.
     */
    @GameTest(template = "empty")
    public static void cultivation_sync(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData cultivation = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        if (cultivation.isDirty()) {
            throw new IllegalStateException("a fresh state owes no sync");
        }
        cultivation.addProgress(Track.ENERGY, 5.0D);
        cultivation.setFocus("aspect:ki");
        cultivation.setResearch("pills", 2);
        cultivation.setMeditationStage(3);
        cultivation.addFocusGain("hp", 12.5D);
        if (!cultivation.isDirty()) {
            throw new IllegalStateException("a mutator must mark the state dirty");
        }
        CultivationSyncS2C packet = CultivationSyncS2C.from(cultivation);
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        CultivationSyncS2C.encode(packet, buffer);
        CultivationSyncS2C decoded = CultivationSyncS2C.decode(buffer);
        if (decoded.tiers().length != Track.values().length
                || decoded.progress().length != Track.values().length) {
            throw new IllegalStateException("track counts must round-trip");
        }
        if (Math.abs(decoded.progress()[Track.ENERGY.ordinal()] - 5.0D) > 1.0E-9D) {
            throw new IllegalStateException("progress must round-trip, got "
                    + decoded.progress()[Track.ENERGY.ordinal()]);
        }
        if (!"aspect:ki".equals(decoded.focus())
                || decoded.research().getOrDefault("pills", 0) != 2
                || decoded.meditationStage() != 3
                || Math.abs(decoded.focusGains().getOrDefault("hp", 0.0D)
                        - 12.5D) > 1.0E-9D) {
            throw new IllegalStateException("focus, research, stage and gains"
                    + " must round-trip, got " + decoded.focus() + " / "
                    + decoded.research() + " / " + decoded.meditationStage()
                    + " / " + decoded.focusGains());
        }
        CultivationData clientCopy = new CultivationData();
        clientCopy.applySync(decoded.tiers(), decoded.progress(), decoded.divinity(),
                decoded.focus(), decoded.research(), decoded.meditationStage(),
                decoded.focusGains());
        if (Math.abs(clientCopy.layerProgress(Track.ENERGY) - 5.0D) > 1.0E-9D
                || clientCopy.isDirty()) {
            throw new IllegalStateException("applySync must overwrite and clear the"
                    + " flag (got progress=" + clientCopy.layerProgress(Track.ENERGY)
                    + " dirty=" + clientCopy.isDirty() + ")");
        }
        if (!"aspect:ki".equals(clientCopy.focus())
                || clientCopy.researchTier("pills") != 2
                || clientCopy.meditationStage() != 3
                || Math.abs(clientCopy.focusGain("hp") - 12.5D) > 1.0E-9D) {
            throw new IllegalStateException("applySync must carry focus, research,"
                    + " stage and gains (got focus=" + clientCopy.focus() + " pills="
                    + clientCopy.researchTier("pills") + " stage="
                    + clientCopy.meditationStage() + " hp="
                    + clientCopy.focusGain("hp") + ")");
        }
        // The gains also survive the death-clone copy and the NBT round trip.
        CultivationData cloned = new CultivationData();
        cloned.copyFrom(clientCopy);
        CultivationData restored = new CultivationData();
        restored.load(cloned.save());
        if (Math.abs(restored.focusGain("hp") - 12.5D) > 1.0E-9D) {
            throw new IllegalStateException("focus gains must survive copy and"
                    + " NBT (got " + restored.focusGain("hp") + ")");
        }
        // A breakthrough marks again (respawn clone path included).
        clientCopy.clearDirty();
        clientCopy.addProgress(Track.ENERGY, 1000.0D);
        if (!clientCopy.tryBreakthrough(null, Track.ENERGY) || !clientCopy.isDirty()) {
            throw new IllegalStateException("a breakthrough must owe a sync");
        }
        helper.succeed();
    }
    /**
     * WP4 grandfathering (issue #4 acceptance): an existing level far
     * above the current cultivation ceiling survives untouched - the
     * ladder only ever increments, never clamps down - and it resumes
     * climbing the moment cultivation's ceiling grows past it.
     */
    @GameTest(template = "empty")
    public static void grandfathered_levels_survive(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData cultivation = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));

        // A pre-existing character: level 7 while tier 0's ceiling is 2.
        stats.getSkills().registerDefaultSkill("old_skill", 10);
        stats.getSkills().setSkillLevel("old_skill", 7);
        if (cultivation.levelCeiling("skills", "old_skill") != 2) {
            throw new IllegalStateException("expected ceiling 2 at tier 0, got "
                    + cultivation.levelCeiling("skills", "old_skill"));
        }
        SkillProgress.grant(player, "old_skill", 100000.0D);
        if (stats.getSkills().getSkillLevel("old_skill") != 7) {
            throw new IllegalStateException("a grandfathered level must never be"
                    + " clamped down, got " + stats.getSkills().getSkillLevel("old_skill"));
        }

        // When cultivation's ceiling grows past it, climbing resumes.
        while (cultivation.tier(Track.ENERGY) < 3) {
            cultivation.addProgress(Track.ENERGY, 1000.0D);
            if (!cultivation.tryBreakthrough(player, Track.ENERGY)) {
                throw new IllegalStateException(
                        "climb blocked at " + cultivation.tier(Track.ENERGY));
            }
        }
        SkillProgress.grant(player, "old_skill", 100000.0D);
        int resumed = stats.getSkills().getSkillLevel("old_skill");
        if (resumed != 8) {
            throw new IllegalStateException("climbing must resume at the new rung"
                    + " (min(10, ceiling 8) = 8), got " + resumed);
        }
        helper.succeed();
    }

    /**
     * M2a: a meditation sit pays focus-directed cultivation progress, not
     * TP (cultivation#6). The session starts through Sparking's own
     * command - the keybind's server entry - and is driven through its
     * real tick loop (Phase.END, one cycle per 100 ticks); after a full
     * cycle realm progress must have moved while TP stayed put, with the
     * budget gate and interruption rules running untouched around it.
     */
    @GameTest(template = "empty")
    public static void meditation_payout_redirects(GameTestHelper helper) {
        // Sparking refuses airborne starts; stand a fake player (no-op
        // connection, no chat) on the test floor and let collision set the
        // grounded flag the way the game does.
        helper.setBlock(new BlockPos(0, 0, 0), Blocks.STONE);
        ServerPlayer player = new FakePlayer(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "meditation-test"));
        BlockPos feet = helper.absolutePos(new BlockPos(0, 1, 0));
        player.setPos(feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D);
        player.move(MoverType.SELF, new Vec3(0.0D, -0.5D, 0.0D));

        CultivationData cultivation = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
        double tpBefore = stats.getResources().getTrainingPointsExact();
        double progressBefore = cultivation.layerProgress(Track.ENERGY);

        CommandDispatcher<CommandSourceStack> dispatcher =
                helper.getLevel().getServer().getCommands().getDispatcher();
        dispatchMeditate(dispatcher, player);
        if (!Meditation.meditating(player.getUUID())) {
            throw new IllegalStateException("the sit did not start (Sparking refused)");
        }

        // The mock player is never ticked by the world, so drive Sparking's
        // loop ourselves: 105 END phases = one full 100-tick cycle.
        TickEvent.PlayerTickEvent endPhase = new TickEvent.PlayerTickEvent(
                TickEvent.Phase.END, player);
        for (int i = 0; i < 105; i++) {
            Meditation.tick(endPhase);
        }
        if (!Meditation.meditating(player.getUUID())) {
            throw new IllegalStateException("the sit ended early (interruption fired)");
        }

        double gained = cultivation.layerProgress(Track.ENERGY) - progressBefore;
        if (gained <= 0.0D) {
            throw new IllegalStateException("the redirect must write realm progress"
                    + " (gained " + gained + ")");
        }
        double sitGain = SitGain.of(player.getUUID());
        if (sitGain <= 0.0D) {
            throw new IllegalStateException("the payout must feed the status"
                    + " popup's sit total (got " + sitGain + ")");
        }
        double tpAfter = stats.getResources().getTrainingPointsExact();
        if (Math.abs(tpAfter - tpBefore) > 1.0E-6D) {
            throw new IllegalStateException("TP must not move while meditating: "
                    + tpBefore + " -> " + tpAfter);
        }

        // Toggle off again so the session does not outlive the test.
        dispatchMeditate(dispatcher, player);
        helper.succeed();
    }

    /**
     * Runs {@code /dmzsparking meditate} for the player, registering the
     * subtree first when this headless graph has no dmzsparking command
     * root yet.
     *
     * @param dispatcher the server's command dispatcher
     * @param player the sitting player
     */
    private static void dispatchMeditate(CommandDispatcher<CommandSourceStack> dispatcher,
                                         ServerPlayer player) {
        try {
            dispatcher.execute("dmzsparking meditate", player.createCommandSourceStack());
        } catch (CommandSyntaxException first) {
            dispatcher.register(Commands.literal("dmzsparking").then(Meditation.node()));
            try {
                dispatcher.execute("dmzsparking meditate",
                        player.createCommandSourceStack());
            } catch (CommandSyntaxException second) {
                throw new IllegalStateException("dmzsparking meditate failed to parse: "
                        + second.getMessage());
            }
        }
    }

    /**
     * The breakthrough seam: a filled tier calls BreakthroughGains
     * directly (cultivation's own since the focus re-home), so max
     * health must move - proving the track id contract lines up and
     * the gains land on a real holder.
     */
    @GameTest(template = "empty")
    public static void breakthrough_writes_attributes(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        double hpBefore = player.getAttribute(Attributes.MAX_HEALTH).getValue();

        data.addProgress(Track.PHYSICAL, 1000.0D);
        if (!data.tryBreakthrough(player, Track.PHYSICAL)) {
            throw new IllegalStateException("a filled physical tier must break through");
        }
        double gained = player.getAttribute(Attributes.MAX_HEALTH).getValue() - hpBefore;
        if (gained <= 0.0D) {
            throw new IllegalStateException("our breakthrough gains must move"
                    + " max health (gained " + gained + ") - is the track id"
                    + " physical?");
        }
        helper.succeed();
    }

    /**
     * Breakthrough gains: a breakthrough writes the configured amounts
     * as additive modifiers on the expected attributes, re-application
     * accumulates into one modifier, and a second identical
     * breakthrough yields less - the no-cap curve bites and never caps.
     * The knobs are CultivationConfig's [breakthrough.*] section and
     * its [growth.*] curve shape, read through their unloaded-config
     * fallbacks.
     */
    @GameTest(template = "empty")
    public static void breakthrough_gains_curve(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        double hpBefore = player.getAttribute(Attributes.MAX_HEALTH)
                .getValue();
        double armorBefore = player.getAttribute(Attributes.ARMOR)
                .getValue();
        double speedBefore = player.getAttribute(Attributes.MOVEMENT_SPEED)
                .getValue();
        double damageBefore = player.getAttribute(Attributes.ATTACK_DAMAGE)
                .getValue();

        BreakthroughGains.apply(player, "physical");
        double hpFirst = player.getAttribute(Attributes.MAX_HEALTH)
                .getValue() - hpBefore;
        double armorFirst = player.getAttribute(Attributes.ARMOR)
                .getValue() - armorBefore;
        double speedFirst = player.getAttribute(Attributes.MOVEMENT_SPEED)
                .getValue() - speedBefore;
        double damageFirst = player.getAttribute(Attributes.ATTACK_DAMAGE)
                .getValue() - damageBefore;
        if (hpFirst <= 0.0D || armorFirst <= 0.0D
                || speedFirst <= 0.0D || damageFirst <= 0.0D) {
            throw new IllegalStateException("a physical breakthrough must"
                    + " move all four configured attributes, got hp="
                    + hpFirst + " armor=" + armorFirst + " speed="
                    + speedFirst + " damage=" + damageFirst);
        }

        BreakthroughGains.apply(player, "physical");
        double hpSecond = player.getAttribute(Attributes.MAX_HEALTH)
                .getValue() - hpBefore - hpFirst;
        double armorSecond = player.getAttribute(Attributes.ARMOR)
                .getValue() - armorBefore - armorFirst;
        if (hpSecond <= 0.0D || armorSecond <= 0.0D) {
            throw new IllegalStateException("the second breakthrough must"
                    + " still gain (no cap), got hp=" + hpSecond
                    + " armor=" + armorSecond);
        }
        if (!(hpSecond < hpFirst) || !(armorSecond < armorFirst)) {
            throw new IllegalStateException("the no-cap curve must bite:"
                    + " first hp=" + hpFirst + " second=" + hpSecond
                    + ", first armor=" + armorFirst + " second="
                    + armorSecond);
        }
        double accumulated = AttributeWrites.gainAmount(
                player.getAttribute(Attributes.MAX_HEALTH),
                BreakthroughGains.SOURCE);
        if (Math.abs(accumulated - (hpFirst + hpSecond)) > 1.0E-9D) {
            throw new IllegalStateException("re-application must"
                    + " accumulate into one modifier, got " + accumulated
                    + " expected " + (hpFirst + hpSecond));
        }

        // The spiritual track writes no attribute: its gain IS the
        // ladder advance (owner ruling) - everything spiritual reads
        // realm and grade instead.
        BreakthroughGains.apply(player, "spiritual");

        // The energy track moves the PWR main stat's BASE (DMZ reads
        // main stats base-only) plus the ki pool.
        Attribute kiPower = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation("dragonminez", "ki_power"));
        Attribute maxEnergy = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation("dragonminez", "max_energy"));
        if (kiPower == null || maxEnergy == null) {
            throw new IllegalStateException("DMZ registers ki_power and"
                    + " max_energy on players");
        }
        AttributeInstance pwr = player.getAttribute(kiPower);
        AttributeInstance pool = player.getAttribute(maxEnergy);
        if (pwr == null || pool == null) {
            throw new IllegalStateException("DMZ main stats must sit on"
                    + " players");
        }
        double pwrBaseBefore = pwr.getBaseValue();
        double poolBefore = pool.getValue();
        BreakthroughGains.apply(player, "energy");
        double pwrFirst = pwr.getBaseValue() - pwrBaseBefore;
        if (pwrFirst <= 0.0D) {
            throw new IllegalStateException("an energy breakthrough must"
                    + " raise the PWR base, got " + pwrBaseBefore + " -> "
                    + pwr.getBaseValue());
        }
        if (pool.getValue() <= poolBefore) {
            throw new IllegalStateException("an energy breakthrough must"
                    + " raise the ki pool");
        }
        // The main stat is no-cap too: a second breakthrough still
        // grows it, and the curve bites (a smaller step than the first).
        BreakthroughGains.apply(player, "energy");
        double pwrSecond = pwr.getBaseValue() - pwrBaseBefore - pwrFirst;
        if (pwrSecond <= 0.0D) {
            throw new IllegalStateException("a second energy"
                    + " breakthrough must still gain PWR (no cap), got "
                    + pwrSecond);
        }
        if (!(pwrSecond < pwrFirst)) {
            throw new IllegalStateException("the no-cap curve must bite"
                    + " on PWR: first=" + pwrFirst + " second=" + pwrSecond);
        }

        BreakthroughGains.apply(player, "no_such_track");
        helper.succeed();
    }

    /**
     * The alchemy pane's data backbone (cultivation#1's M4 design, the
     * pane directive): five families load from the datapack in pane
     * order with five-tier ladders, the research state round-trips
     * through NBT, and the focus picker validates against the loaded
     * families.
     */
    @GameTest(template = "empty")
    public static void alchemy_families_load(GameTestHelper helper) {
        List<AlchemyFamily> families = AlchemyManager.INSTANCE.families();
        String[] expected = {"pills", "improvements", "potions", "charms",
                "growing"};
        if (families.size() != expected.length) {
            throw new IllegalStateException("five alchemy families must load, got "
                    + families.size());
        }
        for (int i = 0; i < expected.length; i++) {
            AlchemyFamily family = families.get(i);
            if (!expected[i].equals(family.id())) {
                throw new IllegalStateException("family order must follow the"
                        + " datapack order, got " + family.id() + " at " + i);
            }
            if (family.tiers().size() != 5) {
                throw new IllegalStateException("family " + family.id()
                        + " must carry five research tiers, got "
                        + family.tiers().size());
            }
        }
        CultivationData data = new CultivationData();
        data.setResearch("pills", 3);
        CultivationData restored = new CultivationData();
        restored.load(data.save());
        if (restored.researchTier("pills") != 3
                || restored.researchTier("charms") != 0) {
            throw new IllegalStateException("research must round-trip through NBT"
                    + " (pills=" + restored.researchTier("pills") + " charms="
                    + restored.researchTier("charms") + ")");
        }
        if (!FocusOptions.known("research:pills")
                || !FocusOptions.known("realm:spiritual")
                || !FocusOptions.known("aspect:ki_efficiency")
                || FocusOptions.known("research:not_a_family")) {
            throw new IllegalStateException("the focus picker must validate against"
                    + " the loaded families and the plan's option lists");
        }
        // The picker's shape (owner rulings): no groups, no
        // everything, the held item under spirit alone, and the realm
        // option named for what it does.
        List<FocusOptions.Option> physical =
                FocusOptions.optionsFor(Track.PHYSICAL);
        for (FocusOptions.Option option : physical) {
            if (option.id().startsWith("group:")
                    || option.id().startsWith("general:")
                    || option.id().equals("infusion")) {
                throw new IllegalStateException("the physical picker must offer"
                        + " neither groups, everything nor the held item, got "
                        + option.id());
            }
        }
        if (!"gui.dragonminez_cultivation.focus.realm_breakthrough"
                .equals(physical.get(0).labelKey())) {
            throw new IllegalStateException("the realm option must read Realm"
                    + " Breakthrough, got " + physical.get(0).labelKey());
        }
        List<FocusOptions.Option> spiritual =
                FocusOptions.optionsFor(Track.SPIRITUAL);
        boolean heldItem = spiritual.stream()
                .anyMatch(option -> option.id().equals("infusion"));
        if (!heldItem) {
            throw new IllegalStateException("the held item must live under the"
                    + " spiritual menu alone");
        }
        // The sit popup states the focus the way the picker names it.
        Component realmLabel = FocusOptions.labelFor("realm:physical");
        if (!(realmLabel.getContents() instanceof TranslatableContents realm)
                || !"gui.dragonminez_cultivation.focus.realm_breakthrough"
                        .equals(realm.getKey())) {
            throw new IllegalStateException("the popup must name the realm"
                    + " focus Realm Breakthrough, got " + realmLabel);
        }
        Component aspectLabel = FocusOptions.labelFor("aspect:str");
        if (!(aspectLabel.getContents() instanceof TranslatableContents aspect)
                || !"gui.dragonminez_cultivation.focus.aspect.str"
                        .equals(aspect.getKey())) {
            throw new IllegalStateException("the popup must name an aspect"
                    + " focus by its stat name, not a raw id, got "
                    + aspectLabel);
        }
        if (!"not_a_group".equals(
                FocusOptions.labelFor("group:not_a_group").getString())) {
            throw new IllegalStateException("a stale focus id must fall back"
                    + " to plain text, never a translation key");
        }
        helper.succeed();
    }

    /**
     * M2 focus writers: an aspect pays onto its attribute (DMZ main
     * stats accumulate on the base), ki efficiency grows the discount
     * layer, a stale group focus refuses (groups are gone), research
     * banks a tier and stops at the spirit ceiling, general spreads
     * across the track, an unfilled form focus refuses, and a realm
     * focus moves the ladder at points-to-layers scale.
     */
    @GameTest(template = "empty")
    public static void focus_writers_pay(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));

        // A main-stat aspect grows on its base (base-read in DMZ).
        Attribute strength = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation("dragonminez", "strength"));
        if (strength == null) {
            throw new IllegalStateException("DMZ main stats must be registered");
        }
        double strBaseBefore = player.getAttribute(strength).getBaseValue();
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("aspect:str"), 10.0D)) {
            throw new IllegalStateException("the str aspect must take the payout");
        }
        if (player.getAttribute(strength).getBaseValue() <= strBaseBefore) {
            throw new IllegalStateException("the str aspect must raise its base");
        }
        if (data.focusGain("str") <= 0.0D) {
            throw new IllegalStateException("the str payout must be recorded on"
                    + " the path's focus gains");
        }

        // PWR is base-read too: the ki_power BASE must move.
        Attribute kiPower = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation("dragonminez", "ki_power"));
        if (kiPower == null) {
            throw new IllegalStateException("DMZ main stats must be registered");
        }
        double pwrBaseBefore = player.getAttribute(kiPower).getBaseValue();
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("aspect:pwr"), 10.0D)) {
            throw new IllegalStateException("the pwr aspect must pay");
        }
        if (player.getAttribute(kiPower).getBaseValue() <= pwrBaseBefore) {
            throw new IllegalStateException(
                    "main-stat aspects accumulate on the base");
        }

        // The unified ki sub-stat is an additive discount layer: the
        // mock player carries it through the same attribute-modification
        // event DMZ's main stats ride, and the payout grows it.
        Attribute kiEfficiency = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation("dragonminez_cultivation",
                        "ki_efficiency"));
        if (kiEfficiency == null
                || CultivationAttributes.KI_EFFICIENCY.get() != kiEfficiency) {
            throw new IllegalStateException(
                    "ki_efficiency must be registered under our namespace");
        }
        AttributeInstance efficiency = player.getAttribute(kiEfficiency);
        if (efficiency == null) {
            throw new IllegalStateException("ki_efficiency must sit on players");
        }
        double effBefore = efficiency.getValue();
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("aspect:ki_efficiency"), 10.0D)) {
            throw new IllegalStateException(
                    "the ki efficiency aspect must take the payout");
        }
        if (efficiency.getValue() <= effBefore) {
            throw new IllegalStateException(
                    "the ki efficiency payout must grow the divisor");
        }

        // A group focus pays nothing now (owner ruling: groups are
        // gone) - the log line documents the removal for stale saves.
        if (FocusWriters.pay(player, data,
                MeditationYield.parseFocus("group:vitality"), 10.0D)) {
            throw new IllegalStateException(
                    "a stale group focus must refuse to pay");
        }

        // Research: a fresh spirit (tier 0) caps at one tier; ten
        // points at cost five take it there, the next is refused.
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("research:pills"), 10.0D)) {
            throw new IllegalStateException("research must bank its first tier");
        }
        if (data.researchTier("pills") != 1) {
            throw new IllegalStateException("ten points at cost five must tip"
                    + " exactly one tier, got " + data.researchTier("pills"));
        }
        if (FocusWriters.pay(player, data,
                MeditationYield.parseFocus("research:pills"), 10.0D)) {
            throw new IllegalStateException(
                    "the spirit ceiling must hold the second payout");
        }

        // General spreads across the track: the strength base moves.
        double strMid = player.getAttribute(strength).getBaseValue();
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("general:physical"), 10.0D)) {
            throw new IllegalStateException("a general focus must spread");
        }
        if (player.getAttribute(strength).getBaseValue() <= strMid) {
            throw new IllegalStateException("the spread must reach strength");
        }

        // No current form: the form focus refuses instead of guessing.
        if (FocusWriters.pay(player, data,
                MeditationYield.parseFocus("form"), 10.0D)) {
            throw new IllegalStateException("without a selected form the"
                    + " form focus must pay nothing");
        }

        // A realm focus advances the ladder (points -> layers: 100 = 1).
        double progressBefore = data.layerProgress(Track.ENERGY);
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("realm:energy"), 100.0D)) {
            throw new IllegalStateException("the realm focus must pay");
        }
        if (Math.abs(data.layerProgress(Track.ENERGY) - progressBefore - 1.0D)
                > 1.0E-9D) {
            throw new IllegalStateException("one hundred points must be one"
                    + " layer, got " + (data.layerProgress(Track.ENERGY)
                    - progressBefore));
        }
        helper.succeed();
    }

    /**
     * The world-trickle table (decision 2): a row pays its tracks at
     * its rate, a file that parses but fails keeps its last good row,
     * and a removed file silences its source - datapackable,
     * log-and-skip, removal-aware (decision 9).
     */
    @GameTest(template = "empty")
    public static void trickle_table_pays(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
        ResourceLocation id = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "combat");
        try {
            JsonObject row = new JsonObject();
            row.addProperty("id", "combat");
            JsonArray tracks = new JsonArray();
            tracks.add("physical");
            row.add("tracks", tracks);
            row.addProperty("rate", 5.0D);
            TrickleManager.INSTANCE.apply(Map.of(id, row));

            double before = data.layerProgress(Track.PHYSICAL);
            TrickleManager.INSTANCE.pay(player, "combat", 10.0D);
            if (Math.abs(data.layerProgress(Track.PHYSICAL) - before - 0.5D)
                    > 1.0E-9D) {
                throw new IllegalStateException("a row must pay rate x units"
                        + " / 100 layers, got "
                        + (data.layerProgress(Track.PHYSICAL) - before));
            }

            // A file that parses but fails keeps its last good row.
            TrickleManager.INSTANCE.apply(
                    Map.of(id, new JsonPrimitive("broken")));
            TrickleManager.INSTANCE.pay(player, "combat", 10.0D);
            if (Math.abs(data.layerProgress(Track.PHYSICAL) - before - 1.0D)
                    > 1.0E-9D) {
                throw new IllegalStateException("a broken file must keep the"
                        + " last good row paying");
            }

            // A removed file silences its source; unknown sources never pay.
            TrickleManager.INSTANCE.apply(Map.of());
            TrickleManager.INSTANCE.pay(player, "combat", 10.0D);
            TrickleManager.INSTANCE.pay(player, "mining", 10.0D);
            if (Math.abs(data.layerProgress(Track.PHYSICAL) - before - 1.0D)
                    > 1.0E-9D) {
                throw new IllegalStateException("a removed source must pay"
                        + " nothing");
            }
        } finally {
            TrickleManager.INSTANCE.clear();
        }
        helper.succeed();
    }

    /**
     * The site factor (cultivation#1 M2): the shipped feng-shui rows
     * load through decision 9's discipline (a broken elements file
     * keeps its last good row, removed files drop their rows), and
     * the reader scores a bare open spot lowest, an arranged
     * five-element ring above it, and a back-to-wall + water-front
     * grotto highest (relative ordering only - skylight may lag the
     * placements).
     */
    @GameTest(template = "empty")
    public static void fengshui_site_scores(GameTestHelper helper) {
        helper.setDayTime(1000);
        helper.setBlock(new BlockPos(0, 0, 0), Blocks.STONE);
        ServerPlayer player = new FakePlayer(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "fengshui-test"));
        BlockPos feet = helper.absolutePos(new BlockPos(0, 1, 0));
        player.setPos(feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D);
        // Facing east (+X): the wall goes behind (-X), water in front.
        player.setYRot(270.0F);

        Optional<FengShuiElements> shippedElements =
                FengShuiManager.INSTANCE.elements();
        Optional<FengShuiTerms> shippedTerms =
                FengShuiManager.INSTANCE.terms();
        try {
            if (shippedElements.isEmpty() || shippedTerms.isEmpty()) {
                throw new IllegalStateException("the shipped fengshui"
                        + " rows must load from src/generated/resources");
            }

            // A bare, open, daylit spot scores the lowest...
            double bare = FengShuiSite.scan(player);

            // ...an arranged five-element ring (back/side arc only, so
            // the form terms stay identical) ranks above it...
            helper.setBlock(new BlockPos(0, 1, -1), Blocks.OAK_LOG);
            helper.setBlock(new BlockPos(0, 1, 1), Blocks.MAGMA_BLOCK);
            helper.setBlock(new BlockPos(-1, 1, -1), Blocks.DIRT);
            helper.setBlock(new BlockPos(-1, 1, 1), Blocks.IRON_BLOCK);
            helper.setBlock(new BlockPos(-1, 1, 0), Blocks.ICE);
            double ring = FengShuiSite.scan(player);
            helper.setBlock(new BlockPos(0, 1, -1), Blocks.AIR);
            helper.setBlock(new BlockPos(0, 1, 1), Blocks.AIR);
            helper.setBlock(new BlockPos(-1, 1, -1), Blocks.AIR);
            helper.setBlock(new BlockPos(-1, 1, 1), Blocks.AIR);
            helper.setBlock(new BlockPos(-1, 1, 0), Blocks.AIR);

            // ...and a real grotto - two deep, two high stone backing
            // plus water in front - tops the ring.
            helper.setBlock(new BlockPos(-1, 1, 0), Blocks.STONE);
            helper.setBlock(new BlockPos(-2, 1, 0), Blocks.STONE);
            helper.setBlock(new BlockPos(-1, 2, 0), Blocks.STONE);
            helper.setBlock(new BlockPos(-2, 2, 0), Blocks.STONE);
            helper.setBlock(new BlockPos(1, 1, 0), Blocks.WATER);
            double grotto = FengShuiSite.scan(player);
            if (!(grotto > ring && ring > bare)) {
                throw new IllegalStateException("expected grotto > ring"
                        + " > bare, got " + grotto + " / " + ring + " / "
                        + bare);
            }

            // The reload discipline on a synthetic elements row.
            ResourceLocation elementsId = new ResourceLocation(
                    DragonMineZCultivation.MOD_ID, "elements");
            JsonObject file = new JsonObject();
            file.addProperty("minCount", 3);
            file.addProperty("monocultureFactor", 0.5D);
            JsonObject one = new JsonObject();
            one.addProperty("weight", 0.1D);
            one.addProperty("cap", 0.5D);
            JsonArray blocks = new JsonArray();
            blocks.add("minecraft:bedrock");
            one.add("blocks", blocks);
            JsonObject table = new JsonObject();
            table.add("testel", one);
            file.add("elements", table);
            FengShuiManager.INSTANCE.apply(Map.of(elementsId, file));
            if (!FengShuiManager.INSTANCE.elements().orElseThrow()
                    .elements().containsKey("testel")) {
                throw new IllegalStateException("a valid row must load");
            }

            // A file that parses but fails keeps its last good row.
            FengShuiManager.INSTANCE.apply(
                    Map.of(elementsId, new JsonPrimitive("broken")));
            if (!FengShuiManager.INSTANCE.elements().orElseThrow()
                    .elements().containsKey("testel")) {
                throw new IllegalStateException("a broken file must keep"
                        + " the last good row");
            }

            // Removed files drop their rows (decision 9).
            FengShuiManager.INSTANCE.apply(Map.of());
            if (FengShuiManager.INSTANCE.elements().isPresent()
                    || FengShuiManager.INSTANCE.terms().isPresent()) {
                throw new IllegalStateException("removed files must drop"
                        + " both rows");
            }
        } finally {
            restoreShippedFengShui(shippedElements, shippedTerms);
        }
        helper.succeed();
    }

    /**
     * Re-applies the shipped feng-shui rows the synthetic pass
     * dropped, so later cycles score against the real datapack table
     * again.
     *
     * @param elements the captured shipped element row
     * @param terms the captured shipped form/light row
     */
    private static void restoreShippedFengShui(
            Optional<FengShuiElements> elements,
            Optional<FengShuiTerms> terms) {
        Map<ResourceLocation, JsonElement> rows = new HashMap<>();
        elements.ifPresent(row -> rows.put(new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "elements"),
                FengShuiCodec.ELEMENTS.encodeStart(JsonOps.INSTANCE, row)
                        .getOrThrow(false, message -> {
                            throw new IllegalStateException(message);
                        })));
        terms.ifPresent(row -> rows.put(new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "site"),
                FengShuiCodec.TERMS.encodeStart(JsonOps.INSTANCE, row)
                        .getOrThrow(false, message -> {
                            throw new IllegalStateException(message);
                        })));
        FengShuiManager.INSTANCE.apply(rows);
    }

    /**
     * The training-minigame trickle (cultivation#1's minigame table):
     * fractional payouts bank until whole stat points accumulate, a
     * file that parses but fails keeps its last good row, and unknown
     * or removed sources pay nothing (decision 9).
     */
    @GameTest(template = "empty")
    public static void minigame_trickle_pays(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        StatsData data = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "StatsData missing"));
        ResourceLocation id = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "minigame_control");
        // Loading the mixin targets proves the two training mixins
        // apply: a bad Coerce/accessor signature fails here loudly
        // instead of the first live minigame (docs/mixin-rules.md).
        try {
            Class.forName(
                    "com.dragonminez.common.training.MinigameSessionManager",
                    false, SmokeGameTests.class.getClassLoader());
            Class.forName("com.dragonminez.common.stats.character.Resources",
                    false, SmokeGameTests.class.getClassLoader());
        } catch (ClassNotFoundException exception) {
            throw new IllegalStateException("DMZ training classes missing",
                    exception);
        }
        int before = data.getStats().getEnergy();
        try {
            JsonObject row = new JsonObject();
            row.addProperty("id", "minigame_control");
            row.addProperty("stat", "ene");
            row.addProperty("rate", 0.5D);
            TrickleManager.INSTANCE.apply(Map.of(id, row));

            // Half a point banks; the whole one grants.
            TrickleManager.INSTANCE.payMinigame(
                    player, "minigame_control", 1.0D);
            if (data.getStats().getEnergy() != before) {
                throw new IllegalStateException("half a point must bank, not"
                        + " grant, got "
                        + (data.getStats().getEnergy() - before));
            }
            TrickleManager.INSTANCE.payMinigame(
                    player, "minigame_control", 1.0D);
            if (data.getStats().getEnergy() != before + 1) {
                throw new IllegalStateException("a whole banked point must"
                        + " grant, got "
                        + (data.getStats().getEnergy() - before));
            }

            // A file that parses but fails keeps its last good row.
            TrickleManager.INSTANCE.apply(
                    Map.of(id, new JsonPrimitive("broken")));
            TrickleManager.INSTANCE.payMinigame(
                    player, "minigame_control", 2.0D);
            if (data.getStats().getEnergy() != before + 2) {
                throw new IllegalStateException("a broken file must keep the"
                        + " last good row paying");
            }

            // Unknown and removed sources pay nothing.
            TrickleManager.INSTANCE.payMinigame(
                    player, "minigame_gravity", 10.0D);
            TrickleManager.INSTANCE.apply(Map.of());
            TrickleManager.INSTANCE.payMinigame(
                    player, "minigame_control", 10.0D);
            if (data.getStats().getEnergy() != before + 2) {
                throw new IllegalStateException("unknown or removed sources"
                        + " must pay nothing");
            }
        } finally {
            TrickleManager.INSTANCE.clear();
        }
        helper.succeed();
    }
}
//?}