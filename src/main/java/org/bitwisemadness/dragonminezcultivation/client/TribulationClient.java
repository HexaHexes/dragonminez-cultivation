//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;

/**
 * The client mirror of the tribulation movement lock (canon A111):
 * the server refuses the tribulant's position-bearing move packets
 * ({@code ServerGamePacketListenerImpl.handleMovePlayer} - the
 * authoritative gate), but vanilla's local prediction keeps moving
 * the local player between the rejections and the rubber-band shows.
 * This mirror holds the local player on the synced anchor every
 * client tick instead - the drift never reaches the wire. Rotation is
 * never touched (looking around stays free), a vehicle ride is left
 * to the vehicle (FLAG: vehicle packets are a different type the
 * server gate does not cover), and the pose itself needs nothing here
 * - it rides DMZ's own {@code TriggerAnimationS2C} channel.
 */
@Mod.EventBusSubscriber(modid = DragonMineZCultivation.MOD_ID,
        value = Dist.CLIENT)
public final class TribulationClient {

    /** Whether this client's holder is mid-tribulation. */
    private static boolean locked;

    /** The anchor the server pinned at {@code begin}. */
    private static double anchorX;
    private static double anchorY;
    private static double anchorZ;

    private TribulationClient() {
    }

    /**
     * The packet's client half: applies (or clears) the lock and the
     * anchor it holds.
     *
     * @param synced whether the tribulation holds this holder
     * @param x the anchor x (unused while unlocking)
     * @param y the anchor y
     * @param z the anchor z
     */
    public static void applyLock(boolean synced, double x, double y,
                                 double z) {
        locked = synced;
        anchorX = x;
        anchorY = y;
        anchorZ = z;
    }

    /**
     * The hold: zero the local motion and re-anchor onto the synced
     * spot, rotation preserved - run at END so the tick's own physics
     * (input, gravity, a jump impulse) are undone before the next
     * frame renders anything.
     *
     * @param event the client tick
     */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !locked) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isPassenger()) {
            return;
        }
        mc.player.setDeltaMovement(Vec3.ZERO);
        mc.player.absMoveTo(anchorX, anchorY, anchorZ,
                mc.player.getYRot(), mc.player.getXRot());
    }

    /**
     * Drops the lock when the session ends - a relog spawns a fresh
     * unposed, unheld holder (the tribulation itself ended with the
     * disconnect server-side).
     *
     * @param event the logout
     */
    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        locked = false;
    }

    /**
     * The next id for a client-local visual bolt - NEGATIVE, so it can
     * never collide with the server's positively numbered entities.
     */
    private static int localEntityId = -1;

    /**
     * The strike's look (canon A111, owner rulings: no fire, no rod
     * mechanics): a LOCAL {@code LightningBolt} spawned on this client
     * only - never registered server-side, so the bolt's server-side
     * side effects ({@code spawnFire}, {@code powerLightningRod},
     * {@code clearCopperOnLightningStrike}, the damage box and its
     * conversions, the game event) never run anywhere. The client tick
     * is the whole vanilla presentation: the bright column, the sky
     * flash ({@code setSkyFlashTime(2)}) and the thunder
     * ({@code playLocalSound}, volume 10000.0F) - byte-cited from
     * {@code LightningBolt.tick}'s client branch.
     *
     * @param x the strike's x
     * @param y the strike's y
     * @param z the strike's z
     */
    public static void spawnStrike(double x, double y, double z) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        LightningBolt bolt = new LightningBolt(EntityType.LIGHTNING_BOLT,
                mc.level);
        bolt.setId(localEntityId--);
        bolt.setVisualOnly(true);
        bolt.moveTo(x, y, z, bolt.getYRot(), bolt.getXRot());
        mc.level.putNonPlayerEntity(bolt.getId(), bolt);
    }
}
//?}
