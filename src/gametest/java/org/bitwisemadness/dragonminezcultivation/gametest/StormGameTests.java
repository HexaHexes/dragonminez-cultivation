//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import com.dragonminez.common.events.DMZEvent;
import com.dragonminez.common.init.MainEntities;
import com.dragonminez.common.init.entities.dragon.DragonWishEntity;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.network.BreakthroughC2S;
import org.bitwisemadness.dragonminezcultivation.network.StormZoneS2C;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.tribulation.Tribulation;
import org.bitwisemadness.dragonminezcultivation.weather.StormWeather;
import org.bitwisemadness.dragonminezcultivation.weather.StormZones;

/**
 * Canon A108.1/A108.2/A108.3 pinned on the shared per-dimension storm
 * seam. The harness runs the suite's tests concurrently against one
 * shared test level - the tribulation pin storms it too - so every
 * assertion block here runs ATOMICALLY inside a quiet-seam window
 * (a poll until the seam holds nothing, then one synchronous body:
 * no foreign callback can interleave with it, and every hold count is
 * relative to a read in the same breath). The one delayed read - the
 * +20-tick vanilla ramp check - is deliberately tolerant: any storm
 * on this level keeps both levels above zero.
 *
 * <p>The storm runs on the TEST level, whose weather data is the one
 * every dimension here reads: byte-cited on the seam, 1.20.1 wraps
 * every non-overworld dimension in a {@code DerivedLevelData} whose
 * weather setters are no-ops and whose getters read the overworld's
 * data. The seam therefore delivers TWO ways - the vanilla storm on
 * the weather owner (this test's path), and a dimension-scoped
 * presentation storm over vanilla's own game-event packets everywhere
 * else (Namek, the Demon Realm - the owner's ruling: only those three
 * dimensions need storms, and a summon in one must never storm
 * another). The per-dimension isolation the canon asked for is only
 * as per-dimension as vanilla 1.20.1 allows - FLAGGED for the owner
 * on the seam.</p>
 *
 * <p>The summon entry is the EXACT call the registered {@code
 * DragonSummonedEvent} listener makes ({@code
 * StormWeather.onDragonSummoned} - the event object is constructed
 * here because a full DMZ ball-assembly summon cannot run headless;
 * its constructor is a plain field-store, javap-cited). The
 * disappearance leg drives a REAL {@code DragonWishEntity} through
 * DMZ's own despawn handler: {@code beginDespawn()} then the exact
 * fade-end call site ({@code discard()} - bytecode-cited as the
 * tick's fade-0 action), which reaches {@code remove(DISCARDED)} ->
 * {@code onDespawn()} under the production guards (server side, a
 * destroying reason, once per dragon) with DMZ's own 6000-tick clear
 * write inside it - the pre-summon restore lands at RETURN and wins.
 * A {@code summonExpiresAt} is set because DMZ's handler early-returns
 * before that write when a dragon has neither a registered summon nor
 * an expiry (which is exactly why the write does not fire for a
 * never-summoned entity in production either).</p>
 *
 * <p>The full in-game look (storm visible at the ball use, ending as
 * the dragon fades on screen) is the flagged owner check - this pin
 * covers the seam's write/restore/refcount state machine and the
 * restore-wins ordering over DMZ's own post-despawn write. The
 * End/Nether inertness and the derived-dimension no-op are
 * byte-cited on the seam and are not reproducible in this harness
 * (its only writable level is the test level).</p>
 *
 * <p>Keep the {@code expectedTests} count in {@code build.forge.gradle}
 * in sync with the total number of {@code @GameTest} methods in this
 * package, or the harness fails.</p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StormGameTests {

    private StormGameTests() {
    }

    /**
     * The whole seam lifecycle, one quiet window per atomic block.
     * Block A - the summon rolls a THUNDERSTORM (A108.1: the used
     * dimension's weather flags flip, another level's bookkeeping
     * stays untouched) and the vanilla ramp starts. Block B (+20
     * ticks) - the ramp is up; a second starter (a tribulation during
     * the summon) JOINS the hold and the first release keeps the storm
     * (A108.3's first-holder ownership - the counts alone prove no
     * restore fired); the last release restores the first snapshot's
     * flags when it empties the seam (A108.2). Block C - once quiet,
     * a fresh summon over a RAINING-not-thundering pre-state, ended by
     * the dragon's disappearance through DMZ's own despawn handler,
     * whose 6000-tick clear the pre-summon restore overwrites (restore
     * wins), and a holdless release stays a no-op.
     *
     * @param helper the running test
     */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void dragon_ball_summon_storm_lifecycle(
            GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerLevel other = pickOtherLevel(helper, level);

        awaitQuiet(helper, level, () -> {
            // ---- Block A: the summon's roll (all reads atomic). ----
            int base = StormWeather.holds(level);
            // The RAW LevelData flags - the snapshot seam's own unit
            // (the ramped Level readers lag a flip by ~100 ticks).
            boolean wasRaining = level.getLevelData().isRaining();
            boolean wasThundering = level.getLevelData().isThundering();

            // The listener's exact entry (see class javadoc).
            StormWeather.onDragonSummoned(new DMZEvent.DragonSummonedEvent(
                    helper.makeMockPlayer(), level, BlockPos.ZERO,
                    null, null, List.of()));
            if (StormWeather.holds(level) != base + 1) {
                throw new IllegalStateException("the summon must take one"
                        + " storm hold, got " + StormWeather.holds(level)
                        + " over base " + base);
            }
            if (!level.getLevelData().isRaining()
                    || !level.getLevelData().isThundering()) {
                throw new IllegalStateException("the summon must roll a"
                        + " thunderstorm (A108.1), rain="
                        + level.getLevelData().isRaining() + " thunder="
                        + level.getLevelData().isThundering());
            }
            if (StormWeather.holds(other) != 0) {
                throw new IllegalStateException("the storm bookkeeping"
                        + " must stay per dimension (A108.1): another"
                        + " level gained a hold");
            }

            helper.runAfterDelay(20L, () -> {
                // The vanilla levels ramp from the flags (a tolerant
                // read: any storm on this level keeps them above zero).
                if (!(level.getRainLevel(1.0F) > 0.0F)
                        || !(level.getThunderLevel(1.0F) > 0.0F)) {
                    throw new IllegalStateException("the storm's rain and"
                            + " thunder must ramp, rain="
                            + level.getRainLevel(1.0F) + " thunder="
                            + level.getThunderLevel(1.0F));
                }
                // ---- Block B: join, first release, last release - one
                // atomic body (my Block-A hold is live here, so no quiet
                // wait is possible; counts fresh-read). ----
                int baseB = StormWeather.holds(level);
                StormWeather.begin(level);
                if (StormWeather.holds(level) != baseB + 1) {
                    throw new IllegalStateException("a joined starter"
                            + " must count, got "
                            + StormWeather.holds(level) + " over base "
                            + baseB);
                }
                StormWeather.end(level);
                if (StormWeather.holds(level) != baseB) {
                    throw new IllegalStateException("the first release"
                            + " must only drop the count, got "
                            + StormWeather.holds(level) + " over base "
                            + baseB);
                }
                StormWeather.end(level);
                if (StormWeather.holds(level) != baseB - 1) {
                    throw new IllegalStateException("the last release"
                            + " must clear MY hold, got "
                            + StormWeather.holds(level) + " over base "
                            + baseB);
                }
                // A108.2: my first hold's snapshot is what came back -
                // the restore write is synchronous, and the count above
                // already proved no foreign holder kept it suppressed.
                if (baseB - 1 == 0
                        && (level.getLevelData().isRaining() != wasRaining
                                || level.getLevelData().isThundering()
                                        != wasThundering)) {
                    throw new IllegalStateException("the restore must"
                            + " land on the pre-summon weather"
                            + " (A108.2), rain="
                            + level.getLevelData().isRaining()
                            + " thunder="
                            + level.getLevelData().isThundering());
                }
                // ---- Block C: the dragon's disappearance ends the
                // storm (needs a quiet seam - its asserts need the
                // release to reach zero). ----
                awaitQuiet(helper, level,
                        () -> dragonDisappearanceEndsStorm(helper, level));
            });
        });
    }

    /**
     * Block C (see the class javadoc for the despawn mechanics): a
     * fresh summon over a RAINING-not-thundering pre-state - one DMZ's
     * own post-despawn clear would break - ended by the dragon's
     * disappearance, with the pre-summon restore landing last, and a
     * holdless release staying a no-op.
     *
     * @param helper the running test
     * @param level the test level
     */
    private static void dragonDisappearanceEndsStorm(GameTestHelper helper,
            ServerLevel level) {
        // The pre-summon state is deliberately RAINING-not-thundering:
        // one DMZ's own post-despawn clear would break.
        level.setWeatherParameters(0, 10000, true, false);
        int base = StormWeather.holds(level);
        StormWeather.onDragonSummoned(new DMZEvent.DragonSummonedEvent(
                null, level, BlockPos.ZERO, null, null, List.of()));
        if (StormWeather.holds(level) != base + 1) {
            throw new IllegalStateException("the second summon must take"
                    + " one storm hold, got " + StormWeather.holds(level)
                    + " over base " + base);
        }

        // The expiry makes DMZ's handler reach its weather write (a
        // never-registered, never-expiring dragon early-returns before
        // it - see the class javadoc).
        DragonWishEntity dragon = new DragonWishEntity(
                MainEntities.SHENRON.get(), level, "shenron");
        dragon.setSummonExpiresAt(level.getGameTime() + 100L);
        dragon.beginDespawn();
        dragon.discard();

        if (StormWeather.holds(level) != base) {
            throw new IllegalStateException("the dragon's disappearance"
                    + " must release the storm hold (A108.2 mixin seam"
                    + " broken), holds=" + StormWeather.holds(level)
                    + " over base " + base);
        }
        if (!level.getLevelData().isRaining()
                || level.getLevelData().isThundering()) {
            throw new IllegalStateException("the disappearance must"
                    + " restore the pre-summon rain and drop the"
                    + " thunder (A108.2, restore wins over DMZ's own"
                    + " clear), rain=" + level.getLevelData().isRaining()
                    + " thunder=" + level.getLevelData().isThundering());
        }
        // A spurious release with no hold must be a no-op (no
        // restore stomping the settled state).
        StormWeather.end(level);
        if (!level.getLevelData().isRaining()) {
            throw new IllegalStateException("a holdless release must"
                    + " not touch the weather");
        }
        helper.succeed();
    }

    /**
     * The A111 follow-up zone list (owner ruling: GLOBAL audience -
     * every client receives the zone and decides locally): the
     * tribulation's begin opens a zone anchored on the tribulant at
     * R = view x 16 + 32 (the owner's number), the survival resolve
     * takes it back off the list, and the list packet round-trips
     * the wire while an oversized count drops to empty (a broken wire
     * never crashes presentation). One synchronous delta body: the
     * suite's tests interleave on this shared level, so nothing here
     * awaits a tick and no foreign zone can slip between the reads.
     *
     * @param helper the running test
     */
    @GameTest(template = "empty")
    public static void storm_zone_list_opens_closes_and_roundtrips(
            GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve().orElseThrow(
                        () -> new IllegalStateException("CultivationData"
                                + " missing on the zone mock"));
        GameTestUtil.fillTrack(data, Track.ENERGY);
        player.setPos(openSkySpot(helper, player));
        int before = StormZones.count();

        if (!Tribulation.begin(player, Track.ENERGY)) {
            throw new IllegalStateException("a brimmed realm in the open"
                    + " must start its tribulation");
        }
        if (StormZones.count() != before + 1) {
            throw new IllegalStateException("begin must add exactly one"
                    + " zone, count=" + StormZones.count() + " over "
                    + before);
        }
        double expected = level.getServer().getPlayerList().getViewDistance()
                * 16 + 32;
        StormZoneS2C.Row mine = null;
        for (StormZoneS2C.Row row : StormZones.rows()) {
            if (row.x() == player.getX() && row.y() == player.getY()
                    && row.z() == player.getZ()) {
                mine = row;
            }
        }
        if (mine == null) {
            throw new IllegalStateException("the tribulant's zone must ride"
                    + " the list at its anchor, rows=" + StormZones.rows());
        }
        if (!level.dimension().location().toString().equals(mine.dimension())) {
            throw new IllegalStateException("the zone must carry its"
                    + " dimension, got " + mine.dimension());
        }
        if (mine.radius() != expected) {
            throw new IllegalStateException("the zone radius must be"
                    + " view x 16 + 32, got " + mine.radius() + " over "
                    + expected);
        }

        // The wire roundtrip: encode, decode, identical rows.
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        StormZoneS2C.encode(new StormZoneS2C(StormZones.rows()), buffer);
        StormZoneS2C back = StormZoneS2C.decode(buffer);
        if (!back.zones().equals(StormZones.rows())) {
            throw new IllegalStateException("the wire roundtrip must"
                    + " preserve every zone, got " + back.zones());
        }

        // A broken wire drops to an empty list instead of crashing.
        FriendlyByteBuf junk = new FriendlyByteBuf(Unpooled.buffer());
        junk.writeVarInt(9999);
        if (!StormZoneS2C.decode(junk).zones().isEmpty()) {
            throw new IllegalStateException("an oversized zone count"
                    + " must decode to the empty list");
        }

        if (!Tribulation.resolve(player, Track.ENERGY)) {
            throw new IllegalStateException("survival must run the"
                    + " breakthrough seam");
        }
        if (StormZones.count() != before) {
            throw new IllegalStateException("the survived attempt must"
                    + " close its zone, count=" + StormZones.count()
                    + " over " + before);
        }
        helper.succeed();
    }

    /**
     * An open-sky spot above the mock (the XpCurve pin's scan): the
     * A106.3 attempt legs need skylight exposure and the test
     * platform's floor shadows the mock's spawn.
     *
     * @param helper the running test
     * @param player the mock to place
     * @return the sky-lit position to stand on
     */
    private static Vec3 openSkySpot(GameTestHelper helper, Player player) {
        BlockPos base = player.blockPosition();
        BlockPos open = null;
        for (int dy = 8; dy <= 240 && open == null; dy += 8) {
            BlockPos candidate = base.above(dy);
            if (BreakthroughC2S.attemptAllowed(helper.getLevel(), candidate)) {
                open = candidate;
            }
        }
        if (open == null) {
            throw new IllegalStateException("no open-sky spot within 240"
                    + " blocks above " + base + " - the A106.3 attempt"
                    + " legs need a sky-lit test area");
        }
        return new Vec3(open.getX() + 0.5D, open.getY(),
                open.getZ() + 0.5D);
    }

    /**
     * Any loaded dimension other than the given one - only its hold
     * bookkeeping is read (the per-dimension map pin); its weather
     * flags are NOT compared, because on 1.20.1 every dimension but
     * the test level wraps a derived LevelData whose weather setters
     * are no-ops and whose getters read the test level's data.
     *
     * @param helper the running test
     * @param notThis the dimension the pin storms
     * @return another loaded dimension
     */
    private static ServerLevel pickOtherLevel(GameTestHelper helper,
            ServerLevel notThis) {
        for (ServerLevel level : helper.getLevel().getServer()
                .getAllLevels()) {
            if (level != notThis) {
                return level;
            }
        }
        throw new IllegalStateException("no second dimension loaded"
                + " - the A108.1 per-dimension bookkeeping pin needs"
                + " one");
    }

    /**
     * Polls until the seam holds nothing (the concurrently running
     * tribulation pin's holds resolve within its own body), then runs
     * the continuation as ONE atomic block. The attempt cap fails
     * through the named precondition instead of hanging.
     *
     * @param helper the running test
     * @param level the test level
     * @param continuation the run once the seam is quiet
     */
    private static void awaitQuiet(GameTestHelper helper, ServerLevel level,
            Runnable continuation) {
        awaitQuiet(helper, level, 0, continuation);
    }

    /**
     * @param helper the running test
     * @param level the test level
     * @param attempt how many waits have already passed
     * @param continuation the run once the seam is quiet
     */
    private static void awaitQuiet(GameTestHelper helper, ServerLevel level,
            int attempt, Runnable continuation) {
        helper.runAfterDelay(10L, () -> {
            if (StormWeather.holds(level) == 0) {
                continuation.run();
                return;
            }
            if (attempt >= 40) {
                throw new IllegalStateException("the seam never went"
                        + " quiet - the A108 pins need a moment without"
                        + " a concurrent storm hold, holds="
                        + StormWeather.holds(level));
            }
            awaitQuiet(helper, level, attempt + 1, continuation);
        });
    }
}
//?}
