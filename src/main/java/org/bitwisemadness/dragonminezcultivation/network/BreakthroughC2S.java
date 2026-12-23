//? if forge {
package org.bitwisemadness.dragonminezcultivation.network;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkEvent;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadder;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadderManager;
import org.bitwisemadness.dragonminezcultivation.mixin.sparking.DiscoveryTitleInvoker;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.tribulation.Tribulation;

/**
 * The deliberate breakthrough action travelling to the server (canons
 * A102.2 + A106): the Cultivation screen's Breakthrough button asks
 * the server to START the track's tribulation. The server re-validates
 * through {@link Tribulation#begin} - the client's "ready" state is
 * display only, so a brimmed-or-not, gate-open-or-not,
 * sky-or-not answer always comes from the authoritative
 * {@code canBreakthrough} (threshold AND the divine-band divinity
 * gate) plus A106.3's sky preconditions, and a refused action moves
 * nothing. The tribulation's resolve runs the same class's
 * {@link #attemptBreakthrough} seam; on success the capability's dirty
 * flag owes the sync flush, exactly like every other breakthrough
 * write, and the holder gets the realm line the admin setter already
 * speaks (wording FLAGGED).
 */
public record BreakthroughC2S(String track) {

    /**
     * @param packet the packet
     * @param buffer the network buffer
     */
    public static void encode(BreakthroughC2S packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.track == null ? "" : packet.track, 100);
    }

    /**
     * @param buffer the network buffer
     * @return the decoded packet
     */
    public static BreakthroughC2S decode(FriendlyByteBuf buffer) {
        return new BreakthroughC2S(buffer.readUtf(100));
    }

    /**
     * @param packet the packet
     * @param supplier the network context supplier
     */
    public static void handle(BreakthroughC2S packet,
                              Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || packet.track == null) {
                return;
            }
            Track.byId(packet.track).ifPresent(track -> {
                // A106.3: a refused attempt speaks WHY (visibility
                // stays A106's canBreakthrough rule - FLAG: hidden
                // vs refusing; we refuse so ready never vanishes).
                if (!attemptAllowed(player.level(),
                        player.blockPosition())) {
                    player.sendSystemMessage(Component.translatable(
                            "message.dragonminez_cultivation"
                                    + ".breakthrough_no_sky"));
                    return;
                }
                // A106: the button initiates the TRIBULATION - the
                // strikes, the storm and the resolve live in
                // Tribulation; this packet is only the ask.
                Tribulation.begin(player, track);
            });
        });
        context.setPacketHandled(true);
    }

    /**
     * Canon A106.3's attempt preconditions: the dimension must carry
     * a sky and the spot must stand in the open.
     *
     * <p>Citations (javap on the 1.20.1-47.4.18 artifacts): the
     * dimension half is {@code net.minecraft.world.level.dimension.
     * DimensionType#hasSkyLight()} ({@code public boolean
     * hasSkyLight()}; the sibling {@code hasCeiling()} exists but
     * "has a sky" is the literal ruling - the End has skylight and
     * passes, the Nether has not and refuses). The open-area half is
     * {@code Level#canSeeSky(BlockPos)}, the inherited default on
     * {@code net.minecraft.world.level.BlockAndTintGetter}:
     * {@code return this.getBrightness(LightLayer.SKY, pos) >=
     * this.getMaxLightLevel();} - vanilla's own skylight check, so no
     * manual upward scan is needed (it IS the column's sky light).</p>
     *
     * <p>Both gate the ATTEMPT, not the button's availability (A106's
     * visibility rule stays {@code canBreakthrough}; FLAG that
     * interaction for the owner).</p>
     *
     * @param level the level the attempt would happen in
     * @param pos the would-be tribulant's position
     * @return true when the attempt may proceed
     */
    public static boolean attemptAllowed(Level level, BlockPos pos) {
        return level != null && pos != null
                && level.dimensionType().hasSkyLight()
                && level.canSeeSky(pos);
    }

    /**
     * The server-side action behind the screen's Breakthrough button
     * (the gametest drives this exact seam): advance the track when its
     * ladder brims, the gate opens and A106.3's sky preconditions
     * hold. A null holder, an unknown track, a realm below its
     * threshold, a closed divine gate or a roofed/roofless-dimension
     * spot all refuse without moving anything. No messaging here - the
     * caller owns the feedback, so the seam stays free of any
     * connection requirement.
     *
     * @param player the action's holder
     * @param track the track to break through
     * @return true when the breakthrough happened
     */
    public static boolean attemptBreakthrough(Player player, Track track) {
        if (player == null || track == null) {
            return false;
        }
        if (!attemptAllowed(player.level(), player.blockPosition())) {
            return false;
        }
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
        return data != null && data.tryBreakthrough(player, track);
    }

    /**
     * The success line, spoken from the tribulation's resolve where
     * the holder is a live server player (wording FLAGGED): the realm
     * the holder now stands in, in the admin setter's own shape.
     *
     * @param player the breakthrough's holder
     * @param track the track that advanced
     */
    public static void speak(ServerPlayer player, Track track) {
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
        RealmLadder ladder = RealmLadderManager.INSTANCE.ladder(track)
                .orElse(null);
        // Mock players gametests spawn carry no connection - the line
        // is feedback, never the state change.
        if (data == null || ladder == null || player.connection == null) {
            return;
        }
        int tier = Math.min(data.tier(track), ladder.lastIndex());
        player.sendSystemMessage(Component.translatable(
                "message.dragonminez_cultivation.breakthrough",
                player.getDisplayName(), tier + 1, ladder.tier(tier).name(),
                Component.translatable(track.labelKey())));
        // Canon A116: the big event announces through Sparking's own
        // milestone channel - the same title packet trio every other
        // discovery rides (the GOLD headline, the YELLOW detail).
        DiscoveryTitleInvoker.cultivation$title(player,
                Component.translatable(
                        "message.dragonminez_cultivation."
                                + "discovery.breakthrough_title"),
                Component.translatable(
                        "message.dragonminez_cultivation.breakthrough",
                        player.getDisplayName(), tier + 1,
                        ladder.tier(tier).name(),
                        Component.translatable(track.labelKey())));
    }
}
//?}
