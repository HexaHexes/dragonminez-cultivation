//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import com.dragonminez.common.network.C2S.CreateTechniqueC2S;
import com.dragonminez.common.network.C2S.ImportTechniqueC2S;
import com.dragonminez.common.network.C2S.UpdateSkillC2S;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.techniques.PredefinedTechniques;
import com.dragonminez.common.stats.techniques.TechniqueType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.creation.CreationCosts;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.teaching.TeachingCosts;
import org.bitwisemadness.dragonminezcultivation.techniques.TechniqueCultivationCost;

/**
 * Canon A77 - techniques cost path cultivation: ki techniques drain
 * the energy track, strike techniques the physical one, across all
 * three entry points (learn / create / import) through the one
 * {@link TechniqueCultivationCost} function. Grades the price math
 * (percent, rounding, the 1-meridian minimum), canon A77.1's
 * grade-and-realm drops, the refusal, the config-off case and each
 * entry point's composition seam (invoked through the merged mixin
 * methods, so the real handler code runs).
 *
 * <p>Only the config-off test writes a config knob: every
 * {@code set()} autosaves the server toml, which the file watcher
 * re-reads on another thread - fewer writes, fewer races.</p>
 *
 * <p>Keep the {@code expectedTests} count in
 * {@code build.forge.gradle} in sync with the total number of
 * {@code @GameTest} methods in this package, or the harness fails.
 * </p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TechniqueGameTests {

    private TechniqueGameTests() {
    }

    /**
     * The A77 classification: ki attacks pay energy, strike attacks
     * physical, every other family (evasion, revive, unknown ids)
     * pays nothing - resolved through DMZ's own registries for the
     * learn flow's skill ids.
     */
    @GameTest(template = "empty")
    public static void technique_family_track_mapping(GameTestHelper helper) {
        expect(TechniqueCultivationCost.trackForTechnique(
                        TechniqueType.KI_ATTACK) == Track.ENERGY,
                "ki techniques must pay the energy track");
        expect(TechniqueCultivationCost.trackForTechnique(
                        TechniqueType.STRIKE_ATTACK) == Track.PHYSICAL,
                "strike techniques must pay the physical track");
        expect(TechniqueCultivationCost.trackForTechnique(
                        TechniqueType.EVASION_ATTACK) == null,
                "evasion techniques are not a named family - free");
        expect(TechniqueCultivationCost.trackForTechnique(
                        TechniqueType.REVIVE) == null,
                "revive techniques are not a named family - free");
        expect(PredefinedTechniques.REGISTRY.containsKey("kamehameha"),
                "the ki registry must ship kamehameha for this suite");
        expect(PredefinedTechniques.STRIKE_REGISTRY.containsKey("meteor"),
                "the strike registry must ship meteor for this suite");
        expect(TechniqueCultivationCost.trackForTechniqueId(
                        "kamehameha") == Track.ENERGY,
                "a ki technique id must map to the energy track");
        expect(TechniqueCultivationCost.trackForTechniqueId(
                        "meteor") == Track.PHYSICAL,
                "a strike technique id must map to the physical track");
        expect(TechniqueCultivationCost.trackForTechniqueId(
                        "afterimage") == null,
                "an evasion technique id must map to no track");
        expect(TechniqueCultivationCost.trackForTechniqueId("nope") == null,
                "an unknown id must map to no track");
        expect(TechniqueCultivationCost.trackForTechniqueId(null) == null,
                "a null id must map to no track");
        helper.succeed();
    }

    /**
     * The pinned price math at the shipped 10% default: a percent of
     * the track's total meridians (100 per grade), rounded half-up,
     * never below the 1-meridian minimum - and only the technique's
     * own track moves. A realm tops out at 9 grades = 900 meridians
     * ({@code Tier.DEFAULT_LAYERS} = 9), so every progress value
     * here stays inside one realm.
     */
    @GameTest(template = "empty")
    public static void technique_cost_percentage_pinned(
            GameTestHelper helper) {
        ForgeConfigSpec.IntValue knob = GameTestUtil.spawnIntKnob(
                "TECHNIQUE_CULTIVATION_COST_PERCENT");
        if (knob.get() != 10) {
            throw new IllegalStateException(
                    "cultivationCostPercent must ship at the flagged"
                            + " default 10, got " + knob.get());
        }
        ServerPlayer player = GameTestUtil.spiritPlayer(helper, "a77");
        CultivationData cultivation = cultivation(player);
        cultivation.setLayerProgress(Track.ENERGY, 5.0D);

        // 5 grades x 100 meridians = 500; 10% = 50 = 0.5 grades.
        GameTestUtil.expectNear(TechniqueCultivationCost.priceMeridians(
                        cultivation, Track.ENERGY), 50.0D,
                "the 10% price of 500 meridians");
        expect(TechniqueCultivationCost.tryCharge(player, Track.ENERGY),
                "a funded price must be payable");
        GameTestUtil.expectNear(cultivation.layerProgress(Track.ENERGY),
                4.5D, "energy progress after the 50-meridian charge");
        GameTestUtil.expectNear(cultivation.layerProgress(Track.PHYSICAL),
                0.0D, "the physical track must not move");
        GameTestUtil.expectNear(cultivation.layerProgress(Track.SPIRITUAL),
                0.0D, "the spiritual track must not move");

        // Rounding: 105 meridians at 10% = 10.5 -> 11 (half-up).
        cultivation.setLayerProgress(Track.ENERGY, 1.05D);
        GameTestUtil.expectNear(TechniqueCultivationCost.priceMeridians(
                        cultivation, Track.ENERGY), 11.0D,
                "10.5 meridians rounds up to 11");
        expect(TechniqueCultivationCost.tryCharge(player, Track.ENERGY),
                "the rounded price must be payable");
        GameTestUtil.expectNear(cultivation.layerProgress(Track.ENERGY),
                0.94D, "energy progress after the 11-meridian charge");

        // The 1-meridian floor: 2 meridians at 10% = 0.2 -> 1.
        cultivation.setLayerProgress(Track.ENERGY, 0.02D);
        GameTestUtil.expectNear(TechniqueCultivationCost.priceMeridians(
                        cultivation, Track.ENERGY), 1.0D,
                "the price never rounds below one meridian");
        expect(TechniqueCultivationCost.tryCharge(player, Track.ENERGY),
                "the minimum price must be payable when funded");
        GameTestUtil.expectNear(cultivation.layerProgress(Track.ENERGY),
                0.01D, "energy progress after the 1-meridian charge");
        helper.succeed();
    }

    /**
     * Canon A77.1: the spend may drop grade AND realm - there is no
     * realm floor, only the ladder's absolute bottom - and a track
     * that cannot cover the 1-meridian minimum is refused with
     * nothing spent (insufficient = refusal, no partial payment).
     * All figures at the shipped 10% default.
     */
    @GameTest(template = "empty")
    public static void technique_cost_drops_realms_and_refuses_broke(
            GameTestHelper helper) {
        ServerPlayer player = GameTestUtil.spiritPlayer(helper, "a77");
        CultivationData cultivation = cultivation(player);

        // A realm drop: tier 1 with 0.5 grades = 950 meridians,
        // 10% = 95 leaves 855 = realm 0 at grade 8.55.
        cultivation.setTier(Track.ENERGY, 1);
        cultivation.setLayerProgress(Track.ENERGY, 0.5D);
        GameTestUtil.expectNear(cultivation.totalMeridians(Track.ENERGY),
                950.0D, "tier 1 at 0.5 grades holds 950 meridians");
        expect(TechniqueCultivationCost.tryCharge(player, Track.ENERGY),
                "the 95-meridian price must be payable");
        expect(cultivation.tier(Track.ENERGY) == 0,
                "a price crossing the boundary must drop the realm, tier="
                        + cultivation.tier(Track.ENERGY));
        GameTestUtil.expectNear(cultivation.layerProgress(Track.ENERGY),
                8.55D, "the remainder's place in the lower realm");

        // A grade drop only: 5.5 grades = 550, 10% = 55 crosses the
        // grade boundary to 4.95.
        cultivation.setTier(Track.ENERGY, 0);
        cultivation.setLayerProgress(Track.ENERGY, 5.5D);
        expect(TechniqueCultivationCost.tryCharge(player, Track.ENERGY),
                "the grade-crossing price must be payable");
        GameTestUtil.expectNear(cultivation.layerProgress(Track.ENERGY),
                4.95D, "a spend may cross a grade boundary");

        // Refusal: 0.5 meridians cannot cover the 1-meridian
        // minimum - nothing is spent, no realm is touched.
        cultivation.setTier(Track.ENERGY, 0);
        cultivation.setLayerProgress(Track.ENERGY, 0.005D);
        GameTestUtil.expectNear(cultivation.totalMeridians(Track.ENERGY),
                0.5D, "the broke total");
        expect(!TechniqueCultivationCost.tryCharge(player, Track.ENERGY),
                "a track under the minimum must be refused");
        expect(cultivation.tier(Track.ENERGY) == 0,
                "a refusal must not touch the realm");
        GameTestUtil.expectNear(cultivation.layerProgress(Track.ENERGY),
                0.005D, "a refusal must not touch the progress");
        expect(!TechniqueCultivationCost.affordable(player, Track.ENERGY),
                "the broke track must read as unaffordable");
        helper.succeed();
    }

    /**
     * The config knob at 0 turns the channel off: techniques are
     * free, no cultivation moves, and the entry points proceed.
     * The suite's only knob write - set and restored immediately.
     */
    @GameTest(template = "empty")
    public static void technique_cost_zero_percent_is_free(
            GameTestHelper helper) {
        ForgeConfigSpec.IntValue knob = GameTestUtil.spawnIntKnob(
                "TECHNIQUE_CULTIVATION_COST_PERCENT");
        int wasPercent = knob.get();
        knob.set(0);
        try {
            ServerPlayer player = GameTestUtil.spiritPlayer(helper, "a77");
            CultivationData cultivation = cultivation(player);
            cultivation.setLayerProgress(Track.ENERGY, 3.0D);
            GameTestUtil.expectNear(TechniqueCultivationCost.priceMeridians(
                            cultivation, Track.ENERGY), 0.0D,
                    "a zero knob must quote nothing");
            expect(TechniqueCultivationCost.tryCharge(player, Track.ENERGY),
                    "a free channel must never refuse");
            GameTestUtil.expectNear(cultivation.layerProgress(Track.ENERGY),
                    3.0D, "a free channel must not spend");
        } finally {
            knob.set(wasPercent);
        }
        helper.succeed();
    }

    /**
     * The LEARN seam ({@code SkillPurchaseMixin}'s gate): a technique
     * purchase pays its path chunk on top of the material price - both
     * or neither - a non-technique skill pays no chunk, a strike
     * technique drains the physical track, and a broke cultivation
     * aborts before the materials are touched. All figures at the
     * shipped 10% default (one realm tops out at 900 meridians).
     */
    @GameTest(template = "empty")
    public static void learn_gate_charges_cultivation_with_materials(
            GameTestHelper helper) {
        TeachingCosts.INSTANCE.clear();
        try {
            // Funded ki learn: 9 grades energy = 900 meridians,
            // 10% = 90 = 0.9 grades, plus one nether star of materials.
            ServerPlayer rich = GameTestUtil.spiritPlayer(helper, "a77r");
            rich.getInventory().add(new ItemStack(Items.NETHER_STAR, 3));
            CultivationData richCultivation = cultivation(rich);
            richCultivation.setLayerProgress(Track.ENERGY, 9.0D);
            expect(!learnGate(rich, "kamehameha"),
                    "a funded learn must proceed to the grant");
            GameTestUtil.expectNear(richCultivation.layerProgress(Track.ENERGY),
                    8.1D, "the ki learn's cultivation chunk (90 meridians)");
            expect(rich.getInventory().countItem(Items.NETHER_STAR) == 2,
                    "the material price must still be paid exactly once, left "
                            + rich.getInventory().countItem(Items.NETHER_STAR));
            GameTestUtil.expectNear(
                    cultivation(rich).layerProgress(Track.PHYSICAL), 0.0D,
                    "a ki learn must not touch the physical track");

            // Broke cultivation: refused before any price lands.
            ServerPlayer broke = GameTestUtil.spiritPlayer(helper, "a77b");
            broke.getInventory().add(new ItemStack(Items.NETHER_STAR, 3));
            CultivationData brokeCultivation = cultivation(broke);
            brokeCultivation.setLayerProgress(Track.ENERGY, 0.0D);
            expect(learnGate(broke, "kamehameha"),
                    "a broke learn must be refused");
            expect(broke.getInventory().countItem(Items.NETHER_STAR) == 3,
                    "a refused learn must not consume materials");
            GameTestUtil.expectNear(brokeCultivation.layerProgress(Track.ENERGY),
                    0.0D, "a refused learn must not consume cultivation");

            // Materials broke: the cultivation chunk is not spent
            // either - all-or-nothing across both prices.
            ServerPlayer noStars = GameTestUtil.spiritPlayer(helper, "a77n");
            CultivationData noStarsCultivation = cultivation(noStars);
            noStarsCultivation.setLayerProgress(Track.ENERGY, 9.0D);
            expect(learnGate(noStars, "kamehameha"),
                    "an unfunded material price must refuse");
            GameTestUtil.expectNear(
                    noStarsCultivation.layerProgress(Track.ENERGY), 9.0D,
                    "a material refusal must not charge cultivation");

            // A skill that unlocks no technique pays no chunk.
            ServerPlayer utility = GameTestUtil.spiritPlayer(helper, "a77u");
            utility.getInventory().add(new ItemStack(Items.NETHER_STAR, 1));
            CultivationData utilityCultivation = cultivation(utility);
            utilityCultivation.setLayerProgress(Track.ENERGY, 9.0D);
            expect(!learnGate(utility, "kimanipulation"),
                    "a non-technique skill must proceed");
            GameTestUtil.expectNear(
                    utilityCultivation.layerProgress(Track.ENERGY), 9.0D,
                    "a non-technique skill must not charge cultivation");
            expect(utility.getInventory().countItem(Items.NETHER_STAR) == 0,
                    "a non-technique skill still pays its materials");

            // A strike technique drains the physical track only.
            ServerPlayer striker = GameTestUtil.spiritPlayer(helper, "a77s");
            striker.getInventory().add(new ItemStack(Items.NETHER_STAR, 1));
            CultivationData strikeCultivation = cultivation(striker);
            strikeCultivation.setLayerProgress(Track.PHYSICAL, 9.0D);
            expect(!learnGate(striker, "meteor"),
                    "a funded strike learn must proceed");
            GameTestUtil.expectNear(
                    strikeCultivation.layerProgress(Track.PHYSICAL), 8.1D,
                    "the strike learn's cultivation chunk");
            GameTestUtil.expectNear(
                    strikeCultivation.layerProgress(Track.ENERGY), 0.0D,
                    "a strike learn must not touch the energy track");
        } finally {
            TeachingCosts.INSTANCE.clear();
        }
        helper.succeed();
    }

    /**
     * The CREATE seam ({@code CreateTechniqueCreationMixin#tryPay}):
     * the datapack price and the A77 chunk compose all-or-nothing -
     * every affordance (including the A77 quote) is taken before
     * either is paid, so a denial at either price changes nothing,
     * and the A77 chunk is paid at its pre-payment quote (10% of
     * 900 = 90 meridians) on top of the datapack's 2.0 grades.
     */
    @GameTest(template = "empty")
    public static void create_gate_composes_price_and_chunk(
            GameTestHelper helper) {
        // Progress-only default price: 2.0 energy grades, no resource.
        CreationCosts.INSTANCE.apply(java.util.Map.of(
                new net.minecraft.resources.ResourceLocation(
                        DragonMineZCultivation.MOD_ID, "costs"),
                creationFile(2.0D, 0.0D)));
        try {
            // Funded: 9 grades -> 2.0 to the datapack price -> 7.0,
            // then the 90-meridian A77 chunk -> 6.1.
            ServerPlayer rich = GameTestUtil.spiritPlayer(helper, "a77r");
            CultivationData richCultivation = cultivation(rich);
            richCultivation.setLayerProgress(Track.ENERGY, 9.0D);
            expect(createPay(rich),
                    "a funded creation must pay both prices");
            GameTestUtil.expectNear(richCultivation.layerProgress(Track.ENERGY),
                    6.1D, "datapack price (2.0) + A77 chunk (0.9)");

            // Broke datapack price: the A77 chunk is affordable but
            // must not be charged either - affordances come first.
            ServerPlayer brokePrice = GameTestUtil.spiritPlayer(helper, "a77p");
            CultivationData brokePriceCultivation = cultivation(brokePrice);
            brokePriceCultivation.setLayerProgress(Track.ENERGY, 1.0D);
            expect(!createPay(brokePrice),
                    "a creation over the datapack price must be refused");
            GameTestUtil.expectNear(
                    brokePriceCultivation.layerProgress(Track.ENERGY), 1.0D,
                    "a datapack refusal must not charge the A77 chunk");

            // Broke A77: a progress-free datapack row makes the
            // chunk the only price - 0.5 meridians cannot cover the
            // 1-meridian minimum, so nothing is charged at all.
            CreationCosts.INSTANCE.apply(java.util.Map.of(
                    new net.minecraft.resources.ResourceLocation(
                            DragonMineZCultivation.MOD_ID, "costs"),
                    creationFile(0.0D, 0.0D)));
            ServerPlayer brokeChunk = GameTestUtil.spiritPlayer(helper, "a77b");
            CultivationData brokeCultivation = cultivation(brokeChunk);
            brokeCultivation.setLayerProgress(Track.ENERGY, 0.005D);
            expect(!createPay(brokeChunk),
                    "a creation under the A77 minimum must be refused");
            GameTestUtil.expectNear(
                    brokeCultivation.layerProgress(Track.ENERGY), 0.005D,
                    "a refused creation must not spend anything");
        } finally {
            CreationCosts.INSTANCE.clear();
        }
        helper.succeed();
    }

    /**
     * The IMPORT seam ({@code ImportTechniqueCultivationMixin}'s
     * gate): cultivation, not TP - a funded import pays the energy
     * chunk and never touches TP, a broke one is refused with
     * nothing spent, and an import stock itself would deny is left
     * to stock (no chunk charged). All figures at 10% of a
     * 900-meridian realm.
     */
    @GameTest(template = "empty")
    public static void import_gate_pays_cultivation_not_tp(
            GameTestHelper helper) {
        // Funded: 9 grades = 900 meridians, 10% = 90 = 0.9 grades.
        ServerPlayer rich = GameTestUtil.spiritPlayer(helper, "a77r");
        StatsData richStats = stats(rich);
        CultivationData richCultivation = cultivation(rich);
        richCultivation.setLayerProgress(Track.ENERGY, 9.0D);
        double tpBefore = richStats.getResources().getTrainingPointsExact();
        expect(importAllowed(rich, 0, richStats),
                "a funded import must proceed to the grant");
        GameTestUtil.expectNear(richCultivation.layerProgress(Track.ENERGY),
                8.1D, "the import's cultivation chunk");
        GameTestUtil.expectNear(
                richStats.getResources().getTrainingPointsExact(),
                tpBefore, "an import must never spend TP");

        // Broke: refused, nothing spent, nothing granted.
        ServerPlayer broke = GameTestUtil.spiritPlayer(helper, "a77b");
        StatsData brokeStats = stats(broke);
        CultivationData brokeCultivation = cultivation(broke);
        brokeCultivation.setLayerProgress(Track.ENERGY, 0.005D);
        expect(!importAllowed(broke, 0, brokeStats),
                "a broke import must be refused");
        GameTestUtil.expectNear(brokeCultivation.layerProgress(Track.ENERGY),
                0.005D, "a refused import must not spend");

        // Stock would deny (TP price far above the wallet): stock
        // owns that refusal, so no A77 chunk is charged.
        ServerPlayer poorTp = GameTestUtil.spiritPlayer(helper, "a77t");
        StatsData poorTpStats = stats(poorTp);
        CultivationData poorTpCultivation = cultivation(poorTp);
        poorTpCultivation.setLayerProgress(Track.ENERGY, 9.0D);
        expect(importAllowed(poorTp, 999999, poorTpStats),
                "a stock-denied import must be left to stock");
        GameTestUtil.expectNear(
                poorTpCultivation.layerProgress(Track.ENERGY), 9.0D,
                "a stock-denied import must not charge cultivation");
        helper.succeed();
    }

    /** @param player the test subject */
    private static CultivationData cultivation(ServerPlayer player) {
        return player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
    }

    /** @param player the test subject */
    private static StatsData stats(ServerPlayer player) {
        return player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
    }

    /**
     * Runs the merged learn gate (the real SkillPurchaseMixin code)
     * against one skill purchase.
     *
     * @param player the buyer
     * @param skillName the skill being purchased
     * @return true when stock must refuse (nothing granted)
     */
    private static boolean learnGate(ServerPlayer player, String skillName) {
        try {
            UpdateSkillC2S packet = new UpdateSkillC2S(
                    UpdateSkillC2S.SkillAction.PURCHASE, skillName, 0);
            Method gate = null;
            StringBuilder declared = new StringBuilder();
            for (Method candidate : UpdateSkillC2S.class.getDeclaredMethods()) {
                if ("cultivation$purchaseGate".equals(candidate.getName())) {
                    gate = candidate;
                }
                declared.append(candidate.getName()).append(' ');
            }
            if (gate == null) {
                throw new IllegalStateException(
                        "the merged learn gate is missing; UpdateSkillC2S"
                                + " declares: " + declared);
            }
            gate.setAccessible(true);
            return (Boolean) gate.invoke(packet, player, stats(player),
                    skillName, 1);
        } catch (ReflectiveOperationException broken) {
            throw new IllegalStateException(
                    "the merged learn gate must stay invokable", broken);
        }
    }

    /**
     * Runs the merged creation payment (the real
     * CreateTechniqueCreationMixin code) with the captured context a
     * live handle would have set.
     *
     * @param player the buyer
     * @return true when both prices were paid
     */
    private static boolean createPay(ServerPlayer player) {
        try {
            CreateTechniqueC2S packet = new CreateTechniqueC2S("A77 Test",
                    "SMALL_BALL", "DAMAGE", 1.0F, 1.0F, 1.0F, 0, 0, 0, 0, 0,
                    0, "NONE", "", 0.0F, 0);
            set(packet, "cultivation$buyer", player);
            set(packet, "cultivation$stats", stats(player));
            set(packet, "cultivation$active", true);
            Method pay = CreateTechniqueC2S.class.getDeclaredMethod("tryPay");
            pay.setAccessible(true);
            return (Boolean) pay.invoke(packet);
        } catch (ReflectiveOperationException broken) {
            throw new IllegalStateException(
                    "the merged creation payment must stay invokable", broken);
        }
    }

    /**
     * Runs the merged import gate decision (the real
     * ImportTechniqueCultivationMixin code).
     *
     * @param player the importer
     * @param tpCost the stock TP price to test against
     * @param data the importer's stats
     * @return true when the stock flow may run
     */
    private static boolean importAllowed(ServerPlayer player, int tpCost,
                                         StatsData data) {
        try {
            Method allowed = ImportTechniqueC2S.class.getDeclaredMethod(
                    "cultivation$importAllowed", ServerPlayer.class, int.class,
                    StatsData.class);
            allowed.setAccessible(true);
            return (Boolean) allowed.invoke(null, player, tpCost, data);
        } catch (ReflectiveOperationException broken) {
            throw new IllegalStateException(
                    "the merged import gate must stay invokable", broken);
        }
    }

    private static void set(Object packet, String name, Object value) {
        try {
            Field field = packet.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(packet, value);
        } catch (ReflectiveOperationException broken) {
            throw new IllegalStateException(
                    "the captured field " + name + " must stay reachable",
                    broken);
        }
    }

    private static com.google.gson.JsonObject creationFile(double progress,
                                                           double amount) {
        com.google.gson.JsonObject row = new com.google.gson.JsonObject();
        row.addProperty("track", "energy");
        row.addProperty("progress", progress);
        row.addProperty("resource", "ki");
        row.addProperty("amount", amount);
        com.google.gson.JsonObject file = new com.google.gson.JsonObject();
        file.add("default", row);
        return file;
    }

    private static void expect(boolean condition, String what) {
        if (!condition) {
            throw new IllegalStateException(what);
        }
    }
}
//?}
