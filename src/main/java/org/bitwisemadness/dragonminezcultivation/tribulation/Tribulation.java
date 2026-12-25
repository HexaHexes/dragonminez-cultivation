//? if forge {
package org.bitwisemadness.dragonminezcultivation.tribulation;

import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.TriggerAnimationS2C;
import com.yami.dmzsparking.meditation.Meditation;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.network.PacketDistributor;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.mixin.meditation.MeditationStopInvoker;
import org.bitwisemadness.dragonminezcultivation.network.BreakthroughC2S;
import org.bitwisemadness.dragonminezcultivation.network.CultivationNetwork;
import org.bitwisemadness.dragonminezcultivation.network.StormStrikeS2C;
import org.bitwisemadness.dragonminezcultivation.network.TribulationLockS2C;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.weather.StormWeather;
import org.bitwisemadness.dragonminezcultivation.weather.StormZones;

/**
 * The heavenly tribulation behind a breakthrough (canons A106,
 * A106.1, A106.2, A106.3, A106.4, A111): pressing the Cultivation
 * screen's Breakthrough button calls {@link #begin}, which re-checks
 * A106.3's sky preconditions and the canBreakthrough gate, rolls a
 * thunderstorm over the attempt (the shared per-dimension seam - the
 * prior weather saved and restored around it), locks the tribulant
 * to the meditation pose and their anchor (A111), then strikes on a
 * cadence until the count runs out - {@link #strikesFor} is the
 * A106.1 count (target realm reading (a), FLAGGED), {@link
 * #strikeDamage} the A106 scaling (vanilla's {@code LightningBolt}
 * default 5.0F, raised by the tribulant's realm and grade - numbers
 * FLAGGED). Surviving every strike runs the existing {@link
 * BreakthroughC2S#attemptBreakthrough} seam; dying during the window
 * (the A106.2 fail - lightning or otherwise, FLAG: owner default
 * names lightning death) drops the track to grade 1 of the CURRENT
 * realm (raw-XP progress 0 - the A79 floor of grade 1, realm
 * preserved) and restores the weather either way.
 *
 * <p><b>Owner rulings on the storm (this canon):</b> a tribulation
 * triggers REGARDLESS of the current weather - A106.3's gate reads
 * skylight exposure only ({@code hasSkyLight} + {@code canSeeSky},
 * cited in {@code BreakthroughC2S}), never {@code isRaining}/
 * {@code isThundering}, and the seam's snapshot simply captures
 * whatever weather holds when the attempt begins. One tribulation
 * per player at a time (the single-tribulation guard in {@link
 * #begin}). Multiple simultaneous tribulants share one storm per
 * dimension: holds are refcounted on the {@link StormWeather} seam
 * and the weather restores only when the LAST hold in that dimension
 * lets go - the first starter's snapshot owns the restore (A108.3),
 * so no tribulant can cut another's storm short.</p>
 *
 * <p><b>Owner ruling - the timeout:</b> an attempt cannot outlive
 * its own schedule. The tick loop expires an attempt whose deadline
 * ({@link #TIMEOUT_TICKS}, FLAG) has passed, releasing the bar, the
 * storm hold, the pose and the lock WITHOUT the A106.2 penalty - a
 * timeout is not a death, the realm and its grade progress are
 * untouched (the belt for a wedged cadence; the normal paths still
 * end the attempt by count long before it can fire).</p>
 *
 * <p>Canon A111: while the tribulation runs, the tribulant is locked
 * to the MEDITATION POSE, keeps their ki charge and transform, and
 * cannot move from their position. The pose rides the exact seam a
 * Sparking meditation session uses (cited, javap on the pinned
 * dmzsparking 9657085 mapped jar): {@code Meditation.start} builds
 * {@code new TriggerAnimationS2C(uuid, AnimationType.KI_ANIMATION,
 * variant=1, entityId=-1, "base.meditation")} and pushes it through
 * {@code NetworkHandler.sendToTrackingEntityAndSelf} (its {@code pose}
 * helper, bytecode 0-18); its {@code stop} clears with
 * {@code AnimationType.KI_ANIMATION_STOP, variant=0, entityId=-1, ""}
 * (bytecode 26-46); its {@code onStartTracking} re-sends the pose to
 * every new viewer through {@code sendToPlayer}. The client half is
 * DMZ's own driver ({@code ClientPacketHandler.handleTriggerAnimationPacket}
 * - {@code KiAnimations.resolve(payload)} into
 * {@code IPlayerAnimatable.dragonminez$playKiAnimation(name, loop)},
 * the stop type into {@code dragonminez$stopKiAnimation}), so this
 * class only ever constructs and sends the same packets server-side;
 * the animation is client-render state, mirrored from the server
 * through DMZ's existing sync path. A Sparking sit running when the
 * tribulation begins is stopped first (package-private
 * {@code Meditation.stop}, invoked through
 * {@link MeditationStopInvoker}, reason wording FLAGGED): the sit's
 * own stop clears the shared ki animation, and its hurt hook would
 * fire on the first strike anyway - the tribulation replaces the sit.
 *
 * <p>The movement lock is server-authoritative on the seam vanilla's
 * own movement rules live in (cited, javap on the 1.20.1-47.4.18
 * artifacts): {@code ServerGamePacketListenerImpl.handleMovePlayer}
 * applies every client move packet, and
 * {@code ServerboundMovePlayerPacket#hasPosition()} splits position
 * from rotation - the gate mixin
 * {@code mixin/tribulation/ServerMoveGateMixin} cancels only
 * position-bearing packets, so looking around stays free. A
 * {@code TickEvent.PlayerTickEvent} pin zeroes the tribulant's
 * {@code deltaMovement} and teleports them back onto the anchor when
 * server-side physics (strike knockback) drift them off it. The
 * client mirror ({@code client/TribulationClient}) zeroes the local
 * player's motion and re-anchors each tick so vanilla's local
 * prediction never drifts - FLAG: without it the rejected packets
 * would rubber-band; with it a jump impulse can still show a
 * one-tick nudge before the guard catches it.
 *
 * <p>Canon A106.4 (owner recheck delta): the storm restores on EVERY
 * end path - the survival resolves, the death fail, the tick loop's
 * holder-gone drop, the logout drop and the owner-ruled timeout -
 * through the shared seam's hold release, so a disconnect can never
 * leave the storm running over an empty sky (and with refcounting,
 * "restore" means "when the dimension's last hold ends"). The
 * server-restart case stays a FLAG: the in-memory table dies with
 * the server (the storm's own level-data countdown survives it);
 * persistence is a separate decision, not implemented here.
 *
 * <p>Canon A115 rides the SAME lifecycle hooks: {@link #begin} opens
 * the attempt's {@link ServerBossEvent} boss bar (named for the
 * tribulation, full) beside the storm roll, {@link #strikeOnce} drops
 * it one notch per delivered strike
 * ({@link TribulationBossBar#onStrikeDelivered}), and every end path
 * ends it - the two survival resolves ({@link #resolve(Player, Track)}
 * and the private one the last strike runs), the A106.2 death fail
 * ({@link #onLivingDeath}), the tick loop's gone-holder drop ({@link
 * #drop}), the timeout ({@link #expire}) and the logout ({@link
 * #onPlayerLoggedOut}). A111 FLIPS the flagged relog semantics: the
 * logout now DROPS the attempt outright (bar, lock, pose and storm
 * hold with it), retiring A115's survive-and-re-add resume seam -
 * {@code TribulationBossBar#resume} and the login listener are gone,
 * exactly the one-line flip the A115 flag anticipated. One
 * tribulation = one bar: the single-tribulation guard below means
 * the bar map can never hold two entries for one holder.</p>
 *
 * <p>Storm citations (javap on the 1.20.1-47.4.18 artifacts): the
 * strike's damage is the bolt's own call shape ({@code
 * Entity#thunderHit} runs {@code hurt(damageSources().lightningBolt(),
 * bolt.getDamage())} - applied directly here, with the bolt's server
 * side effects - fire, rods, copper, conversions - excluded by the
 * owner's ruling); the storm and its restore are
 * the shared {@link StormWeather} seam (canon A108.3 - factored out
 * of this class so a tribulation during a dragon summon JOINS that
 * storm instead of racing it over the same two booleans): the roll is
 * WeatherCommand's thunder shape, the restore the first holder's
 * snapshot; the prior countdown cannot be restored through
 * {@code ServerLevel#setWeatherParameters} - it writes one value to
 * BOTH rainTime and thunderTime - so a saved rain/thunder restarts
 * with fresh natural durations (FLAG, on the seam).</p>
 */
