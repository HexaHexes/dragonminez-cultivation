//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.pills.PillBoosts;
import org.bitwisemadness.dragonminezcultivation.registry.Effects;
import org.bitwisemadness.dragonminezcultivation.registry.Items;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritEligibility;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritRoll;
import org.bitwisemadness.dragonminezcultivation.worldgen.SpiritHerbFeature;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritStamps;

/**
 * Spirit herbs: eat buffs (realm units, A97.3), the realm cap and the
 * eligible-species worldgen list.
 *
 * <p>Keep the {@code expectedTests} count in
 * {@code build.forge.gradle} in sync with the total number of
 * {@code @GameTest} methods in this package, or the harness fails.
 * </p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HerbGameTests {

    private HerbGameTests() {
    }

    /**
     * Issue #2's low band (realms under the threshold - A97.3's realm
     * retarget): the finished
     * eat applies Herb Surge for exactly the realm-derived
     * duration and amplifier, and pays no permanent gain at all.
     */
    @GameTest(template = "empty")
    public static void herb_eating_low_grade_buffs(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
        int realm = 2;
        ItemStack herb = herbStack("aura_lily", realm);
        herb.getItem().finishUsingItem(herb, helper.getLevel(), player);
        MobEffectInstance effect = player.getEffect(Effects.HERB_SURGE.get());
        helper.assertTrue(effect != null,
                "a realm-2 herb must apply the Herb Surge buff");
        // A97.3: every knob reads REALM units now - the old per-grade
        // duration term moved onto the realm axis (defaults unchanged).
        double seconds = (CultivationConfig.herbTempBaseSeconds()
                + CultivationConfig.herbTempSecondsPerRealm() * (realm - 1))
                * (1.0D + CultivationConfig.herbTempRealmStep() * (realm - 1));
        int expectedTicks = Mth.clamp((int) Math.round(seconds * 20.0D), 1,
                Integer.MAX_VALUE);
        helper.assertTrue(effect.getDuration() == expectedTicks,
                "the buff must last exactly " + expectedTicks + " ticks, got "
                        + effect.getDuration());
        // Both amplifier keys scale realm steps now (the old per-grade
        // term retargeted, key name kept - FLAG).
        int expectedAmplifier = Mth.clamp((int) Math.floor(
                (realm - 1) * (CultivationConfig.herbTempAmplifierPerGrade()
                        + CultivationConfig.herbTempAmplifierPerRealm())),
                0, CultivationConfig.herbTempAmplifierCap());
        helper.assertTrue(effect.getAmplifier() == expectedAmplifier,
                "the buff must sit at amplifier " + expectedAmplifier + ", got "
                        + effect.getAmplifier());
        helper.assertTrue(data.herbGrants() == 0
                        && data.herbGrantTotal() == 0.0D,
                "the low band must pay no permanent gain");
        helper.succeed();
    }

    /**
     * Issue #2's high band (A97.3 realm units): a threshold-realm herb
     * pays its species'
     * aspect once, clearly smaller than the same herb's pill dose pays
     * over a full-duration sit, shrinking with every grant and stopping
     * dead at the lifetime cap; the temporary buff never fires here.
     */
    @GameTest(template = "empty")
    public static void herb_eating_high_grade_pays_under_cap(
            GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
        String aspect = "str";
        int realm = 9;
        ItemStack first = herbStack("oozaru_root", realm);
        double before = data.focusGain(aspect);
        first.getItem().finishUsingItem(first, helper.getLevel(), player);
        double firstGain = data.focusGain(aspect) - before;
        helper.assertTrue(firstGain > 0.0D,
                "a realm-9 herb must pay the species' aspect");
        helper.assertTrue(player.getEffect(Effects.HERB_SURGE.get()) == null,
                "the high band must not fire the temporary buff");
        double granted = CultivationConfig.herbPermanentBaseGain()
                * (1.0D + CultivationConfig.herbPermanentRealmStep()
                        * (realm - CultivationConfig.herbHighRealmThreshold()));
        helper.assertTrue(firstGain <= granted + 1.0E-9D,
                "one herb may grant at most " + granted + " points, got "
                        + firstGain);

        // The same herb refined: a pill stamped with its grade and realm
        // pays the matching path's yield across the whole dose.
        ItemStack pill = GameTestUtil.stampedInt(Items.PILL.get(),
                PillBoosts.TAG_PILL_REALM, realm);
        pill.getOrCreateTag().putInt(PillBoosts.TAG_GRADE, realm);
        PillBoosts.Dose dose = PillBoosts.dose(pill);
        double sitCycles = dose.durationTicks() / 100.0D;
        double pillExtra = (dose.multiplier() - 1.0D)
                * CultivationConfig.focusAspectYield(aspect) * sitCycles;
        helper.assertTrue(pillExtra > 0.0D && firstGain * 4.0D < pillExtra,
                "one raw herb must stay well under its pill's extra yield (ate "
                        + firstGain + ", the pill pays " + pillExtra + ")");

        // Diminishing returns: the second herb grants less than the first.
        double afterFirst = data.focusGain(aspect);
        ItemStack second = herbStack("oozaru_root", realm);
        second.getItem().finishUsingItem(second, helper.getLevel(), player);
        double secondGain = data.focusGain(aspect) - afterFirst;
        helper.assertTrue(secondGain > 0.0D && secondGain < firstGain,
                "the second grant must shrink (got " + secondGain + " vs "
                        + firstGain + ")");

        // The lifetime cap: herbs keep landing until the granted ledger
        // fills, then further herbs change nothing at all.
        double cap = CultivationConfig.herbPermanentTotalCap();
        int guard = 0;
        while (data.herbGrantTotal() < cap - 1.0E-9D && guard < 200) {
            ItemStack herb = herbStack("oozaru_root", realm);
            herb.getItem().finishUsingItem(herb, helper.getLevel(), player);
            guard++;
        }
        helper.assertTrue(Math.abs(data.herbGrantTotal() - cap) < 1.0E-6D,
                "the grants must fill exactly the lifetime cap, got "
                        + data.herbGrantTotal());
        helper.assertTrue(data.focusGain(aspect) <= cap + 1.0E-9D,
                "the landed gain must sit under the cap, got "
                        + data.focusGain(aspect));
        double lockedTotal = data.herbGrantTotal();
        int lockedCount = data.herbGrants();
        double lockedFocus = data.focusGain(aspect);
        ItemStack over = herbStack("oozaru_root", realm);
        over.getItem().finishUsingItem(over, helper.getLevel(), player);
        helper.assertTrue(data.herbGrantTotal() == lockedTotal
                        && data.herbGrants() == lockedCount
                        && data.focusGain(aspect) == lockedFocus,
                "an eat past the cap must change nothing");
        helper.succeed();
    }

    /**
     * Issue #2's A51 flag: the datapack list drives the wild
     * scatter's pick list - a valid file replaces it, unknown and
     * seed ids log and skip, a malformed file and foreign namespaces
     * leave the standing list alone, and the code default is every
     * crop species.
     */
    @GameTest(template = "empty")
    public static void spirit_eligible_species_drives_worldgen(
            GameTestHelper helper) {
        try {
            helper.assertTrue(SpiritEligibility.INSTANCE.eligible()
                            .equals(SpiritSpecies.crops()),
                    "without a readable file every crop species is eligible");
            SpiritEligibility.INSTANCE.apply(Map.of(eligibleSpeciesId(),
                    speciesFile("aura_lily")));
            List<SpiritSpecies.Entry> wild = SpiritHerbFeature.wildSpecies();
            helper.assertTrue(wild.size() == 1
                            && wild.get(0).id().equals("aura_lily"),
                    "a datapack list must replace the scatter's pick list, got "
                            + wild);
            SpiritEligibility.INSTANCE.apply(Map.of(eligibleSpeciesId(),
                    speciesFile("zenkai_lotus", "not_a_species",
                            "senzu_bean_seeds_blue")));
            wild = SpiritHerbFeature.wildSpecies();
            helper.assertTrue(wild.size() == 1
                            && wild.get(0).id().equals("zenkai_lotus"),
                    "unknown and seed ids must log and skip, got " + wild);
            SpiritEligibility.INSTANCE.apply(Map.of(eligibleSpeciesId(),
                    malformedSpeciesFile()));
            wild = SpiritEligibility.INSTANCE.eligible();
            helper.assertTrue(wild.size() == 1
                            && wild.get(0).id().equals("zenkai_lotus"),
                    "a malformed file must be skipped whole, got " + wild);
            SpiritEligibility.INSTANCE.apply(Map.of(
                    new ResourceLocation("minecraft",
                            SpiritEligibility.FILE_PATH),
                    speciesFile("aura_lily")));
            wild = SpiritEligibility.INSTANCE.eligible();
            helper.assertTrue(wild.size() == 1
                            && wild.get(0).id().equals("zenkai_lotus"),
                    "foreign namespaces must be ignored, got " + wild);
            SpiritEligibility.INSTANCE.apply(Map.of(eligibleSpeciesId(),
                    speciesFile()));
            helper.assertTrue(SpiritHerbFeature.wildSpecies().isEmpty(),
                    "an empty list must leave the scatter nothing to pick");
        } finally {
            SpiritEligibility.INSTANCE.clear();
        }
        helper.succeed();
    }

    /**
     * One stamped spirit herb stack, carrying the realm the eat path
     * reads (A97: no grade stamp - absent, never 0).
     *
     * @param speciesId the herb species
     * @param realm the stamped realm stage (1-9)
     * @return the one-count stack
     */
    private static ItemStack herbStack(String speciesId, int realm) {
        Item item = Items.spiritItem(speciesId).orElseThrow(
                () -> new IllegalStateException(
                        "unknown herb species " + speciesId));
        ItemStack stack = new ItemStack(item);
        stack.setTag(SpiritStamps.withSpecies(
                SpiritRoll.roll(realm, "mortal"), speciesId));
        stack.getOrCreateTag().putInt(SpiritStamps.REALM_STAGE, realm);
        return stack;
    }

    /**
     * @param ids the species ids to list
     * @return a well-formed eligible-species file
     */
    private static JsonObject speciesFile(String... ids) {
        JsonObject file = new JsonObject();
        JsonArray species = new JsonArray();
        for (String id : ids) {
            species.add(id);
        }
        file.add("species", species);
        return file;
    }

    /**
     * @return the file shape the manager must reject outright
     */
    private static JsonObject malformedSpeciesFile() {
        JsonObject file = new JsonObject();
        file.addProperty("species", "zenkai_lotus");
        return file;
    }

    /**
     * @return the canonical eligible-species file id
     */
    private static ResourceLocation eligibleSpeciesId() {
        return new ResourceLocation(DragonMineZCultivation.MOD_ID,
                SpiritEligibility.FILE_PATH);
    }
}
//?}
