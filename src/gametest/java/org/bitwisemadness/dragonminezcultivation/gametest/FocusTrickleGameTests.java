//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.BonusStats;
import com.dragonminez.common.stats.character.BonusStats.StatBonus;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.focus.AspectCatalog;
import org.bitwisemadness.dragonminezcultivation.focus.FocusReconcile;
import org.bitwisemadness.dragonminezcultivation.focus.FocusWriters;
import org.bitwisemadness.dragonminezcultivation.meditation.MeditationYield;
import org.bitwisemadness.dragonminezcultivation.mixin.training.MinigameSessionAccessor;
import org.bitwisemadness.dragonminezcultivation.trickle.TrickleManager;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.attribute.CultivationAttributes;
import org.bitwisemadness.dragonminezcultivation.growth.AttributeWrites;

/**
 * Focus research payouts and the training trickle tables,
 * including fractional banking and broken-file retention.
 *
 * <p>Keep the {@code expectedTests} count in
 * {@code build.forge.gradle} in sync with the total number of
 * {@code @GameTest} methods in this package, or the harness fails.
 * </p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FocusTrickleGameTests {

    private FocusTrickleGameTests() {
    }

    /**
     * A finished-run stand-in: the real session class is package-private
     * DMZ type, so the handshake test supplies the merged accessor's
     * shape directly - the mixin reads the id through the interface,
     * exactly as it reads a live session's field (docs/mixin-rules.md:
     * the type never appears in compiled mixin code).
     *
     * @param id the minigame id the run ran
     * @return a session object carrying that id
     */
    private static Object session(String id) {
        return new MinigameSessionAccessor() {
            @Override
            public String cultivation$minigameId() {
                return id;
            }
        };
    }

    /**
     * The login reconcile (spec 2c): focus gains land as BonusStats
     * entries, DMZ's reset clears them the way
     * {@code resetPlayerProgress -> clearAllStats()} does, and the
     * reconcile rebuilds every entry from the ledger - same names,
     * same values - while aspects with no ledger stay out.
     */
    @GameTest(template = "empty")
    public static void focus_bonuses_reconcile(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
        BonusStats bonuses = stats.getBonusStats();

        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("aspect:str"), 10.0D)
                || !FocusWriters.pay(player, data,
                MeditationYield.parseFocus("aspect:pwr"), 10.0D)) {
            throw new IllegalStateException("both aspects must take their payout");
        }
        double strLedger = data.focusGain("str");
        double pwrLedger = data.focusGain("pwr");
        if (strLedger <= 0.0D || pwrLedger <= 0.0D) {
            throw new IllegalStateException("both payouts must be ledgered");
        }
        if (bonus(bonuses, "STR", AspectCatalog.BONUS_NAME) == null
                || bonus(bonuses, "PWR", AspectCatalog.BONUS_NAME) == null) {
            throw new IllegalStateException("both payouts must sit in BonusStats"
                    + " before the reset");
        }

        // DMZ's reset wipes every bonus entry; the ledger survives in
        // our capability, which is what makes the rebuild possible.
        bonuses.clearAllStats();
        if (!bonuses.getBonuses("STR").isEmpty()
                || !bonuses.getBonuses("PWR").isEmpty()) {
            throw new IllegalStateException("clearAllStats must empty the buckets");
        }

        FocusReconcile.reconcile(player, data);
        StatBonus str = bonus(bonuses, "STR", AspectCatalog.BONUS_NAME);
        StatBonus pwr = bonus(bonuses, "PWR", AspectCatalog.BONUS_NAME);
        if (str == null || pwr == null
                || Math.abs(str.value - strLedger) > 1.0E-9D
                || Math.abs(pwr.value - pwrLedger) > 1.0E-9D) {
            throw new IllegalStateException("the reconcile must restore every"
                    + " entry at its ledger total, got " + str + " / " + pwr);
        }
        if (bonus(bonuses, "VIT", AspectCatalog.BONUS_NAME) != null) {
            throw new IllegalStateException("an aspect with no ledger entry"
                    + " must gain no bonus entry");
        }
        helper.succeed();
    }

    /**
     * M2 focus writers: a main-stat aspect pays a BonusStats entry
     * named Cultivation &lt;STAT&gt; at its ledger total while the
     * attribute base stays put (realm/grade multipliers replaced the
     * flat feeding), ki Purity grows its cost-divisor modifier, a
     * stale group focus refuses (groups are gone), research banks a
     * tier and stops at the spirit ceiling, the ruling's de-gated
     * families refuse a stale research focus and every share of the
     * spiritual spread, general spreads across
     * the track, an unfilled form focus refuses, and a realm focus
     * moves the ladder at points-to-layers scale.
     */
    @GameTest(template = "empty")
    public static void focus_writers_pay(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
        BonusStats bonuses = stats.getBonusStats();

        // A main-stat aspect grows its bonus entry, never the base -
        // the attribute stays the storage the no-cap curve reads.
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
        if (player.getAttribute(strength).getBaseValue() != strBaseBefore) {
            throw new IllegalStateException("the str aspect must not write"
                    + " its base any more");
        }
        StatBonus strBonus = bonus(bonuses, "STR",
                AspectCatalog.BONUS_NAME);
        if (strBonus == null || data.focusGain("str") <= 0.0D
                || Math.abs(strBonus.value - data.focusGain("str"))
                > 1.0E-9D) {
            throw new IllegalStateException("the str payout must land as "
                    + AspectCatalog.BONUS_NAME + " at the ledger total"
                    + " (entry " + strBonus + ", ledger "
                    + data.focusGain("str") + ")");
        }
        if (!"+".equals(strBonus.operation) || !strBonus.applyMultipliers) {
            throw new IllegalStateException("the str bonus must be additive"
                    + " and composed before scaling, got " + strBonus);
        }

        // PWR pays the same way (it is base-read in DMZ, so a base
        // write would be the only thing that ever showed before).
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
        if (player.getAttribute(kiPower).getBaseValue() != pwrBaseBefore) {
            throw new IllegalStateException("main-stat aspects must not"
                    + " write bases");
        }
        StatBonus pwrBonus = bonus(bonuses, "PWR",
                AspectCatalog.BONUS_NAME);
        if (pwrBonus == null || data.focusGain("pwr") <= 0.0D
                || Math.abs(pwrBonus.value - data.focusGain("pwr"))
                > 1.0E-9D) {
            throw new IllegalStateException("the pwr payout must land as "
                    + AspectCatalog.BONUS_NAME + " at the ledger total,"
                    + " got " + pwrBonus);
        }

        // ki Purity is the cost divisor: it grows its attribute
        // modifier - never a BonusStats entry - and the ledger records
        // the same amount the modifier carries.
        Attribute kiPurity = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation("dragonminez_cultivation",
                        AspectCatalog.KI_PURITY));
        if (kiPurity == null
                || CultivationAttributes.KI_PURITY.get() != kiPurity) {
            throw new IllegalStateException(
                    "ki_purity must be registered under our namespace");
        }
        AttributeInstance purity = player.getAttribute(kiPurity);
        if (purity == null) {
            throw new IllegalStateException("ki_purity must sit on players");
        }
        double purityBefore = purity.getValue();
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("aspect:" + AspectCatalog.KI_PURITY),
                10.0D)) {
            throw new IllegalStateException(
                    "the ki Purity aspect must take the payout");
        }
        if (purity.getValue() <= purityBefore) {
            throw new IllegalStateException(
                    "the ki Purity payout must grow the divisor");
        }
        if (Math.abs(AttributeWrites.gainAmount(purity, AspectCatalog.SOURCE)
                - data.focusGain(AspectCatalog.KI_PURITY)) > 1.0E-9D) {
            throw new IllegalStateException("the modifier must carry the"
                    + " ledgered ki Purity total");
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

        // The ruling's de-gated families refuse a stale research
        // payout: log-and-skip, banking nothing (never the wrong track).
        if (FocusWriters.pay(player, data,
                MeditationYield.parseFocus("research:potions"), 10.0D)) {
            throw new IllegalStateException(
                    "a de-gated family's research focus must refuse to pay");
        }
        if (data.researchTier("potions") != 0
                || data.researchProgress("potions") != 0.0D) {
            throw new IllegalStateException("a refused de-gated payout must"
                    + " bank nothing, got tier " + data.researchTier("potions")
                    + " progress " + data.researchProgress("potions"));
        }

        // The spiritual spread still pays the gated families, but a
        // de-gated family never receives a share of it.
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("general:spiritual"), 10.0D)) {
            throw new IllegalStateException("the spiritual spread must still"
                    + " pay the gated families");
        }
        if (data.researchTier("potions") != 0) {
            throw new IllegalStateException("the spiritual spread must not"
                    + " feed a de-gated family");
        }

        // General spreads across the track: the str bonus grows.
        StatBonus beforeSpread = bonus(bonuses, "STR",
                AspectCatalog.BONUS_NAME);
        if (beforeSpread == null) {
            throw new IllegalStateException("the str bonus must exist"
                    + " before the spread");
        }
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("general:physical"), 10.0D)) {
            throw new IllegalStateException("a general focus must spread");
        }
        StatBonus afterSpread = bonus(bonuses, "STR",
                AspectCatalog.BONUS_NAME);
        if (afterSpread == null || !(afterSpread.value > beforeSpread.value)) {
            throw new IllegalStateException("the spread must reach strength"
                    + " (was " + beforeSpread.value + ", now "
                    + (afterSpread == null ? "gone" : afterSpread.value) + ")");
        }

        // No current form: the form focus refuses instead of guessing.
        if (FocusWriters.pay(player, data,
                MeditationYield.parseFocus("form"), 10.0D)) {
            throw new IllegalStateException("without a selected form the"
                    + " form focus must pay nothing");
        }

        // A realm focus advances the ladder: 100 meridians of raw XP
        // (A77.4). The spiritual ladder rides here: it owns no stats,
        // so no A88 growth can brim its ceiling before this proof.
        double progressBefore = data.layerProgress(Track.SPIRITUAL);
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("realm:spiritual"), 100.0D)) {
            throw new IllegalStateException("the realm focus must pay");
        }
        if (Math.abs(data.layerProgress(Track.SPIRITUAL) - progressBefore
                - GameTestUtil.accrual(player, 100.0D)) > 1.0E-9D) {
            throw new IllegalStateException("one hundred points must bank one"
                    + " hundred meridians x the A107 figure, got "
                    + (data.layerProgress(Track.SPIRITUAL) - progressBefore));
        }
        helper.succeed();
    }

    /**
     * Finds one aspect's entry in a bonus bucket by its stored name.
     *
     * @param bonuses the holder's bonus stats
     * @param bucket the bucket to search ({@code STR} ... {@code ENE})
     * @param name the entry name ({@code Cultivation STR} ...)
     * @return the entry, or null when absent
     */
    private static StatBonus bonus(BonusStats bonuses, String bucket,
                                   String name) {
        for (StatBonus entry : bonuses.getBonuses(bucket)) {
            if (name.equals(entry.name)) {
                return entry;
            }
        }
        return null;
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
            if (Math.abs(data.layerProgress(Track.PHYSICAL) - before
                    - GameTestUtil.accrual(player, 50.0D)) > 1.0E-9D) {
                throw new IllegalStateException("a row must pay rate x units"
                        + " meridians (5 x 10 = 50) x the A107 figure, got "
                        + (data.layerProgress(Track.PHYSICAL) - before));
            }

            // A file that parses but fails keeps its last good row.
            TrickleManager.INSTANCE.apply(
                    Map.of(id, new JsonPrimitive("broken")));
            TrickleManager.INSTANCE.pay(player, "combat", 10.0D);
            if (Math.abs(data.layerProgress(Track.PHYSICAL) - before
                    - GameTestUtil.accrual(player, 100.0D)) > 1.0E-9D) {
                throw new IllegalStateException("a broken file must keep the"
                        + " last good row paying (x the A107 figure)");
            }

            // A removed file silences its source; unknown sources never pay.
            TrickleManager.INSTANCE.apply(Map.of());
            TrickleManager.INSTANCE.pay(player, "combat", 10.0D);
            TrickleManager.INSTANCE.pay(player, "mining", 10.0D);
            if (Math.abs(data.layerProgress(Track.PHYSICAL) - before
                    - GameTestUtil.accrual(player, 100.0D)) > 1.0E-9D) {
                throw new IllegalStateException("a removed source must pay"
                        + " nothing");
            }
        } finally {
            TrickleManager.INSTANCE.clear();
        }
        helper.succeed();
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

    /**
     * Canon A113 (the A31 pattern at the minigame grant): a finished
     * run's reward converts to attribute points on the derived
     * reference curve - the same anchor TPS-typed rewards use, since
     * a minigame reward is a raw TP grant - lands on the SAME wallet
     * the whole family pays ({@code addPendingAttributePoints}) and
     * never touches training points. The grant drives the real seam:
     * the {@code finish} handshake (begin/pend/credit/end) around
     * {@code Resources#addBoostedTrainingPoints}, whose mixin HEAD
     * both pays the datapack row and replaces the TP credit, so one
     * finished run pays its cultivation trickle AND its AP together.
     * The golden pairs are A31.2's reference-curve key points
     * (16 TP -&gt; 1 AP calibration anchor, 100 -&gt; 6, 1000 -&gt; 62).
     */
    @GameTest(template = "empty")
    public static void minigame_reward_pays_ap_not_tp(GameTestHelper helper) {
        ServerPlayer player = GameTestUtil.spiritPlayer(helper, "mg-ap");
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
        ResourceLocation id = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "minigame_control");
        try {
            JsonObject row = new JsonObject();
            row.addProperty("id", "minigame_control");
            row.addProperty("stat", "ene");
            row.addProperty("rate", 0.5D);
            TrickleManager.INSTANCE.apply(Map.of(id, row));

            double tpBefore = stats.getResources().getTrainingPointsExact();
            int pendingBefore = stats.getResources()
                    .getPendingAttributePoints();
            int statBefore = stats.getStats().getEnergy();
            int cumulative = 0;
            int lastGain = 0;
            int[] magnitudes = {16, 100, 1000};
            int[] expected = {1, 6, 62};
            for (int i = 0; i < magnitudes.length; i++) {
                TrickleManager.INSTANCE.beginFinish(session("control"), player);
                try {
                    stats.getResources()
                            .addBoostedTrainingPoints(magnitudes[i]);
                } finally {
                    TrickleManager.INSTANCE.endFinish();
                }
                int gain = stats.getResources().getPendingAttributePoints()
                        - pendingBefore - cumulative;
                if (gain != expected[i]) {
                    throw new IllegalStateException(magnitudes[i]
                            + " TP of a finished run must convert to "
                            + expected[i] + " AP on the reference curve, got "
                            + gain);
                }
                if (gain <= lastGain) {
                    throw new IllegalStateException("a bigger reward must"
                            + " pay more AP: " + lastGain + " then " + gain);
                }
                if (gain > magnitudes[i] / 16) {
                    throw new IllegalStateException("the derived count can"
                            + " never exceed the old flat 1/16 ratio: " + gain
                            + " AP from " + magnitudes[i] + " TP");
                }
                cumulative += gain;
                lastGain = gain;
            }
            if (stats.getResources().getTrainingPointsExact() != tpBefore) {
                throw new IllegalStateException("minigames must not pay TP: "
                        + tpBefore + " -> "
                        + stats.getResources().getTrainingPointsExact());
            }
            // One grant, two cultivation channels: the same credits also
            // paid the run's row (the row's own math is pinned by
            // minigame_trickle_pays).
            if (stats.getStats().getEnergy() <= statBefore) {
                throw new IllegalStateException("the run's trickle row must"
                        + " pay alongside the conversion, got "
                        + (stats.getStats().getEnergy() - statBefore));
            }
            // No finish in flight: the same credit is one of DMZ's five
            // other grant sites and pays stock TP unchanged.
            stats.getResources().addBoostedTrainingPoints(100.0D);
            GameTestUtil.expectNear(
                    stats.getResources().getTrainingPointsExact(),
                    tpBefore + 100.0D, "a non-minigame grant must keep"
                            + " DMZ's stock TP credit");
            if (stats.getResources().getPendingAttributePoints()
                    != pendingBefore + cumulative) {
                throw new IllegalStateException("a non-minigame grant must"
                        + " pay no AP");
            }
        } finally {
            TrickleManager.INSTANCE.clear();
        }
        helper.succeed();
    }

    /**
     * Canon A113's rollback: the master switch off returns the
     * finished run's reward to DMZ's stock TP credit exactly - no AP,
     * the full boosted training points - while the trickle row keeps
     * paying (it is cultivation's own channel, gated by
     * {@code trickleEnabled}, not by the conversion).
     */
    @GameTest(template = "empty")
    public static void minigame_reward_config_off_pays_tp(
            GameTestHelper helper) {
        ForgeConfigSpec.BooleanValue enabled = GameTestUtil
                .spawnBooleanKnob("ENABLED");
        boolean wasEnabled = enabled.get();
        ServerPlayer player = GameTestUtil.spiritPlayer(helper, "mg-tp");
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
        try {
            GameTestUtil.setKnobSticky(enabled, false);
            double tpBefore = stats.getResources().getTrainingPointsExact();
            int pendingBefore = stats.getResources()
                    .getPendingAttributePoints();
            TrickleManager.INSTANCE.beginFinish(session("control"), player);
            try {
                stats.getResources().addBoostedTrainingPoints(100.0D);
            } finally {
                TrickleManager.INSTANCE.endFinish();
            }
            GameTestUtil.expectNear(
                    stats.getResources().getTrainingPointsExact(),
                    tpBefore + 100.0D, "a disabled config must keep the"
                            + " stock TP credit");
            if (stats.getResources().getPendingAttributePoints()
                    != pendingBefore) {
                throw new IllegalStateException("a disabled config must pay"
                        + " no AP");
            }
        } finally {
            GameTestUtil.setKnobSticky(enabled, wasEnabled);
            TrickleManager.INSTANCE.clear();
        }
        helper.succeed();
    }

    /**
     * Canon A113 + A31.1's rewrite rule: the NOW screen's "GET
     * STRONGER" block line reads "Training games pay AP" - our lang
     * overrides Sparking's {@code gui.dmzsparking.menu.now.stronger
     * .training} key (the A77.2 precedent: DMZ-owned keys re-declared
     * in our lang file win the client's lang merge, and the line is
     * rendered through a plain translatable Component, so the
     * override reaches it without touching the renderer). Pinned at
     * the lang level headless; the drawn pixels are the runClient
     * protocol's business.
     */
    @GameTest(template = "empty")
    public static void now_screen_training_line_reads_ap(
            GameTestHelper helper) {
        String key = "gui.dmzsparking.menu.now.stronger.training";
        String json;
        try (var stream = FocusTrickleGameTests.class
                .getResourceAsStream("/assets/dragonminez_cultivation"
                        + "/lang/en_us.json")) {
            if (stream == null) {
                throw new IllegalStateException("our lang file must ship");
            }
            json = new String(stream.readAllBytes(),
                    java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException broken) {
            throw new IllegalStateException("our lang file must be readable",
                    broken);
        }
        com.google.gson.JsonObject lang = com.google.gson.JsonParser
                .parseString(json).getAsJsonObject();
        if (!lang.has(key)) {
            throw new IllegalStateException("the NOW screen line must be"
                    + " overridden in our lang");
        }
        String line = lang.get(key).getAsString();
        if (!"Training games pay AP.".equals(line)) {
            throw new IllegalStateException("the NOW screen line must read"
                    + " AP, got: " + line);
        }
        helper.succeed();
    }
}
//?}
