//? if forge {
package org.bitwisemadness.dragonminezcultivation.tribulation;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.server.ServerStoppedEvent;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadder;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadderManager;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * Canon A115: the tribulation's boss bar - one {@link ServerBossEvent}
 * while one tribulation runs, named for the tribulation, its health
 * full at the start and one notch down per lightning strike actually
 * delivered (full = tribulation start, empty = done). The bar and the
 * {@code A108} storm share the tribulation's begin/end moments through
 * {@link Tribulation}'s lifecycle hooks and are otherwise independent
 * systems - this class owns only the bar, never the storm, the strikes
 * or the cultivation state.
 *
 * <p><b>Every end path ends the bar</b> (canon A115 - success AND
 * fail, each hook cited from {@link Tribulation}): the two survival
 * resolves ({@code Tribulation#resolve(Player, Track)} for the
 * gametest seam and the private resolve the last strike runs), the
 * A106.2 death fail ({@code Tribulation#onLivingDeath}), the tick
 * loop's gone-holder drop ({@code Tribulation#drop}, run from {@code
 * onServerTick} when a strike comes due with the holder still absent),
 * the logout ({@code Tribulation#onPlayerLoggedOut} - the bar rides
 * the CONNECTION, so it dies at disconnect even when the attempt
 * itself waits for its own strike-due check; {@code
 * Tribulation#onPlayerLoggedIn} re-adds it, at the progress it left,
 * whenever the attempt survived) and the server stop ({@link
 * #onServerStopped} for this map plus {@code
 * Tribulation#onServerStopped} for the attempt table - the {@link
 * org.bitwisemadness.dragonminezcultivation.weather.StormWeather}
 * pattern for static in-memory bookkeeping: the bar never persists; a
 * restarted server starts clean and every client's bar died with its
 * connection).</p>
 *
 * <p><b>Server-authoritative sync (javap on the 1.20.1-47.4.18
 * artifacts):</b> every visible change is vanilla's own boss-event
 * packet stream - {@code ServerBossEvent#addPlayer(ServerPlayer)} adds
 * the holder to its player set and sends {@code
 * ClientboundBossEventPacket#createAddPacket} to THAT player only;
 * {@code removePlayer} sends {@code createRemovePacket(getId())};
 * {@code setProgress(float)} guards on a changed value and broadcasts
 * {@code createUpdateProgressPacket} to every attached player;
 * {@code removeAllPlayers} walks a copy of the set calling {@code
 * removePlayer} for each. The client side of those packets is {@code
 * ClientPacketListener#handleBossUpdate} into the {@code
 * BossHealthOverlay} - no client code of ours, no client gate.</p>
 *
 * <p><b>Design flags (owner's call on each):</b> the bar's color is
 * {@link BossEvent.BossBarColor#RED} - no vanilla boss uses RED (the
 * dragon is PINK, the wither PURPLE) and the tribulation reads as
 * lethal danger; the xianxia purple-heavenly-lightning trope would
 * argue PURPLE, which collides with the wither's bar, and a
 * path-colored bar (the track's own hue) is the third candidate. The
 * name reads "Tribulation - <Track label> Realm <n> (<tier name>)"
 * after the canon's "Tribulation - <Track> <realm>" shape; the
 * wording lives in the lang key (FLAGGED). The overlay is vanilla's
 * default PROGRESS (a NOTCHED_12 overlay would show one notch per
 * strike only when the strike count is exactly 12, and the A106.1
 * count reading is itself still flagged). Only the TRIBULANT is added
 * to the bar - the canon reads "the tribulating player sees a boss
 * bar"; bystanders see nothing (a wider broadcast would be a new
 * ruling), and what the bar LOOKS like in a client is an owner check,
 * not a gametest one (the sync above is vanilla's).</p>
 *
 * <p><b>One tribulation = one bar:</b> {@link Tribulation#begin}
 * refuses a second attempt while one runs ({@code ACTIVE.containsKey}
 * - the lifecycle's single-tribulation guard), so this map holds at
 * most one bar per holder, keyed by the same UUID the lifecycle keys
 * its attempts with. The bar's begin/end ride the lifecycle's exact
 * end paths listed above.</p>
 *
 * <p><b>Relog semantics (FLAGGED):</b> the A106 lifecycle drops the
 * attempt only when a strike comes due with the holder still gone (the
 * tick loop's {@code player == null || player.hasDisconnected()}
 * branch) - a relog that beats that check RESUMES the attempt. So the
 * bar is removed at logout (it is attached to the old connection and
 * must not linger) and re-added at login through {@link #resume} with
 * {@code strikesLeft / strikeCount}, never a fresh full bar; if the
 * attempt dropped while the player was away, nothing re-adds it -
 * there is no attempt left to show. If the owner prefers the attempt
 * to die at logout itself, one line in {@code
 * Tribulation#onPlayerLoggedOut} ({@code drop(...)}) flips this and
 * the resume seam goes unused.</p>
 */
public final class TribulationBossBar {

    /** The bar's color - FLAGGED for the owner (see class javadoc). */
    static final BossEvent.BossBarColor BAR_COLOR =
            BossEvent.BossBarColor.RED;

    /**
     * The bar's name key - the lang file owns the wording (FLAGGED),
     * the tests pin the key so the name can never go missing.
     */
    public static final String NAME_KEY =
            "bossbar.dragonminez_cultivation.tribulation";

    /** One live bar: the vanilla event and the strike total it maps. */
    private static final class Bar {
        private final ServerBossEvent event;
        /** The A106.1 strike total the attempt began with - the bar's
         * full height; progress = strikesLeft / strikeCount. */
        private final int strikeCount;

        private Bar(ServerBossEvent event, int strikeCount) {
            this.event = event;
            this.strikeCount = Math.max(1, strikeCount);
        }
    }

    /** Live bars keyed by the tribulant's UUID (the lifecycle's key). */
    private static final Map<UUID, Bar> BARS = new ConcurrentHashMap<>();

    private TribulationBossBar() {
    }

    /**
     * Opens the attempt's bar: named for the tribulation, full at the
     * start (progress = strikeCount / strikeCount), the tribulant the
     * only viewer. A holder without a server connection (gametest mock
     * players) gets the bar bookkept but no wire add - the ADD packet
     * needs a connection to ride on, and the same tolerance the
     * lifecycle's messaging uses keeps those callers safe.
     *
     * @param player the tribulant
     * @param track the track breaking through
     * @param targetRealm the 1-based realm the attempt breaks into
     * @param strikeCount the A106.1 strike total (the bar's full height)
     */
    public static void begin(Player player, Track track, int targetRealm,
                             int strikeCount) {
        open(player, track, targetRealm, strikeCount, 1.0F);
    }

    /**
     * Re-opens the bar for an attempt that outlived its holder's
     * connection (canon A115's relog re-add): same name, same strike
     * total, but progress = the strikes still left - a tribulation
     * interrupted at half health comes back at half health, never
     * full. Called from {@code Tribulation#onPlayerLoggedIn} only
     * while the attempt is still in flight, so a bar can never open
     * without its attempt behind it.
     *
     * @param player the relogged tribulant
     * @param track the track breaking through
     * @param targetRealm the 1-based realm the attempt breaks into
     * @param strikeCount the A106.1 strike total (the bar's full height)
     * @param strikesLeft the strikes still owed after the disconnect
     */
    public static void resume(Player player, Track track, int targetRealm,
                              int strikeCount, int strikesLeft) {
        open(player, track, targetRealm, strikeCount,
                Math.max(0.0F, Math.min(1.0F,
                        strikesLeft / (float) Math.max(1, strikeCount))));
    }

    /**
     * The one open path both entry points share: the event built and
     * named for the tribulation, its progress set, the map keyed, and
     * the wire add taken when the holder has a connection.
     *
     * @param player the tribulant
     * @param track the track breaking through
     * @param targetRealm the 1-based realm the attempt breaks into
     * @param strikeCount the A106.1 strike total (the bar's full height)
     * @param progress the opening health (1.0F at begin, strikesLeft /
     *     strikeCount at a relog resume)
     */
    private static void open(Player player, Track track, int targetRealm,
                             int strikeCount, float progress) {
        if (player == null || track == null) {
            return;
        }
        Bar bar = new Bar(new ServerBossEvent(
                name(track, targetRealm), BAR_COLOR,
                BossEvent.BossBarOverlay.PROGRESS), strikeCount);
        bar.event.setProgress(progress);
        // One tribulation = one bar: a stale bar for this holder is
        // replaced WITH its viewers removed - the new attempt owns
        // its name, no client keeps drawing the orphaned old event.
        Bar stale = BARS.put(player.getUUID(), bar);
        if (stale != null) {
            stale.event.removeAllPlayers();
        }
        if (player instanceof ServerPlayer serverPlayer
                && serverPlayer.connection != null) {
            bar.event.addPlayer(serverPlayer);
        }
    }

    /**
     * One notch down per lightning strike ACTUALLY DELIVERED (canon
     * A115): the strike-delivery site in {@code Tribulation#strike}
     * passes the strikes still left AFTER this delivery, and the bar's
     * health drops to {@code strikesLeftAfter / strikeCount} - reaching
     * 0 exactly as the last strike lands. {@code setProgress} only
     * broadcasts when the value changed (cited), so each delivery is
     * one UPDATE_PROGRESS packet to the attached viewers.
     *
     * @param player the tribulant the strike hit
     * @param strikesLeftAfter the strikes remaining after this delivery
     */
    public static void onStrikeDelivered(Player player,
                                         int strikesLeftAfter) {
        if (player == null) {
            return;
        }
        Bar bar = BARS.get(player.getUUID());
        if (bar == null) {
            return;
        }
        float progress = Math.max(0.0F, Math.min(1.0F,
                strikesLeftAfter / (float) bar.strikeCount));
        bar.event.setProgress(progress);
    }

    /**
     * Ends the holder's bar on ANY end path - the survival resolves,
     * the A106.2 death fail, the tick loop's gone-holder drop, the
     * logout. Every attached player is removed (the REMOVE packet
     * rides vanilla's boss-event stream, cited) and the map entry
     * goes; a call with no live bar is a no-op, so every end path can
     * call this unconditionally.
     *
     * @param holder the tribulant's UUID (the lifecycle's key)
     */
    public static void end(UUID holder) {
        if (holder == null) {
            return;
        }
        Bar bar = BARS.remove(holder);
        if (bar == null) {
            return;
        }
        bar.event.removeAllPlayers();
    }

    /**
     * Drops every bar when the server stops - the {@link
     * org.bitwisemadness.dragonminezcultivation.weather.StormWeather}
     * pattern for static in-memory bookkeeping: the bars never
     * persisted anywhere, every client's bar died with its connection,
     * and a restarted server must begin from a clean map.
     *
     * @param event the server-stopped event
     */
    public static void onServerStopped(ServerStoppedEvent event) {
        BARS.clear();
    }

    /**
     * The bar's name: "Tribulation - <Track label> Realm <n> (<tier
     * name>)" - the same ladder vocabulary the breakthrough success
     * line speaks ({@code RealmLadderManager}'s tier names), clamped
     * to the ladder's top the way {@code BreakthroughC2S#speak}
     * clamps its number. Wording FLAGGED (the lang key owns it).
     *
     * @param track the track breaking through
     * @param targetRealm the 1-based realm the attempt breaks into
     * @return the bar's name component
     */
    static Component name(Track track, int targetRealm) {
        RealmLadder ladder = RealmLadderManager.INSTANCE.ladder(track)
                .orElse(null);
        int tierIndex = Math.min(Math.max(targetRealm - 1, 0),
                ladder == null ? 0 : ladder.lastIndex());
        String tierName = ladder == null ? "" : ladder.tier(tierIndex).name();
        return Component.translatable(NAME_KEY,
                Component.translatable(track.labelKey()),
                Math.max(1, targetRealm), tierName);
    }

    /**
     * Whether this holder's tribulation bar is live (the bookkeeping
     * pin the gametests drive the begin/end paths with).
     *
     * @param player the holder to ask
     * @return true while the bar is open
     */
    public static boolean isShown(Player player) {
        return player != null && BARS.containsKey(player.getUUID());
    }

    /**
     * The holder's live {@link ServerBossEvent} - the headless pin
     * reads the vanilla state itself (progress, name, the player set
     * {@code addPlayer}/{@code removeAllPlayers} bookkeep), never a
     * mirror of it.
     *
     * @param holder the tribulant's UUID
     * @return the live event, or null when no bar is open
     */
    public static ServerBossEvent event(UUID holder) {
        Bar bar = holder == null ? null : BARS.get(holder);
        return bar == null ? null : bar.event;
    }
}
//?}