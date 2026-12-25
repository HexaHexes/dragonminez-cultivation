//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.network.StormZoneS2C;

/**
 * The zone list's client half (canon A111 follow-up, owner ruling:
 * GLOBAL zone list - every client decides locally): the server's
 * rows land here ({@link #apply}) and this tick presents ONLY the
 * zone the local player stands in - a downpour of blue falling-water
 * droplets (the vanilla drop, which splashes on landing) seeded
 * above the player under open sky, plus a positional thunder rumble
 * at the zone's anchor, distance-delayed so it lags in from the
 * storm's heart. Outside every zone the list is inert; a logout
 * clears it and the next login re-sends it. The dimension-wide
 * storm ({@code StormWeather}) is untouched - this is the
 * localized enrichment the zone ruling asked for.
 */
@Mod.EventBusSubscriber(modid = DragonMineZCultivation.MOD_ID,
        value = Dist.CLIENT)
public final class StormZoneClient {

    /** Droplets spawned per tick while inside a zone. */
    private static final int DROPS_PER_TICK = 5;
    /** Ticks between thunder rumbles (minimum, plus a random span). */
    private static final long RUMBLE_MIN = 140L;
    /** Random span added to the rumble cadence. */
    private static final long RUMBLE_SPAN = 180L;

    /** The server's zone list - inert until a packet lands. */
    private static List<StormZoneS2C.Row> zones = List.of();

    /** Client tick of the next rumble (0 = fires on first entry). */
    private static long nextRumbleAt;

    private StormZoneClient() {
    }

    /**
     * The packet's client half: the server's current list replaces
     * the local copy (an empty list falls every zone away).
     *
     * @param received the rows the server sent
     */
    public static void apply(List<StormZoneS2C.Row> received) {
        // defensive copy: the wire's list must never alias the
        // static field (SpotBugs EI_EXPOSE_STATIC_REP2)
        zones = List.copyOf(received);
    }

    /** Drops the list on logout - a relog re-sends it at login. */
    public static void clear() {
        zones = List.of();
    }

    /**
     * The presentation tick: inside a zone, seed the downpour around
     * the player and keep the rumble cadence; outside, do nothing.
     *
     * @param event the client tick
     */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || zones.isEmpty()) {
            return;
        }
        StormZoneS2C.Row zone = zoneAt(mc);
        if (zone == null) {
            return;
        }
        rain(mc);
        rumble(mc, zone);
    }

    /**
     * Drops the list when the session ends - a relog spawns a fresh
     * session whose login carries the list again.
     *
     * @param event the logout
     */
    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    /**
     * The zone containing the local player: same dimension and a
     * HORIZONTAL distance inside the radius - the storm's area reads
     * as a cylinder (the bolt-tracking geometry R was derived from
     * measures horizontally), so altitude never pops the downpour.
     *
     * @param mc the client
     * @return the containing zone, or null when outside every one
     */
    private static StormZoneS2C.Row zoneAt(Minecraft mc) {
        String dimension = mc.level.dimension().location().toString();
        Vec3 pos = mc.player.position();
        for (StormZoneS2C.Row zone : zones) {
            if (!zone.dimension().equals(dimension)) {
                continue;
            }
            double dx = pos.x - zone.x();
            double dz = pos.z - zone.z();
            if (dx * dx + dz * dz <= zone.radius() * zone.radius()) {
                return zone;
            }
        }
        return null;
    }

    /**
     * The downpour: falling-water droplets (blue, splashing where
     * they land) seeded above the player and only where the sky is
     * open, so roofs stay dry inside the zone.
     *
     * @param mc the client
     */
    private static void rain(Minecraft mc) {
        Vec3 pos = mc.player.position();
        for (int i = 0; i < DROPS_PER_TICK; i++) {
            double x = pos.x
                    + (mc.player.getRandom().nextDouble() * 32.0D - 16.0D);
            double z = pos.z
                    + (mc.player.getRandom().nextDouble() * 32.0D - 16.0D);
            double y = pos.y + 8.0D
                    + mc.player.getRandom().nextDouble() * 8.0D;
            if (mc.level.canSeeSky(BlockPos.containing(x, y, z))) {
                mc.level.addParticle(ParticleTypes.FALLING_WATER,
                        x, y, z, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    /**
     * The storm's heartbeat: a positional thunder rumble at the
     * zone's anchor on a randomized cadence - distance-delayed, so
     * the thunder lags in from the tribulant the way real thunder
     * trails its bolt.
     *
     * @param mc the client
     * @param zone the zone the player stands in
     */
    private static void rumble(Minecraft mc, StormZoneS2C.Row zone) {
        long now = mc.level.getGameTime();
        if (now < nextRumbleAt) {
            return;
        }
        nextRumbleAt = now + RUMBLE_MIN
                + (long) (mc.player.getRandom().nextDouble() * RUMBLE_SPAN);
        float pitch = 0.6F
                + (float) (mc.player.getRandom().nextDouble() * 0.3D);
        mc.level.playLocalSound(zone.x(), zone.y(), zone.z(),
                SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER,
                6.0F, pitch, true);
    }
}
//?}
