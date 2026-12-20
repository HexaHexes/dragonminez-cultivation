//? if forge {
package org.bitwisemadness.dragonminezcultivation.weather;

import com.dragonminez.common.events.DMZEvent;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.LevelData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;

/**
 * The ONE shared per-dimension thunderstorm seam (canon A108.1/A108.2
 * plus A106.4's save/restore, factored out of {@code Tribulation} so
 * the dragon-ball storm and the tribulation storm compose instead of
 * fighting over the same booleans): {@link #begin} takes a hold on the
 * dimension's weather and rolls the storm, {@link #end} releases one
 * hold and restores the pre-summon state when the LAST holder lets
 * go.
 *
 * <p><b>Two delivery paths, picked per dimension (A108.1 + the owner
 * rulings: only the Overworld, Namek and Demon Realm need storms, and
 * a summon in one dimension must never storm another).</b>
 * Byte-cited (javap, 1.20.1-47.4.18): {@code
 * MinecraftServer#createLevels} wraps EVERY non-overworld dimension in
 * a {@code DerivedLevelData} whose weather SETTERS are no-ops ({@code
 * setRaining/setThundering/setRainTime/setThunderTime/
 * setClearWeatherTime} are bare returns) while its getters read the
 * wrapped overworld data - the overworld's {@code ServerLevelData} is
 * the only writable weather state on a 1.20.1 server, and writing it
 * for a Namek summon would rain on every skylight dimension's
 * gameplay readers. So:</p>
 *
 * <ul>
 * <li><b>The weather owner</b> (the overworld, identity) gets the
 * vanilla storm: {@code ServerLevel#setWeatherParameters(int, int,
 * boolean, boolean)} - (clearWeatherTime, rainTime = thunderTime,
 * raining, thundering) - full gameplay truth, and vanilla's own
 * delivery is dimension-scoped ({@code PlayerList#broadcastAll(Packet,
 * ResourceKey)} reaches only that dimension's players), so no other
 * dimension's client sees it.</li>
 * <li><b>Every other dimension</b> (Namek, the Demon Realm, ...) gets
 * a PRESENTATION storm over vanilla's own game-event packets, sent
 * through that same dimension-scoped {@code broadcastAll}: {@code
 * START_RAINING} seeds the client (its handler sets raining and
 * rainLevel 0 - the client does NOT self-ramp, {@code ClientLevel#tick}
 * never touches weather, so the server streams the ease) and the
 * session steps {@code RAIN_LEVEL_CHANGE}/{@code THUNDER_LEVEL_CHANGE}
 * up at vanilla's own 0.01/tick; the restore snaps back to the clear
 * presentation. The shared weather data is never touched, so nothing
 * leaks to other dimensions - at the cost that the storm is
 * presentation-only there (no server-side rain readers, no vanilla
 * random lightning; FLAG for the owner - the A108.4 localised-weather
 * report covers the mixin route to gameplay truth).</li>
 * </ul>
 *
 * <p><b>Ownership (A108.3).</b> Holds are refcounted per dimension
 * and the FIRST starter's snapshot owns the restore: the storm runs
 * while ANY holder (dragon summon, tribulation, ...) is alive, and the
 * weather returns to the state from before the FIRST hold. A dragon
 * summon and a tribulation in the same dimension therefore share one
 * storm and one restore - neither can cut the other short. The
 * alternative reading (each starter restores the state IT saw - a
 * LIFO stack) is FLAGGED for the owner; since a join never
 * re-snapshots, the two readings differ only in intermediate writes,
 * never in the final state.</p>
 *
 * <p><b>Restore-vs-clear (A108.2 FLAG).</b> RESTORE WINS: the snapshot
 * taken at the first begin overwrites whatever the weather did while
 * the storm ran (natural countdown, {@code /weather}, another mod -
 * and, byte-cited below, DMZ's OWN post-despawn write). The exact
 * prior countdown is not restorable through
 * {@code ServerLevel#setWeatherParameters} - it writes ONE value to
 * BOTH rainTime and thunderTime (cited in Tribulation's javadoc) - so
 * a saved rain restarts with a fresh natural duration and a saved
 * clear with the clear delay, mirroring {@code WeatherCommand}'s own
 * shapes.</p>
 *
 * <p><b>The dragon's disappearance is DMZ's own {@code
 * DragonWishEntity#onDespawn}</b> (private, javap-cited): every real
 * vanish path converges there - the wish flow's fade to
 * {@code discard()}, the 12000-tick expiry and the abandoned-summon
 * sweep both via {@code beginDespawn()}, and {@code /kill} via a
 * destroying {@code remove(reason)} - while a chunk-unload removal
 * (whose reason does not {@code shouldDestroy()}) correctly never
 * reaches it, so an unloaded dragon does not end its storm. DMZ posts
 * no event for it and Forge 1.20.1 has no {@code EntityRemoveEvent},
 * so the narrowest seam is the mixin in {@code
 * mixin.dragon.DragonWishDespawnMixin}, which calls {@link
 * #onDragonDisappeared} at {@code onDespawn}'s RETURN - deliberately
 * AFTER the write DMZ itself performs there ({@code
 * setWeatherParameters(6000, 0, false, false)} on the summon
 * dimension - a no-op on derived dimensions): the pre-summon restore
 * overwrites it, the A108.2 restore-wins ruling (FLAGGED for the
 * owner - DMZ's clear is the concrete "weather changed during the
 * storm" case).</p>
 *
 * <p>Other citations: {@code ServerLevel#advanceWeatherCycle} runs its
 * countdown/flip/ramp block behind {@code dimensionType().
 * hasSkyLight()} - in the Nether (no skylight) and the End (has a
 * ceiling) the {@code Level} readers {@code isRaining()} ({@code
 * rainLevel > 0.2}) and {@code isThundering()} ({@code hasSkyLight
 * && !hasCeiling && thunderLevel >= 0.9}) read FALSE regardless, so
 * with the owner's ruling those dimensions never see a summon anyway.
 * Because a live overworld storm would otherwise expire on vanilla's
 * 6000-tick thunder duration long before a dragon leaves, {@link
 * #onServerTick} re-rolls it every {@link #REFRESH_INTERVAL} ticks
 * while any hold is live - A108.2's "till the dragon disappears" (the
 * presentation path needs no re-roll: its levels hold until the
 * session ends).</p>
 */