public final class Tribulation {

    /** Ticks between strikes (FLAG: owner feel). */
    private static final int STRIKE_INTERVAL = 60;

    /**
     * Ticks one attempt may run before the loop expires it (the
     * owner's timeout ruling; FLAG: 6000 = five minutes, the storm's
     * own length - the longest real count, twelve strikes at sixty
     * ticks, ends in well under a minute of it).
     */
    private static final int TIMEOUT_TICKS = 6000;

    /** The pose a meditation session plays, verbatim from Sparking's. */
    private static final String MEDITATION_POSE = "base.meditation";

    /** Server-position drift (squared blocks) the tick pin snaps back. */
    private static final double ANCHOR_SNAP_SQR = 1.0D / 256.0D;

    /** One tribulation in flight, keyed by the tribulant's UUID. */
    private static final class Active {
        private final Track track;
        /** The dimension the storm was rolled in - restored even if the
         * tribulant portals away before resolving. */
        private final ServerLevel level;
        /** The spot the tribulation holds the tribulant on (A111). */
        private final Vec3 anchor;
        /** The 1-based realm the attempt breaks into (A106.1): the
         * strike total derives from it ({@link #strikesFor}) and the
         * A115 bar derives its name and full height from it. */
        private final int targetRealm;
        /** The owner-ruled timeout: ticks past {@link #startedAt} the
         * attempt may survive (production passes {@link
         * #TIMEOUT_TICKS}; the timeout pin drives a short one). */
        private final int timeoutTicks;
        /** The server-tick count the attempt began on - the timeout's
         * clock (the SAME clock the cadence reads, so a loaded world's
         * getGameTime/getTickCount skew cannot wedge the schedule). */
        private final long startedAt;
        private int strikesLeft;
        private long nextStrikeAt;

