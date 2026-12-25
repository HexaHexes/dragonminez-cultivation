//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import com.dragonminez.common.init.MainEffects;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import java.util.Map;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.progression.CultivationRates;
import org.bitwisemadness.dragonminezcultivation.progression.ProgressionManager;
import org.bitwisemadness.dragonminezcultivation.progression.SkillProgress;
import org.bitwisemadness.dragonminezcultivation.teaching.TeachingCosts;
import org.bitwisemadness.dragonminezcultivation.creation.CreationCosts;
import org.bitwisemadness.dragonminezcultivation.realm.CultivationXpCurve;
import org.bitwisemadness.dragonminezcultivation.realm.RealmGradeMultiplier;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadder;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadderManager;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.util.MultiplierStat;

/**
 * Config and progression: realm ladders, cultivation data, XP and
 * formation rates, skill levels, teaching and creation costs,
 * grandfathered levels, the realm multiplier and the shared
 * realm-line standard.
 *
 * <p>Keep the {@code expectedTests} count in
 * {@code build.forge.gradle} in sync with the total number of
 * {@code @GameTest} methods in this package, or the harness fails.
 * </p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ProgressionGameTests {

    private ProgressionGameTests() {
    }

    /**
     * Canon A107: cultivation speed rides the character screen's
     * Multiplier - the figure moving scales BOTH accrual halves at the
     * one composition point ({@code CultivationData.speedFactor}),
     * which is the scope answer: all accrual, the meridian-points
     * seam and the raw-XP seam alike (the world trickle, the focus
     * payout and the stat-growth trickle are exactly the production
     * callers of these two). The lever is DMZ's own TP_GAIN effect -
     * amplifier 3 doubles the figure through
     * {@code getBonusFromAmplifier}, the same lever A40.1's pin
     * grades - and every measurement restarts the realm from zero, so
     * no clamp can fake a ratio; the rate and purity factors hold
     * still across a pair, so they cancel and the ratio is the
     * figure's alone. From DMZ's neutral base (figure 1.0) that ratio
     * is exactly x2.
     */
    @GameTest(template = "empty")
    public static void tp_multiplier_scales_accrual(GameTestHelper helper) {
        ServerPlayer player = new FakePlayer(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "tp-speed-seam-test"));
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
        Track track = Track.ENERGY;
        double gain = 1.0D;
        if (!CultivationConfig.enabled()) {
            throw new IllegalStateException(
                    "the accrual seam must be live for A107 to grade");
        }
        if (data.realmXpTotal(track) < gain * 8.0D) {
            throw new IllegalStateException("the first realm must hold four"
                    + " unscaled measurements, got "
                    + data.realmXpTotal(track));
        }

        double figureBefore = MultiplierStat.of(player);
        if (!(figureBefore > 0.0D)) {
            throw new IllegalStateException(
                    "the figure must start positive, got " + figureBefore);
        }
        double pointsBefore = measureAccrual(player, data, track, gain, true);
        double rawBefore = measureAccrual(player, data, track, gain, false);

        player.addEffect(new MobEffectInstance(MainEffects.TP_GAIN.get(),
                20 * 60 * 20, 3));
        double figureAfter = MultiplierStat.of(player);
        if (!(figureAfter > figureBefore)) {
            throw new IllegalStateException("the TP_GAIN lever must move the"
                    + " figure: " + figureBefore + " -> " + figureAfter);
        }

        double pointsAfter = measureAccrual(player, data, track, gain, true);
        double rawAfter = measureAccrual(player, data, track, gain, false);
        double ratio = figureAfter / figureBefore;
        expectScale(pointsBefore, pointsAfter, ratio,
                "the meridian-points seam");
        expectScale(rawBefore, rawAfter, ratio, "the raw-XP seam");
        double pointsRatio = pointsAfter / pointsBefore;
        double rawRatio = rawAfter / rawBefore;
        if (Math.abs(pointsRatio - rawRatio) > 1.0E-9D * ratio) {
            throw new IllegalStateException("both accrual halves must answer"
                    + " ONE composition point, points " + pointsRatio
                    + " vs raw " + rawRatio);
        }
        helper.succeed();
    }

    /**
     * One accrual at a fresh realm, so the curve's ceiling can never
     * clamp a measurement into a fake ratio.
     *
     * @param player the accrual's holder
     * @param data their cultivation state
     * @param track the path measured
     * @param gain the unscaled gain handed to the seam
     * @param points true for the meridian-points half, false for raw XP
     * @return the XP the seam actually applied (always positive)
     */
    private static double measureAccrual(Player player, CultivationData data,
                                         Track track, double gain,
                                         boolean points) {
        data.setLayerProgress(track, 0.0D);
        double applied = points
                ? data.addProgressPoints(player, track, gain)
                : data.addProgress(track, gain);
        if (!(applied > 0.0D)) {
            throw new IllegalStateException("the accrual must land ("
                    + (points ? "points" : "raw") + " seam), got " + applied);
        }
        return applied;
    }

    /**
     * @param before the accrual at the starting figure
     * @param after the accrual once the figure moved
     * @param ratio the figure's own ratio
     * @param seam the half's name, for the failure line
     */
    private static void expectScale(double before, double after, double ratio,
                                    String seam) {
        double expected = before * ratio;
        if (Math.abs(after - expected) > 1.0E-9D * Math.max(1.0D, expected)) {
            throw new IllegalStateException(seam + " must scale with the"
                    + " figure (" + ratio + "x): expected " + expected
                    + ", got " + after);
        }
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
     * CultivationData progresses as raw XP (canon A77.4), clamps at
     * the realm's curve total, breaks through, and survives an NBT
     * round trip.
     */
    @GameTest(template = "empty")
    public static void cultivation_data_progresses(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        double added = data.addProgress(Track.ENERGY, 5.0D);
        double expectedAdded = GameTestUtil.accrual(player, 5.0D);
        if (Math.abs(added - expectedAdded) > 1.0E-6D) {
            throw new IllegalStateException("expected 5.0 XP at rate 1.0 x the"
                    + " A107 figure (" + expectedAdded + "), got " + added);
        }
        double total = data.realmXpTotal(Track.ENERGY);
        if (Math.abs(total - 1753.0D) > 1.0E-6D) {
            throw new IllegalStateException("the shipped curve must price realm 1"
                    + " at 1,753 meridians (100 + ... + 328), got " + total);
        }
        double saturating = data.addProgress(Track.ENERGY, 1.0E12D);
        if (Math.abs(data.layerProgress(Track.ENERGY) - total) > 1.0E-6D
                || Math.abs(saturating - (total - expectedAdded)) > 1.0E-6D) {
            throw new IllegalStateException("progress must clamp at the realm's curve"
                    + " total (progress " + data.layerProgress(Track.ENERGY)
                    + ", applied " + saturating + ")");
        }
        if (data.completedGrades(Track.ENERGY) != 9) {
            throw new IllegalStateException("a brimming realm must derive nine"
                    + " completed grades, got " + data.completedGrades(Track.ENERGY));
        }
        if (!data.canBreakthrough(Track.ENERGY) || !data.tryBreakthrough(null, Track.ENERGY)) {
            throw new IllegalStateException("a filled tier must break through");
        }
        if (data.tier(Track.ENERGY) != 1 || data.layerProgress(Track.ENERGY) != 0.0D) {
            throw new IllegalStateException("breakthrough must advance the tier and reset");
        }
        // Climb to the mortal cap, then prove the divine band stays closed.
        while (data.tier(Track.ENERGY) < 8) {
            GameTestUtil.fillTrack(data, Track.ENERGY);
            if (!data.tryBreakthrough(null, Track.ENERGY)) {
                throw new IllegalStateException(
                        "mortal climb blocked at tier " + data.tier(Track.ENERGY));
            }
        }
        GameTestUtil.fillTrack(data, Track.ENERGY);
        if (data.canBreakthrough(Track.ENERGY)) {
            throw new IllegalStateException(
                    "the divine band must stay closed without divinity");
        }
        // Canon A93: divinity derives from the divine-form unlock -
        // DMZ's godforms skill opening the godforms group is the
        // whole of the definition (the pre-A93 flag had no callers).
        GameTestUtil.unlockGodForm(player);
        if (!data.isDivine()) {
            throw new IllegalStateException(
                    "a divine form must read as divinity (A93)");
        }
        if (!data.tryBreakthrough(null, Track.ENERGY) || data.tier(Track.ENERGY) != 9) {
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
            GameTestUtil.fillTrack(data, Track.ENERGY);
            if (!data.tryBreakthrough(null, Track.ENERGY)) {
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
        try {
            ProgressionManager.INSTANCE.apply(Map.of(
                    new ResourceLocation(DragonMineZCultivation.MOD_ID, "techniques"), file));
            if (Math.abs(data.usageRate("techniques", "special") - 9.0D) > 1.0E-9D
                    || data.levelCeiling("techniques", "special") != 42) {
                throw new IllegalStateException("the entry row must beat the kind default");
            }
        } finally {
            ProgressionManager.INSTANCE.clear();
        }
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
            GameTestUtil.fillTrack(cultivation, Track.ENERGY);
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
            GameTestUtil.fillTrack(cultivation, Track.ENERGY);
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
            GameTestUtil.fillTrack(cultivation, Track.ENERGY);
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
        try {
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
        } finally {
            TeachingCosts.INSTANCE.clear();
        }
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
        try {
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
            // The fund is set outright: canon A107 scales every accrual by
            // the figure, and this pin is the spend side, not the seam.
            Player player = helper.makeMockPlayer();
            CultivationData cultivation = player.getCapability(CultivationData.INSTANCE)
                    .resolve()
                    .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
            cultivation.setLayerProgress(Track.ENERGY, 5.0D);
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
        } finally {
            CreationCosts.INSTANCE.clear();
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
            GameTestUtil.fillTrack(cultivation, Track.ENERGY);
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
     * Realm/grade as the total multiplier (owner ruling: injected
     * into DMZ's {@code getTotalMultiplier} like forms): a fresh
     * player reads exactly 1.0, physical progress raises the VIT
     * multiplier and {@code getSpeed()} to {@code 1 + perGrade x
     * completed grades}, progress inside a grade leaves both flat,
     * crossing a grade steps them up by exactly one knob step, and
     * spiritual progress - attribute-less by the same ruling -
     * changes nothing (owner stepping ruling: "increase only with
     * each grade and realm and not with a grade's progress").
     */
    @GameTest(template = "empty")
    public static void realm_multiplier_grows(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        double perGrade = CultivationConfig.realmMultiplierPerGrade();

        double neutralVit = stats.getTotalMultiplier("VIT");
        double neutralSpeed = stats.getSpeed();
        if (Math.abs(neutralVit - 1.0D) > 1.0E-9D) {
            throw new IllegalStateException("a fresh player must read a neutral"
                    + " 1.0 total multiplier, got " + neutralVit);
        }

        // A full realm = the curve's total: nine completed grades
        // (canon A77.4 - progress is raw XP, the gate is the sum).
        GameTestUtil.fillTrack(data, Track.PHYSICAL);
        double firstExpected = 1.0D + perGrade * 9.0D;
        double firstVit = stats.getTotalMultiplier("VIT");
        double firstSpeed = stats.getSpeed();
        if (Math.abs(firstVit - firstExpected) > 1.0E-9D
                || Math.abs(firstSpeed - neutralSpeed * firstExpected)
                > 1.0E-9D) {
            throw new IllegalStateException("physical progress must scale VIT"
                    + " and speed by 1 + perGrade x 9, got " + firstVit + " / "
                    + firstSpeed + " (expected " + firstExpected + " / "
                    + neutralSpeed * firstExpected + ")");
        }

        // A breakthrough banks the finished realm's nine grades; the
        // next realm counts completed grades only (13 - not 13.5).
        // No holder, so the A88 grant cannot shift this XP meter.
        if (!data.tryBreakthrough(null, Track.PHYSICAL)) {
            throw new IllegalStateException("a filled physical tier must"
                    + " break through");
        }
        double fifthGrade = CultivationXpCurve.xpForGrade(1, 4,
                CultivationConfig.xpBaseXp(), CultivationConfig.xpRealmMultiplier(),
                CultivationConfig.xpGradeStep(), CultivationConfig.xpDivineJump());
        data.addProgress(Track.PHYSICAL, CultivationXpCurve.cumulativeXp(1, 4,
                CultivationConfig.xpBaseXp(), CultivationConfig.xpRealmMultiplier(),
                CultivationConfig.xpGradeStep(), CultivationConfig.xpDivineJump())
                + fifthGrade / 2.0D);
        if (data.completedGrades(Track.PHYSICAL) != 4) {
            throw new IllegalStateException("four curve thresholds must read four"
                    + " completed grades, got " + data.completedGrades(Track.PHYSICAL));
        }
        double secondExpected = 1.0D + perGrade * 13.0D;
        double secondVit = stats.getTotalMultiplier("VIT");
        if (Math.abs(secondVit - secondExpected) > 1.0E-9D
                || !(stats.getSpeed() > firstSpeed)) {
            throw new IllegalStateException("a stepped realm must raise both"
                    + " by 1 + perGrade x 13, got VIT " + secondVit
                    + " (expected " + secondExpected + ")");
        }

        // Progress inside a grade must not move the factor: bank
        // three-quarters of grade five, nudge inside it, then cross it.
        data.addProgress(Track.PHYSICAL, fifthGrade / 4.0D);
        if (Math.abs(stats.getTotalMultiplier("VIT") - secondExpected)
                > 1.0E-9D) {
            throw new IllegalStateException("progress inside a grade must"
                    + " not move the realm multiplier, got "
                    + stats.getTotalMultiplier("VIT") + " (expected "
                    + secondExpected + ")");
        }
        data.addProgress(Track.PHYSICAL, fifthGrade / 2.0D);
        double steppedExpected = secondExpected + perGrade;
        if (Math.abs(stats.getTotalMultiplier("VIT") - steppedExpected)
                > 1.0E-9D) {
            throw new IllegalStateException("crossing a grade must step the"
                    + " realm multiplier up by one knob step, got "
                    + stats.getTotalMultiplier("VIT") + " (expected "
                    + steppedExpected + ")");
        }

        // Canon A72: spiritual progress scales EVERY stat - its own
        // factor steps by perGrade x spiritualScale (half the
        // physical/energy step at the 0.5 default) per grade earned.
        GameTestUtil.fillTrack(data, Track.SPIRITUAL);
        double spiritGrades = RealmGradeMultiplier.gradesEarned(
                Track.SPIRITUAL, data);
        double spiritStep = perGrade * CultivationConfig.realmSpiritualScale();
        double spiritFactor = 1.0D + spiritStep * spiritGrades;
        double vitOwn = 1.0D + perGrade
                * RealmGradeMultiplier.gradesEarned(Track.PHYSICAL, data);
        double eneOwn = 1.0D + perGrade
                * RealmGradeMultiplier.gradesEarned(Track.ENERGY, data);
        if (Math.abs(stats.getTotalMultiplier("VIT") - vitOwn * spiritFactor)
                > 1.0E-9D
                || Math.abs(stats.getTotalMultiplier("ENE") - eneOwn * spiritFactor)
                > 1.0E-9D) {
            throw new IllegalStateException("spiritual progress must scale"
                    + " every stat at the smaller scale (VIT "
                    + stats.getTotalMultiplier("VIT") + " expected "
                    + vitOwn * spiritFactor + ", ENE "
                    + stats.getTotalMultiplier("ENE") + " expected "
                    + eneOwn * spiritFactor + ")");
        }
        if (Math.abs(spiritStep - perGrade * 0.5D) > 1.0E-12D) {
            throw new IllegalStateException(
                    "the spiritual scale must default to half the"
                            + " physical/energy step, got " + spiritStep);
        }
        helper.succeed();
    }

    /**
     * The shared realm-factor line (canon A65): every row's
     * cultivation line on both panels routes through
     * {@link RealmGradeMultiplier#realmLine}, whose text is
     * byte-for-byte the Bonus section's entry wording -
     * {@code Body Realm: x1.015} with the third decimal (A50.3) -
     * printed whole when the factor is whole, and absent when no
     * realm scales the track. Row-level identity is client-only, so
     * the pin sits on the one builder every emitter calls.
     */
    @GameTest(template = "empty")
    public static void realm_line_standard(GameTestHelper helper) {
        // The names both the Bonus entries and the line share.
        if (!"Body_Realm".equals(RealmGradeMultiplier.bonusName(
                        Track.PHYSICAL))
                || !"Ki_Realm".equals(RealmGradeMultiplier.bonusName(
                        Track.ENERGY))
                || !"Spirit_Realm".equals(RealmGradeMultiplier.bonusName(
                        Track.SPIRITUAL))) {
            throw new IllegalStateException(
                    "the path realm names must stay Body/Ki/Spirit");
        }
        // The stat-key route feeds the same single home.
        if (!"Body_Realm".equals(RealmGradeMultiplier.bonusName("STR"))
                || !"Ki_Realm".equals(RealmGradeMultiplier.bonusName(
                        "ENE"))) {
            throw new IllegalStateException(
                    "bonusName(statKey) must route through the track"
                            + " names");
        }

        // The standard wording, ASCII x, third decimal.
        String line = RealmGradeMultiplier.realmLine(
                Track.PHYSICAL, 1.015D);
        if (!"Body Realm: x1.015".equals(line)) {
            throw new IllegalStateException(
                    "the standard line must read 'Body Realm:"
                            + " x1.015', got '" + line + "'");
        }
        // Whole factors keep DMZ's whole-number look (the entry's
        // formatter, BonusValueFormat.flat).
        if (!"Ki Realm: x2".equals(RealmGradeMultiplier.realmLine(
                Track.ENERGY, 2.0D))) {
            throw new IllegalStateException(
                    "a whole factor must print whole on both panels");
        }
        // A neutral factor (or no track) emits no line at all.
        if (RealmGradeMultiplier.realmLine(Track.PHYSICAL, 1.0D) != null
                || RealmGradeMultiplier.realmLine(null, 1.5D) != null) {
            throw new IllegalStateException(
                    "no realm factor, no cultivation line");
        }
        helper.succeed();
    }
}
//?}
