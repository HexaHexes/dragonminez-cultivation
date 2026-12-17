//? if forge {
package org.bitwisemadness.dragonminezcultivation.network;

import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.StatsSyncS2C;
import com.dragonminez.server.storage.StorageManager;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.attribute.PurityPurchase;
import org.bitwisemadness.dragonminezcultivation.focus.AspectCatalog;

/**
 * A {@code +} click on the KPR/BPR rows travelling to the server
 * (the purchase's C2S half, the {@code IncreaseStatC2S} twin for
 * the two purity stats): the server validates the aspect against
 * our own whitelist (ruling 3 - DMZ's {@code StatType} enum can
 * never carry one, so no DMZ purchase path can be reused or
 * spoofed), waits out DMZ's storage load like their packet does,
 * spends the AP through {@link PurityPurchase} and syncs the stats
 * (the AP half) back; the attribute itself rides vanilla's own
 * attribute sync.
 *
 * <p>The multiplier is not trusted: {@link PurityPurchase} caps the
 * spend by pending AP and the anchor's room, so a forged amount
 * can only ever buy what the rules allow.</p>
 *
 * @param aspect the purity aspect id ({@code ki_purity} /
 *     {@code blood_purity})
 * @param multiplier the click's amount (the page's x1..x1000)
 */
public record IncreasePurityC2S(String aspect, int multiplier) {

    /** The only two stats this packet may ever move. */
    private static final Set<String> KNOWN = Set.of(
            AspectCatalog.KI_PURITY, AspectCatalog.BLOOD_PURITY);

    /** Ids already reported unknown (log once per id). */
    private static final Set<String> REPORTED =
            ConcurrentHashMap.newKeySet();

    /**
     * @param packet the packet
     * @param buffer the network buffer
     */
    public static void encode(IncreasePurityC2S packet,
                              FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.aspect == null ? "" : packet.aspect, 50);
        buffer.writeVarInt(packet.multiplier);
    }

    /**
     * @param buffer the network buffer
     * @return the decoded packet
     */
    public static IncreasePurityC2S decode(FriendlyByteBuf buffer) {
        return new IncreasePurityC2S(buffer.readUtf(50),
                buffer.readVarInt());
    }

    /**
     * @param packet the packet
     * @param supplier the network context supplier
     */
    public static void handle(IncreasePurityC2S packet,
                              Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || packet.aspect == null
                    || packet.aspect.isEmpty()) {
                return;
            }
            if (!KNOWN.contains(packet.aspect)) {
                if (REPORTED.add(packet.aspect)) {
                    DragonMineZCultivation.LOGGER.warn(
                            "Unknown purity purchase '{}' - dropped",
                            packet.aspect);
                }
                return;
            }
            if (StorageManager.isLoadPending(player)) {
                DragonMineZCultivation.LOGGER.info(
                        "[purity-buy] rejected: storage load pending");
                return;
            }
            int spent = PurityPurchase.buy(player, packet.aspect,
                    packet.multiplier);
            DragonMineZCultivation.LOGGER.info(
                    "[purity-buy] handle {} x{} -> spent {}", packet.aspect,
                    packet.multiplier, spent);
            if (spent > 0) {
                NetworkHandler.sendToTrackingEntityAndSelf(
                        new StatsSyncS2C(player), player);
            }
        });
        context.setPacketHandled(true);
    }
}
//?}
