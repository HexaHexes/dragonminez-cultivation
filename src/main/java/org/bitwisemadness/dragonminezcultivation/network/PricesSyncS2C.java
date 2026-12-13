//? if forge {
package org.bitwisemadness.dragonminezcultivation.network;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import org.bitwisemadness.dragonminezcultivation.client.PriceCache;
import org.bitwisemadness.dragonminezcultivation.creation.CreationCosts;
import org.bitwisemadness.dragonminezcultivation.teaching.TeachingCosts;

/**
 * The full price table (teaching + creation) pushed to clients so the
 * UI can display and lock truthfully (WP4-D2): sent on login and after
 * every datapack reload. Plain data only - both sides build from and
 * read into their own stores, and the client cache is reached through
 * the packet's DistExecutor so dedicated servers never load it.
 */
public record PricesSyncS2C(List<TeachingRow> teachingEntries,
                            TeachingRow teachingDefault,
                            List<CreationRow> creationEntries,
                            CreationRow creationDefault) {

    /** One teaching price as it travels the wire (key empty = default). */
    public record TeachingRow(String key, String item, int count) {
    }

    /** One creation price as it travels the wire (key empty = default). */
    public record CreationRow(String key, String track, double progress,
                              String resource, double amount) {
    }

    /**
     * Builds the packet from the loaded datapack tables.
     *
     * @return the current price table
     */
    public static PricesSyncS2C fromManagers() {
        List<TeachingRow> teaching = new ArrayList<>();
        for (Map.Entry<String, TeachingCosts.MaterialCost> entry
                : TeachingCosts.INSTANCE.entriesSnapshot().entrySet()) {
            teaching.add(new TeachingRow(entry.getKey(),
                    entry.getValue().item().toString(), entry.getValue().count()));
        }
        TeachingCosts.MaterialCost teachingDefault = TeachingCosts.INSTANCE.defaultRow();
        List<CreationRow> creation = new ArrayList<>();
        for (Map.Entry<String, CreationCosts.CreationCost> entry
                : CreationCosts.INSTANCE.entriesSnapshot().entrySet()) {
            creation.add(toRow(entry.getKey(), entry.getValue()));
        }
        CreationCosts.CreationCost creationDefault = CreationCosts.INSTANCE.defaultRow();
        return new PricesSyncS2C(
                teaching,
                new TeachingRow("", teachingDefault.item().toString(),
                        teachingDefault.count()),
                creation,
                toRow("", creationDefault));
    }

    private static CreationRow toRow(String key, CreationCosts.CreationCost cost) {
        return new CreationRow(key, cost.track().id(), cost.progress(),
                cost.resource(), cost.amount());
    }

    /**
     * @param packet the packet
     * @param buffer the network buffer
     */
    public static void encode(PricesSyncS2C packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.teachingEntries.size());
        for (TeachingRow row : packet.teachingEntries) {
            writeTeaching(buffer, row);
        }
        writeTeaching(buffer, packet.teachingDefault);
        buffer.writeVarInt(packet.creationEntries.size());
        for (CreationRow row : packet.creationEntries) {
            writeCreation(buffer, row);
        }
        writeCreation(buffer, packet.creationDefault);
    }

    /**
     * @param buffer the network buffer
     * @return the decoded packet
     */
    public static PricesSyncS2C decode(FriendlyByteBuf buffer) {
        int teachingCount = buffer.readVarInt();
        List<TeachingRow> teaching = new ArrayList<>(teachingCount);
        for (int i = 0; i < teachingCount; i++) {
            teaching.add(readTeaching(buffer));
        }
        TeachingRow teachingDefault = readTeaching(buffer);
        int creationCount = buffer.readVarInt();
        List<CreationRow> creation = new ArrayList<>(creationCount);
        for (int i = 0; i < creationCount; i++) {
            creation.add(readCreation(buffer));
        }
        CreationRow creationDefault = readCreation(buffer);
        return new PricesSyncS2C(teaching, teachingDefault, creation, creationDefault);
    }

    private static void writeTeaching(FriendlyByteBuf buffer, TeachingRow row) {
        buffer.writeUtf(row.key());
        buffer.writeUtf(row.item());
        buffer.writeVarInt(row.count());
    }

    private static TeachingRow readTeaching(FriendlyByteBuf buffer) {
        return new TeachingRow(buffer.readUtf(128), buffer.readUtf(256),
                buffer.readVarInt());
    }

    private static void writeCreation(FriendlyByteBuf buffer, CreationRow row) {
        buffer.writeUtf(row.key());
        buffer.writeUtf(row.track());
        buffer.writeDouble(row.progress());
        buffer.writeUtf(row.resource());
        buffer.writeDouble(row.amount());
    }

    private static CreationRow readCreation(FriendlyByteBuf buffer) {
        return new CreationRow(buffer.readUtf(128), buffer.readUtf(64),
                buffer.readDouble(), buffer.readUtf(32), buffer.readDouble());
    }

    /**
     * @param packet the packet
     * @param supplier the network context supplier
     */
    public static void handle(PricesSyncS2C packet,
                              Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> PriceCache.load(packet)));
        context.setPacketHandled(true);
    }

    /**
     * Pushes the current table to every online player (reload hook).
     * The initial boot reload runs before the distributor has a server
     * (and before anyone is online), so both are guarded.
     */
    public static void sendAll() {
        net.minecraft.server.MinecraftServer server =
                net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null || server.getPlayerList() == null
                || server.getPlayerList().getPlayers().isEmpty()) {
            return;
        }
        CultivationNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(),
                fromManagers());
    }

    /**
     * Sends the table to the joining player (login hook).
     *
     * @param event the login event
     */
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CultivationNetwork.CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> player), fromManagers());
        }
    }
}
//?}