        Active(Track track, ServerLevel level, Vec3 anchor,
               int targetRealm, int timeoutTicks, long startedAt,
               int strikesLeft, long nextStrikeAt) {
            this.track = track;
            this.level = level;
            this.anchor = anchor;
            this.targetRealm = targetRealm;
            this.timeoutTicks = timeoutTicks;
            this.startedAt = startedAt;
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
     * Begins one tribulation with the production timeout ({@link
     * #TIMEOUT_TICKS}) - the button's server entry.
     *
     * @param player the would-be tribulant
     * @param track the track breaking through
     * @return true when the tribulation started
     */
    public static boolean begin(Player player, Track track) {
        return begin(player, track, TIMEOUT_TICKS);
    }

    /**
     * Begins one tribulation (the button's server entry): A106.3's
     * sky preconditions and the canBreakthrough gate must hold -
     * skylight exposure only, never the current weather (the owner's
     * ruling: a tribulation triggers in any weather, and the seam's
     * snapshot captures whatever holds) - one tribulation per player
     * at a time, the storm rolls through the shared seam, the pose
     * and the movement lock engage (A111) and the strike schedule
     * starts on the server-tick clock. A Sparking sit the tribulant
     * still holds is stopped first - its own stop clears the shared
     * ki animation and its hurt hook would end it on the first
     * strike anyway.
     *
     * <p>The timeout override is public for the same reason
     * {@link #strikeOnce} is: the gametest must drive the SAME begin
     * the button does, and the timeout pin needs a deadline short
     * enough to observe. Production only ever passes {@link
     * #TIMEOUT_TICKS} through {@link #begin(Player, Track)}.</p>
     *
     * @param player the would-be tribulant
     * @param track the track breaking through
     * @param timeoutTicks how many ticks the attempt may run
     * @return true when the tribulation started
     */
    public static boolean begin(Player player, Track track,
            int timeoutTicks) {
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
        // One tribulation per player at a time (the owner's ruling -
        // keyed by UUID, so it covers every track).
        if (ACTIVE.containsKey(player.getUUID())) {
            return false;
        }
        int targetRealm = data.tier(track) + 2;
        int strikes = strikesFor(targetRealm);
        // The cadence and the timeout read the SAME clock (the server
        // tick count) - begin used getGameTime before, which drifts on
        // loaded worlds (the A106 clock mismatch, retired here).
        long now = level.getServer().getTickCount();
        Active active = new Active(track, level, player.position(),
                targetRealm, timeoutTicks, now, strikes,
                now + STRIKE_INTERVAL);
        ACTIVE.put(player.getUUID(), active);
        // Canon A115: the attempt's boss bar - full at the start, one
        // notch per delivered strike below. The bar and the storm share
        // this begin moment and are otherwise independent systems.
        TribulationBossBar.begin(player, track, targetRealm, strikes);
        // Canon A108.3: the shared per-dimension storm - a tribulation
        // during a dragon summon JOINS that storm (one hold more), the
        // first holder's snapshot owns the restore (multi-tribulant too).
        StormWeather.begin(level);
        // Canon A111 follow-up (owner ruling: GLOBAL zone list): the
        // zone rides the list to every client, which presents its
        // rain and thunder only inside the radius (StormZones).
        StormZones.open(player);
        // Canon A111: the pose and the lock engage at begin.
        if (player instanceof ServerPlayer serverPlayer) {
            // A live sit's stop would clear the shared ki animation
            // (and its hurt hook fires on the first strike anyway),
            // so the tribulation replaces the sit.
            if (Meditation.meditating(player.getUUID())) {
                MeditationStopInvoker.cultivation$stop(serverPlayer,
                        "tribulation", true);
            }
            NetworkHandler.sendToTrackingEntityAndSelf(pose(serverPlayer),
                    serverPlayer);
            sendLock(serverPlayer, active.anchor);
        }
        return true;
    }

    /**
     * The cadence: one strike per {@link #STRIKE_INTERVAL} ticks per
     * active tribulation, the last strike resolving through
     * {@link #strikeOnce}. An attempt past its timeout expires
     * through {@link #expire} (the owner's ruling) and a
     * disconnected tribulant drops out through {@link #drop} - both
     * release the storm hold, so the weather restores when the last
     * hold in the dimension ends.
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
            // The owner's timeout ruling: an attempt cannot outlive
            // its own schedule. Checked before the cadence so a wedged
            // schedule still expires.
            if (now - active.startedAt > active.timeoutTicks) {
                expire(entry.getKey(), active, server);
                continue;
            }
            // Cadence first: between strikes nothing is looked up, so
            // a not-yet-listed holder (a gametest mock) is untouched
            // until its first strike is actually due.
            if (now < active.nextStrikeAt) {
                continue;
            }
            ServerPlayer player =
                    server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || player.hasDisconnected()) {
                // The holder is gone: drop the attempt; the storm hold
                // releases with it (A106.4's delta - the restore fires
                // when the dimension's last hold ends).
                drop(entry.getKey());
                continue;
            }
            strikeOnce(player);
        }
    }

    /**
     * The A111 server pin: a tribulant's motion is zeroed every tick
     * and server-side drift (strike knockback, pushes) is snapped back
     * onto the anchor - the packet gate above stops the client's move
     * packets, this stops the server's own physics from moving the
     * tribulant. Rotation is never touched here.
     *
     * @param event the player tick
     */
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END
                || event.player.level().isClientSide()) {
            return;
        }
        Player player = event.player;
        Active active = ACTIVE.get(player.getUUID());
        if (active == null || player.isPassenger()) {
            return;
        }
        player.setDeltaMovement(Vec3.ZERO);
        if (player.distanceToSqr(active.anchor) > ANCHOR_SNAP_SQR) {
            player.teleportTo(active.anchor.x, active.anchor.y,
                    active.anchor.z);
        }
    }

    /**
     * The logout end (canon A115's bar seam + A111's flip): the bar
     * rides the CONNECTION, so it dies the moment the tribulant
     * disconnects - and the attempt DROPS with it now (the A115
     * flag's one-line flip, taken as A111's ruling): the storm hold
     * releases (A106.4's delta - the weather restores when the
     * dimension's last hold ends) and the pose/lock bookkeeping
     * clears. The pose-clearing packet has nobody left to reach
     * ({@code endPoseAndLock} skips a disconnected holder); the
     * relog spawns a fresh unposed, unheld holder either way - the
     * survive-and-re-add resume seam is retired.
     *
     * @param event the logout
     */
    public static void onPlayerLoggedOut(
            PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        Active active = ACTIVE.remove(player.getUUID());
        if (active == null) {
            return;
        }
        endAttempt(player.getUUID(), active, player);
    }

    /**
     * The pose's late-viewer sync, mirroring {@code Meditation.onStartTracking}
     * (cited in the class doc): a player who starts tracking a
     * tribulating holder receives the same pose packet directly, so
     * viewers who arrived after {@link #begin} see the pose too.
     *
     * @param event the tracking start
     */
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getTarget() instanceof ServerPlayer target)
                || !(event.getEntity() instanceof ServerPlayer tracker)) {
            return;
        }
        if (!ACTIVE.containsKey(target.getUUID())) {
            return;
        }
        NetworkHandler.sendToPlayer(pose(target), tracker);
    }

    /**
     * Drops every in-flight attempt when the server stops - the
     * {@link StormWeather#onServerStopped} pattern for static
     * in-memory bookkeeping: nothing can resolve against a stopped
     * server, and a restarted one must start from a clean table
     * (stale entries would otherwise block every future attempt
     * through the single-tribulation guard - FLAG: this also seals
     * the pre-existing leak where an attempt open at shutdown
     * survived into the next session). The bars clear themselves
     * through {@link TribulationBossBar#onServerStopped}.
     *
     * @param event the server-stopped event
     */
    public static void onServerStopped(ServerStoppedEvent event) {
        ACTIVE.clear();
    }

    /**
     * One strike as the cadence delivers it - the tick loop's body
     * factored out so the gametest drives the SAME delivery (the
     * {@link #resolve(Player, Track)} / {@link #drop} pattern): the
     * bolt spawns (A106.1), the A115 boss bar drops exactly one notch
     * ({@link TribulationBossBar#onStrikeDelivered} with the strikes
     * left AFTER this delivery), the count runs down, and the last
     * strike resolves through the survival path (which ends the bar
     * with the attempt).
     *
     * @param player the tribulant the strike lands on
     */
    public static void strikeOnce(Player player) {
        if (player == null) {
            return;
        }
        Active active = ACTIVE.get(player.getUUID());
        if (active == null) {
            return;
        }
        strike(player, active);
        if (active.strikesLeft <= 1) {
            ACTIVE.remove(player.getUUID());
            resolve(player, active);
        } else {
            active.strikesLeft--;
            active.nextStrikeAt = active.level.getServer().getTickCount()
                    + STRIKE_INTERVAL;
        }
    }

    /**
     * Drops a started tribulation - the tick loop's gone-holder
     * branch runs exactly this when a strike comes due with the
     * holder still absent (the A106 disconnect seam): the attempt
     * leaves the table, the A115 boss bar dies with it and the storm
     * hold releases (A106.4's delta - the pre-A111 code left the
     * storm to its own expiry here; the owner's ruling makes the
     * restore the seam's last-hold job).
     *
     * @param holder the tribulant's UUID
     */
    private static void drop(UUID holder) {
        Active active = ACTIVE.remove(holder);
        if (active == null) {
            return;
        }
        endAttempt(holder, active, null);
    }

    /**
     * The owner's timeout end: the attempt outlived its deadline -
     * everything the other end paths release is released here too
     * (bar, storm hold, pose, lock), WITHOUT the A106.2 penalty (a
     * timeout is not a death), and the holder is told why they were
     * let go (wording FLAGGED; a gone holder is simply dropped).
     *
     * @param holder the tribulant's UUID
     * @param active the expired attempt's state
     * @param server the ticking server (for the holder lookup)
     */
    private static void expire(UUID holder, Active active,
            MinecraftServer server) {
        if (ACTIVE.remove(holder) == null) {
            return;
        }
        ServerPlayer player = server.getPlayerList().getPlayer(holder);
        endAttempt(holder, active, player);
        if (player != null && player.connection != null) {
            player.sendSystemMessage(Component.translatable(
                    "message.dragonminez_cultivation.tribulation_expired"));
            announce(player, Component.translatable(
                    "message.dragonminez_cultivation."
                            + "tribulation_expired_title"),
                    Component.translatable(
                            "message.dragonminez_cultivation"
                                    + ".tribulation_expired"));
        }
    }

    /**
     * Canon A116's fail half: the vanilla title packet trio in our OWN
     * somber styling (the success rides Sparking's Discovery GOLD/YELLOW;
     * a death or expiry announced in celebration colors would read wrong,
     * so these packets are built here - title RED, subtitle DARK_RED).
     *
     * @param player the holder to announce to
     * @param title the RED headline
     * @param subtitle the DARK_RED detail line
     */
    private static void announce(ServerPlayer player, Component title,
            Component subtitle) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(
                10, 60, 20));
        player.connection.send(new ClientboundSetTitleTextPacket(
                title.copy().withStyle(ChatFormatting.RED)));
        player.connection.send(new ClientboundSetSubtitleTextPacket(
                subtitle.copy().withStyle(ChatFormatting.DARK_RED)));
    }

    /**
     * One strike - the self-contained shape (owner rulings: no fire
     * ticks, no lightning-rod mechanics): the vanilla bolt's own
     * damage call ({@code Entity#thunderHit} runs
     * {@code hurt(damageSources().lightningBolt(), damage)} - cited
     * from the mapped 1.20.1 sources) applied to the tribulant ALONE,
     * and NO {@code LightningBolt} entity in the level at all. The
     * side effects the entity's server tick carries are thereby all
     * absent: {@code spawnFire} (blocks and the tribulant),
     * {@code powerLightningRod}, {@code clearCopperOnLightningStrike},
     * the {@code thunderHit} conversions (pig, villager, creeper) and
     * the damage box whose reach would hit bystanders (the A106
     * bystander FLAG dies with it). The strike is DELIVERED when the
     * damage lands, and the A115 boss bar drops its one notch - the
     * strikes left AFTER this delivery drive the bar's progress
     * ({@code strikesLeft / strikeCount}, 0 on the last strike).
     *
     * @param player the tribulant
     * @param active the tribulation's state
     */
    private static void strike(Player player, Active active) {
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
        int realm = data == null ? 1 : data.tier(active.track) + 1;
        int grade = data == null ? 1 : data.gradeIndex(active.track) + 1;
        player.hurt(player.damageSources().lightningBolt(),
                strikeDamage(realm, grade));
        // The look: a strike broadcast to the storm zone - each
        // member's client spawns a LOCAL visual bolt whose client tick
        // is the whole vanilla presentation (column, flash, thunder).
        broadcastStrike(player);
        // Canon A115: delivered - the bar drops one notch.
        TribulationBossBar.onStrikeDelivered(player, active.strikesLeft - 1);
    }

    /**
     * The strike's look, broadcast to the storm zone: the audience is
     * Forge's {@code PacketDistributor.NEAR} at the zone radius
     * {@link StormZones#radius(ServerLevel)} - the same R the global
     * zone list ships, and the same geometry a real bolt entity would
     * have been sent through ({@code min(clientTrackingRange * 16,
     * viewDistance * 16)}, byte-cited from {@code ChunkMap}), so
     * nobody outside the zone ever receives a strike they could see.
     * The vanilla {@code PlayerList#broadcast} under NEAR measures
     * the FULL 3D distance (the entity tracker measures horizontal
     * only), which only ever SHRINKS the audience at extreme heights.
     * Mock holders carry a real {@code ServerLevel} with an empty
     * player list - the loop simply finds nobody.
     *
     * @param player the tribulant (the strike's position)
     */
    private static void broadcastStrike(Player player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 pos = player.position();
        int radius = (int) StormZones.radius(level);
        CultivationNetwork.CHANNEL.send(PacketDistributor.NEAR.with(
                        () -> new PacketDistributor.TargetPoint(pos.x,
                                pos.y, pos.z, radius, level.dimension())),
                new StormStrikeS2C(pos.x, pos.y, pos.z));
    }

    /**
     * Survival: the count ran out - the A115 bar ends with the
     * attempt, the pose and the lock release, the storm hold releases
     * (restore at the last hold), the breakthrough action runs (the
     * same seam the gametest pins) and the realm line speaks (only
     * for a holder that really carries a connection).
     *
     * @param player the surviving tribulant
     * @param active the tribulation's state
     */
    private static void resolve(Player player, Active active) {
        endAttempt(player.getUUID(), active, player);
        if (BreakthroughC2S.attemptBreakthrough(player, active.track)
                && player instanceof ServerPlayer serverPlayer) {
            BreakthroughC2S.speak(serverPlayer, active.track);
        }
    }

    /**
     * Canon A106.2: dying during the window fails the attempt - the
     * track drops to grade 1 of the CURRENT realm (raw-XP progress 0,
     * the A79 floor of grade 1; the realm tier is untouched), the
     * pose, the lock, the bar and the storm hold release (A111's fail
     * end) and the fail line speaks (wording FLAGGED).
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
        endAttempt(player.getUUID(), active, player);
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
        if (data != null) {
            data.setLayerProgress(active.track, 0.0D);
        }
        // The line is feedback, never the state change - and gametest
        // mocks carry neither a ServerPlayer nor a connection.
        if (player instanceof ServerPlayer serverPlayer
                && serverPlayer.connection != null) {
            serverPlayer.sendSystemMessage(Component.translatable(
                    "message.dragonminez_cultivation.tribulation_failed",
                    Component.translatable(active.track.labelKey())));
            announce(serverPlayer, Component.translatable(
                    "message.dragonminez_cultivation."
                            + "tribulation_failed_title"),
                    Component.translatable(
                            "message.dragonminez_cultivation"
                                    + ".tribulation_failed",
                            Component.translatable(
                                    active.track.labelKey())));
        }
    }

    /**
     * Ends a started tribulation on the survival path - public for the
     * gametest to drive the SAME resolve the tick loop runs (lock and
     * pose release + weather restore + advance + line).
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
        endAttempt(player.getUUID(), active, player);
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
     * The A111 movement gate - the seam
     * {@code mixin/tribulation/ServerMoveGateMixin} consults for every
     * client move packet: true exactly while this player's
     * tribulation is in flight, so position-bearing packets are
     * refused and rotation-only packets (looking around) flow.
     *
     * @param player the packet's holder
     * @return true while the tribulation holds them
     */
    public static boolean movementLocked(Player player) {
        return player != null && ACTIVE.containsKey(player.getUUID());
    }

    /**
     * Every end path's shared body (canon A115 + A111 + A106.4's
     * delta): the attempt's boss bar dies, the storm hold releases
     * (the weather restores when the dimension's LAST hold ends - the
     * owner's multi-tribulant ruling), the tribulant's zone leaves
     * the global list (the A111 follow-up - clients drop theirs on
     * the empty update) and the pose/lock bookkeeping clears. A null
     * holder (the drop paths) skips only the packets; the bar, the
     * storm release and the zone close are UUID/level-driven and
     * always run.
     *
     * @param holder the tribulant's UUID
     * @param active the ending attempt's state
     * @param player the tribulant (null on the drop paths)
     */
    private static void endAttempt(UUID holder, Active active,
            Player player) {
        TribulationBossBar.end(holder);
        StormWeather.end(active.level);
        StormZones.close(holder);
        endPoseAndLock(player);
    }

    /**
     * Releases the pose and the lock (every end path: survival
     * resolve, death fail, drop, logout, timeout). Mock holders carry
     * neither a connection nor a client - the packets are simply
     * skipped there; a disconnected holder's packets have nobody left
     * to reach and are skipped too.
     *
     * @param player the tribulant whose attempt ended
     */
    private static void endPoseAndLock(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (serverPlayer.connection != null
                && !serverPlayer.hasDisconnected()) {
            NetworkHandler.sendToTrackingEntityAndSelf(
                    stopPose(serverPlayer), serverPlayer);
            CultivationNetwork.CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> serverPlayer),
                    new TribulationLockS2C(false, 0.0D, 0.0D, 0.0D));
        }
    }

    /**
     * The pose packet, Sparking's {@code Meditation.pose} shape
     * verbatim (cited in the class doc): the ki-animation type,
     * variant 1 (the client's loop flag), entity -1, the meditation
     * animation - sent to the tribulant and everyone tracking them.
     *
     * @param player the tribulant
     * @return the packet
     */
    private static TriggerAnimationS2C pose(ServerPlayer player) {
        return new TriggerAnimationS2C(player.getUUID(),
                TriggerAnimationS2C.AnimationType.KI_ANIMATION, 1, -1,
                MEDITATION_POSE);
    }

    /**
     * The pose-clear packet, Sparking's {@code Meditation.stop} shape
     * verbatim (cited in the class doc): the ki-animation-stop type,
     * variant 0, entity -1, empty payload.
     *
     * @param player the tribulant
     * @return the packet
     */
    private static TriggerAnimationS2C stopPose(ServerPlayer player) {
        return new TriggerAnimationS2C(player.getUUID(),
                TriggerAnimationS2C.AnimationType.KI_ANIMATION_STOP, 0,
                -1, "");
    }

    /**
     * The client's half of the movement lock: the anchor travels to
     * the holder so the client mirror ({@code TribulationClient}) can
     * re-anchor its prediction to the same spot the server pins.
     * Skipped for connection-less holders (gametest mocks).
     *
     * @param player the tribulant
     * @param anchor the position the tribulation holds
     */
    private static void sendLock(ServerPlayer player, Vec3 anchor) {
        if (player.connection == null || player.hasDisconnected()) {
            return;
        }
        CultivationNetwork.CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player),
                new TribulationLockS2C(true, anchor.x, anchor.y,
                        anchor.z));
    }
}
//?}
