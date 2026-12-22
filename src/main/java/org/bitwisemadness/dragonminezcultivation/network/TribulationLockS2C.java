//? if forge {
package org.bitwisemadness.dragonminezcultivation.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.bitwisemadness.dragonminezcultivation.client.TribulationClient;

/**
 * The client's half of the tribulation movement lock (canon A111):
 * the server's packet gate and tick pin are authoritative, but
 * vanilla's local prediction would keep walking between the rejected
 * packets - this syncs the lock and the anchor it holds, so the
 * client mirror ({@code TribulationClient}) zeroes its own motion and
 * re-anchors each tick before any drift can reach the wire. The pose
 * itself rides DMZ's own {@code TriggerAnimationS2C} (the meditation
 * session's channel - cited in {@code Tribulation}'s class doc), so
 * this packet carries no animation state.
 */
public record TribulationLockS2C(boolean locked, double x, double y,
                                 double z) {

    /**
     * @param packet the packet
     * @param buffer the network buffer
     */
    public static void encode(TribulationLockS2C packet,
                              FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.locked);
        buffer.writeDouble(packet.x);
        buffer.writeDouble(packet.y);
        buffer.writeDouble(packet.z);
    }

    /**
     * @param buffer the network buffer
     * @return the decoded packet
     */
    public static TribulationLockS2C decode(FriendlyByteBuf buffer) {
        return new TribulationLockS2C(buffer.readBoolean(),
                buffer.readDouble(), buffer.readDouble(),
                buffer.readDouble());
    }

    /**
     * @param packet the packet
     * @param supplier the network context supplier
     */
    public static void handle(TribulationLockS2C packet,
                              Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> TribulationClient.applyLock(packet.locked,
                        packet.x, packet.y, packet.z)));
        context.setPacketHandled(true);
    }
}
//?}
