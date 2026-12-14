//? if forge {
package org.bitwisemadness.dragonminezcultivation.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.focus.FocusOptions;

/**
 * The player's meditation focus pick travelling to the server (the
 * focus selector's C2S half): the server validates the id against the
 * option lists - an unknown id logs once and is dropped (decision 9's
 * log-and-skip) - then stores it on the capability; the existing dirty
 * flush syncs the new focus back to every client copy.
 */
public record FocusC2S(String focus) {

    /** Ids already reported unknown (log once per id). */
    private static final java.util.Set<String> REPORTED =
            java.util.concurrent.ConcurrentHashMap.newKeySet();

    /**
     * @param packet the packet
     * @param buffer the network buffer
     */
    public static void encode(FocusC2S packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.focus == null ? "" : packet.focus, 100);
    }

    /**
     * @param buffer the network buffer
     * @return the decoded packet
     */
    public static FocusC2S decode(FriendlyByteBuf buffer) {
        return new FocusC2S(buffer.readUtf(100));
    }

    /**
     * @param packet the packet
     * @param supplier the network context supplier
     */
    public static void handle(FocusC2S packet,
                              Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || packet.focus == null
                    || packet.focus.isEmpty()) {
                return;
            }
            if (!FocusOptions.known(packet.focus)) {
                if (REPORTED.add(packet.focus)) {
                    DragonMineZCultivation.LOGGER.warn(
                            "Unknown focus pick '{}' - dropped", packet.focus);
                }
                return;
            }
            player.getCapability(CultivationData.INSTANCE).ifPresent(data -> {
                data.setFocus(packet.focus);
                data.markDirty();
            });
            DragonMineZCultivation.LOGGER.info("Focus set to {}",
                    packet.focus);
        });
        context.setPacketHandled(true);
    }
}
//?}
