//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import com.dragonminez.common.network.C2S.CreateTechniqueC2S;
import com.dragonminez.common.network.C2S.ImportTechniqueC2S;
import com.dragonminez.common.network.C2S.UpdateSkillC2S;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.techniques.KiAttackData;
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
import org.bitwisemadness.dragonminezcultivation.mixin.purchase.UpdateSkillC2SInvoker;
import org.bitwisemadness.dragonminezcultivation.realm.CultivationXpCurve;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.teaching.TeachingCosts;
import org.bitwisemadness.dragonminezcultivation.techniques.TechniqueCultivationCost;

/**
 * Canon A77/A77.2/A77.3/A77.4 - techniques cost path cultivation: a
 * FLAT absolute meridian price (the entry point's stock TP cost /
 * ratio, default 1:10) drains ki -&gt; energy, strike -&gt; physical,
 * evasion/revive -&gt; spirit, across all three entry points (learn /
 * create / import) through the one {@link TechniqueCultivationCost}
 * function. The meridian is the curve's absolute unit (A77.4): the
 * spend pins below restate the owner-locked formula
 * {@code 100 x 2.2^r x 1.16^g x 4 divine} in {@link #curveXp}
 * WITHOUT calling {@link CultivationXpCurve}, so a drift in either
 * implementation fails the suite (A79's config-driven curve is the
 * single definition; this file only cross-checks it). Grades the
 * conversion math
 * (half-up, 1-meridian floor, the 10-TP clamp above ratio 10), the
 * four-family mapping, canon A77.1's grade-and-realm drops, the
 * refusal, the config-off case and each entry point's composition
 * seam (invoked through the merged mixin helpers, so the real
 * handler code runs).
 *
 * <p>Only the flat-pin and config-off tests write a config knob
 * (set/restore inside the test): every {@code set()} autosaves the
 * server toml, which the file watcher re-reads on another thread -
 * fewer writes, fewer races.</p>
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
     * The A77/A77.3 classification: ki attacks pay energy, strike
     * attacks physical, evasion and revive attacks spiritual,
     * unknown/unmapped ids pay nothing - resolved through DMZ's own
     * registries for the learn flow's skill ids.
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
                        TechniqueType.EVASION_ATTACK) == Track.SPIRITUAL,
                "evasion techniques must pay the spirit track (A77.3)");
        expect(TechniqueCultivationCost.trackForTechnique(
                        TechniqueType.REVIVE) == Track.SPIRITUAL,
                "revive techniques must pay the spirit track (A77.3)");
        expect(PredefinedTechniques.REGISTRY.containsKey("kamehameha"),
                "the ki registry must ship kamehameha for this suite");
        expect(PredefinedTechniques.STRIKE_REGISTRY.containsKey("meteor"),
                "the strike registry must ship meteor for this suite");
        expect(PredefinedTechniques.EVASION_REGISTRY.containsKey("afterimage"),
                "the evasion registry must ship afterimage for this suite");
        expect(TechniqueCultivationCost.trackForTechniqueId(
                        "kamehameha") == Track.ENERGY,
                "a ki technique id must map to the energy track");
        expect(TechniqueCultivationCost.trackForTechniqueId(
                        "meteor") == Track.PHYSICAL,
                "a strike technique id must map to the physical track");
        expect(TechniqueCultivationCost.trackForTechniqueId(
                        "afterimage") == Track.SPIRITUAL,
                "an evasion technique id must map to the spirit track");
        expect(TechniqueCultivationCost.trackForTechniqueId("nope") == null,
                "an unknown id must map to no track (free - flagged)");
        expect(TechniqueCultivationCost.trackForTechniqueId(null) == null,
                "a null id must map to no track");
        helper.succeed();
    }

    /**
     * Canon A77.3's spirit charge: an evasion or revive price
     * drains the spiritual track only - absolute meridians, the
     * same {@code spendMeridians} drain as the other families.
     */
    @GameTest(template = "empty")
    public static void evasion_revive_charge_spiritual(
            GameTestHelper helper) {
        ServerPlayer player = GameTestUtil.spiritPlayer(helper, "a77");
        CultivationData cultivation = cultivation(player);
        cultivation.setLayerProgress(Track.SPIRITUAL, 900.0D);

        // 1000 TP at 1:10 = 100 absolute meridians.
        expect(TechniqueCultivationCost.tryCharge(player,
                        TechniqueCultivationCost.trackForTechnique(
                                TechniqueType.EVASION_ATTACK), 1000),
                "a funded evasion price must be payable");
        GameTestUtil.expectNear(cultivation.layerProgress(Track.SPIRITUAL),
                800.0D, "the evasion price's spirit chunk");
        GameTestUtil.expectNear(cultivation.layerProgress(Track.ENERGY),
                0.0D, "an evasion price must not touch the energy track");
        GameTestUtil.expectNear(cultivation.layerProgress(Track.PHYSICAL),
                0.0D, "an evasion price must not touch the physical track");

        // 500 TP at 1:10 = 50 absolute meridians.
        expect(TechniqueCultivationCost.tryCharge(player,
                        TechniqueCultivationCost.trackForTechnique(
                                TechniqueType.REVIVE), 500),
                "a funded revive price must be payable");
        GameTestUtil.expectNear(cultivation.layerProgress(Track.SPIRITUAL),
                750.0D, "the revive price's spirit chunk");
        helper.succeed();
    }

    /**
     * Canon A77.2's pinned conversions at the shipped 1:10 ratio:
     * price = max(1, round(tp / ratio)) - the owner's absolute table
     * cells (188-&gt;19, 2223-&gt;222, 300-&gt;30, 25000-&gt;2500), the
     * 1-meridian floor (10 TP and 0 TP), and - at ratio 25 - the
     * 10-TP clamp that would otherwise round below one. The
     * channel's only knob write in this test: set and restored
     * immediately.
     */
    @GameTest(template = "empty")
    public static void technique_cost_flat_price_pinned(
            GameTestHelper helper) {
        ForgeConfigSpec.IntValue ratio = GameTestUtil.spawnIntKnob(
                "TECHNIQUE_MERIDIAN_TP_RATIO");
        if (ratio.get() != 10) {
            throw new IllegalStateException(
                    "meridianTpRatio must ship at the owner's 1:10 pick"
                            + " (10), got " + ratio.get());
        }
        // The owner's conversion table at 1:10.
        pinPrice(188, 19, "the technique minimum (LASER)");
        pinPrice(2223, 222, "the technique maximum (EXPLOSION)");
        pinPrice(300, 30, "the skill minimum (jump)");
        pinPrice(25000, 2500, "the skill maximum (soul_punisher)");
        // The 1-meridian floor: 10 TP and 0 TP both cost 1.
        pinPrice(10, 1, "the 10-TP formula floor");
        pinPrice(0, 1, "a zero TP price still owes one meridian");
        // The A102.3 + A109.1 display line at the same knob state:
        // the path token sits in parentheses after the unit.
        expect("Cost: 19 meridians".equals(
                        TechniqueCultivationCost.meridianLine(188)),
                "meridianLine must render 188 TP as 'Cost: 19 meridians'");
        expect("Cost: 19 meridians (Ki Path)".equals(
                        TechniqueCultivationCost.meridianLine(188, "Ki Path")),
                "meridianLine must carry the owning path in parens");
        expect("19 meridians (Ki Path)".equals(
                        TechniqueCultivationCost.meridianFigure(188,
                                "Ki Path")),
                "meridianFigure must render without the Cost label");

        // A live spend: 2000 TP at 1:10 = 200 absolute meridians.
        ServerPlayer player = GameTestUtil.spiritPlayer(helper, "a77");
        CultivationData cultivation = cultivation(player);
        cultivation.setLayerProgress(Track.ENERGY, 500.0D);
        expect(TechniqueCultivationCost.tryCharge(player, Track.ENERGY,
                        2000), "a funded flat price must be payable");
        GameTestUtil.expectNear(cultivation.layerProgress(Track.ENERGY),
                300.0D, "the 200-meridian flat price");
        GameTestUtil.expectNear(cultivation.layerProgress(Track.PHYSICAL),
                0.0D, "the physical track must not move");
        GameTestUtil.expectNear(cultivation.layerProgress(Track.SPIRITUAL),
                0.0D, "the spiritual track must not move");

        // The clamp at a steeper ratio: 10 TP / 25 rounds to 0.4 -
        // never below one meridian (owner's flagged cell).
        int wasRatio = ratio.get();
        GameTestUtil.setKnobSticky(ratio, 25);
        try {
            pinPrice(10, 1, "the 10-TP clamp at ratio 25");
            pinPrice(188, 8, "188 TP at 1:25");
            pinPrice(25000, 1000, "25000 TP at 1:25");
            expect("Cost: 8 meridians".equals(
                            TechniqueCultivationCost.meridianLine(188)),
                    "meridianLine must render 188 TP as 'Cost: 8 meridians'"
                            + " at 1:25");
            expect("8 meridians (Ki Path)".equals(
                            TechniqueCultivationCost.meridianFigure(188,
                                    "Ki Path")),
                    "meridianFigure must render the labeled figure at 1:25");
        } finally {
            GameTestUtil.setKnobSticky(ratio, wasRatio);
        }
        helper.succeed();
    }

    /**
     * Canon A77.4's curve pins plus A77.1's drops: the owner's
     * formula {@code 100 x 2.2^r x 1.16^g x 4 divine} is restated
     * locally (exact cells, an independent product cell, and the
     * divine-band cells) and cross-checked against A79's
     * {@link CultivationXpCurve} before any spend is graded against
     * it; the spend then drains absolute meridians across grade AND
     * realm (no realm floor, floor 0), and a track that cannot
     * cover the 1-meridian minimum is refused with nothing spent.
     */
    @GameTest(template = "empty")
    public static void technique_cost_drops_realms_and_refuses_broke(
            GameTestHelper helper) {
        // Exact cells of the owner-locked formula (0-based indices),
        // graded against A79's curve at the shipped defaults.
        GameTestUtil.expectNear(curveCell(0, 0), 100.0D,
                "xpForGrade(0,0) must be the 100 base");
        GameTestUtil.expectNear(curveCell(0, 1), 116.0D,
                "xpForGrade(0,1) must be 100 x 1.16");
        GameTestUtil.expectNear(curveCell(1, 0), 220.0D,
                "xpForGrade(1,0) must be 100 x 2.2");
        // An independent product cell: 100 x 2.2^2 x 1.16^3 = 755.
        GameTestUtil.expectNear(curveCell(2, 3),
                Math.round(curveXp(2, 3)),
                "xpForGrade(2,3) must round 100 x 2.2^2 x 1.16^3");
        // The divine band: realm 8 (mortal) and realm 9 (x4) pinned
        // against the restated formula's own rounding.
        GameTestUtil.expectNear(curveCell(8, 0),
                Math.round(curveXp(8, 0)),
                "xpForGrade(8,0) must round 100 x 2.2^8");
        GameTestUtil.expectNear(curveCell(9, 0),
                Math.round(curveXp(9, 0)),
                "xpForGrade(9,0) must round 100 x 2.2^9 x 4");
        // The realm ceiling the spend re-derives against: the sum of
        // every rounded grade cost (long-based, like A79's fill).
        expect(CultivationXpCurve.cumulativeXp(0, 9, 100.0D, 2.2D,
                        0.16D, 4.0D) == curveRealmTotal(0),
                "cumulativeXp must match the restated long-sum");

        ServerPlayer player = GameTestUtil.spiritPlayer(helper, "a77");
        CultivationData cultivation = cultivation(player);

        // A realm drop: realm 0 costs curveRealmTotal(0) meridians,
        // so realm 1 holding 50 sits at total + 50; a 100-meridian
        // price (1000 TP / 10) drains back below the boundary.
        cultivation.setTier(Track.ENERGY, 1);
        cultivation.setLayerProgress(Track.ENERGY, 50.0D);
        GameTestUtil.expectNear(cultivation.totalMeridians(Track.ENERGY),
                curveRealmTotal(0) + 50.0D,
                "realm 1 at 50 meridians holds realm0-total + 50");
        expect(TechniqueCultivationCost.tryCharge(player, Track.ENERGY, 1000),
                "the 100-meridian price must be payable");
        expect(cultivation.tier(Track.ENERGY) == 0,
                "a price crossing the boundary must drop the realm, tier="
                        + cultivation.tier(Track.ENERGY));
        GameTestUtil.expectNear(cultivation.layerProgress(Track.ENERGY),
                curveRealmTotal(0) - 50.0D,
                "the remainder's place in the lower realm");

        // A grade drop only: 400 sits above the 351 threshold
        // (grade 4); 100 spent crosses back below it into grade 3 -
        // A79's completedGrades re-derives both from live state.
        cultivation.setTier(Track.ENERGY, 0);
        cultivation.setLayerProgress(Track.ENERGY, 400.0D);
        int gradeBefore = cultivation.completedGrades(Track.ENERGY);
        expect(TechniqueCultivationCost.tryCharge(player, Track.ENERGY, 1000),
                "the grade-crossing price must be payable");
        GameTestUtil.expectNear(cultivation.layerProgress(Track.ENERGY),
                300.0D, "a spend may cross a grade boundary");
        expect(cultivation.completedGrades(Track.ENERGY) < gradeBefore,
                "the spend must land in a lower grade, was "
                        + gradeBefore);

        // Refusal: 0.5 meridians cannot cover the 1-meridian
        // minimum (10 TP at 1:10 = 1) - nothing is spent.
        cultivation.setTier(Track.ENERGY, 0);
        cultivation.setLayerProgress(Track.ENERGY, 0.5D);
        GameTestUtil.expectNear(cultivation.totalMeridians(Track.ENERGY),
                0.5D, "the broke total");
        expect(!TechniqueCultivationCost.tryCharge(player, Track.ENERGY, 10),
                "a track under the minimum must be refused");
        expect(cultivation.tier(Track.ENERGY) == 0,
                "a refusal must not touch the realm");
        GameTestUtil.expectNear(cultivation.layerProgress(Track.ENERGY),
                0.5D, "a refusal must not touch the progress");
        expect(!TechniqueCultivationCost.affordable(player, Track.ENERGY, 10),
                "the broke track must read as unaffordable");
        helper.succeed();
    }

    /**
     * The ratio knob at 0 turns the channel off: techniques are
     * free, no cultivation moves, the entry points proceed, and the
     * A102.3 display line reads "free" - then the whole config off
     * makes that line fall back to stock (null). The suite's second
     * (and last) knob-writing test: both knobs set and restored
     * immediately, sticky through the FileWatcher.
     */
    @GameTest(template = "empty")
    public static void technique_cost_zero_ratio_is_free(
            GameTestHelper helper) {
        ForgeConfigSpec.IntValue ratio = GameTestUtil.spawnIntKnob(
                "TECHNIQUE_MERIDIAN_TP_RATIO");
        int wasRatio = ratio.get();
        GameTestUtil.setKnobSticky(ratio, 0);
        try {
            ServerPlayer player = GameTestUtil.spiritPlayer(helper, "a77");
            CultivationData cultivation = cultivation(player);
            cultivation.setLayerProgress(Track.ENERGY, 300.0D);
            GameTestUtil.expectNear(TechniqueCultivationCost.priceFromTp(
                            2000), 0.0D, "a zero ratio must quote nothing");
            expect(TechniqueCultivationCost.tryCharge(player, Track.ENERGY,
                            2000), "a free channel must never refuse");
            GameTestUtil.expectNear(cultivation.layerProgress(Track.ENERGY),
                    300.0D, "a free channel must not spend");
            expect("free".equals(TechniqueCultivationCost.meridianLine(2000)),
                    "ratio 0 must render the display line as free");

            // The disabled config outranks the ratio: stock text.
            ForgeConfigSpec.BooleanValue enabled = GameTestUtil
                    .spawnBooleanKnob("ENABLED");
            boolean wasEnabled = enabled.get();
            GameTestUtil.setKnobSticky(enabled, false);
            try {
                expect(TechniqueCultivationCost.meridianLine(2000) == null,
                        "a disabled config must fall back to stock text");
            } finally {
                GameTestUtil.setKnobSticky(enabled, wasEnabled);
            }
        } finally {
            GameTestUtil.setKnobSticky(ratio, wasRatio);
        }
        helper.succeed();
    }

    /**
     * The LEARN seam ({@code SkillPurchaseMixin}'s gate): a technique
     * purchase pays its flat path chunk (the skill's own TP price /
     * ratio - expected here from DMZ's live {@code computeTpCost},
     * so the pin cannot drift from the source) on top of the
     * material price - both or neither - a non-technique skill pays
     * no chunk, a strike technique drains the physical track, and a
     * broke cultivation aborts before the materials are touched.
     */
    @GameTest(template = "empty")
    public static void learn_gate_charges_cultivation_with_materials(
            GameTestHelper helper) {
        TeachingCosts.INSTANCE.clear();
        try {
            // Funded ki learn: kamehameha's TP price / 10 on energy,
            // plus one nether star of materials.
            ServerPlayer rich = GameTestUtil.spiritPlayer(helper, "a77r");
            rich.getInventory().add(new ItemStack(Items.NETHER_STAR, 3));
            CultivationData richCultivation = cultivation(rich);
            richCultivation.setLayerProgress(Track.ENERGY, 1500.0D);
            double kiPrice = flatPrice(learnTpCost(rich, "kamehameha"));
            expect(!learnGate(rich, "kamehameha"),
                    "a funded learn must proceed to the grant");
            GameTestUtil.expectNear(richCultivation.layerProgress(Track.ENERGY),
                    1500.0D - kiPrice,
                    "the ki learn's cultivation chunk (" + kiPrice + ")");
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
            noStarsCultivation.setLayerProgress(Track.ENERGY, 1500.0D);
            expect(learnGate(noStars, "kamehameha"),
                    "an unfunded material price must refuse");
            GameTestUtil.expectNear(
                    noStarsCultivation.layerProgress(Track.ENERGY), 1500.0D,
                    "a material refusal must not charge cultivation");

            // A skill that unlocks no technique pays no chunk.
            ServerPlayer utility = GameTestUtil.spiritPlayer(helper, "a77u");
            utility.getInventory().add(new ItemStack(Items.NETHER_STAR, 1));
            CultivationData utilityCultivation = cultivation(utility);
            utilityCultivation.setLayerProgress(Track.ENERGY, 1500.0D);
            expect(!learnGate(utility, "kimanipulation"),
                    "a non-technique skill must proceed");
            GameTestUtil.expectNear(
                    utilityCultivation.layerProgress(Track.ENERGY), 1500.0D,
                    "a non-technique skill must not charge cultivation");
            expect(utility.getInventory().countItem(Items.NETHER_STAR) == 0,
                    "a non-technique skill still pays its materials");

            // A strike technique drains the physical track only.
            ServerPlayer striker = GameTestUtil.spiritPlayer(helper, "a77s");
            striker.getInventory().add(new ItemStack(Items.NETHER_STAR, 1));
            CultivationData strikeCultivation = cultivation(striker);
            strikeCultivation.setLayerProgress(Track.PHYSICAL, 1500.0D);
            double strikePrice = flatPrice(learnTpCost(striker, "meteor"));
            expect(!learnGate(striker, "meteor"),
                    "a funded strike learn must proceed");
            GameTestUtil.expectNear(
                    strikeCultivation.layerProgress(Track.PHYSICAL),
                    1500.0D - strikePrice,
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
     * the datapack price and the A77 flat chunk (the drafted
     * technique's stock TP cost / ratio) compose all-or-nothing -
     * every affordance (including the A77 quote) is taken before
     * either is paid, so a denial at either price changes nothing,
     * and the chunk is paid at its pre-payment quote. The datapack
     * row's {@code progress: 2.0} is 2 meridians under A77.4's
     * absolute unit (value flag for the owner).
     */
    @GameTest(template = "empty")
    public static void create_gate_composes_price_and_chunk(
            GameTestHelper helper) {
        // Progress-only default price: 2 meridians, no resource.
        CreationCosts.INSTANCE.apply(java.util.Map.of(
                new net.minecraft.resources.ResourceLocation(
                        DragonMineZCultivation.MOD_ID, "costs"),
                creationFile(2.0D, 0.0D)));
        KiAttackData created = new KiAttackData();
        created.calculateDerivedValues();
        int createdTp = Math.max(0, Math.round(created.getTpCost()));
        double a77Price = flatPrice(createdTp);
        try {
            // Funded: 1500 -> 2 to the datapack price -> 1498, then
            // the A77 chunk -> 1498 - a77Price.
            ServerPlayer rich = GameTestUtil.spiritPlayer(helper, "a77r");
            CultivationData richCultivation = cultivation(rich);
            richCultivation.setLayerProgress(Track.ENERGY, 1500.0D);
            expect(createPay(rich, created),
                    "a funded creation must pay both prices");
            GameTestUtil.expectNear(richCultivation.layerProgress(Track.ENERGY),
                    1498.0D - a77Price,
                    "datapack price (2) + A77 chunk (" + a77Price + ")");

            // Broke datapack price: the A77 chunk is affordable but
            // must not be charged either - affordances come first.
            ServerPlayer brokePrice = GameTestUtil.spiritPlayer(helper, "a77p");
            CultivationData brokePriceCultivation = cultivation(brokePrice);
            brokePriceCultivation.setLayerProgress(Track.ENERGY, 1.0D);
            expect(!createPay(brokePrice, created),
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
            brokeCultivation.setLayerProgress(Track.ENERGY, 0.5D);
            expect(!createPay(brokeChunk, created),
                    "a creation under the A77 minimum must be refused");
            GameTestUtil.expectNear(
                    brokeCultivation.layerProgress(Track.ENERGY), 0.5D,
                    "a refused creation must not spend anything");
        } finally {
            CreationCosts.INSTANCE.clear();
        }
        helper.succeed();
    }

    /**
     * The IMPORT seam ({@code ImportTechniqueCultivationMixin}'s
     * gate): the same payment as creation (owner ruling on
     * cultivation#4) - the datapack price (energy progress + ki)
     * and the A77 flat chunk compose all-or-nothing, TP is never
     * touched even when the wallet holds none, a denial at any
     * price spends nothing, and a stock price far above the track
     * prices high instead of leaking a TP denial.
     */
    @GameTest(template = "empty")
    public static void import_gate_pays_cultivation_not_tp(
            GameTestHelper helper) {
        // Fund first: the row's ki half is priced from the wallet
        // the fixture can actually fund (the pool size is stats
        // derived), so the price stays affordable by construction.
        ServerPlayer rich = GameTestUtil.spiritPlayer(helper, "a77r");
        StatsData richStats = stats(rich);
        CultivationData richCultivation = cultivation(rich);
        richCultivation.setLayerProgress(Track.ENERGY, 1500.0D);
        richStats.getResources().setCurrentEnergy(100.0F);
        float kiBefore = richStats.getResources().getCurrentEnergy();
        expect(kiBefore > 0.0F,
                "the fixture must fund a ki pool, got " + kiBefore);
        double kiPrice = kiBefore / 2.0D;
        KiAttackData imported = new KiAttackData();
        try {
            CreationCosts.INSTANCE.apply(java.util.Map.of(
                    new net.minecraft.resources.ResourceLocation(
                            DragonMineZCultivation.MOD_ID, "costs"),
                    creationFile(2.0D, kiPrice)));

            // Funded: 1500 - 2 (datapack price) - 200 (A77 at 1:10
            // on 2000 TP) = 1298, half the ki pool, TP untouched -
            // the wallet holds no TP, yet TP does not decide.
            double tpBefore = richStats.getResources().getTrainingPointsExact();
            expect(tpBefore < 2000.0D,
                    "the fixture must hold too little TP to pay stock's"
                            + " price, got " + tpBefore);
            expect(importAllowed(rich, 2000, imported, richStats),
                    "a funded import must proceed to the grant");
            GameTestUtil.expectNear(richCultivation.layerProgress(Track.ENERGY),
                    1298.0D, "datapack price (2) + A77 chunk (200)");
            GameTestUtil.expectNear(
                    quarter(richStats.getResources().getCurrentEnergy()),
                    quarter((float) (kiBefore - kiPrice)),
                    "the datapack price's ki half");
            GameTestUtil.expectNear(
                    richStats.getResources().getTrainingPointsExact(),
                    tpBefore, "an import must never spend TP");

            // Broke datapack price: the A77 chunk is affordable but
            // must not be charged either - affordances come first.
            ServerPlayer brokePrice = GameTestUtil.spiritPlayer(helper, "a77p");
            StatsData brokePriceStats = stats(brokePrice);
            CultivationData brokePriceCultivation = cultivation(brokePrice);
            brokePriceCultivation.setLayerProgress(Track.ENERGY, 1.0D);
            expect(!importAllowed(brokePrice, 2000, imported, brokePriceStats),
                    "an import over the datapack price must be refused");
            GameTestUtil.expectNear(
                    brokePriceCultivation.layerProgress(Track.ENERGY), 1.0D,
                    "a datapack refusal must not charge the A77 chunk");

            // No ki: progress is funded, the resource half is not -
            // refused with nothing spent on either side.
            ServerPlayer brokeKi = GameTestUtil.spiritPlayer(helper, "a77k");
            StatsData brokeKiStats = stats(brokeKi);
            CultivationData brokeKiCultivation = cultivation(brokeKi);
            brokeKiCultivation.setLayerProgress(Track.ENERGY, 1500.0D);
            brokeKiStats.getResources().setCurrentEnergy(0.0F);
            expect(!importAllowed(brokeKi, 2000, imported, brokeKiStats),
                    "an import over the ki price must be refused");
            GameTestUtil.expectNear(
                    brokeKiCultivation.layerProgress(Track.ENERGY), 1500.0D,
                    "a ki refusal must not charge progress");
            expect(brokeKiStats.getResources().getCurrentEnergy() == 0.0F,
                    "a ki refusal must not spend ki");

            // Progress-free row: the A77 chunk alone prices the
            // import - 0.5 meridians cannot cover the 1-meridian
            // minimum, so nothing is charged at all.
            CreationCosts.INSTANCE.apply(java.util.Map.of(
                    new net.minecraft.resources.ResourceLocation(
                            DragonMineZCultivation.MOD_ID, "costs"),
                    creationFile(0.0D, 0.0D)));
            ServerPlayer brokeChunk = GameTestUtil.spiritPlayer(helper, "a77b");
            StatsData brokeChunkStats = stats(brokeChunk);
            CultivationData brokeChunkCultivation = cultivation(brokeChunk);
            brokeChunkCultivation.setLayerProgress(Track.ENERGY, 0.5D);
            expect(!importAllowed(brokeChunk, 10, imported, brokeChunkStats),
                    "a broke import must be refused");
            GameTestUtil.expectNear(
                    brokeChunkCultivation.layerProgress(Track.ENERGY), 0.5D,
                    "a refused import must not spend");

            // A huge stock TP price prices high (100000 meridians,
            // far above the track) - refused on cultivation, never
            // on the TP wallet (canon A77.2: the TP gate is inert).
            ServerPlayer steep = GameTestUtil.spiritPlayer(helper, "a77t");
            StatsData steepStats = stats(steep);
            CultivationData steepCultivation = cultivation(steep);
            steepCultivation.setLayerProgress(Track.ENERGY, 1500.0D);
            expect(!importAllowed(steep, 999999, imported, steepStats),
                    "a stock price above the track must be refused on"
                            + " cultivation");
            GameTestUtil.expectNear(steepCultivation.layerProgress(Track.ENERGY),
                    1500.0D, "a refused import must not charge cultivation");
        } finally {
            CreationCosts.INSTANCE.clear();
        }
        helper.succeed();
    }

    /**
     * The owner-locked curve, restated for the pins - deliberately
     * does NOT call {@link CultivationXpCurve} so a drift in either
     * implementation fails the suite.
     *
     * @param realm the zero-based realm index
     * @param grade the zero-based grade index
     * @return 100 x 2.2^realm x 1.16^grade x 4 divine
     */
    private static double curveXp(int realm, int grade) {
        double xp = 100.0D * Math.pow(2.2D, realm)
                * Math.pow(1.16D, grade);
        return realm >= 9 ? xp * 4.0D : xp;
    }

    /**
     * A79's curve cell at the shipped defaults (base 100, realm 2.2,
     * grade 0.16, divine 4.0) - the side the pins grade.
     *
     * @param realm the zero-based realm index
     * @param grade the zero-based grade index
     * @return the whole meridians the grade costs
     */
    private static double curveCell(int realm, int grade) {
        return CultivationXpCurve.xpForGrade(realm, grade,
                100.0D, 2.2D, 0.16D, 4.0D);
    }

    /**
     * @param realm the zero-based realm index
     * @return the realm's nine grades summed, each rounded to whole
     *     meridians the way the curve prices them (restated formula)
     */
    private static double curveRealmTotal(int realm) {
        double total = 0.0D;
        for (int grade = 0; grade < 9; grade++) {
            total += Math.round(curveXp(realm, grade));
        }
        return total;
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
     * Canon A77.2's conversion, restated for the pins: the same
     * half-up, 1-meridian-floor math the server quotes (absolute
     * meridians under A77.4).
     *
     * @param tpCost the stock TP price
     * @return the price in meridians at the shipped 1:10 ratio
     */
    private static double flatPrice(int tpCost) {
        return Math.max(1.0D, Math.round(Math.max(0, tpCost) / 10.0D));
    }

    /**
     * DMZ's quarter-point rounding, restated for the pins - the
     * same {@code Math.round(x * 4) / 4} the resource wallet uses
     * when it stores a draw.
     *
     * @param value the figure the wallet computed
     * @return the figure rounded to the nearest quarter
     */
    private static float quarter(float value) {
        return (float) (Math.round(value * 4.0D) / 4.0D);
    }

    private static void pinPrice(int tpCost, double expected, String what) {
        GameTestUtil.expectNear(
                TechniqueCultivationCost.priceFromTp(tpCost), expected, what);
    }

    /**
     * DMZ's live skill price for one purchase - the exact figure the
     * learn gate converts, so the seam test cannot drift from the
     * source.
     *
     * @param player the buyer (carries the stats)
     * @param skillName the skill being learned
     * @return the stock TP price
     */
    private static int learnTpCost(ServerPlayer player, String skillName) {
        int cost = UpdateSkillC2SInvoker.cultivation$computeTpCost(
                stats(player), skillName, 0);
        if (cost < 0) {
            throw new IllegalStateException(
                    "DMZ must price " + skillName + " for this suite, got "
                            + cost);
        }
        return cost;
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
     * live handle would have set - drafted technique included, the
     * A77.2 price source.
     *
     * @param player the buyer
     * @param created the drafted technique the packet would build
     * @return true when both prices were paid
     */
    private static boolean createPay(ServerPlayer player,
                                     KiAttackData created) {
        try {
            CreateTechniqueC2S packet = new CreateTechniqueC2S("A77 Test",
                    "SMALL_BALL", "DAMAGE", 1.0F, 1.0F, 1.0F, 0, 0, 0, 0, 0,
                    0, "NONE", "", 0.0F, 0);
            set(packet, "cultivation$buyer", player);
            set(packet, "cultivation$stats", stats(player));
            set(packet, "cultivation$active", true);
            set(packet, "cultivation$created", created);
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
     * @param tpCost the stock TP price the flat model converts
     * @param imported the decoded technique the row key derives from
     * @param data the importer's stats
     * @return true when the stock flow may run
     */
    private static boolean importAllowed(ServerPlayer player, int tpCost,
                                         KiAttackData imported,
                                         StatsData data) {
        try {
            Method allowed = ImportTechniqueC2S.class.getDeclaredMethod(
                    "cultivation$importAllowed", ServerPlayer.class, int.class,
                    KiAttackData.class, StatsData.class);
            allowed.setAccessible(true);
            return (Boolean) allowed.invoke(null, player, tpCost, imported,
                    data);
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
