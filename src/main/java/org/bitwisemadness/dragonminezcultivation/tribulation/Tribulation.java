//? if forge {
package org.bitwisemadness.dragonminezcultivation.tribulation;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.network.BreakthroughC2S;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The heavenly tribulation behind a breakthrough (canons A106,
 * A106.1, A106.2, A106.3, A106.4): pressing the Cultivation screen's
 * Breakthrough button calls {@link #begin}, which re-checks A106.3's
 * sky preconditions and the canBreakthrough gate, rolls a
 * thunderstorm over the attempt (the prior weather saved and restored
 * around it), then strikes on a cadence until the count runs out -
 * {@link #strikesFor} is the A106.1 count (target realm reading (a),
 * FLAGGED), {@link #strikeDamage} the A106 scaling (vanilla's
 * {@code LightningBolt} default 5.0F, raised by the tribulant's realm
 * and grade - numbers FLAGGED). Surviving every strike runs the
 * existing {@link BreakthroughC2S#attemptBreakthrough} seam; dying
 * during the window (the A106.2 fail - lightning or otherwise, FLAG:
 * owner default names lightning death) drops the track to grade 1 of
 * the CURRENT realm (raw-XP progress 0 - the A79 floor of grade 1,
 * realm preserved) and restores the weather either way.
 *
 * <p>Citations (javap on the 1.20.1-47.4.18 artifacts): the strike
 * spawns {@code LightningBolt} and calls its public
 * {@code setDamage(float)} (field default {@code 5.0F}) so vanilla's
 * own tick applies OUR scaled number; the storm uses
 * {@code ServerLevel#setWeatherParameters(int, int, boolean, boolean)}
 * with {@code WeatherCommand}'s exact shapes (thunder: {@code (0,
 * duration, true, true)}; restore-rain: {@code (0, duration, true,
 * false)}; restore-clear: {@code (RAIN_DELAY, 0, false, false)}).
 * The prior countdown cannot be restored through that seam - it
 * writes one value to BOTH rainTime and thunderTime - so a saved
 * rain/thunder restarts with fresh natural durations (FLAG).</p>
 */
public final class Tribulation {

    /** Ticks between strikes (FLAG: owner feel). */
    private static final int STRIKE_INTERVAL = 60;
    /** Storm length in ticks - long enough for the longest count (FLAG). */
    private static final int STORM_TICKS = 6000;

    /** The weather the attempt interrupted, to put back on resolve. */
    private record Weather(boolean raining, boolean thundering) {
    }

    /** One tribulation in flight, keyed by the tribulant's UUID. */
    private static final class Active {
        private final Track track;
        private final Weather weather;
        private int strikesLeft;
        private long nextStrikeAt;

        Active(Track track, Weather weather, int strikesLeft,
               long nextStrikeAt) {
            this.track = track;
            this.weather = weather;
            this.strikesLeft = strikesLeft;
            this.nextStrikeAt = nextStrikeAt;
        }
    }

    private static final Map<UUID, Active> ACTIVE = new ConcurrentHashMap<>();

    private Tribulation() {
    }

    /**
     * Canon A106.1, default reading (a) FLAGGED: breaking INTO realm
     * N strikes N times - the realm index being attempted is the
     * count. Reading (b) (one strike per band crossed) is the
     * alternative the owner flagged.
     *
     * @param targetRealm the 1-based realm the attempt breaks into
     * @return how many strikes the tribulation throws
     */
    public static int strikesFor(int targetRealm) {
        return Math.max(1, targetRealm);
    }

    /**
     * Canon A106's damage scaling: vanilla's lightning bolt default
     * ({@code LightningBolt.damage = 5.0F}, cited) raised by the
     * tribulant's realm and grade - realm dominates, grade adds.
     * FLAGGED numbers for the owner.
     *
     * @param realm the tribulant's current 1-based realm
     * @param grade the tribulant's current grade (1-based)
     * @return the bolt's damage
     */
    public static float strikeDamage(int realm, int grade) {
        return 5.0F * (1.0F
                + 0.5F * Math.max(0, realm - 1)
                + 0.25F * Math.max(0, grade - 1));
    }

    /**
     * Begins one tribulation (the button's server entry): A106.3's
     * sky preconditions and the canBreakthrough gate must hold, one
     * tribulation per player at a time, the prior weather is saved,
     * the storm rolls (WeatherCommand's thunder shape) and the strike
     * schedule starts.
     *
     * @param player the would-be tribulant
     * @param track the track breaking through
     * @return true when the tribulation started
     */
    public static boolean begin(Player player, Track track) {
        if (player == null || track == null
                || !BreakthroughC2S.attemptAllowed(
                        player.level(), player.blockPosition())) {
            return false;
        }
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
        if (data == null || !data.canBreakthrough(track)
                || !(player.level() instanceof ServerLevel level)) {
            return false;
        }
        if (ACTIVE.containsKey(player.getUUID())) {
            return false;
        }
        int targetRealm = data.tier(track) + 2;
        ACTIVE.put(player.getUUID(), new Active(track,
                new Weather(level.isRaining(), level.isThundering()),
                strikesFor(targetRealm),
                level.getGameTime() + STRIKE_INTERVAL));
        level.setWeatherParameters(0, STORM_TICKS, true, true);
        return true;
    }

