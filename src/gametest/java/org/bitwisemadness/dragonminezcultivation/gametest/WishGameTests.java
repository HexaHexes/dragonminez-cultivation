//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.quest.rewards.TPSReward;
import com.dragonminez.common.wish.Wish;
import com.dragonminez.common.wish.WishManager;
import com.dragonminez.common.wish.wishes.AttributesWish;
import com.dragonminez.common.wish.wishes.TPSWish;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritRoll;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritStamps;
import org.bitwisemadness.dragonminezcultivation.wish.DragonWishInjector;
import org.bitwisemadness.dragonminezcultivation.wish.DragonWishRealms;
import org.bitwisemadness.dragonminezcultivation.wish.RealmMaterialWish;
import org.bitwisemadness.dragonminezcultivation.wish.TpApConversion;
import java.util.Random;

/**
 * Quest and dragon-wish rewards: AP-only payouts, TP-to-AP
 * conversion, realm stamps and wish registration.
 *
 * <p>Keep the {@code expectedTests} count in
 * {@code build.forge.gradle} in sync with the total number of
 * {@code @GameTest} methods in this package, or the harness fails.
 * </p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WishGameTests {

    private WishGameTests() {
    }

    /**
     * Canon A31: an attribute reward (every quest's ATTRIBUTES entry and
     * every attributes wish) pays AP only - its share plus the TP half
     * converted by the derived function - and never moves training points.
     * The pin is A31.2's parity claim: on the receiver's own cost curve
     * the conversion returns the point count that half was designed to
     * buy, so a reward of N pays exactly N AP at every magnitude in the
     * observed quest distribution (10 / median 74 / 100 / 340), where the
     * old flat 1/16 ratio paid 15 / 363 / 612 / 4552 at the same base.
     */
    @GameTest(template = "empty")
    public static void quest_reward_pays_ap_not_tp(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
        double tpBefore = stats.getResources().getTrainingPointsExact();
        int pendingBefore = stats.getResources().getPendingAttributePoints();
        int cumulative = 0;
        int lastGain = 0;
        for (int amount : new int[] {10, 74, 100, 340}) {
            double tp = stats.estimateAttributeRewardTp(amount);
            if (tp <= 0.0D) {
                throw new IllegalStateException("the TP half must anchor the"
                        + " conversion at amount " + amount + ", got " + tp);
            }
            int designed = TpApConversion.attributeRewardAp(stats, amount);
            if (designed != amount) {
                throw new IllegalStateException("the derived function must pay"
                        + " the designed attribute value: amount " + amount
                        + " -> " + designed + " AP");
            }

            stats.grantAttributeReward(amount);

            int gain = stats.getResources().getPendingAttributePoints()
                    - pendingBefore - cumulative;
            if (gain != amount) {
                throw new IllegalStateException("expected " + amount + " AP from"
                        + " the conversion, got " + gain);
            }
            if (gain <= lastGain) {
                throw new IllegalStateException("a bigger reward must pay more"
                        + " AP: " + lastGain + " then " + gain);
            }
            cumulative += gain;
            lastGain = gain;
        }
        if (stats.getResources().getTrainingPointsExact() != tpBefore) {
            throw new IllegalStateException("quests must not pay TP: " + tpBefore
                    + " -> " + stats.getResources().getTrainingPointsExact());
        }
        helper.succeed();
    }

    /**
     * Canon A31: raw TPS-typed rewards and wishes convert through the
     * derived function - AP granted, training points untouched. The pins
     * are the function's key points on the reference curve (DMZ's shipped
     * stat cost: the first points floor at 16 TP, the discount reaches
     * 140 points, then 16 + 1.25 x stats): 16 TP -&gt; 1 AP (the
     * calibration anchor), 100 -&gt; 6, 1000 -&gt; 62, 5000 -&gt; 115 and
     * the legacy 81200 magnitude -&gt; 360. Strictly increasing across
     * them, never above the old flat 1/16 count (every stat point costs
     * at least 16 TP), and the reward line quotes the number the grant
     * actually pays.
     */
    @GameTest(template = "empty")
    public static void tps_reward_and_wish_convert_to_ap(GameTestHelper helper) {
        FakePlayer player = GameTestUtil.spiritPlayer(helper, "tp-ap-convert");
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
        double tpBefore = stats.getResources().getTrainingPointsExact();
        int pendingBefore = stats.getResources().getPendingAttributePoints();

        int[] magnitudes = {16, 100, 1000, 5000, 81200};
        int[] expected = {1, 6, 62, 115, 360};
        int previous = 0;
        for (int i = 0; i < magnitudes.length; i++) {
            int ap = TpApConversion.toAp(magnitudes[i]);
            if (ap != expected[i]) {
                throw new IllegalStateException(magnitudes[i] + " TP must convert"
                        + " to " + expected[i] + " AP on the reference curve,"
                        + " got " + ap);
            }
            if (ap <= previous) {
                throw new IllegalStateException("the conversion must be strictly"
                        + " increasing: " + previous + " then " + ap);
            }
            if (ap > magnitudes[i] / 16) {
                throw new IllegalStateException("the derived count can never"
                        + " exceed the old flat 1/16 ratio: " + ap + " AP from "
                        + magnitudes[i] + " TP");
            }
            previous = ap;
        }

        new TPSReward(100).giveReward(player);
        int rewardDelta = stats.getResources().getPendingAttributePoints()
                - pendingBefore;
        if (rewardDelta != 6) {
            throw new IllegalStateException("a 100 TP reward must convert to"
                    + " 6 AP, got " + rewardDelta);
        }

        // The quest line previews the very number the grant pays.
        Component description = new TPSReward(100).getDescription();
        if (!(description.getContents() instanceof TranslatableContents line)
                || !"dragonminez_cultivation.reward.tps_ap".equals(line.getKey())
                || line.getArgs().length == 0
                || !(line.getArgs()[0] instanceof Number)
                || ((Number) line.getArgs()[0]).intValue() != rewardDelta) {
            throw new IllegalStateException("the reward line must quote the"
                    + " converted AP the grant pays (" + rewardDelta + "), got "
                    + description);
        }

        new TPSWish("wish.test.tps", "wish.test.tps.desc", 5000).grant(player);
        int wishDelta = stats.getResources().getPendingAttributePoints()
                - pendingBefore - rewardDelta;
        if (wishDelta != 115) {
            throw new IllegalStateException("a 5000 TP wish must convert to"
                    + " 115 AP, got " + wishDelta);
        }
        if (stats.getResources().getTrainingPointsExact() != tpBefore) {
            throw new IllegalStateException("TP conversions must never pay training points");
        }
        helper.succeed();
    }

    /**
     * Canon A31.3: the realm bands ship as canon (Shenron 1-5, Porunga
     * and Porunga Daima 6-9), invalid pairs clamp instead of crashing,
     * and every stamped wish stack lands inside its dragon's band.
     */
    @GameTest(template = "empty")
    public static void wish_material_stamps_stay_in_realms(GameTestHelper helper) {
        assertBand(DragonWishRealms.forDragon("shenron"), 1, 5, "shenron");
        assertBand(DragonWishRealms.forDragon("porunga"), 6, 9, "porunga");
        assertBand(DragonWishRealms.forDragon("porunga_daima"), 6, 9, "porunga_daima");

        DragonWishRealms.RealmRange wide = DragonWishRealms.clamped(0, 99);
        if (wide.min() != 1 || wide.max() != 12) {
            throw new IllegalStateException("an out-of-ladder pair must clamp to 1..12,"
                    + " got " + wide);
        }
        DragonWishRealms.RealmRange reversed = DragonWishRealms.clamped(9, 3);
        if (reversed.min() != 9 || reversed.max() != 9) {
            throw new IllegalStateException("a reversed pair must collapse to its min,"
                    + " got " + reversed);
        }

        Random random = new Random(42L);
        for (String dragon : DragonWishInjector.DRAGONS) {
            DragonWishRealms.RealmRange band = DragonWishRealms.forDragon(dragon);
            for (RealmMaterialWish.Kind kind : RealmMaterialWish.Kind.values()) {
                for (int i = 0; i < 64; i++) {
                    assertWishStamp(RealmMaterialWish.stampedStack(dragon, kind, random),
                            band, kind, dragon);
                }
            }
        }
        helper.succeed();
    }

    /**
     * Canon A31.3 seam: both load paths funnel through the injector, so
     * every dragon list carries exactly one herb and one core wish - a
     * second load must not duplicate them.
     */
    @GameTest(template = "empty")
    public static void material_wishes_register_on_every_dragon(GameTestHelper helper) {
        WishManager.loadWishes(helper.getLevel().getServer());
        for (String dragon : DragonWishInjector.DRAGONS) {
            int[] counts = materialWishCounts(dragon);
            if (counts[0] != 1 || counts[1] != 1) {
                throw new IllegalStateException(dragon + " must carry exactly one material"
                        + " wish of each kind, got herbs=" + counts[0]
                        + " cores=" + counts[1]);
            }
        }

        WishManager.loadWishes(helper.getLevel().getServer());
        for (String dragon : DragonWishInjector.DRAGONS) {
            int[] counts = materialWishCounts(dragon);
            if (counts[0] != 1 || counts[1] != 1) {
                throw new IllegalStateException("a reload must not duplicate " + dragon
                        + "'s material wishes, got herbs=" + counts[0]
                        + " cores=" + counts[1]);
            }
        }

        // Canon A31.1: DMZ's TP-naming wish keys read back as our AP keys
        // (the rewrite runs on freshly built wishes too, not just loaded ones).
        AttributesWish powerBoost = new AttributesWish(
                "wish.shenron.attributes.name", "wish.shenron.attributes.desc", 100);
        if (!"wish.dragonminez_cultivation.power_boost_shenron.desc"
                .equals(powerBoost.getDescription())) {
            throw new IllegalStateException("the Power Boost description must rewrite"
                    + " to AP text, got " + powerBoost.getDescription());
        }
        TPSWish trainingPoints = new TPSWish(
                "wish.shenron.tps.name", "wish.shenron.tps.desc", 5000);
        if (!"wish.dragonminez_cultivation.training_points.name"
                .equals(trainingPoints.getName())
                || !"wish.dragonminez_cultivation.training_points_shenron.desc"
                        .equals(trainingPoints.getDescription())) {
            throw new IllegalStateException("the Training Points wish must read as AP,"
                    + " got name=" + trainingPoints.getName()
                    + " desc=" + trainingPoints.getDescription());
        }
        helper.succeed();
    }

    /**
     * @param band the band a dragon ships
     * @param min the canon default lower bound
     * @param max the canon default upper bound
     * @param dragon the dragon the defaults name
     */
    private static void assertBand(DragonWishRealms.RealmRange band,
                                   int min, int max, String dragon) {
        if (band.min() != min || band.max() != max) {
            throw new IllegalStateException(dragon + " must default to realms "
                    + min + "-" + max + ", got " + band);
        }
    }

    /**
     * @param stack one stamped wish stack
     * @param band the granting dragon's band
     * @param kind what the wish grants
     * @param dragon the granting dragon
     */
    private static void assertWishStamp(ItemStack stack, DragonWishRealms.RealmRange band,
                                        RealmMaterialWish.Kind kind, String dragon) {
        CompoundTag tag = stack.getTag();
        if (tag == null || stack.getCount() != 16) {
            throw new IllegalStateException(dragon + " " + kind + " wish must hand a stamped"
                    + " 16-stack, got " + stack);
        }
        if (tag.getInt(SpiritStamps.REALM_STAGE) < band.min()
                || tag.getInt(SpiritStamps.REALM_STAGE) > band.max()) {
            throw new IllegalStateException(dragon + " " + kind + " realm must"
                    + " sit inside " + band + ", got " + tag);
        }
        // A97.3: the old grade-9 wish stamp is retired - realm only,
        // absent rather than 0.
        if (tag.contains(SpiritStamps.GRADE)) {
            throw new IllegalStateException("wish stacks must carry no grade"
                    + " key (A97.3), got " + tag);
        }
        if (!SpiritRoll.BLOODLINE_CLASSES.contains(tag.getString(SpiritStamps.BLOODLINE_CLASS))) {
            throw new IllegalStateException("wish stacks must roll a bloodline class,"
                    + " got " + tag);
        }
        String species = tag.getString(SpiritStamps.SOURCE_SPECIES);
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        boolean spiritHerb = itemId.getPath().startsWith("spirit_");
        if (kind == RealmMaterialWish.Kind.HERB ? species.isEmpty() || !spiritHerb
                : !species.isEmpty() || !itemId.getPath().equals("beast_core")) {
            throw new IllegalStateException(dragon + " " + kind + " wish must stamp its own"
                    + " carrier, got " + itemId + " " + tag);
        }
    }

    /**
     * @param dragon the dragon whose list is counted
     * @return {herb wishes, core wishes} present in that dragon's list
     */
    private static int[] materialWishCounts(String dragon) {
        List<Wish> wishes = WishManager.getAllWishes().get(dragon);
        if (wishes == null) {
            throw new IllegalStateException(dragon + " must have a wish list");
        }
        int herbs = 0;
        int cores = 0;
        for (Wish wish : wishes) {
            if (DragonWishInjector.HERB_NAME_KEY.equals(wish.getName())) {
                herbs++;
            }
            if (DragonWishInjector.CORE_NAME_KEY.equals(wish.getName())) {
                cores++;
            }
            if (wish instanceof RealmMaterialWish material
                    && !dragon.equals(material.dragonId())) {
                throw new IllegalStateException("material wishes must carry their dragon,"
                        + " got " + material.dragonId() + " under " + dragon);
            }
        }
        return new int[] {herbs, cores};
    }
}
//?}
