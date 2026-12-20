//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.network.BreakthroughC2S;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.tribulation.Tribulation;
import org.bitwisemadness.dragonminezcultivation.tribulation.TribulationBossBar;
import org.bitwisemadness.dragonminezcultivation.weather.StormWeather;

/**
 * Canon A115: the tribulation's boss bar - one bar per attempt, full
 * at the start, one notch down per delivered strike, removed on every
 * end path. Four bodies, each a pin family:
 *
 * <ul>
 * <li>{@code tribulation_boss_bar_begin_and_end_paths} - the bar
 * opens on {@link Tribulation#begin} at FULL progress, keyed to the
 * tribulant alone (a bystander holds no bar), and dies on the fail
 * path (A106.2 death), the success path (the survival resolve) and
 * the disconnect-drop path (the tick loop's gone-holder branch - the
 * mock is never in the {@code PlayerList}, so the loop drops it the
 * way a logout that never comes back does).</li>
 * <li>{@code tribulation_boss_bar_one_notch_per_strike} - the A106.1
 * two-strike progression through the REAL delivery seam ({@link
 * Tribulation#strikeOnce}, the tick loop's own body): full, then
 * exactly one notch (1/2), then the last strike resolving the
 * attempt and ending the bar.</li>
 * <li>{@code tribulation_boss_bar_notch_math} - the bar class driven
 * directly for the endpoint the lifecycle cannot expose: the last
 * strike delivers AND resolves in one call, so progress 0.0 is
 * observed here (plus the standalone {@link TribulationBossBar#end}
 * bookkeeping).</li>
 * <li>{@code tribulation_boss_bar_logout_drops} - disconnect semantics
 * under A111 (the flip of A115's flagged resume ruling): the logout
 * removes the bar AND drops the attempt it belonged to - bar, lock,
 * pose bookkeeping and storm hold together; a relog spawns a fresh
 * unheld holder and nothing re-adds a bar without its attempt.</li>
 * </ul>
 *
 * <p>FLAGS: the bar's LOOK (color RED vs PURPLE vs path-colored, the
 * name wording) is an owner choice pinned only as the lang KEY here,
 * never as rendered text - the visual half of the canon rides vanilla's
 * {@code ServerBossEvent} packet stream into the client's {@code
 * BossHealthOverlay}, which no headless gametest can see. The strike
 * legs drive {@code strikeOnce}, which under the self-contained shape
 * (owner rulings) applies the damage directly and spawns NO bolt
 * entity - the strike's LOOK is a client-local bolt spawned by the
 * zone broadcast ({@code StormStrikeS2C}), invisible to these
 * headless pins. Every end path releases its own storm hold through
 * the seam now (A106.4's delta), so no leg leaks a hold into the
 * shared dimension's later tests.</p>
 *
 * <p>Keep the {@code expectedTests} count in
 * {@code build.forge.gradle} in sync with the total number of
 * {@code @GameTest} methods in this package, or the harness fails.
 * </p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TribulationBossBarGameTests {

    private TribulationBossBarGameTests() {
    }

    /**
     * The bar opens full on begin, is keyed to the tribulant alone,
     * and ends on ALL THREE end paths the lifecycle drives: the A106.2
     * death fail, the survival resolve, and the tick loop's
     * gone-holder drop (the disconnect-drop).
     *
     * @param helper the running test
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void tribulation_boss_bar_begin_and_end_paths(
            GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = data(player);
        ServerLevel level = helper.getLevel();
        openSky(helper, player);

        // Begin: the bar exists, FULL at the start, named for the
        // tribulation (the wording itself is the owner's flag - the
        // key is what the pin holds), and only the tribulant carries it.
        GameTestUtil.fillTrack(data, Track.ENERGY);
        if (!Tribulation.begin(player, Track.ENERGY)) {
            throw new IllegalStateException("a brimmed realm in the open"
                    + " must start its tribulation (A106)");
        }
        if (!Tribulation.isActive(player)
                || !TribulationBossBar.isShown(player)) {
            throw new IllegalStateException("begin must open the A115"
                    + " boss bar beside the attempt");
        }
        ServerBossEvent event = TribulationBossBar.event(player.getUUID());
        if (event == null || Math.abs(event.getProgress() - 1.0F) > 1.0E-6F) {
            throw new IllegalStateException("the bar must start FULL"
                    + " (progress = strikeCount / strikeCount), got "
                    + (event == null ? "no bar" : event.getProgress()));
        }
        if (!(event.getName().getContents() instanceof TranslatableContents
                named)
                || !TribulationBossBar.NAME_KEY.equals(named.getKey())) {
            throw new IllegalStateException("the bar must be named for"
                    + " the tribulation through the lang key "
                    + TribulationBossBar.NAME_KEY + ", got "
                    + event.getName());
        }
        Player bystander = helper.makeMockPlayer();
        if (TribulationBossBar.isShown(bystander)
                || TribulationBossBar.event(bystander.getUUID()) != null) {
            throw new IllegalStateException("only the tribulant may carry"
                    + " the bar - one tribulation, one bar, one viewer");
        }

        // Fail end path: the A106.2 death ends attempt AND bar.
        Tribulation.onLivingDeath(new LivingDeathEvent(player,
                level.damageSources().lightningBolt()));
        if (Tribulation.isActive(player)
                || TribulationBossBar.isShown(player)
                || TribulationBossBar.event(player.getUUID()) != null) {
            throw new IllegalStateException("the death fail must end the"
                    + " attempt's boss bar (A115 fail path)");
        }

        // Success end path: the survival resolve ends attempt AND bar.
        GameTestUtil.fillTrack(data, Track.ENERGY);
        if (!Tribulation.begin(player, Track.ENERGY)) {
            throw new IllegalStateException("the second attempt"
                    + " must begin too");
        }
        if (!Tribulation.resolve(player, Track.ENERGY)) {
            throw new IllegalStateException("survival must run the"
                    + " breakthrough seam (A106)");
        }
        if (Tribulation.isActive(player)
                || TribulationBossBar.isShown(player)
                || TribulationBossBar.event(player.getUUID()) != null) {
            throw new IllegalStateException("the survival resolve must end"
                    + " the attempt's boss bar (A115 success path)");
        }

        // Disconnect-drop end path: the mock is never listed, so the
        // tick loop's gone-holder branch drops it at strike-due - bar
        // dies with it; the tier pin proves DROPPED, not resolved.
        GameTestUtil.fillTrack(data, Track.ENERGY);
        int tierBeforeDrop = data.tier(Track.ENERGY);
        if (!Tribulation.begin(player, Track.ENERGY)) {
            throw new IllegalStateException("the drop-leg attempt"
                    + " must begin too");
        }
        if (!TribulationBossBar.isShown(player)) {
            throw new IllegalStateException("the drop-leg attempt must"
                    + " open its bar");
        }
        helper.runAfterDelay(120L, () -> {
            if (Tribulation.isActive(player)
                    || TribulationBossBar.isShown(player)
                    || TribulationBossBar.event(player.getUUID()) != null) {
                throw new IllegalStateException("the gone-holder drop must"
                        + " end the attempt AND its boss bar (A115"
                        + " disconnect-drop path)");
            }
            if (data.tier(Track.ENERGY) != tierBeforeDrop) {
                throw new IllegalStateException("the drop must leave the"
                        + " realm untouched (dropped, not resolved), tier "
                        + data.tier(Track.ENERGY) + " over "
                        + tierBeforeDrop);
            }
            helper.succeed();
        });
    }

    /**
     * The A106.1 two-strike progression through the REAL delivery
     * seam: full at the start, exactly one notch (1/2) after the
     * first delivered strike, and the second (last) strike resolving
     * the attempt - which ends the bar through the survival path.
     *
     * @param helper the running test
     */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void tribulation_boss_bar_one_notch_per_strike(
            GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = data(player);
        openSky(helper, player);

        // Fresh holder: tier 0 -> target realm 2 -> A106.1 reading (a)
        // strikes exactly twice - the two-strike progression.
        GameTestUtil.fillTrack(data, Track.ENERGY);
        if (!Tribulation.begin(player, Track.ENERGY)) {
            throw new IllegalStateException("a brimmed realm in the open"
                    + " must start its tribulation (A106)");
        }
        ServerBossEvent event = TribulationBossBar.event(player.getUUID());
        if (event == null || Math.abs(event.getProgress() - 1.0F) > 1.0E-6F) {
            throw new IllegalStateException("the bar must start FULL"
                    + " before the first strike, got "
                    + (event == null ? "no bar" : event.getProgress()));
        }

        // Strike 1 of 2: one notch down, exactly (progress = 1 / 2).
        Tribulation.strikeOnce(player);
        if (!Tribulation.isActive(player)
                || !TribulationBossBar.isShown(player)) {
            throw new IllegalStateException("one strike of two must leave"
                    + " the attempt and its bar running");
        }
        event = TribulationBossBar.event(player.getUUID());
        if (event == null || Math.abs(event.getProgress() - 0.5F) > 1.0E-6F) {
            throw new IllegalStateException("each delivered strike must"
                    + " drop EXACTLY one notch (two-strike progression:"
                    + " 1/2 after strike one), got "
                    + (event == null ? "no bar" : event.getProgress()));
        }

        // Strike 2 of 2: the last delivery resolves through the
        // breakthrough seam and the success path ends the bar.
        Tribulation.strikeOnce(player);
        if (Tribulation.isActive(player)
                || TribulationBossBar.isShown(player)
                || TribulationBossBar.event(player.getUUID()) != null) {
            throw new IllegalStateException("the last strike must resolve"
                    + " the attempt and end its boss bar (A115)");
        }
        if (data.tier(Track.ENERGY) != 1) {
            throw new IllegalStateException("the two-strike tribulation"
                    + " must advance exactly one tier, got tier "
                    + data.tier(Track.ENERGY));
        }
        helper.succeed();
    }

    /**
     * The notch math the lifecycle cannot expose: the last delivered
     * strike sets progress 0.0 and resolves in the SAME call, so the
     * empty endpoint and the standalone end bookkeeping are pinned
     * here against the vanilla event itself.
     *
     * @param helper the running test
     */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void tribulation_boss_bar_notch_math(
            GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        Player bystander = helper.makeMockPlayer();

        TribulationBossBar.begin(player, Track.ENERGY, 2, 2);
        if (!TribulationBossBar.isShown(player)) {
            throw new IllegalStateException("begin must open the bar");
        }
        ServerBossEvent event = TribulationBossBar.event(player.getUUID());
        if (event == null || Math.abs(event.getProgress() - 1.0F) > 1.0E-6F) {
            throw new IllegalStateException("the bar must start FULL, got "
                    + (event == null ? "no bar" : event.getProgress()));
        }

        TribulationBossBar.onStrikeDelivered(player, 1);
        event = TribulationBossBar.event(player.getUUID());
        if (event == null || Math.abs(event.getProgress() - 0.5F) > 1.0E-6F) {
            throw new IllegalStateException("one strike left of two must"
                    + " read 0.5, got "
                    + (event == null ? "no bar" : event.getProgress()));
        }

        // The empty endpoint: the last strike leaves zero owed.
        TribulationBossBar.onStrikeDelivered(player, 0);
        event = TribulationBossBar.event(player.getUUID());
        if (event == null || Math.abs(event.getProgress() - 0.0F) > 1.0E-6F) {
            throw new IllegalStateException("zero strikes left must read"
                    + " 0.0 (empty = done), got "
                    + (event == null ? "no bar" : event.getProgress()));
        }

        // Bookkeeping: a bar belongs to its holder alone, and end
        // closes it for good (a second end is a no-op, not a crash).
        if (TribulationBossBar.isShown(bystander)
                || TribulationBossBar.event(bystander.getUUID()) != null) {
            throw new IllegalStateException("one holder's bar must never"
                    + " show on another player");
        }
        TribulationBossBar.end(player.getUUID());
        TribulationBossBar.end(player.getUUID());
        if (TribulationBossBar.isShown(player)
                || TribulationBossBar.event(player.getUUID()) != null) {
            throw new IllegalStateException("end must close the bar");
        }
        helper.succeed();
    }

    /**
     * Disconnect semantics under A111 (the flip of A115's flagged
     * resume ruling): the logout removes the bar - it rides the
     * connection - AND drops the attempt it belonged to. Bar, lock,
     * pose bookkeeping and the storm hold all end with the logout;
     * there is no re-add, because there is no attempt left to show -
     * a relog spawns a fresh unposed, unheld holder. The attempt was
     * mid-flight at half health (one strike of two delivered) and the
     * logout still ends it: no resume, no re-add, no lingering bar.
     *
     * @param helper the running test
     */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void tribulation_boss_bar_logout_drops(
            GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = data(player);
        ServerLevel level = helper.getLevel();
        openSky(helper, player);

        GameTestUtil.fillTrack(data, Track.ENERGY);
        if (!Tribulation.begin(player, Track.ENERGY)) {
            throw new IllegalStateException("a brimmed realm in the open"
                    + " must start its tribulation (A106)");
        }
        // Deliver one of the two strikes: the attempt is at half.
        Tribulation.strikeOnce(player);
        ServerBossEvent event = TribulationBossBar.event(player.getUUID());
        if (event == null || Math.abs(event.getProgress() - 0.5F) > 1.0E-6F) {
            throw new IllegalStateException("one delivered strike of two"
                    + " must read 0.5 before the logout, got "
                    + (event == null ? "no bar" : event.getProgress()));
        }

        // Logout: the bar dies with the connection AND the attempt
        // drops with it (A111's flip - no survive-and-resume).
        int holdsAtLogout = StormWeather.holds(level);
        Tribulation.onPlayerLoggedOut(
                new PlayerEvent.PlayerLoggedOutEvent(player));
        if (TribulationBossBar.isShown(player)
                || TribulationBossBar.event(player.getUUID()) != null) {
            throw new IllegalStateException("the logout must remove the"
                    + " bar (A115: removed on logout mid-tribulation)");
        }
        if (Tribulation.isActive(player)) {
            throw new IllegalStateException("the logout must DROP the"
                    + " attempt (A111's flip of the flagged resume"
                    + " seam) - nothing may outlive its tribulant's"
                    + " connection");
        }
        if (Tribulation.movementLocked(player)) {
            throw new IllegalStateException("the logout drop must"
                    + " release the movement lock (A111 end on every"
                    + " path)");
        }
        // Same-callback release read (statement-adjacent) - a count
        // captured before begin would race the concurrent storm pins.
        if (StormWeather.holds(level) != holdsAtLogout - 1) {
            throw new IllegalStateException("the logout drop must"
                    + " release the storm hold, holds="
                    + StormWeather.holds(level) + " over " + holdsAtLogout);
        }

        // The relog: no listener re-adds anything (the resume seam is
        // retired) - the bar map and the attempt table stay empty.
        if (TribulationBossBar.event(player.getUUID()) != null
                || Tribulation.isActive(player)) {
            throw new IllegalStateException("a relogged tribulant must"
                    + " find no bar and no attempt - the resume seam"
                    + " is gone (A111)");
        }
        helper.succeed();
    }

    /**
     * The holder's cultivation state (the {@code *GameTests} suite's
     * reading shape).
     *
     * @param player the holder
     * @return their capability data
     */
    private static CultivationData data(Player player) {
        return player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "the mock must carry cultivation data"));
    }

    /**
     * Puts the mock at an open-sky spot (the A106.3 gate): the
     * suite's spawn sits under cover, so walk up from the mock's base
     * the way the A106 lifecycle test does (ambient reads only) and
     * stand the mock there - a plain mock player is in no level's
     * entity list, so it never falls or drifts off the spot.
     *
     * @param helper the running test
     * @param player the mock to position
     */
    private static void openSky(GameTestHelper helper, Player player) {
        ServerLevel level = helper.getLevel();
        BlockPos base = player.blockPosition();
        for (int dy = 8; dy <= 240; dy += 8) {
            BlockPos candidate = base.above(dy);
            if (BreakthroughC2S.attemptAllowed(level, candidate)) {
                player.setPos(candidate.getX() + 0.5D, candidate.getY(),
                        candidate.getZ());
                return;
            }
        }
        throw new IllegalStateException("no open-sky spot within 240"
                + " blocks above " + base + " - the A106 begin needs"
                + " a sky-lit test area");
    }
}
//?}