//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.util.gson.GsonUtils;
import com.dragonminez.common.util.gson.WishTypeAdapterFactory;
import com.dragonminez.common.wish.Wish;
import com.dragonminez.common.wish.WishManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import java.util.Map;
import com.google.gson.reflect.TypeToken;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.attribute.CultivationAttributes;
import org.bitwisemadness.dragonminezcultivation.attribute.PurityPurchase;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.focus.AspectCatalog;
import org.bitwisemadness.dragonminezcultivation.focus.FocusReconcile;
import org.bitwisemadness.dragonminezcultivation.focus.FocusWriters;
import org.bitwisemadness.dragonminezcultivation.growth.AttributeWrites;
import org.bitwisemadness.dragonminezcultivation.meditation.MeditationYield;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.wish.DragonWishInjector;
import org.bitwisemadness.dragonminezcultivation.wish.ResetCultivationWish;
import static org.bitwisemadness.dragonminezcultivation.gametest.GameTestUtil.expectNear;
import static org.bitwisemadness.dragonminezcultivation.gametest.GameTestUtil.purityAttribute;

/**
 * Canon A80: DMZ's stat-reset surfaces cover KPR/BPR, and the new
 * cultivation reset (command + wish) wipes the paths at the flagged
 * scope.
 *
 * <p>Keep the {@code expectedTests} count in
 * {@code build.forge.gradle} in sync with the total number of
 * {@code @GameTest} methods in this package, or the harness fails.
 * </p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ResetGameTests {

    private ResetGameTests() {
    }

    /**
     * Canon A80 part 1, the wipe surfaces: DMZ's
     * {@code resetPlayerProgress} (the {@code /dmzstats reset}
     * command and Dende's "Reset Stats" dialogue both land here)
     * takes both purity stats down with the six - neutral divisor,
     * no ledger entry, no SOURCE modifier, no AP record - the keep
     * percentage scales them like DMZ scales its own stats, and the
     * paths stay byte-identical (canon A88.2: an AP purchase
     * trickles nothing, so a stat reset never moves a path).
     */
    @GameTest(template = "empty")
    public static void dmz_stat_reset_covers_kpr_bpr(GameTestHelper helper) {
        FakePlayer player = GameTestUtil.spiritPlayer(helper, "reset-wiper");
        StatsData stats = stats(player);
        CultivationData data = cultivation(player);

        stats.getResources().addPendingAttributePoints(17);
        if (PurityPurchase.buy(player, AspectCatalog.KI_PURITY, 10) != 10
                || PurityPurchase.buy(player, AspectCatalog.BLOOD_PURITY, 7) != 7) {
            throw new IllegalStateException(
                    "the test must buy both purity stats first");
        }
        // A88.2 exclusion pin (the same one A79's branch ships): an
        // AP purchase grows the stat but trickles 0 meridians, so
        // both paths are byte-identical after the buys.
        expectNear(data.layerProgress(Track.ENERGY), 0.0D,
                "an AP purchase must not move the energy path (A88.2)");
        expectNear(data.layerProgress(Track.PHYSICAL), 0.0D,
                "an AP purchase must not move the physical path (A88.2)");

        // A cultivation-funded payout on top: wiped all the same,
        // never refunded anywhere. Focus yields still trickle (A88.2
        // keeps them in), so the physical path banks that one yield.
        if (!FocusWriters.pay(player, data, MeditationYield.parseFocus(
                "aspect:" + AspectCatalog.BLOOD_PURITY), 0.5D)) {
            throw new IllegalStateException(
                    "the blood Purity aspect must take a payout");
        }
        if (CultivationAttributes.statValue(player, AspectCatalog.BLOOD_PURITY)
                <= 7) {
            throw new IllegalStateException(
                    "the payout must have landed beyond the bought points");
        }
        double physicalAfterPayout = data.layerProgress(Track.PHYSICAL);
        if (physicalAfterPayout <= 0.0D) {
            throw new IllegalStateException(
                    "a focus payout must still trickle into its path");
        }

        stats.resetPlayerProgress(player, null, false, false);

        for (String aspect : new String[]{AspectCatalog.KI_PURITY,
                AspectCatalog.BLOOD_PURITY}) {
            if (CultivationAttributes.purityValue(player, aspect) != 1.0D
                    || CultivationAttributes.statValue(player, aspect) != 0
                    || data.focusGain(aspect) != 0.0D
                    || data.purityApSpent(aspect) != 0
                    || AttributeWrites.gainAmount(
                            player.getAttribute(purityAttribute(aspect)),
                            AspectCatalog.SOURCE) != 0.0D) {
                throw new IllegalStateException(
                        aspect + " must be wiped with the six stats, got divisor "
                                + CultivationAttributes.purityValue(player, aspect)
                                + " ledger " + data.focusGain(aspect)
                                + " record " + data.purityApSpent(aspect));
            }
        }
        if (stats.getResources().getPendingAttributePoints() != 0) {
            throw new IllegalStateException(
                    "a full reset must zero pending AP like DMZ's stats");
        }
        // A stat reset never moves a path: the purchases trickled
        // nothing (A88.2) and the focus payout's meridians belong to
        // the path, so they survive the wipe by design.
        expectNear(data.layerProgress(Track.ENERGY), 0.0D,
                "the energy path must stay untouched by a stat reset");
        expectNear(data.layerProgress(Track.PHYSICAL), physicalAfterPayout,
                "the focus payout's trickle must survive a stat reset");

        // keepPercentage scales the purities like the six: 10 bought
        // points kept at 50% read 5 and the record halves.
        stats.getResources().addPendingAttributePoints(10);
        if (PurityPurchase.buy(player, AspectCatalog.KI_PURITY, 10) != 10) {
            throw new IllegalStateException("the second buy must land");
        }
        expectNear(data.layerProgress(Track.ENERGY), 0.0D,
                "the second AP purchase must not move the energy path"
                        + " (A88.2)");
        stats.resetPlayerProgress(player, 50, false, false);
        if (CultivationAttributes.statValue(player, AspectCatalog.KI_PURITY) != 5
                || data.purityApSpent(AspectCatalog.KI_PURITY) != 5) {
            throw new IllegalStateException(
                    "keepPercentage 50 must keep half the KPR, got "
                            + CultivationAttributes.statValue(player,
                                    AspectCatalog.KI_PURITY)
                            + " points and record "
                            + data.purityApSpent(AspectCatalog.KI_PURITY));
        }
        expectNear(CultivationAttributes.purityValue(player,
                AspectCatalog.KI_PURITY), 1.0D + 5.0D
                * CultivationAttributes.DIVISOR_SPAN
                / CultivationConfig.purityStatAnchor(),
                "the kept half's divisor");
        expectNear(data.focusGain(AspectCatalog.KI_PURITY),
                CultivationAttributes.purityValue(player,
                        AspectCatalog.KI_PURITY) - 1.0D,
                "the ledger must mirror the kept modifier");
        expectNear(data.layerProgress(Track.ENERGY), 0.0D,
                "the keep-slice reset must not touch the energy path"
                        + " either (A88.2)");
        helper.succeed();
    }

    /**
     * Canon A80 part 1, the relocate surfaces: DMZ's
     * {@code relocateStats} (the {@code /dmzstats relocate} command
     * and the {@code relocatestats} wish both land here) refunds the
     * AP the purities were actually bought with, never the
     * cultivation-funded points on top, and wipes both stats back to
     * neutral - then a second relocate finds nothing left to move.
     */
    @GameTest(template = "empty")
    public static void dmz_stat_relocate_refunds_purity_ap(
            GameTestHelper helper) {
        FakePlayer player = GameTestUtil.spiritPlayer(helper, "reset-relocator");
        StatsData stats = stats(player);
        CultivationData data = cultivation(player);

        stats.getStats().setStrength(500);
        stats.getResources().addPendingAttributePoints(17);
        if (PurityPurchase.buy(player, AspectCatalog.KI_PURITY, 10) != 10
                || PurityPurchase.buy(player, AspectCatalog.BLOOD_PURITY, 7) != 7) {
            throw new IllegalStateException(
                    "the test must buy both purity stats first");
        }
        if (!FocusWriters.pay(player, data, MeditationYield.parseFocus(
                "aspect:" + AspectCatalog.KI_PURITY), 0.5D)) {
            throw new IllegalStateException(
                    "the ki Purity aspect must take a payout");
        }
        if (CultivationAttributes.statValue(player, AspectCatalog.KI_PURITY)
                <= 10) {
            throw new IllegalStateException(
                    "the payout must have landed beyond the bought points");
        }

        int gained = stats.relocateStats(player);
        if (gained <= 0) {
            throw new IllegalStateException(
                    "the six-stat half of the relocate must gain AP too");
        }
        for (String aspect : new String[]{AspectCatalog.KI_PURITY,
                AspectCatalog.BLOOD_PURITY}) {
            if (CultivationAttributes.purityValue(player, aspect) != 1.0D
                    || data.focusGain(aspect) != 0.0D
                    || data.purityApSpent(aspect) != 0) {
                throw new IllegalStateException(
                        aspect + " must relocate with the six stats, got divisor "
                                + CultivationAttributes.purityValue(player, aspect)
                                + " ledger " + data.focusGain(aspect));
            }
        }
        if (stats.getResources().getPendingAttributePoints()
                != 17 + gained) {
            throw new IllegalStateException(
                    "the relocate must refund exactly the 17 AP the purities"
                            + " cost plus DMZ's own " + gained + ", got "
                            + stats.getResources().getPendingAttributePoints());
        }

        // Nothing left to move: a second relocate gains nothing and
        // refunds nothing.
        int pendingAfterFirst = stats.getResources().getPendingAttributePoints();
        if (stats.relocateStats(player) != 0
                || stats.getResources().getPendingAttributePoints()
                        != pendingAfterFirst) {
            throw new IllegalStateException(
                    "a second relocate must find nothing left to refund");
        }
        helper.succeed();
    }

    /**
     * Canon A80 part 2, the command's scope: one path resets alone,
     * {@code all} takes the other two, and everything outside the
     * flagged paths-only scope - purity points, their ledger, the
     * spent AP pool and DMZ's stats - stays exactly as it was.
     */
    @GameTest(template = "empty")
    public static void cultivation_reset_command_scope(
            GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CommandDispatcher<CommandSourceStack> dispatcher =
                level.getServer().getCommands().getDispatcher();
        FakePlayer target = GameTestUtil.spiritPlayer(helper, "cult-reset");
        CommandSourceStack source = opSource(target, helper);
        CultivationData data = cultivation(target);
        StatsData stats = stats(target);

        data.setTier(Track.PHYSICAL, 2);
        data.setLayerProgress(Track.PHYSICAL, 100.0D);
        data.setTier(Track.ENERGY, 4);
        data.setLayerProgress(Track.ENERGY, 50.0D);
        data.setTier(Track.SPIRITUAL, 1);
        data.setLayerProgress(Track.SPIRITUAL, 10.0D);
        stats.getResources().addPendingAttributePoints(6);
        if (PurityPurchase.buy(target, AspectCatalog.KI_PURITY, 6) != 6) {
            throw new IllegalStateException("the purity buy must land");
        }
        double strengthBefore = stats.getStats().getStrength();
        double ledgerBefore = data.focusGain(AspectCatalog.KI_PURITY);

        runCommand(dispatcher, source, "cultivation reset energy");
        if (data.tier(Track.ENERGY) != 0
                || data.layerProgress(Track.ENERGY) != 0.0D) {
            throw new IllegalStateException(
                    "reset energy must zero the energy path, got tier "
                            + data.tier(Track.ENERGY) + " progress "
                            + data.layerProgress(Track.ENERGY));
        }
        if (data.tier(Track.PHYSICAL) != 2
                || data.layerProgress(Track.PHYSICAL) != 100.0D
                || data.tier(Track.SPIRITUAL) != 1
                || data.layerProgress(Track.SPIRITUAL) != 10.0D) {
            throw new IllegalStateException(
                    "a per-path reset must leave the other paths alone");
        }
        if (CultivationAttributes.statValue(target, AspectCatalog.KI_PURITY) != 6
                || data.focusGain(AspectCatalog.KI_PURITY) != ledgerBefore
                || stats.getStats().getStrength() != strengthBefore) {
            throw new IllegalStateException(
                    "the paths-only scope must keep purity, ledger and stats");
        }

        runCommand(dispatcher, source, "cultivation reset all");
        for (Track track : Track.values()) {
            if (data.tier(track) != 0 || data.layerProgress(track) != 0.0D) {
                throw new IllegalStateException(
                        "reset all must zero every path, got " + track + " tier "
                                + data.tier(track) + " progress "
                                + data.layerProgress(track));
            }
        }
        if (CultivationAttributes.statValue(target, AspectCatalog.KI_PURITY) != 6
                || data.focusGain(AspectCatalog.KI_PURITY) != ledgerBefore
                || stats.getStats().getStrength() != strengthBefore) {
            throw new IllegalStateException(
                    "reset all must still keep purity, ledger and stats");
        }
        helper.succeed();
    }

    /**
     * Canon A80 part 2, the wish: it registers on every dragon
     * exactly once through the A31.3 injector, its wire type
     * resolves through the serializer seam (the mixin pin), the
     * whole wish map round-trips the way the sync sends it, and a
     * grant wipes all three paths while leaving purity alone.
     */
    @GameTest(template = "empty")
    public static void cultivation_reset_wish_registers_and_grants(
            GameTestHelper helper) {
        WishManager.loadWishes(helper.getLevel().getServer());
        WishManager.loadWishes(helper.getLevel().getServer());
        for (String dragon : DragonWishInjector.DRAGONS) {
            if (resetWishCount(dragon) != 1) {
                throw new IllegalStateException(
                        dragon + " must carry exactly one reset wish after two"
                                + " loads, got " + resetWishCount(dragon));
            }
        }

        if (WishTypeAdapterFactory.classForType(
                ResetCultivationWish.WISH_TYPE) != ResetCultivationWish.class) {
            throw new IllegalStateException(
                    "the serializer must resolve the reset wish type (mixin)");
        }
        String json = GsonUtils.NETWORK.toJson(WishManager.getAllWishes());
        Map<String, List<Wish>> roundTrip = GsonUtils.NETWORK.fromJson(json,
                new TypeToken<Map<String, List<Wish>>>() { }.getType());
        if (roundTrip == null) {
            throw new IllegalStateException(
                    "the wish map must survive the sync round-trip");
        }
        for (String dragon : DragonWishInjector.DRAGONS) {
            List<Wish> wishes = roundTrip.get(dragon);
            if (wishes == null || wishes.stream().noneMatch(
                    wish -> ResetCultivationWish.WISH_TYPE.equals(
                            wish.getType()))) {
                throw new IllegalStateException(
                        dragon + "'s synced list must carry the reset wish");
            }
        }

        FakePlayer player = GameTestUtil.spiritPlayer(helper, "reset-wisher");
        CultivationData data = cultivation(player);
        data.setTier(Track.PHYSICAL, 3);
        data.setLayerProgress(Track.PHYSICAL, 40.0D);
        data.setTier(Track.ENERGY, 5);
        data.setLayerProgress(Track.ENERGY, 60.0D);
        data.setTier(Track.SPIRITUAL, 2);
        data.setLayerProgress(Track.SPIRITUAL, 20.0D);
        StatsData stats = stats(player);
        stats.getResources().addPendingAttributePoints(4);
        if (PurityPurchase.buy(player, AspectCatalog.BLOOD_PURITY, 4) != 4) {
            throw new IllegalStateException("the purity buy must land");
        }

        new ResetCultivationWish(DragonWishInjector.RESET_NAME_KEY,
                DragonWishInjector.RESET_DESC_KEY).grant(player);
        for (Track track : Track.values()) {
            if (data.tier(track) != 0 || data.layerProgress(track) != 0.0D) {
                throw new IllegalStateException(
                        "the wish must wipe every path, got " + track);
            }
        }
        if (CultivationAttributes.statValue(player, AspectCatalog.BLOOD_PURITY)
                != 4) {
            throw new IllegalStateException(
                    "the wish's paths-only scope must keep the purity points");
        }
        helper.succeed();
    }

    /**
     * Canon A80 part 2, the command's surface: the reset suggests
     * the three paths plus {@code all}, its trailing selector
     * suggests the vanilla player selectors, the permission-2 root
     * refuses a level-0 source at parse time, and an unknown path
     * fails through the failure channel instead of running.
     */
    @GameTest(template = "empty")
    public static void reset_command_suggestions_and_permission(
            GameTestHelper helper) {
        CommandDispatcher<CommandSourceStack> dispatcher =
                helper.getLevel().getServer().getCommands().getDispatcher();
        FakePlayer player = GameTestUtil.spiritPlayer(helper, "reset-perm");
        CommandSourceStack op = opSource(player, helper);
        CommandSourceStack stranger = permissionSource(player, helper, 0);

        expectSuggestions(suggestions(dispatcher, op, "cultivation reset "),
                "cultivation reset", "physical", "energy", "spiritual", "all");
        expectSuggestions(suggestions(dispatcher, op,
                        "cultivation reset energy "),
                "reset energy targets", "@a", "@s");

        // A level-0 source never reaches the permission-2 root: the
        // parse consumes nothing and the execute refuses with the
        // built-in unknown-command failure.
        boolean refused = false;
        try {
            dispatcher.execute("cultivation reset energy", stranger);
        } catch (CommandSyntaxException expected) {
            refused = true;
        }
        if (!refused) {
            throw new IllegalStateException(
                    "the reset must require permission level 2");
        }
        ParseResults<CommandSourceStack> high = dispatcher.parse(
                "cultivation reset energy", op);
        if (!high.getExceptions().isEmpty() || high.getReader().canRead()) {
            throw new IllegalStateException(
                    "an op source must parse the reset, got exceptions "
                            + high.getExceptions().values());
        }

        try {
            dispatcher.execute("cultivation reset bogus", op);
            throw new IllegalStateException(
                    "an unknown path must fail, not run");
        } catch (CommandSyntaxException expected) {
            if (expected.getMessage() == null) {
                throw new IllegalStateException(
                        "the unknown path must fail through the failure channel",
                        expected);
            }
        }
        helper.succeed();
    }

    /**
     * Canon A80's persistence: a wiped state survives the NBT
     * round-trip the relog writes, and neither the login reconcile
     * nor the death-clone rebuild can resurrect the cleared purity
     * (both read the ledger the reset emptied).
     */
    @GameTest(template = "empty")
    public static void reset_persists_over_relog(GameTestHelper helper) {
        FakePlayer player = GameTestUtil.spiritPlayer(helper, "reset-relog");
        StatsData stats = stats(player);
        CultivationData data = cultivation(player);

        stats.getResources().addPendingAttributePoints(10);
        if (PurityPurchase.buy(player, AspectCatalog.KI_PURITY, 10) != 10) {
            throw new IllegalStateException("the purity buy must land");
        }
        data.setTier(Track.ENERGY, 3);
        data.setLayerProgress(Track.ENERGY, 25.0D);
        if (data.focusGain(AspectCatalog.KI_PURITY) <= 0.0D) {
            throw new IllegalStateException("the buy must ledger first");
        }

        stats.resetPlayerProgress(player, null, false, false);
        data.resetAllTracks();

        CompoundTag saved = data.save();
        CultivationData reloaded = new CultivationData();
        reloaded.load(saved);
        if (reloaded.tier(Track.ENERGY) != 0
                || reloaded.layerProgress(Track.ENERGY) != 0.0D
                || reloaded.focusGain(AspectCatalog.KI_PURITY) != 0.0D
                || reloaded.purityApSpent(AspectCatalog.KI_PURITY) != 0) {
            throw new IllegalStateException(
                    "the wiped state must round-trip through NBT, got tier "
                            + reloaded.tier(Track.ENERGY) + " ledger "
                            + reloaded.focusGain(AspectCatalog.KI_PURITY));
        }

        FocusReconcile.reconcile(player, data);
        if (CultivationAttributes.purityValue(player, AspectCatalog.KI_PURITY)
                != 1.0D) {
            throw new IllegalStateException(
                    "the login reconcile must not rebuild the wiped purity");
        }

        FakePlayer revived = GameTestUtil.spiritPlayer(helper, "reset-clone");
        CultivationData.onPlayerClone(new PlayerEvent.Clone(player, revived, true));
        if (CultivationAttributes.purityValue(revived,
                AspectCatalog.KI_PURITY) != 1.0D) {
            throw new IllegalStateException(
                    "the death-clone rebuild must not resurrect the wiped"
                            + " purity from an emptied ledger");
        }
        helper.succeed();
    }

    /**
     * @param dragon the dragon whose list is counted
     * @return how many cultivation-reset wishes that list carries
     */
    private static int resetWishCount(String dragon) {
        List<Wish> wishes = WishManager.getAllWishes().get(dragon);
        if (wishes == null) {
            throw new IllegalStateException(dragon + " must have a wish list");
        }
        int count = 0;
        for (Wish wish : wishes) {
            if (DragonWishInjector.RESET_NAME_KEY.equals(wish.getName())) {
                count++;
                if (!(wish instanceof ResetCultivationWish)) {
                    throw new IllegalStateException(
                            "the reset wish must be our class, got "
                                    + wish.getClass());
                }
            }
        }
        return count;
    }

    /**
     * @param player the test player
     * @return their DMZ stats
     */
    private static StatsData stats(Player player) {
        return player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
    }

    /**
     * @param player the test player
     * @return their cultivation state
     */
    private static CultivationData cultivation(Player player) {
        return player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(
                        () -> new IllegalStateException("CultivationData missing"));
    }

    /**
     * An op-level source over that player, so the permission-2 root
     * passes - the shape SpiritCommandGameTests establishes.
     *
     * @param player the fake player to speak as
     * @param helper the running test
     * @return the command source
     */
    private static CommandSourceStack opSource(FakePlayer player,
                                               GameTestHelper helper) {
        return permissionSource(player, helper, 4);
    }

    /**
     * A source at an explicit permission level.
     *
     * @param player the fake player to speak as
     * @param helper the running test
     * @param permission the level the root's {@code requires} reads
     * @return the command source
     */
    private static CommandSourceStack permissionSource(FakePlayer player,
            GameTestHelper helper, int permission) {
        ServerLevel level = helper.getLevel();
        return new CommandSourceStack(player, player.position(),
                player.getRotationVector(), level, permission,
                player.getName().getString(), player.getDisplayName(),
                level.getServer(), player);
    }

    /**
     * Runs one command string through the live dispatcher, turning a
     * parse failure into a failure that names the command.
     *
     * @param dispatcher the server's dispatcher
     * @param source the source to run it as
     * @param command the command text without the leading slash
     */
    private static void runCommand(CommandDispatcher<CommandSourceStack> dispatcher,
                                   CommandSourceStack source, String command) {
        try {
            dispatcher.execute(command, source);
        } catch (CommandSyntaxException exception) {
            throw new IllegalStateException(
                    command + " failed: " + exception.getMessage(), exception);
        }
    }

    /**
     * Resolves the suggestions for a partial command line.
     *
     * @param dispatcher the server's dispatcher
     * @param source the source to complete for
     * @param input the partial command without the leading slash
     * @return the suggestion texts
     */
    private static List<String> suggestions(
            CommandDispatcher<CommandSourceStack> dispatcher,
            CommandSourceStack source, String input) {
        return dispatcher.getCompletionSuggestions(dispatcher.parse(input, source))
                .join()
                .getList()
                .stream()
                .map(suggestion -> suggestion.getText())
                .toList();
    }

    /**
     * Asserts that a suggestion set carries every required value.
     *
     * @param actual the resolved suggestions
     * @param where which command line produced them
     * @param required the values that must be present
     */
    private static void expectSuggestions(List<String> actual, String where,
                                          String... required) {
        for (String value : required) {
            if (!actual.contains(value)) {
                throw new IllegalStateException("suggestions for " + where
                        + " must contain " + value + ", got " + actual);
            }
        }
    }
}
//?}