public final class StormWeather {

    /** Ticks per storm roll - refreshed while any hold is live. */
    private static final int STORM_TICKS = 6000;
    /** Ticks between re-rolls of a live overworld storm. */
    private static final int REFRESH_INTERVAL = 20;
    /** The vanilla per-tick weather ramp step. */
    private static final float RAMP_STEP = 0.01F;
    /** Ticks between presentation re-syncs (covers mid-storm joiners). */
    private static final int RESYNC_INTERVAL = 100;

    /**
     * The persisted weather a hold interrupted, read as the RAW
     * {@link LevelData} flags (not the ramped {@code isRaining()}
     * level, which lags a flip by up to ~100 ticks and thresholds at
     * 0.2/0.9). Null on the presentation path - there the pre-summon
     * presentation is the clear state the restore snaps back to.
     *
     * @param raining the dimension's raining flag at snapshot time
     * @param thundering the dimension's thundering flag at snapshot time
     */
    private record Weather(boolean raining, boolean thundering) {
    }

    /** One dimension's holds: the snapshot, the refcount and the
     * presentation levels the packet stream drives. */
    private static final class Hold {
        private final Weather saved;
        private int count;
        private float rainLevel;
        private float thunderLevel;

        Hold(Weather saved) {
            this.saved = saved;
        }
    }

    /** Live holds keyed by dimension (the ServerLevel identity). */
    private static final Map<ServerLevel, Hold> HOLDS =
            new ConcurrentHashMap<>();

    private StormWeather() {
    }

