//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.Resources;
import org.bitwisemadness.dragonminezcultivation.attribute.PurityPurchase;
import com.google.gson.JsonObject;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.realm.RealmGradeMultiplier;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import net.minecraftforge.common.ForgeConfigSpec;
import org.bitwisemadness.dragonminezcultivation.focus.AspectCatalog;
import org.bitwisemadness.dragonminezcultivation.focus.FocusWriters;
import org.bitwisemadness.dragonminezcultivation.meditation.MeditationYield;
import org.bitwisemadness.dragonminezcultivation.trickle.MinigameRow;
import com.mojang.serialization.JsonOps;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.attribute.CultivationAttributes;
import org.bitwisemadness.dragonminezcultivation.growth.AttributeWrites;
import org.bitwisemadness.dragonminezcultivation.util.NoCapCurve;
import org.bitwisemadness.dragonminezcultivation.client.PurityOctagonGeometry;
import org.bitwisemadness.dragonminezcultivation.focus.FocusOptions;
import org.bitwisemadness.dragonminezcultivation.util.DisplayPrecision;
import static org.bitwisemadness.dragonminezcultivation.gametest.GameTestUtil.expectNear;
import static org.bitwisemadness.dragonminezcultivation.gametest.GameTestUtil.purityAttribute;

/**
 * Purity: the 7th/8th-stat scope, the AP purchase channel and
 * the A38 base cost scale.
 *
 * <p>Keep the {@code expectedTests} count in
 * {@code build.forge.gradle} in sync with the total number of
 * {@code @GameTest} methods in this package, or the harness fails.
 * </p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PurityGameTests {

    private PurityGameTests() {
    }

    /**
     * The 7th/8th-stat scope (rulings 3 and 4 + the flagged track
     * mapping): both purity attributes register neutral on players,
     * the PHYSICAL focus gains the blood Purity aspect (which grows
     * its modifier, never a bonus entry), the purity rows answer
     * their focus track, and the excluded channel holds - a
     * training-minigame row naming a purity stat is rejected by
     * {@link MinigameRow}'s codec, because DMZ's six stats are all
     * such a row may train.
     */
    @GameTest(template = "empty")
    public static void purity_stats_scope(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();

        // Ruling 4: both attributes ship under our namespace, neutral
        // 1.0, range 1.0-10.0, carried by players from day one.
        Attribute kiPurity = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation(DragonMineZCultivation.MOD_ID,
                        "ki_purity"));
        Attribute bloodPurity = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation(DragonMineZCultivation.MOD_ID,
                        "blood_purity"));
        if (kiPurity == null || bloodPurity == null
                || CultivationAttributes.KI_PURITY.get() != kiPurity
                || CultivationAttributes.BLOOD_PURITY.get() != bloodPurity) {
            throw new IllegalStateException(
                    "both purity attributes must register under our namespace");
        }
        if (bloodPurity.getDefaultValue() != 1.0D) {
            throw new IllegalStateException(
                    "blood_purity must ship 1.0-neutral, got "
                            + bloodPurity.getDefaultValue());
        }
        // AttributeMap only tracks client-syncable attributes in its
        // dirty set, so without the flag a purchase never reaches the
        // client rows (the owner's stats-menu bug), pinned headless.
        if (!kiPurity.isClientSyncable()
                || !bloodPurity.isClientSyncable()) {
            throw new IllegalStateException(
                    "both purity attributes must be client-syncable"
                            + " (server writes would never reach the"
                            + " stat rows)");
        }
        AttributeInstance carried = player.getAttribute(bloodPurity);
        if (carried == null || carried.getValue() != 1.0D) {
            throw new IllegalStateException(
                    "players must carry a neutral blood_purity from day one");
        }

        // Ruling 4: the PHYSICAL focus gains blood Purity, and its
        // payout grows the attribute through the modifier path (the
        // ledger records the same amount).
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        if (!AspectCatalog.aspectIds(Track.PHYSICAL)
                .contains(AspectCatalog.BLOOD_PURITY)
                || !AspectCatalog.aspectIds(Track.ENERGY)
                .contains(AspectCatalog.KI_PURITY)) {
            throw new IllegalStateException(
                    "PHYSICAL must offer blood_purity and ENERGY ki_purity");
        }
        double before = CultivationAttributes.purityValue(player,
                AspectCatalog.BLOOD_PURITY);
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("aspect:" + AspectCatalog.BLOOD_PURITY),
                10.0D)) {
            throw new IllegalStateException(
                    "the blood Purity aspect must take the payout");
        }
        if (CultivationAttributes.purityValue(player,
                AspectCatalog.BLOOD_PURITY) <= before
                || data.focusGain(AspectCatalog.BLOOD_PURITY) <= 0.0D) {
            throw new IllegalStateException(
                    "the blood Purity payout must grow the divisor and ledger");
        }

        // The payout landed as a modifier: the BonusStats buckets
        // stay empty (a purity aspect is a cost divisor, not feeding).
        AspectCatalog.payBonus(stats(player).getBonusStats(),
                AspectCatalog.BLOOD_PURITY, 5.0D);
        for (String bucket : new String[]{"STR", "SKP", "RES", "VIT", "PWR",
                "ENE"}) {
            if (!stats(player).getBonusStats().getBonuses(bucket).isEmpty()) {
                throw new IllegalStateException(
                        "a purity aspect must never land as a BonusStats entry"
                                + " (bucket " + bucket + " is not empty)");
            }
        }

        // The rows' cultivation line reads this mapping (flagged
        // owner default): ki Purity rides ENERGY, blood Purity PHYSICAL.
        if (RealmGradeMultiplier.trackForAspect(AspectCatalog.KI_PURITY)
                != Track.ENERGY
                || RealmGradeMultiplier.trackForAspect(
                        AspectCatalog.BLOOD_PURITY) != Track.PHYSICAL) {
            throw new IllegalStateException(
                    "the purity rows must state their focus track's realm factor");
        }

        // The cost funnels: the configured factors ship as real
        // increases (ruling 5) and the BPR divisor reads neutral here.
        if (CultivationConfig.kiCostMultiplier() <= 1.0D
                || CultivationConfig.staminaCostMultiplier() <= 1.0D
                || CultivationConfig.healthCostMultiplier() <= 1.0D) {
            throw new IllegalStateException(
                    "every cost multiplier must default above 1.0, got "
                            + CultivationConfig.kiCostMultiplier() + "/"
                            + CultivationConfig.staminaCostMultiplier() + "/"
                            + CultivationConfig.healthCostMultiplier());
        }

        // Ruling 3: the excluded channel holds - a minigame row may
        // train DMZ's six stats only, so every purity key fails the
        // codec and a stock key still parses.
        JsonObject row = new JsonObject();
        row.addProperty("id", "minigame_control");
        row.addProperty("stat", "kip");
        row.addProperty("rate", 1.0D);
        for (String rejected : new String[]{"kip", "ki_purity",
                "blood_purity"}) {
            row.addProperty("stat", rejected);
            if (MinigameRow.CODEC.parse(JsonOps.INSTANCE, row)
                    .result().isPresent()) {
                throw new IllegalStateException(
                        "a minigame row must reject the purity stat '" + rejected
                                + "' (ruling 3)");
            }
        }
        row.addProperty("stat", "ene");
        if (MinigameRow.CODEC.parse(JsonOps.INSTANCE, row)
                .result().isEmpty()) {
            throw new IllegalStateException(
                    "a stock six-stat minigame row must still parse");
        }
        helper.succeed();
    }

    /**
     * The AP purchase channel (owner ruling 3 + ruling 4's scale):
     * pending attribute points spend onto the purity attributes
     * through their ONE composition point - the gain is the points'
     * span in divisor units (0 points = neutral 1.0, the anchor's
     * points = the full 10.0 ceiling), the anchor caps the stat, the
     * ledger records the write so the death rebuild reproduces it,
     * and a non-purity key or a dead click spends nothing.
     */
    @GameTest(template = "empty")
    public static void purity_ap_purchase(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        Resources resources = stats(player).getResources();
        int anchor = CultivationConfig.purityStatAnchor();
        if (anchor != 10000) {
            throw new IllegalStateException(
                    "the anchor ships at the ruled 10000, got " + anchor);
        }
        if (CultivationAttributes.statValue(player, "ki_purity") != 0
                || CultivationAttributes.purityValue(player,
                        "ki_purity") != 1.0D) {
            throw new IllegalStateException(
                    "the stat must start neutral at 0 points");
        }

        // A normal click: 10 AP in, 10 points (and the matching
        // divisor gain) out, the pool down by the same amount.
        resources.addPendingAttributePoints(10);
        int before = resources.getPendingAttributePoints();
        int spent = PurityPurchase.buy(player, "ki_purity", 10);
        double expected = 1.0D + 10.0D
                * CultivationAttributes.DIVISOR_SPAN / anchor;
        if (spent != 10 || resources.getPendingAttributePoints()
                != before - 10) {
            throw new IllegalStateException(
                    "a click must spend its AP exactly once");
        }
        if (CultivationAttributes.statValue(player, "ki_purity") != 10
                || Math.abs(CultivationAttributes.purityValue(player,
                        "ki_purity") - expected) > 1.0E-9D) {
            throw new IllegalStateException(
                    "10 AP must buy exactly 10 points of divisor");
        }
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
        if (Math.abs(data.focusGain("ki_purity")
                - (expected - 1.0D)) > 1.0E-9D) {
            throw new IllegalStateException(
                    "the purchase must ledger like a focus payout"
                            + " (death rebuild reads the ledger)");
        }

        // The anchor is the cap (ruling 4: anchor points = full
        // 10.0): the rest of the pool buys up to it, then stops.
        resources.addPendingAttributePoints(anchor);
        int rest = PurityPurchase.buy(player, "ki_purity",
                Integer.MAX_VALUE);
        if (rest != anchor - 10 || CultivationAttributes.statValue(
                player, "ki_purity") != anchor) {
            throw new IllegalStateException(
                    "the pool must cap at the anchor, spent " + rest);
        }
        if (Math.abs(CultivationAttributes.purityValue(player,
                "ki_purity") - 10.0D) > 1.0E-9D) {
            throw new IllegalStateException(
                    "the anchor's points must be the full 10.0 benefit");
        }
        if (PurityPurchase.buy(player, "ki_purity", 10) != 0) {
            throw new IllegalStateException(
                    "a capped stat must refuse further purchases");
        }

        // The whitelist (ruling 3): only the two purity stats, only
        // positive clicks - a DMZ main stat never moves here.
        if (PurityPurchase.buy(player, "str", 10) != 0
                || PurityPurchase.buy(player, "ki_purity", 0) != 0
                || PurityPurchase.buy(player, "ki_purity", -5) != 0) {
            throw new IllegalStateException(
                    "only positive clicks on purity stats may spend AP");
        }

        // BPR rides the same channel.
        resources.addPendingAttributePoints(7);
        if (PurityPurchase.buy(player, "blood_purity", 7) != 7
                || CultivationAttributes.statValue(player,
                        "blood_purity") != 7) {
            throw new IllegalStateException(
                    "blood Purity must be purchasable like ki Purity");
        }
        helper.succeed();
    }

    /**
     * The A38 base cost scale: DMZ's raw ki and stamina costs
     * multiply by {@code costs.baseScale} (default 10.0) at the
     * funnels the purity divisors divide - the ki and stamina
     * funnels run here for real (the common mixin array applies on
     * this server), asserting the default x10, the Blood Purity
     * divisor composing multiplicatively on top, and the knob
     * overriding the default. The HP funnels share the same
     * expression but sit in private call paths a GameTest cannot
     * reach; their composition is javap-verified instead.
     *
     * <p>Canon A92 closes it: at the FULL stat the split is
     * absolute - usage costs keep dividing (1.429 = the owner's 30%
     * discount) while the purchase-side ki channel (creation, import
     * and learn all charge through {@code removeEnergy}) pays FULL
     * price with no divisor.</p>
     */
    @GameTest(template = "empty")
    public static void cost_base_scale_composition(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        Resources resources = stats(player).getResources();

        // A38's default ships at 10.0.
        if (CultivationConfig.baseCostScale() != 10.0D) {
            throw new IllegalStateException(
                    "costs.baseScale must default to 10.0, got "
                            + CultivationConfig.baseCostScale());
        }

        // Ki funnel: raw x baseScale x kiCostMultiplier, neutral KPR
        // and no surge on a mock holder (raw 0.5 keeps every spend
        // inside the mock's small pools - they clamp at the max).
        resources.addEnergy(1000.0F);
        float energyBefore = resources.getCurrentEnergy();
        resources.removeEnergy(0.5F);
        double spentKi = energyBefore - resources.getCurrentEnergy();
        double expectedKi = 0.5D * CultivationConfig.baseCostScale()
                * CultivationConfig.kiCostMultiplier();
        if (Math.abs(spentKi - expectedKi) > 1.0E-3D) {
            throw new IllegalStateException(
                    "ki spend must be raw x baseScale x multiplier, got "
                            + spentKi + " expected " + expectedKi);
        }

        // Stamina funnel at neutral Blood Purity, then with the
        // divisor at 2.0: the purity factor must divide the scaled
        // cost exactly once (raw x baseScale x multiplier / 2).
        resources.addStamina(1000.0F);
        float staminaBefore = resources.getCurrentStamina();
        resources.removeStamina(0.5F);
        double spentNeutral = staminaBefore - resources.getCurrentStamina();
        double expectedNeutral = 0.5D * CultivationConfig.baseCostScale()
                * CultivationConfig.staminaCostMultiplier();
        if (Math.abs(spentNeutral - expectedNeutral) > 1.0E-3D) {
            throw new IllegalStateException(
                    "stamina spend must be raw x baseScale x multiplier, got "
                            + spentNeutral + " expected " + expectedNeutral);
        }
        Attribute blood = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation(DragonMineZCultivation.MOD_ID,
                        "blood_purity"));
        if (blood == null) {
            throw new IllegalStateException(
                    "blood_purity attribute must register");
        }
        AttributeInstance bloodInstance = player.getAttribute(blood);
        if (bloodInstance == null) {
            throw new IllegalStateException(
                    "players must carry blood_purity");
        }
        // Canon A79.4.6: the ONE shared formula divides every funnel
        // - 1 + statPoints x 0.0000429. 0.9 divisor units = 1000
        // points at the default anchor, so the divisor is 1.0429.
        AttributeWrites.addGain(bloodInstance, AspectCatalog.SOURCE, 0.9D);
        expectNear(CultivationAttributes.purityValue(player, "blood_purity"),
                1.9D, "blood Purity must read 1.9 for the division check");
        expectNear(CultivationAttributes.statPoints(player, "blood_purity"),
                1000.0D, "0.9 divisor units must read 1000 stat points");
        resources.addStamina(1000.0F);
        float dividedBefore = resources.getCurrentStamina();
        resources.removeStamina(0.5F);
        double spentDivided = dividedBefore - resources.getCurrentStamina();
        double expectedDivided = quarterSpent(dividedBefore,
                expectedNeutral / 1.0429D);
        if (Math.abs(spentDivided - expectedDivided) > 1.0E-3D) {
            throw new IllegalStateException(
                    "purity must divide the scaled cost by 1.0429 once (over"
                            + " DMZ's quarter grid), got " + spentDivided
                            + " expected " + expectedDivided);
        }

        // The knob overrides the default across the whole
        // composition (set through the spec, reset in finally).
        java.lang.reflect.Field knob;
        ForgeConfigSpec.DoubleValue baseScale;
        try {
            knob = CultivationConfig.class.getDeclaredField(
                    "BASE_COST_SCALE");
            knob.setAccessible(true);
            baseScale = (ForgeConfigSpec.DoubleValue) knob.get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                    "the costs.baseScale knob must stay reachable", e);
        }
        try {
            GameTestUtil.setKnobSticky(baseScale, 20.0D);
            resources.addEnergy(1000.0F);
            float knobBefore = resources.getCurrentEnergy();
            resources.removeEnergy(0.5F);
            double spentKnob = knobBefore - resources.getCurrentEnergy();
            double expectedKnob = 0.5D * 20.0D
                    * CultivationConfig.kiCostMultiplier();
            if (Math.abs(spentKnob - expectedKnob) > 1.0E-3D) {
                throw new IllegalStateException(
                        "the costs.baseScale knob must drive the funnel, got "
                                + spentKnob + " expected " + expectedKnob);
            }
        } finally {
            GameTestUtil.setKnobSticky(baseScale, 10.0D);
        }

        // Across the whole board (A79.4.6): ki Purity at 1000 points
        // answers ONE shared divisor with blood - the ki calculation
        // sites divide by it; removeEnergy stays undiscounted by design.
        Attribute ki = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation(DragonMineZCultivation.MOD_ID,
                        "ki_purity"));
        if (ki == null) {
            throw new IllegalStateException("ki_purity attribute must register");
        }
        AttributeInstance kiInstance = player.getAttribute(ki);
        if (kiInstance == null) {
            throw new IllegalStateException("players must carry ki_purity");
        }
        AttributeWrites.addGain(kiInstance, AspectCatalog.SOURCE, 0.9D);
        resources.addEnergy(1000.0F);
        float chokeBefore = resources.getCurrentEnergy();
        resources.removeEnergy(0.5F);
        double chokeSpent = chokeBefore - resources.getCurrentEnergy();
        double chokeExpected = quarterSpent(chokeBefore, expectedKi);
        if (Math.abs(chokeSpent - chokeExpected) > 1.0E-3D) {
            throw new IllegalStateException(
                    "the removeEnergy choke point must stay undiscounted, got "
                            + chokeSpent + " expected " + chokeExpected);
        }
        expectNear(CultivationAttributes.effectiveDivisor(player, "ki_purity"),
                1.0429D, "the ki divisor at 1000 points");
        expectNear(CultivationAttributes.effectiveDivisor(player,
                        "blood_purity"),
                CultivationAttributes.effectiveDivisor(player, "ki_purity"),
                "ki and blood must answer ONE shared divisor (A79.4.6)");
        expectNear(CultivationConfig.purityDiscountScale(), 0.0000429D,
                "the shared discount scale must ship the owner's 0.0000429");

        // Canon A92: at the FULL stat the split is absolute. Both
        // stats climb to the 10.0 ceiling (10000 points): usage
        // keeps dividing, the purchase-side ki channel pays full.
        AttributeWrites.addGain(bloodInstance, AspectCatalog.SOURCE, 8.1D);
        AttributeWrites.addGain(kiInstance, AspectCatalog.SOURCE, 8.1D);
        expectNear(CultivationAttributes.statPoints(player, "blood_purity"),
                10000.0D, "the full stat value is 10000 points");
        expectNear(CultivationAttributes.effectiveDivisor(player,
                        "blood_purity"),
                1.429D, "the full-stat divisor (the 30% usage discount)");
        expectNear(CultivationAttributes.effectiveDivisor(player, "ki_purity"),
                1.429D, "ki answers the SAME full-stat divisor");

        // Usage keeps dividing at the full stat (A92 keep-list).
        resources.addStamina(1000.0F);
        float usageBefore = resources.getCurrentStamina();
        resources.removeStamina(0.5F);
        double usageSpent = usageBefore - resources.getCurrentStamina();
        double usageExpected = quarterSpent(usageBefore,
                expectedNeutral / 1.429D);
        if (Math.abs(usageSpent - usageExpected) > 1.0E-3D) {
            throw new IllegalStateException(
                    "usage costs must keep dividing at full KPR/BPR (A92"
                            + " keep-list), got " + usageSpent + " expected "
                            + usageExpected);
        }

        // Purchase-side ki charges pay FULL price at full KPR (A92):
        // creation's cost.amount(), the import and learn ki halves
        // all ride removeEnergy, which never sees a divisor.
        resources.addEnergy(1000.0F);
        float fullBefore = resources.getCurrentEnergy();
        resources.removeEnergy(0.5F);
        double fullSpent = fullBefore - resources.getCurrentEnergy();
        double fullExpected = quarterSpent(fullBefore, expectedKi);
        if (Math.abs(fullSpent - fullExpected) > 1.0E-3D) {
            throw new IllegalStateException(
                    "purchase-side ki charges must pay FULL price at full"
                            + " KPR (A92), got " + fullSpent + " expected "
                            + fullExpected);
        }
        helper.succeed();
    }

    /**
     * Canon A69 (dynamic KPR/BPR growth): a realm breakthrough pays
     * its path's purity through the normal aspect payout - physical
     * to blood Purity, energy to ki Purity, spiritual to nothing -
     * at the configured gain, no-cap curved and ledgered like any
     * focus payout. The default ships at the flagged 0.10.
     */
    @GameTest(template = "empty")
    public static void breakthrough_purity_grant_pays(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        if (Math.abs(CultivationConfig.purityBreakthroughGain() - 0.10D)
                > 1.0E-12D) {
            throw new IllegalStateException(
                    "purity.breakthroughGain must default to the flagged"
                            + " 0.10, got "
                            + CultivationConfig.purityBreakthroughGain());
        }
        double kiBefore = CultivationAttributes.purityValue(player,
                AspectCatalog.KI_PURITY);
        double bloodBefore = CultivationAttributes.purityValue(player,
                AspectCatalog.BLOOD_PURITY);
        double kiExpected = NoCapCurve.apply(0.10D, kiBefore,
                CultivationConfig.curveExponent(), CultivationConfig.curveKnee());

        // Energy: ki Purity takes the curved step; blood Purity stays put.
        GameTestUtil.fillTrack(data, Track.ENERGY);
        if (!data.tryBreakthrough(player, Track.ENERGY)) {
            throw new IllegalStateException(
                    "a filled energy tier must break through");
        }
        expectNear(CultivationAttributes.purityValue(player,
                AspectCatalog.KI_PURITY), kiBefore + kiExpected,
                "the energy breakthrough's ki Purity grant");
        expectNear(CultivationAttributes.purityValue(player,
                AspectCatalog.BLOOD_PURITY), bloodBefore,
                "the energy breakthrough must not touch blood Purity");
        expectNear(data.focusGain(AspectCatalog.KI_PURITY), kiExpected,
                "the grant must ledger like a focus payout");
        expectNear(AttributeWrites.gainAmount(
                player.getAttribute(purityAttribute(AspectCatalog.KI_PURITY)),
                AspectCatalog.SOURCE), kiExpected,
                "the grant must land in the one SOURCE modifier");

        // Physical: blood Purity, ledgered the same way; ki untouched.
        double kiAfterEnergy = CultivationAttributes.purityValue(player,
                AspectCatalog.KI_PURITY);
        double bloodExpected = NoCapCurve.apply(0.10D, bloodBefore,
                CultivationConfig.curveExponent(), CultivationConfig.curveKnee());
        GameTestUtil.fillTrack(data, Track.PHYSICAL);
        if (!data.tryBreakthrough(player, Track.PHYSICAL)) {
            throw new IllegalStateException(
                    "a filled physical tier must break through");
        }
        expectNear(CultivationAttributes.purityValue(player,
                AspectCatalog.BLOOD_PURITY), bloodBefore + bloodExpected,
                "the physical breakthrough's blood Purity grant");
        expectNear(CultivationAttributes.purityValue(player,
                AspectCatalog.KI_PURITY), kiAfterEnergy,
                "the physical breakthrough must not touch ki Purity");
        expectNear(data.focusGain(AspectCatalog.BLOOD_PURITY), bloodExpected,
                "the blood grant must ledger");

        // Spiritual: no purity aspect exists - neither moves.
        GameTestUtil.fillTrack(data, Track.SPIRITUAL);
        if (!data.tryBreakthrough(player, Track.SPIRITUAL)) {
            throw new IllegalStateException(
                    "a filled spiritual tier must break through");
        }
        expectNear(CultivationAttributes.purityValue(player,
                AspectCatalog.KI_PURITY), kiAfterEnergy,
                "a spiritual breakthrough must not touch ki Purity");
        expectNear(CultivationAttributes.purityValue(player,
                AspectCatalog.BLOOD_PURITY), bloodBefore + bloodExpected,
                "a spiritual breakthrough must not touch blood Purity");
        helper.succeed();
    }

    /**
     * Canon A69's curve: the second breakthrough's grant is smaller
     * than the first (the no-cap curve decays with the value it
     * feeds) yet still positive - bounded but never capped. The knee
     * drops to 1.0 for the loud part and is restored after.
     */
    @GameTest(template = "empty")
    public static void breakthrough_purity_no_cap_decay(GameTestHelper helper) {
        ForgeConfigSpec.DoubleValue knee = doubleKnob("CURVE_KNEE");
        double wasKnee = CultivationConfig.curveKnee();
        try {
            GameTestUtil.setKnobSticky(knee, 1.0D);
            Player player = helper.makeMockPlayer();
            CultivationData data = player.getCapability(CultivationData.INSTANCE)
                    .resolve()
                    .orElseThrow(() -> new IllegalStateException(
                            "CultivationData missing"));
            GameTestUtil.fillTrack(data, Track.ENERGY);
            if (!data.tryBreakthrough(player, Track.ENERGY)) {
                throw new IllegalStateException(
                        "the first energy breakthrough must land");
            }
            double first = data.focusGain(AspectCatalog.KI_PURITY);
            double valueAfterFirst = CultivationAttributes.purityValue(player,
                    AspectCatalog.KI_PURITY);
            expectNear(first, NoCapCurve.apply(0.10D, 1.0D,
                    CultivationConfig.curveExponent(), 1.0D),
                    "the first grant must run through the no-cap curve");

            GameTestUtil.fillTrack(data, Track.ENERGY);
            if (!data.tryBreakthrough(player, Track.ENERGY)) {
                throw new IllegalStateException(
                        "the second energy breakthrough must land");
            }
            double second = data.focusGain(AspectCatalog.KI_PURITY) - first;
            expectNear(second, NoCapCurve.apply(0.10D, valueAfterFirst,
                    CultivationConfig.curveExponent(), 1.0D),
                    "the second grant must curve against the grown value");
            if (!(second < first)) {
                throw new IllegalStateException(
                        "the no-cap curve must decay the second grant ("
                                + first + " -> " + second + ")");
            }
            if (!(CultivationAttributes.purityValue(player,
                    AspectCatalog.KI_PURITY) > valueAfterFirst)) {
                throw new IllegalStateException(
                        "decaying must never cap: the value must keep rising");
            }
        } finally {
            GameTestUtil.setKnobSticky(knee, wasKnee);
        }
        helper.succeed();
    }

    /**
     * The octagon's chart values (canon A68.1): slots 0..5 read the
     * six raw stat bases - the stock {@code StatsTexts.base}
     * replication, pinning the slot-to-getter mapping - and slots
     * 6/7 the purity stats in POINTS (an AP purchase moves the
     * chart value), so all eight values enter the stock renderer's
     * one shared reference and 262 KPR fills on the same scale as a
     * 50-base stock stat.
     */
    @GameTest(template = "empty")
    public static void octagon_slot_values(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        StatsData data = stats(player);

        // Slots 0..5 replicate stock's base() exactly (CFR
        // StatsTexts.java:210-220: STR, SKP, RES, VIT, PWR, and
        // energy through the default branch at slot 5).
        if (PurityOctagonGeometry.slotValue(data, 0)
                        != data.getStats().getStrength()
                || PurityOctagonGeometry.slotValue(data, 1)
                        != data.getStats().getStrikePower()
                || PurityOctagonGeometry.slotValue(data, 2)
                        != data.getStats().getResistance()
                || PurityOctagonGeometry.slotValue(data, 3)
                        != data.getStats().getVitality()
                || PurityOctagonGeometry.slotValue(data, 4)
                        != data.getStats().getKiPower()
                || PurityOctagonGeometry.slotValue(data, 5)
                        != data.getStats().getEnergy()) {
            throw new IllegalStateException(
                    "the stock six slots must read their raw bases"
                            + " exactly like StatsTexts.base");
        }

        // Slots 6/7 are POINTS: an AP purchase moves the value.
        data.getResources().addPendingAttributePoints(17);
        if (PurityPurchase.buy(player, "ki_purity", 10) != 10
                || PurityOctagonGeometry.slotValue(data, 6) != 10) {
            throw new IllegalStateException(
                    "KPR's chart value must be its points (10 after"
                            + " a 10-AP buy), got "
                            + PurityOctagonGeometry.slotValue(data, 6));
        }
        if (PurityPurchase.buy(player, "blood_purity", 7) != 7
                || PurityOctagonGeometry.slotValue(data, 7) != 7) {
            throw new IllegalStateException(
                    "BPR's chart value must be its points (7 after"
                            + " a 7-AP buy), got "
                            + PurityOctagonGeometry.slotValue(data, 7));
        }
        helper.succeed();
    }

    /**
     * Canon A69's config-off: purity.breakthroughGain at 0 silences
     * the dynamic channel (the breakthrough itself still advances the
     * ladder) while the AP purchase channel keeps working - the knob
     * gates only the new grant.
     */
    @GameTest(template = "empty")
    public static void breakthrough_grant_config_off(GameTestHelper helper) {
        ForgeConfigSpec.DoubleValue gain = doubleKnob(
                "PURITY_BREAKTHROUGH_GAIN");
        double wasGain = CultivationConfig.purityBreakthroughGain();
        try {
            GameTestUtil.setKnobSticky(gain, 0.0D);
            Player player = helper.makeMockPlayer();
            CultivationData data = player.getCapability(CultivationData.INSTANCE)
                    .resolve()
                    .orElseThrow(() -> new IllegalStateException(
                            "CultivationData missing"));
            GameTestUtil.fillTrack(data, Track.ENERGY);
            if (!data.tryBreakthrough(player, Track.ENERGY)) {
                throw new IllegalStateException(
                        "the breakthrough must still advance the ladder");
            }
            if (CultivationAttributes.purityValue(player,
                    AspectCatalog.KI_PURITY) != 1.0D
                    || data.focusGain(AspectCatalog.KI_PURITY) != 0.0D) {
                throw new IllegalStateException(
                        "a zero gain must grant no dynamic growth, got divisor "
                                + CultivationAttributes.purityValue(player,
                                        AspectCatalog.KI_PURITY)
                                + " ledger "
                                + data.focusGain(AspectCatalog.KI_PURITY));
            }
            // The AP channel is independent of the knob.
            stats(player).getResources().addPendingAttributePoints(3);
            if (PurityPurchase.buy(player, AspectCatalog.KI_PURITY, 3) != 3) {
                throw new IllegalStateException(
                        "the AP purchase must keep working with the dynamic"
                                + " channel off");
            }
        } finally {
            GameTestUtil.setKnobSticky(gain, wasGain);
        }
        helper.succeed();
    }

    /**
     * Canon A69's composition point: a meditation aspect payout, an
     * AP purchase and a breakthrough grant all land in ONE SOURCE
     * modifier and ONE focusGains entry - the sum of the three - so
     * the channels compose without ever double-counting, and the row's
     * points read that same sum in anchor units.
     */
    @GameTest(template = "empty")
    public static void purity_growth_channels_one_ledger(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));

        // Channel 1: the meditation aspect payout. The yield stays
        // small - a 10.0 yield alone fills the 10.0 divisor ceiling
        // and leaves the AP purchase no room (ruling 4's anchor cap).
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("aspect:" + AspectCatalog.KI_PURITY),
                0.5D)) {
            throw new IllegalStateException(
                    "the meditation aspect channel must pay");
        }
        double meditationGain = data.focusGain(AspectCatalog.KI_PURITY);

        // Channel 2: the AP purchase.
        stats(player).getResources().addPendingAttributePoints(5);
        if (PurityPurchase.buy(player, AspectCatalog.KI_PURITY, 5) != 5) {
            throw new IllegalStateException("the AP channel must pay");
        }
        double apGain = data.focusGain(AspectCatalog.KI_PURITY)
                - meditationGain;

        // Channel 3: the A69 breakthrough grant.
        GameTestUtil.fillTrack(data, Track.ENERGY);
        if (!data.tryBreakthrough(player, Track.ENERGY)) {
            throw new IllegalStateException(
                    "the breakthrough channel must run");
        }
        double breakthroughGain = data.focusGain(AspectCatalog.KI_PURITY)
                - meditationGain - apGain;
        if (!(meditationGain > 0.0D && apGain > 0.0D
                && breakthroughGain > 0.0D)) {
            throw new IllegalStateException(
                    "all three channels must land positive gains ("
                            + meditationGain + " / " + apGain + " / "
                            + breakthroughGain + ")");
        }

        // ONE modifier carries the ledger's sum, and it is the only
        // modifier our source ever wrote.
        double total = data.focusGain(AspectCatalog.KI_PURITY);
        AttributeInstance instance = player.getAttribute(
                purityAttribute(AspectCatalog.KI_PURITY));
        expectNear(AttributeWrites.gainAmount(instance, AspectCatalog.SOURCE),
                total, "the single modifier must equal the ledger total");
        int ours = 0;
        for (net.minecraft.world.entity.ai.attributes.AttributeModifier
                modifier : instance.getModifiers()) {
            if (AspectCatalog.SOURCE.equals(modifier.getName())) {
                ours++;
            }
        }
        if (ours != 1) {
            throw new IllegalStateException(
                    "the three channels must share one modifier, found "
                            + ours);
        }
        // The row's points read the same sum (raw attribute - the A72
        // spirit factor never leaks into the purchasable reading).
        int expectedPoints = (int) Math.round(total
                * CultivationConfig.purityStatAnchor()
                / CultivationAttributes.DIVISOR_SPAN);
        if (CultivationAttributes.statValue(player,
                AspectCatalog.KI_PURITY) != expectedPoints) {
            throw new IllegalStateException(
                    "the row must read the ledgered sum in anchor units,"
                            + " expected " + expectedPoints + ", got "
                            + CultivationAttributes.statValue(player,
                                    AspectCatalog.KI_PURITY));
        }
        helper.succeed();
    }

    /**
     * Canon A72: spiritual-path cultivation boosts all 8 stats -
     * every DMZ stat key receives the spiritual factor on top of its
     * own track factor (half the physical/energy per-grade step at
     * the 0.5 default), and both purity divisors pick the same factor
     * up at their cost funnels.
     */
    @GameTest(template = "empty")
    public static void spiritual_path_boosts_all_eight_stats(
            GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
        StatsData dmz = stats(player);
        double perGrade = CultivationConfig.realmMultiplierPerGrade();
        if (Math.abs(CultivationConfig.realmSpiritualScale() - 0.5D)
                > 1.0E-12D) {
            throw new IllegalStateException(
                    "realm.spiritualScale must default to the flagged 0.5,"
                            + " got " + CultivationConfig.realmSpiritualScale());
        }
        GameTestUtil.fillTrack(data, Track.PHYSICAL);
        GameTestUtil.fillTrack(data, Track.SPIRITUAL);
        double physical = 1.0D + perGrade * 9.0D;
        double spirit = 1.0D + perGrade * 0.5D * 9.0D;

        // The six main rows' keys: STR/SKP/VIT/DEF/STM carry the
        // physical factor, PWR/ENE their energy one, and RES (no
        // track claims it) rides the spirit factor alone.
        expectNear(dmz.getTotalMultiplier("STR"), physical * spirit,
                "STR must carry physical x spirit");
        expectNear(dmz.getTotalMultiplier("SKP"), physical * spirit,
                "SKP must carry physical x spirit");
        expectNear(dmz.getTotalMultiplier("VIT"), physical * spirit,
                "VIT must carry physical x spirit");
        expectNear(dmz.getTotalMultiplier("DEF"), physical * spirit,
                "DEF must carry physical x spirit");
        expectNear(dmz.getTotalMultiplier("STM"), physical * spirit,
                "STM must carry physical x spirit");
        expectNear(dmz.getTotalMultiplier("RES"), spirit,
                "RES must carry the spirit factor");
        expectNear(dmz.getTotalMultiplier("PWR"), spirit,
                "PWR must carry energy(1.0) x spirit");
        expectNear(dmz.getTotalMultiplier("ENE"), spirit,
                "ENE must carry energy(1.0) x spirit");

        // KPR/BPR: the same factor, multiplied once at the funnel.
        for (String purity : new String[]{AspectCatalog.KI_PURITY,
                AspectCatalog.BLOOD_PURITY}) {
            expectNear(CultivationAttributes.effectiveDivisor(player, purity),
                    CultivationAttributes.purityValue(player, purity) * spirit,
                    purity + " must read raw x spirit at its funnel");
            if (!(CultivationAttributes.effectiveDivisor(player, purity)
                    > CultivationAttributes.purityValue(player, purity))) {
                throw new IllegalStateException(
                        purity + " must be boosted by the spirit path");
            }
        }
        helper.succeed();
    }

    /**
     * Canon A72's config-off: realm.spiritualScale at 0 restores the
     * pre-A72 numbers byte for byte - own-track factors only, RES
     * still unscaled, and the purity funnels reading the raw
     * divisor.
     */
    @GameTest(template = "empty")
    public static void spiritual_boost_config_off_neutral(
            GameTestHelper helper) {
        ForgeConfigSpec.DoubleValue scale = doubleKnob(
                "REALM_SPIRITUAL_SCALE");
        double wasScale = CultivationConfig.realmSpiritualScale();
        try {
            Player player = helper.makeMockPlayer();
            CultivationData data = player.getCapability(CultivationData.INSTANCE)
                    .resolve()
                    .orElseThrow(() -> new IllegalStateException(
                            "CultivationData missing"));
            StatsData dmz = stats(player);
            double perGrade = CultivationConfig.realmMultiplierPerGrade();
            GameTestUtil.fillTrack(data, Track.PHYSICAL);
            GameTestUtil.fillTrack(data, Track.SPIRITUAL);

            double strDefault = dmz.getTotalMultiplier("STR");
            GameTestUtil.setKnobSticky(scale, 0.0D);
            double knobRead = CultivationConfig.realmSpiritualScale();
            double strOff = dmz.getTotalMultiplier("STR");
            expectNear(strOff, 1.0D + perGrade * 9.0D,
                    "with the scale off, STR must read own-track only"
                            + " (defaultRead=" + strDefault + ", knobRead="
                            + knobRead + ", knobGet=" + scale.get()
                            + ", loaded=" + CultivationConfig.SPEC.isLoaded()
                            + ")");
            expectNear(dmz.getTotalMultiplier("RES"), 1.0D,
                    "with the scale off, RES must stay unscaled (pre-A72)");
            expectNear(dmz.getTotalMultiplier("PWR"), 1.0D,
                    "with the scale off, PWR must stay at its energy factor");
            expectNear(CultivationAttributes.effectiveDivisor(player,
                    AspectCatalog.KI_PURITY),
                    CultivationAttributes.purityValue(player,
                            AspectCatalog.KI_PURITY),
                    "with the scale off, the funnel must read the raw divisor");
            expectNear(CultivationAttributes.effectiveDivisor(player,
                    AspectCatalog.BLOOD_PURITY),
                    CultivationAttributes.purityValue(player,
                            AspectCatalog.BLOOD_PURITY),
                    "with the scale off, the funnel must read the raw divisor");
        } finally {
            GameTestUtil.setKnobSticky(scale, wasScale);
        }
        helper.succeed();
    }

    /**
     * Canon A72 x A69 x AP composition: the three raw channels stack
     * in the attribute/ledger (one modifier, one sum), the shared
     * A79.4.6 divisor (1 + points x discountScale) takes the spirit
     * factor exactly ONCE at the funnel, the purchasable row points
     * stay raw (AP contract untouched by the spirit factor), and the
     * row's realm line keeps reading its own-track factor alone.
     */
    @GameTest(template = "empty")
    public static void spiritual_purity_composition_single_multiply(
            GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
        GameTestUtil.fillTrack(data, Track.SPIRITUAL);
        double perGrade = CultivationConfig.realmMultiplierPerGrade();
        double spirit = 1.0D + perGrade * CultivationConfig.realmSpiritualScale()
                * 9.0D;

        // Three raw channels onto blood Purity: meditation, AP, A69.
        // The meditation yield stays small so the divisor keeps room
        // under the anchor cap for the AP click that follows.
        if (!FocusWriters.pay(player, data, MeditationYield.parseFocus(
                "aspect:" + AspectCatalog.BLOOD_PURITY), 0.5D)) {
            throw new IllegalStateException("the meditation channel must pay");
        }
        stats(player).getResources().addPendingAttributePoints(4);
        if (PurityPurchase.buy(player, AspectCatalog.BLOOD_PURITY, 4) != 4) {
            throw new IllegalStateException("the AP channel must pay");
        }
        GameTestUtil.fillTrack(data, Track.PHYSICAL);
        if (!data.tryBreakthrough(player, Track.PHYSICAL)) {
            throw new IllegalStateException("the breakthrough must run");
        }
        double raw = CultivationAttributes.purityValue(player,
                AspectCatalog.BLOOD_PURITY);
        double total = data.focusGain(AspectCatalog.BLOOD_PURITY);
        expectNear(raw, 1.0D + total,
                "the raw divisor must be exactly 1 + the ledger sum");
        expectNear(AttributeWrites.gainAmount(player.getAttribute(
                        purityAttribute(AspectCatalog.BLOOD_PURITY)),
                        AspectCatalog.SOURCE), total,
                "the one modifier must carry the ledger sum");

        // The spirit factor multiplies ONCE, at the funnel only -
        // the divisor itself is the shared A79.4.6 formula
        // (1 + stat points x purity.discountScale).
        double points = total * CultivationConfig.purityStatAnchor()
                / CultivationAttributes.DIVISOR_SPAN;
        expectNear(CultivationAttributes.effectiveDivisor(player,
                        AspectCatalog.BLOOD_PURITY),
                (1.0D + points * CultivationConfig.purityDiscountScale())
                        * spirit,
                "the funnel must read 1 + points x discountScale, x spirit"
                        + " exactly once");

        // The purchasable row stays raw: the spirit factor never
        // inflates the AP contract or the displayed points.
        int expectedPoints = (int) Math.round(total
                * CultivationConfig.purityStatAnchor()
                / CultivationAttributes.DIVISOR_SPAN);
        if (CultivationAttributes.statValue(player,
                AspectCatalog.BLOOD_PURITY) != expectedPoints) {
            throw new IllegalStateException(
                    "the row points must stay raw (AP contract), expected "
                            + expectedPoints + ", got "
                            + CultivationAttributes.statValue(player,
                                    AspectCatalog.BLOOD_PURITY));
        }

        // The row's realm line keeps reading the own-track factor -
        // the spirit factor never leaks into a "Body Realm" line.
        expectNear(RealmGradeMultiplier.factor(Track.PHYSICAL, data),
                1.0D + perGrade * 9.0D,
                "the row line's realm factor must stay own-track only");
        helper.succeed();
    }

    /**
     * Canon A72's boundaries: the physical/energy scales themselves
     * are untouched (the own-track row-line reads and the speed seam
     * stay pre-A72), the spiritual factor reaches only the injected
     * total, and the shipped per-grade step keeps its default.
     */
    @GameTest(template = "empty")
    public static void physical_energy_scale_unchanged_by_spirit(
            GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
        StatsData dmz = stats(player);
        if (Math.abs(CultivationConfig.realmMultiplierPerGrade() - 0.005D)
                > 1.0E-12D) {
            throw new IllegalStateException(
                    "multiplierPerGrade must keep its 0.005 default, got "
                            + CultivationConfig.realmMultiplierPerGrade());
        }
        double speedBefore = dmz.getSpeed();
        double ownBefore = RealmGradeMultiplier.factorForStat("VIT", dmz);

        GameTestUtil.fillTrack(data, Track.SPIRITUAL);

        // The own-track reads (row lines, speed) never absorb the
        // spirit factor - speed is physical-only (flagged).
        expectNear(RealmGradeMultiplier.factorForStat("VIT", dmz), ownBefore,
                "the row-line factor must stay own-track only");
        expectNear(RealmGradeMultiplier.factorForSpeed(dmz), ownBefore,
                "the speed seam must stay physical-only (flagged)");
        expectNear(dmz.getSpeed(), speedBefore,
                "spiritual grades must not move speed");
        if (!(dmz.getTotalMultiplier("VIT")
                > RealmGradeMultiplier.factorForStat("VIT", dmz))) {
            throw new IllegalStateException(
                    "the spirit factor must reach the injected total");
        }
        if (!(RealmGradeMultiplier.totalFactorForStat("VIT", dmz)
                > RealmGradeMultiplier.factorForStat("VIT", dmz))) {
            throw new IllegalStateException(
                    "the spirit factor must reach the injected total");
        }
        helper.succeed();
    }

    /**
     * Canon A95: a meditation payout landing on ki/blood Purity must
     * state itself the way the other stats' meditation gains do -
     * {@code Cultivation: +X.XX}. The shape is DMZ's own bonus-loop
     * recipe (javap {@code StatsTexts.stat}: concat bootstrap #10 is
     * {@code "  <name>: <op><value>"}, GREEN, name through
     * {@code BonusNameFormatter.display} which answers our constant
     * unchanged, op our {@code "+"} since only {@code "*"} is rewritten
     * to {@code x}, figure the stock {@code %.0f} flat branch our
     * {@code StatsTextsDecimalsMixin} redirects into
     * {@code BonusValueFormat.flat}) - so this pins the name, the sign
     * and the precision against that emitter, and audits the sit popup
     * and end-of-sit summary for purity pays (they ride the same keys
     * and the same {@code %.2f} as every other focus, so the A33
     * format needs no change there).
     *
     * @param helper the test harness
     */
    @GameTest(template = "empty")
    public static void purity_gain_line_reads_cultivation(
            GameTestHelper helper) {
        // (a) The text: the same name constant, the same "+", the
        // stock whole-number look for an integral figure.
        String whole = AspectCatalog.gainLineText(2.0D);
        if (!("  " + AspectCatalog.BONUS_NAME + ": +2").equals(whole)) {
            throw new IllegalStateException("the gain line must read"
                    + " '  Cultivation: +2' for a whole figure, got '"
                    + whole + "'");
        }
        String fraction = AspectCatalog.gainLineText(0.345D);
        if (!("  " + AspectCatalog.BONUS_NAME + ": +0.345")
                .equals(fraction)) {
            throw new IllegalStateException("the gain line must read"
                    + " '  Cultivation: +0.345' at the default precision,"
                    + " got '" + fraction + "'");
        }

        // (b) The synced display-precision knob drives the fraction -
        // the other stats' line answers it the same way, so the two
        // never disagree on how many places a purity pay states.
        int wasDecimals = DisplayPrecision.decimals();
        DisplayPrecision.setDecimals(2);
        try {
            String two = AspectCatalog.gainLineText(0.25D);
            if (!("  " + AspectCatalog.BONUS_NAME + ": +0.25")
                    .equals(two)) {
                throw new IllegalStateException("at two decimals the"
                        + " gain line must read '  Cultivation: +0.25',"
                        + " got '" + two + "'");
            }
            DisplayPrecision.setDecimals(3);
            String three = AspectCatalog.gainLineText(0.25D);
            if (!("  " + AspectCatalog.BONUS_NAME + ": +0.250")
                    .equals(three)) {
                throw new IllegalStateException("at three decimals the"
                        + " gain line must read '  Cultivation: +0.250',"
                        + " got '" + three + "'");
            }
        } finally {
            DisplayPrecision.setDecimals(wasDecimals);
        }

        // (c) A meditation aspect pay on ki_purity feeds the line from
        // the focus ledger - the channel the ruling names.
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus(
                        "aspect:" + AspectCatalog.KI_PURITY), 10.0D)) {
            throw new IllegalStateException("the ki Purity aspect must"
                    + " take the payout");
        }
        double ledger = data.focusGain(AspectCatalog.KI_PURITY);
        if (ledger <= 0.0D) {
            throw new IllegalStateException("the pay must ledger for the"
                    + " gain line to state, got " + ledger);
        }
        String line = AspectCatalog.gainLineText(ledger);
        if (!line.startsWith("  " + AspectCatalog.BONUS_NAME + ": +")) {
            throw new IllegalStateException("a ki Purity meditation pay"
                    + " must read '  Cultivation: +...', got '" + line + "'");
        }

        // (d) The popup and summary audit: both ride the A33 shape and
        // a shipped focus label for each purity, so they already match
        // every other focus and need no change.
        String summary = MeditationGameTests.shippedLang(
                "message.dragonminez_cultivation.meditation.summary");
        if (!summary.contains("Reward: +%4$s %5$s")) {
            throw new IllegalStateException("the summary must keep the"
                    + " A33 reward format, got " + summary);
        }
        String popupGain = MeditationGameTests.shippedLang(
                "message.dragonminez_cultivation.meditation.gain");
        if (!popupGain.contains("Progress +%1$s")) {
            throw new IllegalStateException("the popup gain line must"
                    + " keep its shape, got " + popupGain);
        }
        for (String aspect : new String[]{AspectCatalog.KI_PURITY,
                AspectCatalog.BLOOD_PURITY}) {
            String label = MeditationGameTests.shippedLang(
                    FocusOptions.aspectLabelKey(aspect));
            if (label == null || label.isEmpty()) {
                throw new IllegalStateException("the popup/summary focus"
                        + " label must ship for " + aspect + " (key "
                        + FocusOptions.aspectLabelKey(aspect) + ")");
            }
        }
        helper.succeed();
    }

    /**
     * The measured spend over DMZ's quarter grid: every pool write
     * rounds to the nearest 0.25 ({@code Resources.roundToQuarter}
     * inside {@code clampToMax}, javap-verified), so a divided
     * cost's delta is the raw scaled value quantized through that
     * grid - the neutral spends pass untouched only because 7.5 and
     * 15.0 are already quarter-aligned.
     *
     * @param before the pool reading before the spend
     * @param rawScaled the cost the funnel computed, pre-grid
     * @return the delta the pool will actually show
     */
    private static double quarterSpent(double before, double rawScaled) {
        double after = Math.round(Math.max(0.0D, before - rawScaled) * 4.0D)
                / 4.0D;
        return before - after;
    }

    /**
     * Reflects one of the suite's double config knobs (the established
     * baseScale pattern).
     *
     * @param name the field name on {@link CultivationConfig}
     * @return the knob
     */
    private static ForgeConfigSpec.DoubleValue doubleKnob(String name) {
        try {
            java.lang.reflect.Field field =
                    CultivationConfig.class.getDeclaredField(name);
            field.setAccessible(true);
            return (ForgeConfigSpec.DoubleValue) field.get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                    "the " + name + " knob must stay reachable", e);
        }
    }

    /**
     * The mock player's DMZ stats (the bonus-bucket lookup's owner).
     *
     * @param player the test player
     * @return their stats
     */
    private static StatsData stats(Player player) {
        return player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
    }
}
//?}
