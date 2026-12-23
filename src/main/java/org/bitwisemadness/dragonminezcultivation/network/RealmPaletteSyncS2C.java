//? if forge {
package org.bitwisemadness.dragonminezcultivation.network;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import org.bitwisemadness.dragonminezcultivation.realm.RealmPalette;
import org.bitwisemadness.dragonminezcultivation.realm.RealmPaletteHolder;
import org.bitwisemadness.dragonminezcultivation.realm.RealmPaletteManager;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The realm palette sync (canon A112's dedicated-server channel, owner
 * ruling: build it): {@code data/} is server-side, so a remote client
 * can never read the pack's {@code colors/<track>.json} files itself -
 * this packet carries the server's loaded overrides to every client on
 * login and after every datapack reload, exactly like the price table
 * ({@link PricesSyncS2C}). Plain data only: each row is one track's
 * override, a track the server ships no palette for is simply absent
 * from the packet (the client resets first, so absence lands on the
 * shipped built-ins - the same precedence the reload pass applies).
 * The handler reaches the holder through
 * {@link RealmPaletteManager#applyOverrides} so dedicated servers never
 * load a client class.
 */
public record RealmPaletteSyncS2C(List<Row> rows) {

    /**
     * One track's override on the wire. Unknown track ids and rows
     * failing {@link RealmPalette#validate()} are dropped on decode -
     * the server validated before sending, so a bad row can only come
     * from a broken wire, and presentation never crashes over it.
     *
     * @param track the datapack track id ({@code physical}, ...)
     * @param realms the realm colours, realm 1 first
     * @param grades the grade colours, grade 1 first
     * @param floor the A83 brightness floor in 0..1
     * @param huePush the A83 grade-9 hue push in 0..1
     */
    public record Row(String track, List<Integer> realms, List<Integer> grades,
                      double floor, double huePush) {
    }

    /**
     * Builds the packet from the holder's current overrides (the
     * server's post-reload state).
     *
     * @return one row per track the pack set actually overrides
     */
    public static RealmPaletteSyncS2C fromState() {
        List<Row> rows = new ArrayList<>();
        for (Track track : Track.values()) {
            Optional<RealmPalette> palette = RealmPaletteHolder.override(track);
            if (palette.isEmpty()) {
                continue;
            }
            RealmPalette value = palette.get();
            rows.add(new Row(track.id(), value.realmColors(),
                    value.gradeColors(), value.floor(), value.huePush()));
        }
        return new RealmPaletteSyncS2C(rows);
    }

    /**
     * The decoded rows as the holder's override map - unknown tracks
     * and invalid palettes are skipped silently (the wire's copy of
     * data the server already validated once).
     *
     * @return the overrides to install, keyed by track
     */
    public Map<Track, RealmPalette> overrides() {
        Map<Track, RealmPalette> overrides = new LinkedHashMap<>();
        for (Row row : rows) {
            Track.byId(row.track()).ifPresent(track -> {
                RealmPalette palette = new RealmPalette(row.realms(),
                        row.grades(), row.floor(), row.huePush());
                if (palette.validate().isEmpty()) {
                    overrides.put(track, palette);
                }
            });
        }
        return overrides;
    }

    /**
     * @param packet the packet
     * @param buffer the network buffer
     */
    public static void encode(RealmPaletteSyncS2C packet,
                              FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.rows.size());
        for (Row row : packet.rows) {
            buffer.writeUtf(row.track(), 32);
            writeInts(buffer, row.realms());
            writeInts(buffer, row.grades());
            buffer.writeDouble(row.floor());
            buffer.writeDouble(row.huePush());
        }
    }

    /**
     * @param buffer the network buffer
     * @return the decoded packet
     */
    public static RealmPaletteSyncS2C decode(FriendlyByteBuf buffer) {
        int count = buffer.readVarInt();
        List<Row> rows = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String track = buffer.readUtf(32);
            List<Integer> realms = readInts(buffer);
            List<Integer> grades = readInts(buffer);
            rows.add(new Row(track, realms, grades,
                    buffer.readDouble(), buffer.readDouble()));
        }
        return new RealmPaletteSyncS2C(rows);
    }

    private static void writeInts(FriendlyByteBuf buffer, List<Integer> ints) {
        buffer.writeVarInt(ints.size());
        for (int value : ints) {
            buffer.writeVarInt(value);
        }
    }

    private static List<Integer> readInts(FriendlyByteBuf buffer) {
        int size = buffer.readVarInt();
        List<Integer> ints = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            ints.add(buffer.readVarInt());
        }
        return ints;
    }

    /**
     * @param packet the packet
     * @param supplier the network context supplier
     */
    public static void handle(RealmPaletteSyncS2C packet,
                              Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        Map<Track, RealmPalette> overrides = packet.overrides();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> RealmPaletteManager.applyOverrides(overrides)));
        context.setPacketHandled(true);
    }

    /**
     * Pushes the current overrides to every online player (reload
     * hook). The initial boot reload runs before the distributor has
     * a server (and before anyone is online), so both are guarded.
     */
    public static void sendAll() {
        net.minecraft.server.MinecraftServer server =
                net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null || server.getPlayerList() == null
                || server.getPlayerList().getPlayers().isEmpty()) {
            return;
        }
        CultivationNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(),
                fromState());
    }

    /**
     * Sends the current overrides to the joining player (login hook).
     *
     * @param event the login event
     */
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CultivationNetwork.CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> player), fromState());
        }
    }
}
//?}
