//? if forge {
package org.bitwisemadness.dragonminezcultivation.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.bitwisemadness.dragonminezcultivation.client.TribulationClient;

/**
 * The self-contained tribulation strike's look (canon A111, owner
 * rulings: no fire, no lightning-rod mechanics): the server applies
 * the strike's damage directly and spawns NO bolt entity, so this
 * packet carries the strike's position to the storm zone's audience -
 * each member's client spawns a LOCAL visual bolt there, whose client
 * tick is the whole vanilla presentation (the bright column, the sky
 * flash and the thunder, byte-cited from
 * {@code LightningBolt.tick}'s client branch). The audience is
 * {@code PacketDistributor.NEAR} at the zone radius, so nobody outside
 * the storm's area ever sees a flash over a clear sky.
 */
public record StormStrikeS2C(double x, double y, double z) {

    /**
     * @param packet the packet
     * @param buffer the network buffer
     */
    public static void encode(StormStrikeS2C packet,
                              FriendlyByteBuf buffer) {
        buffer.writeDouble(packet.x);
        buffer.writeDouble(packet.y);
        buffer.writeDouble(packet.z);
    }

    /**
     * @param buffer the network buffer
     * @return the decoded packet
     */
    public static StormStrikeS2C decode(FriendlyByteBuf buffer) {
        return new StormStrikeS2C(buffer.readDouble(),
                buffer.readDouble(), buffer.readDouble());
    }

    /**
     * @param packet the packet
     * @param supplier the network context supplier
     */
    public static void handle(StormStrikeS2C packet,
                              Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> TribulationClient.spawnStrike(packet.x,
                        packet.y, packet.z)));
        context.setPacketHandled(true);
    }
}
//?}
