//? if forge {
package org.bitwisemadness.dragonminezcultivation.trickle;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * The travel accumulator (cultivation#1's "blocks, flights" row): each
 * server tick a player's step is pooled per player, and every full
 * {@value #FLUSH_BLOCKS} blocks the pool pays the {@code travel} row -
 * walking, dashing and flight all count.
 *
 * <p>A step longer than {@value #TELEPORT_GAP} blocks in one tick
 * (teleport, respawn, dimension change) resets the pool instead of
 * feeding it, so warps never pay out as travel. The pool is dropped on
 * logout, so it never outlives its player.</p>
 */
public final class TrickleTravel {

    /** Blocks in one tick that read as a teleport, not travel. */
    private static final double TELEPORT_GAP = 16.0D;

    /** Blocks pooled before one payout. */
    private static final double FLUSH_BLOCKS = 100.0D;

    /** Player id to {@code [x, y, z, pooled blocks]} - server thread only. */
    private static final Map<UUID, double[]> POOL = new HashMap<>();

    private TrickleTravel() {
    }

    /**
     * Server tick (END phase, once per tick): pool the step and flush
     * whole hundreds into the travel row.
     *
     * @param event the player tick
     */
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END
                || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        Vec3 pos = player.position();
        UUID id = player.getUUID();
        double[] pool = POOL.get(id);
        if (pool == null) {
            POOL.put(id, new double[] {pos.x, pos.y, pos.z, 0.0D});
            return;
        }
        double dx = pos.x - pool[0];
        double dy = pos.y - pool[1];
        double dz = pos.z - pool[2];
        double step = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (step > TELEPORT_GAP) {
            POOL.put(id, new double[] {pos.x, pos.y, pos.z, 0.0D});
            return;
        }
        pool[0] = pos.x;
        pool[1] = pos.y;
        pool[2] = pos.z;
        pool[3] += step;
        if (pool[3] >= FLUSH_BLOCKS) {
            double blocks = Math.floor(pool[3] / FLUSH_BLOCKS) * FLUSH_BLOCKS;
            pool[3] -= blocks;
            TrickleManager.INSTANCE.pay(player, "travel", blocks);
        }
    }

    /**
     * Drops the pool when a player leaves - fresh on their return.
     *
     * @param event the logout
     */
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        reset(event.getEntity().getUUID());
    }

    /**
     * Drops one player's pool by id (canon A117): a Character Slots
     * switch restores the character's own position, so the pooled
     * distance belongs to the old character's walk - the next tick's
     * position restore reads as a teleport gap anyway, but the drop
     * makes the reset deterministic instead of emergent.
     *
     * @param id the player id whose pool drops
     */
    public static void reset(UUID id) {
        POOL.remove(id);
    }
}
//?}
