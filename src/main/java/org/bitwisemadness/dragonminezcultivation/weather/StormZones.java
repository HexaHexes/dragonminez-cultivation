//? if forge {
package org.bitwisemadness.dragonminezcultivation.weather;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.bitwisemadness.dragonminezcultivation.network.CultivationNetwork;
import org.bitwisemadness.dragonminezcultivation.network.StormZoneS2C;

/**
 * The A111 follow-up storm zones (owner ruling: GLOBAL zone list -
 * every client receives the zone and decides locally): one zone per
 * live tribulation, anchored on the movement-locked tribulant at the
 * radius R = view-distance chunks x 16 + 32 (the ruling's number -
 * it covers the 256-block lightning visibility cap on every server
 * config). The list rides ONE packet to EVERY player - on open, on
 * close and at login - and the receiving client
 * ({@code StormZoneClient}) presents the zone's rain and positional
 * thunder only inside the radius, so a client far from any
 * tribulation holds the list and simply never renders it.
 *
 * <p>The dimension-wide weather ({@link StormWeather}) is untouched:
 * the storm still rolls for the whole dimension (A106.4/A108 as
 * ruled) and this list is the localized enrichment layer on top -
 * the zone's own downpour and thunder heartbeat around the
 * tribulant. Zones are keyed by the tribulant's UUID, so multiple
 * concurrent tribulations each ship their own row, and the close
 * runs from Tribulation's shared end body (every path: survival,
 * death fail, timeout, drop, logout) - exactly the seam the storm
 * hold releases on.</p>
 */
public final class StormZones {

    /** Blocks of margin over the bolt-tracking cap (view x 16). */
    private static final int ZONE_MARGIN = 32;

    /** Live zones keyed by the tribulant's UUID - the zone list. */
    private static final Map<UUID, StormZoneS2C.Row> ZONES =
            new ConcurrentHashMap<>();

    private StormZones() {
    }

    /**
     * Opens the tribulant's zone and ships the updated list to every
     * player. Called from {@code Tribulation.begin} right beside the
     * storm hold, so the zone lives exactly as long as the attempt.
     *
     * @param player the tribulant anchoring the zone
     */
    public static void open(Player player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        ZONES.put(player.getUUID(), new StormZoneS2C.Row(
                level.dimension().location().toString(),
                player.getX(), player.getY(), player.getZ(),
                radius(level)));
        sendAll();
    }

    /**
     * Closes the holder's zone and ships the updated list (an empty
     * list when the last zone leaves, so clients drop theirs too).
     * A close with no zone - a server restart outliving the attempt -
     * is a no-op rather than a phantom broadcast.
     *
     * @param holder the tribulant's UUID
     */
    public static void close(UUID holder) {
        if (ZONES.remove(holder) != null) {
            sendAll();
        }
    }

    /**
     * How many zones the list currently carries - the bookkeeping
     * pin the gametest drives the begin/close wiring with.
     *
     * @return the live zone count
     */
    public static int count() {
        return ZONES.size();
    }

    /**
     * The current list as wire rows - a fresh copy, so a concurrent
     * close cannot mutate a packet mid-encode.
     *
     * @return one row per live zone
     */
    public static List<StormZoneS2C.Row> rows() {
        return new ArrayList<>(ZONES.values());
    }

    /**
     * The zone radius (the owner's ruling): the server's bolt
     * tracking cap - view-distance chunks x 16 - plus a margin past
     * every distance a client could see a flash from. One formula
     * for the list rows AND the strike broadcast, so the strike's
     * NEAR audience and the rendered zone can never drift apart.
     *
     * @param level the dimension the zone opens in
     * @return the radius in blocks
     */
    public static double radius(ServerLevel level) {
        return level.getServer().getPlayerList().getViewDistance() * 16
                + ZONE_MARGIN;
    }

    /**
     * Pushes the current list to every online player (open/close
     * hook). The boot state has no server and a gametest session has
     * nobody online, so both are guarded - the gametest pins the
     * registry and the wire shape directly instead.
     */
    public static void sendAll() {
        net.minecraft.server.MinecraftServer server =
                ServerLifecycleHooks.getCurrentServer();
        if (server == null || server.getPlayerList() == null
                || server.getPlayerList().getPlayers().isEmpty()) {
            return;
        }
        CultivationNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(),
                new StormZoneS2C(rows()));
    }

    /**
     * Sends the list to the joining player (login hook) - a mid-
     * session joiner learns every live zone at once, no replay
     * needed.
     *
     * @param event the login event
     */
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
            CultivationNetwork.CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> player),
                    new StormZoneS2C(rows()));
        }
    }

    /**
     * Drops every zone when the server stops: the list is in-memory
     * bookkeeping and a restarted server must begin clean (the
     * attempts themselves died with the server).
     *
     * @param event the server-stopped event
     */
    public static void onServerStopped(ServerStoppedEvent event) {
        ZONES.clear();
    }
}
//?}
