//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.tribulation;

import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.level.ServerPlayer;
import org.bitwisemadness.dragonminezcultivation.tribulation.Tribulation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The server-authoritative half of the tribulation movement lock
 * (canon A111), riding the seam vanilla's own movement rules live in
 * (cited, javap on the 1.20.1-47.4.18 artifacts):
 * {@code ServerGamePacketListenerImpl.handleMovePlayer} is where
 * every client move packet becomes a server position - vanilla's own
 * "moved too quickly"/"moved wrongly" checks sit inside it - so a
 * cancelled packet is a movement that never happened.
 *
 * <p>Only position-bearing packets are refused:
 * {@code ServerboundMovePlayerPacket#hasPosition()} is false on the
 * look-only {@code Rot} packets, so rotation flows and the tribulant
 * can still look around (the flagged reading: rotation is not
 * movement). A combined {@code PosRot} while walking loses its
 * rotation too - moot in practice, because the client mirror
 * ({@code TribulationClient}) holds the local player on the anchor
 * before a walking packet is ever sent. The lock consults
 * {@link Tribulation#movementLocked}, the same seam the gametest
 * pins, so the mixin itself stays a two-line delegation.</p>
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerMoveGateMixin {

    /**
     * The listener's holder - declared on the target class itself
     * (javap: {@code public ServerPlayer player}), so the shadow is
     * rule-3 safe.
     */
    @Shadow
    public ServerPlayer player;

    /**
     * Refuses a tribulant's position updates at the packet's HEAD -
     * none of vanilla's movement processing (including its collision
     * and fall-damage bookkeeping) runs for a refused packet.
     *
     * @param packet the client's move packet
     * @param ci the callback that refuses the packet
     */
    @Inject(method = "handleMovePlayer", at = @At("HEAD"),
            cancellable = true)
    private void cultivation$holdTribulant(ServerboundMovePlayerPacket packet,
                                           CallbackInfo ci) {
        if (!packet.hasPosition()
                || !Tribulation.movementLocked(player)) {
            return;
        }
        ci.cancel();
    }
}
//?}
