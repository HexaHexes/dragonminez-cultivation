//? if forge {
package org.bitwisemadness.dragonminezcultivation.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import org.bitwisemadness.dragonminezcultivation.ley.LeyInterop;

/**
 * The shift-chord's visualisation mode travelling to the server (the
 * ki-sense ley vision's C2S half): the server decodes the ordinal,
 * re-checks the level and active-skill gate, and applies the mode -
 * BOTH renews Sky's own Ley Vision grant, the gap modes sync our
 * geometry, OFF revokes and clears.
 */
public record LeyVisionModeC2S(int mode) {

    /**
     * @param packet the packet
     * @param buffer the network buffer
     */
    public static void encode(LeyVisionModeC2S packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.mode);
    }

    /**
     * @param buffer the network buffer
     * @return the decoded packet
     */
    public static LeyVisionModeC2S decode(FriendlyByteBuf buffer) {
        return new LeyVisionModeC2S(buffer.readVarInt());
    }

    /**
     * @param packet the packet
     * @param supplier the network context supplier
     */
    public static void handle(LeyVisionModeC2S packet,
                              Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                LeyInterop.setVisionMode(player, packet.mode);
            }
        });
        context.setPacketHandled(true);
    }
}
//?}