    /**
     * Takes or joins the storm in {@code level}: the first hold
     * snapshots its weather (the owner path) or opens the presentation
     * session (every other dimension), every later hold (a second
     * dragon, a tribulation during the summon's storm) just counts -
     * the storm is rolled either way, so a joined storm keeps running.
     *
     * @param level the dimension the balls were used in
     */
    public static void begin(ServerLevel level) {
        Hold hold = HOLDS.compute(level, (key, existing) -> {
            Hold next = existing == null
                    ? new Hold(isWeatherOwner(key)
                            ? new Weather(key.getLevelData().isRaining(),
                                    key.getLevelData().isThundering())
                            : null)
                    : existing;
            next.count++;
            return next;
        });
        if (hold.saved != null) {
            roll(level);
        } else {
            broadcast(level, ClientboundGameEventPacket.START_RAINING,
                    0.0F);
        }
    }

    /**
     * Releases one hold in {@code level}: while any hold remains the
     * storm keeps running untouched, and the last release restores the
     * FIRST hold's state (the owner path mirrors WeatherCommand's
     * shapes - a saved rain restarts with a natural duration, a saved
     * clear with the clear delay; the presentation path snaps back to
     * the clear state its players had before). A release with no hold
     * (a dragon that outlived a server restart) is a no-op rather than
     * a spurious restore.
     *
     * @param level the dimension the summon happened in
     */
    public static void end(ServerLevel level) {
        Hold[] released = new Hold[1];
        HOLDS.computeIfPresent(level, (key, hold) -> {
            hold.count--;
            if (hold.count > 0) {
                return hold;
            }
            released[0] = hold;
            return null;
        });
        Hold hold = released[0];
        if (hold == null) {
            return;
        }
        if (hold.saved != null) {
            restore(level, hold.saved);
        } else {
            broadcast(level, ClientboundGameEventPacket.STOP_RAINING,
                    0.0F);
            broadcast(level, ClientboundGameEventPacket.RAIN_LEVEL_CHANGE,
                    0.0F);
            broadcast(level,
                    ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE, 0.0F);
        }
    }

    /**
     * How many holders the dimension's storm currently has - the
     * bookkeeping pin the gametest drives the ownership semantics
     * with.
     *
     * @param level the dimension to ask
     * @return the live hold count (0 = no storm of ours)
     */
    public static int holds(ServerLevel level) {
        Hold hold = HOLDS.get(level);
        return hold == null ? 0 : hold.count;
    }

    /**
     * Canon A108.1's start: DMZ posts {@code DragonSummonedEvent} to
     * {@code MinecraftForge.EVENT_BUS} from {@code DragonBallBlock}'s
     * use path AFTER the dragon entity exists and the balls are
     * consumed (javap-cited), so this listener - registered on the
     * same bus - fires exactly when the balls are used and the dragon
     * appears, in the dimension the balls were used in.
     *
     * @param event DMZ's summon event (level is the summon dimension)
     */
    public static void onDragonSummoned(DMZEvent.DragonSummonedEvent event) {
        begin(event.getLevel());
    }

    /**
     * Canon A108.2's end: the dragon disappeared - DMZ's own despawn
     * handler has finished (including its weather write, which this
     * release then overwrites with the pre-summon restore). Called
     * from the {@code DragonWishDespawnMixin} on every
     * {@code DragonWishEntity} whose despawn DMZ itself acknowledges;
     * a release with no hold (a dimension reloaded since the summon)
     * is a no-op.
     *
     * @param level the dimension the dragon vanished from
     */
    public static void onDragonDisappeared(ServerLevel level) {
        end(level);
    }

