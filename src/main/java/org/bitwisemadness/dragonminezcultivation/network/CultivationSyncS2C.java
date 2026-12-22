//? if forge {
package org.bitwisemadness.dragonminezcultivation.network;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;

/**
 * The player's cultivation state pushed to their client (foundation
 * fix for WP4-D2's lock and WP4-D3b's ladder displays: the client's
 * capability copy is otherwise permanently empty). Sent on login and flushed
 * whenever a mutator marks the state dirty - a server tick listener
 * drains the flag right after the change lands. Carries the focus target
 * and the alchemy research too (the menu reads all of it), and the
 * active pill boost (canon A11) so the client copy knows it as well.
 */
public record CultivationSyncS2C(int[] tiers, double[] progress,
                                 boolean divinity, String focus,
                                 Map<String, Integer> research,
                                 int meditationStage,
                                 Map<String, Double> focusGains,
                                 String pillPath, double pillMultiplier,
                                 long pillExpiry) {

    /**
     * @param packet the packet
     * @param buffer the network buffer
     */
    public static void encode(CultivationSyncS2C packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.tiers.length);
        for (int tier : packet.tiers) {
            buffer.writeVarInt(tier);
        }
        buffer.writeVarInt(packet.progress.length);
        for (double value : packet.progress) {
            buffer.writeDouble(value);
        }
        buffer.writeBoolean(packet.divinity);
        buffer.writeUtf(packet.focus == null ? "" : packet.focus, 100);
        buffer.writeVarInt(packet.research.size());
        for (Map.Entry<String, Integer> entry : packet.research.entrySet()) {
            buffer.writeUtf(entry.getKey(), 100);
            buffer.writeVarInt(entry.getValue());
        }
        buffer.writeVarInt(packet.meditationStage);
        buffer.writeVarInt(packet.focusGains.size());
        for (Map.Entry<String, Double> entry : packet.focusGains.entrySet()) {
            buffer.writeUtf(entry.getKey(), 100);
            buffer.writeDouble(entry.getValue());
        }
        buffer.writeUtf(packet.pillPath == null ? "" : packet.pillPath, 16);
        buffer.writeDouble(packet.pillMultiplier);
        buffer.writeLong(packet.pillExpiry);
    }

    /**
     * @param buffer the network buffer
     * @return the decoded packet
     */
    public static CultivationSyncS2C decode(FriendlyByteBuf buffer) {
        int tierCount = buffer.readVarInt();
        int[] tiers = new int[tierCount];
        for (int i = 0; i < tierCount; i++) {
            tiers[i] = buffer.readVarInt();
        }
        int progressCount = buffer.readVarInt();
        double[] progress = new double[progressCount];
        for (int i = 0; i < progressCount; i++) {
            progress[i] = buffer.readDouble();
        }
        boolean divinity = buffer.readBoolean();
        String focus = buffer.readUtf(100);
        int researchCount = buffer.readVarInt();
        Map<String, Integer> research = new HashMap<>();
        for (int i = 0; i < researchCount; i++) {
            research.put(buffer.readUtf(100), buffer.readVarInt());
        }
        int stage = buffer.readVarInt();
        int gainCount = buffer.readVarInt();
        Map<String, Double> focusGains = new HashMap<>();
        for (int i = 0; i < gainCount; i++) {
            focusGains.put(buffer.readUtf(100), buffer.readDouble());
        }
        String pillPath = buffer.readUtf(16);
        double pillMultiplier = buffer.readDouble();
        long pillExpiry = buffer.readLong();
        return new CultivationSyncS2C(tiers, progress, divinity, focus,
                research, stage, focusGains, pillPath, pillMultiplier,
                pillExpiry);
    }

    /**
     * @param packet the packet
     * @param supplier the network context supplier
     */
    public static void handle(CultivationSyncS2C packet,
                              Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> {
                    if (Minecraft.getInstance().player != null) {
                        Minecraft.getInstance().player
                                .getCapability(CultivationData.INSTANCE)
                                .ifPresent(data -> {
                                    data.applySync(packet.tiers,
                                            packet.progress, packet.divinity,
                                            packet.focus, packet.research,
                                            packet.meditationStage,
                                            packet.focusGains);
                                    data.applyPillSync(packet.pillPath,
                                            packet.pillMultiplier,
                                            packet.pillExpiry);
                                });
                    }
                }));
        context.setPacketHandled(true);
    }

    /**
     * Builds the packet from one player's state.
     *
     * @param data their cultivation state
     * @return the sync packet
     */
    public static CultivationSyncS2C from(CultivationData data) {
        int trackCount = org.bitwisemadness.dragonminezcultivation.realm.Track
                .values().length;
        int[] tiers = new int[trackCount];
        double[] progress = new double[trackCount];
        for (int i = 0; i < trackCount; i++) {
            tiers[i] = data.tier(org.bitwisemadness.dragonminezcultivation.realm.Track
                    .values()[i]);
            progress[i] = data.layerProgress(
                    org.bitwisemadness.dragonminezcultivation.realm.Track.values()[i]);
        }
        return new CultivationSyncS2C(tiers, progress, data.isDivine(),
                data.focus(), data.research(), data.meditationStage(),
                data.focusGains(), data.pillPathId(), data.pillMultiplier(),
                data.pillExpiry());
    }

    /**
     * Sends the current state to one player (login hook).
     *
     * @param event the login event
     */
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            push(player);
        }
    }

    /**
     * Sends the current state to one player, unconditionally (canon
     * A117): a Character Slots switch swaps the capability's NBT
     * without setting the dirty flag, so the dirty-drain tick never
     * notices - the interop calls this after a switch so the client's
     * HUD, outline and screens follow the character that now stands in
     * the body.
     *
     * @param player the player to sync
     */
    public static void push(ServerPlayer player) {
        player.getCapability(CultivationData.INSTANCE).ifPresent(data ->
                CultivationNetwork.CHANNEL.send(
                        PacketDistributor.PLAYER.with(() -> player),
                        from(data)));
    }

    /**
     * Drains dirty flags after mutations (server tick END): the client
     * copy must follow breakthroughs, spends, meditation gains and focus
     * picks.
     *
     * @param event the player tick
     */
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide
                || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        player.getCapability(CultivationData.INSTANCE).ifPresent(data -> {
            // Canon A93/A94: re-derive divinity from DMZ's form-unlock
            // state before the flush - a form grant or form reset flips
            // the carrier here and owes the client its sync.
            data.refreshDivinity(player);
            if (data.isDirty()) {
                data.clearDirty();
                CultivationNetwork.CHANNEL.send(
                        PacketDistributor.PLAYER.with(() -> player), from(data));
            }
        });
    }
}
//?}
