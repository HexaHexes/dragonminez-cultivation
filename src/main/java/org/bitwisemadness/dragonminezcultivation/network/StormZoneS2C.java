//? if forge {
package org.bitwisemadness.dragonminezcultivation.network;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.bitwisemadness.dragonminezcultivation.client.StormZoneClient;

/**
 * The A111 follow-up storm-zone list (owner ruling: GLOBAL audience -
 * every client receives the zone and decides locally): one row per
 * live tribulation zone - its dimension, the anchored center and the
 * radius R = view-distance chunks x 16 + 32. The server ships the
 * whole list to every player on open, on close and at login; the
 * receiving client keeps it and presents the zone's downpour and
 * positional thunder only inside the radius. An oversized or
 * negative row count - only a broken wire can produce one - decodes
 * to an empty list, so presentation never crashes over the wire.
 */
public record StormZoneS2C(List<Row> zones) {

    /**
     * One live zone on the wire.
     *
     * @param dimension the zone's dimension id ({@code minecraft:overworld})
     * @param x the anchored center x (the tribulant's position)
     * @param y the anchored center y
     * @param z the anchored center z
     * @param radius the zone radius in blocks (the owner's R)
     */
    public record Row(String dimension, double x, double y, double z,
                      double radius) {
    }

    /** More live zones than this cannot be a real server's list. */
    private static final int MAX_ZONES = 64;

    /**
     * @param packet the packet
     * @param buffer the network buffer
     */
    public static void encode(StormZoneS2C packet,
                              FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.zones.size());
        for (Row row : packet.zones) {
            buffer.writeUtf(row.dimension(), 64);
            buffer.writeDouble(row.x());
            buffer.writeDouble(row.y());
            buffer.writeDouble(row.z());
            buffer.writeDouble(row.radius());
        }
    }

    /**
     * @param buffer the network buffer
     * @return the decoded packet
     */
    public static StormZoneS2C decode(FriendlyByteBuf buffer) {
        int count = buffer.readVarInt();
        if (count < 0 || count > MAX_ZONES) {
            return new StormZoneS2C(List.of());
        }
        List<Row> zones = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            zones.add(new Row(buffer.readUtf(64), buffer.readDouble(),
                    buffer.readDouble(), buffer.readDouble(),
                    buffer.readDouble()));
        }
        return new StormZoneS2C(zones);
    }

    /**
     * @param packet the packet
     * @param supplier the network context supplier
     */
    public static void handle(StormZoneS2C packet,
                              Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> StormZoneClient.apply(packet.zones)));
        context.setPacketHandled(true);
    }
}
//?}