    /**
     * Keeps the storms alive for as long as their holds are: the
     * owner's storm is re-rolled past vanilla's own thunder duration,
     * and the presentation sessions step their levels up at vanilla's
     * ramp (the client has no self-ramp - the packets ARE the ease)
     * and re-sync periodically so a player joining mid-storm sees it
     * too. Empty map is the common case and costs one emptiness check
     * per tick.
     *
     * @param event the server tick
     */
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || HOLDS.isEmpty()) {
            return;
        }
        long tick = event.getServer().getTickCount();
        HOLDS.forEach((level, hold) -> {
            if (hold.saved != null) {
                if (tick % REFRESH_INTERVAL == 0) {
                    roll(level);
                }
            } else {
                stepPresentation(level, hold, tick);
            }
        });
    }

    /**
     * Drops every hold when the server stops: the snapshots are
     * in-memory bookkeeping, and a restarted server must begin from a
     * clean map (the restored weather itself lives in the dimension's
     * own save).
     *
     * @param event the server-stopped event
     */
    public static void onServerStopped(ServerStoppedEvent event) {
        HOLDS.clear();
    }

    /**
     * Rolls the owner's storm in WeatherCommand's thunder shape (clear
     * lock 0, both timers set, raining and thundering on) - the same
     * write the A106.4 tribulation used, now shared.
     *
     * @param level the dimension to storm
     */
    private static void roll(ServerLevel level) {
        level.setWeatherParameters(0, STORM_TICKS, true, true);
    }

    /**
     * Steps the presentation session's levels toward full storm the
     * way the server's own cycle ramps them (0.01 per tick, one packet
     * per changed level), re-syncing periodically so a player who
     * joins mid-storm is covered too.
     *
     * @param level the dimension whose players see the session
     * @param hold the session's hold
     * @param tick the current server tick count
     */
    private static void stepPresentation(ServerLevel level, Hold hold,
            long tick) {
        if (hold.rainLevel < 1.0F) {
            hold.rainLevel = Math.min(1.0F, hold.rainLevel + RAMP_STEP);
            broadcast(level, ClientboundGameEventPacket.RAIN_LEVEL_CHANGE,
                    hold.rainLevel);
        }
        if (hold.thunderLevel < 1.0F) {
            hold.thunderLevel =
                    Math.min(1.0F, hold.thunderLevel + RAMP_STEP);
            broadcast(level,
                    ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE,
                    hold.thunderLevel);
        }
        if (hold.rainLevel >= 1.0F
                && tick % RESYNC_INTERVAL == 0) {
            broadcast(level, ClientboundGameEventPacket.RAIN_LEVEL_CHANGE,
                    hold.rainLevel);
            broadcast(level,
                    ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE,
                    hold.thunderLevel);
        }
    }

    /**
     * Puts the interrupted weather back, mirroring {@code
     * WeatherCommand}'s own shapes: a saved rain restarts with a
     * natural rain/thunder duration, a saved clear with the clear
     * delay. The prior countdown itself is not restorable (the seam
     * writes one value to both timers - FLAG, same as A106.4).
     *
     * @param level the dimension to settle
     * @param saved the snapshot the first hold took
     */
    private static void restore(ServerLevel level, Weather saved) {
        if (saved.raining()) {
            int duration = (saved.thundering()
                    ? ServerLevel.THUNDER_DURATION
                    : ServerLevel.RAIN_DURATION).sample(level.getRandom());
            level.setWeatherParameters(0, duration, true, saved.thundering());
        } else {
            level.setWeatherParameters(
                    ServerLevel.RAIN_DELAY.sample(level.getRandom()),
                    0, false, false);
        }
    }

    /**
     * Whether this dimension's {@code LevelData} is the writable one:
     * on 1.20.1 only the overworld's data carries weather (every other
     * dimension wraps a no-op-setter {@code DerivedLevelData} - byte
     * citations in the class javadoc), so only here can the vanilla
     * storm be rolled.
     *
     * @param level the dimension a summon happened in
     * @return true when the vanilla weather write lands
     */
    private static boolean isWeatherOwner(ServerLevel level) {
        return level == level.getServer().overworld();
    }

    /**
     * Sends one weather game-event to EXACTLY this dimension's
     * players - the same dimension-scoped primitive vanilla's own
     * cycle uses, so a storm in one dimension can never reach another
     * dimension's clients.
     *
     * @param level the dimension whose players receive the event
     * @param type the game-event type
     * @param value the event's parameter
     */
    private static void broadcast(ServerLevel level,
            ClientboundGameEventPacket.Type type, float value) {
        level.getServer().getPlayerList().broadcastAll(
                new ClientboundGameEventPacket(type, value),
                level.dimension());
    }
}
//?}
