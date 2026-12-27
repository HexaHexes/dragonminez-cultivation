//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.BonusStats;
import com.dragonminez.common.stats.character.BonusStats.StatBonus;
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
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.focus.AspectCatalog;
import org.bitwisemadness.dragonminezcultivation.focus.FocusReconcile;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.wish.DragonWishInjector;
import org.bitwisemadness.dragonminezcultivation.wish.ResetCultivationWish;

/**
 * Canon A80: DMZ's stat-reset surfaces and the new
 * cultivation reset (command + wish) wipe the paths at the flagged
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
     * Canon A80 part 2, the command's scope: one path resets alone,
     * {@code all} takes the other two, and everything outside the
     * flagged paths-only scope - the focus ledger and DMZ's
     * stats - stays exactly as it was.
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
        data.setFocusGain("str", 6.0D);
        double strengthBefore = stats.getStats().getStrength();
        double ledgerBefore = data.focusGain("str");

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
        if (data.focusGain("str") != ledgerBefore
                || stats.getStats().getStrength() != strengthBefore) {
            throw new IllegalStateException(
                    "the paths-only scope must keep the ledger and stats");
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
        if (data.focusGain("str") != ledgerBefore
                || stats.getStats().getStrength() != strengthBefore) {
            throw new IllegalStateException(
                    "reset all must still keep the ledger and stats");
        }
        helper.succeed();
    }

    /**
     * Canon A80 part 2, the wish: it registers on every dragon
     * exactly once through the A31.3 injector, its wire type
     * resolves through the serializer seam (the mixin pin), the
     * whole wish map round-trips the way the sync sends it, and a
     * grant wipes all three paths while leaving the focus ledger
     * alone.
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
        data.setFocusGain("str", 4.0D);

        new ResetCultivationWish(DragonWishInjector.RESET_NAME_KEY,
                DragonWishInjector.RESET_DESC_KEY).grant(player);
        for (Track track : Track.values()) {
            if (data.tier(track) != 0 || data.layerProgress(track) != 0.0D) {
                throw new IllegalStateException(
                        "the wish must wipe every path, got " + track);
            }
        }
        if (data.focusGain("str") != 4.0D) {
            throw new IllegalStateException(
                    "the wish's paths-only scope must keep the focus ledger");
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
     * Canon A80's persistence: a wiped path state survives the NBT
     * round-trip the relog writes, the focus ledger rides along
     * untouched (paths-only scope), the login reconcile rebuilds the
     * ledger's bonus without touching the paths, and the death clone
     * carries the same wiped paths forward.
     */
    @GameTest(template = "empty")
    public static void reset_persists_over_relog(GameTestHelper helper) {
        FakePlayer player = GameTestUtil.spiritPlayer(helper, "reset-relog");
        StatsData stats = stats(player);
        CultivationData data = cultivation(player);

        data.setFocusGain("str", 10.0D);
        data.setTier(Track.ENERGY, 3);
        data.setLayerProgress(Track.ENERGY, 25.0D);
        if (data.focusGain("str") <= 0.0D) {
            throw new IllegalStateException("the ledger must hold first");
        }

        stats.resetPlayerProgress(player, null, false, false);
        data.resetAllTracks();

        CompoundTag saved = data.save();
        CultivationData reloaded = new CultivationData();
        reloaded.load(saved);
        if (reloaded.tier(Track.ENERGY) != 0
                || reloaded.layerProgress(Track.ENERGY) != 0.0D
                || reloaded.focusGain("str") != 10.0D) {
            throw new IllegalStateException(
                    "the wiped paths must round-trip through NBT with the"
                            + " ledger riding along, got tier "
                            + reloaded.tier(Track.ENERGY) + " ledger "
                            + reloaded.focusGain("str"));
        }

        FocusReconcile.reconcile(player, data);
        if (data.tier(Track.ENERGY) != 0
                || data.layerProgress(Track.ENERGY) != 0.0D) {
            throw new IllegalStateException(
                    "the login reconcile must not touch the wiped paths");
        }
        StatBonus rebuilt = bonus(stats(player).getBonusStats(), "STR",
                AspectCatalog.BONUS_NAME);
        if (rebuilt == null
                || Math.abs(rebuilt.value - 10.0D) > 1.0E-9D) {
            throw new IllegalStateException(
                    "the reconcile must rebuild the ledger's bonus, got "
                            + rebuilt);
        }

        FakePlayer revived = GameTestUtil.spiritPlayer(helper, "reset-clone");
        // Forge's Clone signature is (new, oldPlayer): getEntity() is
        // the destination, getOriginal() the source - the same order
        // PlayerList.respawn fires it in.
        CultivationData.onPlayerClone(new PlayerEvent.Clone(revived, player, true));
        CultivationData revivedData = cultivation(revived);
        if (revivedData.tier(Track.ENERGY) != 0
                || revivedData.layerProgress(Track.ENERGY) != 0.0D
                || revivedData.focusGain("str") != 10.0D) {
            throw new IllegalStateException(
                    "the death clone must carry the wiped paths and the"
                            + " ledger, got tier " + revivedData.tier(Track.ENERGY)
                            + " ledger " + revivedData.focusGain("str"));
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
     * The named bonus entry in one bucket, or null when the ledger
     * has not paid it.
     *
     * @param bonuses the holder's bonus stats
     * @param bucket the DMZ stat key the entry sits under
     * @param name the entry name to find
     * @return the entry, or null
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