    /**
     * The cadence: one strike per {@link #STRIKE_INTERVAL} ticks per
     * active tribulation, the last strike resolving through
     * {@link #resolve}. A disconnected tribulant drops out (their
     * storm expires on the storm's own length - FLAG).
     *
     * @param event the server tick
     */
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        long now = server.getTickCount();
        Iterator<Map.Entry<UUID, Active>> iterator =
                ACTIVE.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Active> entry = iterator.next();
            Active active = entry.getValue();
            // Cadence first: between strikes nothing is looked up, so
            // a not-yet-listed holder (a gametest mock) is untouched
            // until its first strike is actually due.
            if (now < active.nextStrikeAt) {
                continue;
            }
            ServerPlayer player =
                    server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || player.hasDisconnected()) {
                // The holder is gone: drop the attempt; their storm
                // expires on the storm's own length (FLAG).
                iterator.remove();
                continue;
            }
            strike(player, active);
            if (active.strikesLeft <= 1) {
                iterator.remove();
                resolve(player, active);
            } else {
                active.strikesLeft--;
                active.nextStrikeAt = now + STRIKE_INTERVAL;
            }
        }
    }

    /**
     * One strike: a vanilla {@code LightningBolt} at the tribulant
     * carrying OUR scaled damage (the public {@code setDamage} seam -
     * vanilla's tick applies it to the box, which the tribulant
     * stands in; FLAG: bystanders in the box take it too).
     *
     * @param player the tribulant
     * @param active the tribulation's state
     */
    private static void strike(ServerPlayer player, Active active) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
        int realm = data == null ? 1 : data.tier(active.track) + 1;
        int grade = data == null ? 1 : data.gradeIndex(active.track) + 1;
        LightningBolt bolt = new LightningBolt(EntityType.LIGHTNING_BOLT,
                level);
        BlockPos pos = player.blockPosition();
        bolt.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        bolt.setDamage(strikeDamage(realm, grade));
        level.addFreshEntity(bolt);
    }

    /**
     * Survival: the count ran out - restore the weather, run the
     * breakthrough action (the same seam the gametest pins) and speak
     * the realm line.
     *
     * @param player the surviving tribulant
     * @param active the tribulation's state
     */
    private static void resolve(ServerPlayer player, Active active) {
        restoreWeather(player, active.weather);
        if (BreakthroughC2S.attemptBreakthrough(player, active.track)) {
            BreakthroughC2S.speak(player, active.track);
        }
    }

    /**
     * Canon A106.2: dying during the window fails the attempt - the
     * track drops to grade 1 of the CURRENT realm (raw-XP progress 0,
     * the A79 floor of grade 1; the realm tier is untouched), the
     * weather is restored and the fail line speaks (wording FLAGGED).
     * The write lands on the dying player's capability and survives
     * the respawn through CultivationData.onPlayerClone's copyFrom.
     *
     * @param event the death
     */
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        Active active = ACTIVE.remove(player.getUUID());
        if (active == null) {
            return;
        }
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
        if (data != null) {
            data.setLayerProgress(active.track, 0.0D);
        }
        restoreWeather(player, active.weather);
        // The line is feedback, never the state change - and gametest
        // mocks carry neither a ServerPlayer nor a connection.
        if (player instanceof ServerPlayer serverPlayer
                && serverPlayer.connection != null) {
            serverPlayer.sendSystemMessage(Component.translatable(
                    "message.dragonminez_cultivation.tribulation_failed",
                    Component.translatable(active.track.labelKey())));
        }
    }

    /**
     * Ends a started tribulation on the survival path - public for the
     * gametest to drive the SAME resolve the tick loop runs (weather
     * restore + advance + line).
     *
     * @param player the tribulant
     * @param track the track that began the attempt
     * @return true when the breakthrough happened
     */
    public static boolean resolve(Player player, Track track) {
        Active active = ACTIVE.remove(player.getUUID());
        if (active == null || active.track != track) {
            return false;
        }
        restoreWeather(player, active.weather);
        boolean advanced = BreakthroughC2S.attemptBreakthrough(player, track);
        if (advanced && player instanceof ServerPlayer serverPlayer) {
            BreakthroughC2S.speak(serverPlayer, track);
        }
        return advanced;
    }

    /**
     * Whether this player's tribulation is in flight (bookkeeping pin).
     *
     * @param player the player to ask
     * @return true while strikes remain
     */
    public static boolean isActive(Player player) {
        return player != null && ACTIVE.containsKey(player.getUUID());
    }

    /**
     * Puts the interrupted weather back, mirroring WeatherCommand's
     * own shapes (cited): a saved rain restarts with a natural rain
     * duration, a saved clear with the clear delay - the exact prior
     * countdown is not restorable through setWeatherParameters (it
     * writes one value to both rainTime and thunderTime - FLAG).
     *
     * @param player the resolving tribulant
     * @param weather the snapshot begin took
     */
    private static void restoreWeather(Player player, Weather weather) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (weather.raining()) {
            int duration = (weather.thundering()
                    ? ServerLevel.THUNDER_DURATION
                    : ServerLevel.RAIN_DURATION).sample(player.getRandom());
            level.setWeatherParameters(0, duration, true, weather.thundering());
        } else {
            level.setWeatherParameters(
                    ServerLevel.RAIN_DELAY.sample(player.getRandom()),
                    0, false, false);
        }
    }
}
//?}
