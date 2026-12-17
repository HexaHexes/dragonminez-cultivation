//? if forge {
package org.bitwisemadness.dragonminezcultivation.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.bitwisemadness.dragonminezcultivation.client.KiSenseLeyClient;

/**
 * The ley geometry half of the ki-sense vision (the S2C half, gap
 * modes only - BOTH rides Sky's own sync): line segments as
 * {@code x0,z0,x1,z1} quads and nexus points as {@code x,z} pairs,
 * built server-side from Sky's sampler. The client computes the
 * surface heights itself, so no Y travels the wire.
 */
public record LeyVisionSyncS2C(double[] segments, double[] nexuses) {

    /** Sanity ceiling per half: twice the builder's own caps. */
    private static final int MAX_ELEMENTS = 4096;

    /**
     * @param packet the packet
     * @param buffer the network buffer
     */
    public static void encode(LeyVisionSyncS2C packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.segments.length);
        for (double point : packet.segments) {
            buffer.writeDouble(point);
        }
        buffer.writeVarInt(packet.nexuses.length);
        for (double point : packet.nexuses) {
            buffer.writeDouble(point);
        }
    }

    /**
     * @param buffer the network buffer
     * @return the decoded packet (an oversized or broken count decodes
     *     as empty rather than allocating what the buffer cannot hold)
     */
    public static LeyVisionSyncS2C decode(FriendlyByteBuf buffer) {
        return new LeyVisionSyncS2C(readHalf(buffer), readHalf(buffer));
    }

    /**
     * @param buffer the network buffer
     * @return one decoded half of the geometry
     */
    private static double[] readHalf(FriendlyByteBuf buffer) {
        int count = buffer.readVarInt();
        if (count < 0 || count > MAX_ELEMENTS) {
            return new double[0];
        }
        double[] points = new double[count];
        for (int i = 0; i < count; i++) {
            points[i] = buffer.readDouble();
        }
        return points;
    }

    /**
     * @param packet the packet
     * @param supplier the network context supplier
     */
    public static void handle(LeyVisionSyncS2C packet,
                              Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> KiSenseLeyClient.applyVision(packet.segments,
                        packet.nexuses)));
        context.setPacketHandled(true);
    }
}
//?}
