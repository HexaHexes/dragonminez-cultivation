//? if forge {
package org.bitwisemadness.dragonminezcultivation.ley;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.Resources;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.block.SpiritHerbBlockEntity;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritBeast;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritRoll;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritStamps;

/**
 * The presence layer (the ley addendum): gathers the sources inside the
 * sitter's radius - online players, spirit-beast-tagged mobs and spirit
 * herbs in loaded chunks - and keeps one cached area value per sitter,
 * advanced by {@link PresenceEquilibrium} once per elapsed cadence. The
 * cache follows the ley reading's TTL discipline: rescanned on a
 * per-sitter phase grid so one tick never scans every sitter, reset on a
 * dimension hop and dropped on logout.
 *
 * <p>Every source value arrives normalized onto the {@code [0,1]} site
 * scale before it may pull: a player contributes their live ki fill as
 * the amount and their ki Purity divisor rescaled from its registered
 * range as the purity; a beast or herb contributes its stamped energy
 * amount (over the placeholder ladder's top) and energy density. A
 * tagged carrier without stamps carries no values to compare, so it is
 * skipped rather than read as zero.</p>
 */
public final class PresenceLayer {

    /**
     * One sitter's presence state (server thread only, like the ley
     * reading cache it rides beside).
     */
    private static final class State {
        /** The level the state belongs to (a hop restarts it). */
        private ServerLevel level;
        /** The drifted area values. */
        private PresenceEquilibrium.Area area;
        /** The last scanned sources (empty until the first scan). */
        private List<PresenceEquilibrium.Source> sources = List.of();
        /** The tick the last cadence step was applied on. */
        private long steppedAt;
        /** The tick the next source scan falls due on. */
        private long scanDueAt;
    }

    /** Per-sitter presence state (server thread only). */
    private static final Map<UUID, State> CACHE = new HashMap<>();

    private PresenceLayer() {
    }

    /**
     * The sitter's current area values: the cached state advanced by
     * every cadence step that came due since the last read. With no
     * source present the state answers the ley base exactly, so an
     * absent presence layer (feature off, nothing in range, first read)
     * is neutral to the last bit - the numbers stay what they were
     * before this layer.
     *
     * @param player the sitter (names the cache entry)
     * @param level the level the read happens in (a hop restarts)
     * @param anchor the spot the sources gather around
     * @param base the ley base values of that spot
     * @param now the current game time
     * @return the area values to fold into the site terms
     */
    public static PresenceEquilibrium.Area read(Player player,
                                                ServerLevel level,
                                                BlockPos anchor,
                                                PresenceEquilibrium.Area base,
                                                long now) {
        if (!CultivationConfig.leyPresenceEnabled()) {
            return base;
        }
        UUID id = player.getUUID();
        State state = CACHE.get(id);
        if (state == null || state.level != level) {
            state = fresh(id, level, anchor, base, now);
            CACHE.put(id, state);
        } else if (now >= state.scanDueAt) {
            state.sources = scan(level, anchor);
            state.scanDueAt = nextScan(id, now);
        }
        int cadence = CultivationConfig.leyPresenceCadenceTicks();
        int steps = PresenceEquilibrium.dueSteps(state.steppedAt, now, cadence);
        state.area = PresenceEquilibrium.resolve(state.area, base,
                state.sources, CultivationConfig.leyPresencePullRate(),
                CultivationConfig.leyPresenceBidirectional(), steps);
        // Nothing present holds the clock at the base; the next scan
        // starts its drift from that read instead of a stale backlog.
        state.steppedAt = state.sources.isEmpty() ? now
                : state.steppedAt + (long) steps * cadence;
        return state.area;
    }

    /**
     * Drops a leaver's presence state - fresh on their return, never a
     * stale area value from another world (the trickle/ley cache-clear
     * pattern).
     *
     * @param playerId the leaving player's id
     */
    public static void forget(UUID playerId) {
        CACHE.remove(playerId);
    }

    // --- internals ----------------------------------------------------

    /**
     * A new sitter's state: seeded at the ley base (neutral), scanned
     * once right away, and phased onto the cadence grid from here.
     *
     * @param id the sitter whose state this is
     * @param level the level the read happens in
     * @param anchor the spot the sources gather around
     * @param base the ley base values of that spot
     * @param now the current game time
     * @return the fresh state
     */
    private static State fresh(UUID id, ServerLevel level, BlockPos anchor,
                               PresenceEquilibrium.Area base, long now) {
        State state = new State();
        state.level = level;
        state.area = base;
        state.sources = scan(level, anchor);
        state.steppedAt = now;
        state.scanDueAt = nextScan(id, now);
        return state;
    }

    /**
     * The next cadence grid point after {@code now}, phase-shifted per
     * sitter (from their id) so a busy tick never scans every sitter at
     * once, while each sitter's own rescans stay exactly one cadence
     * apart.
     *
     * @param id the sitter whose phase to derive
     * @param now the current game time
     * @return the tick the next source scan falls due on
     */
    private static long nextScan(UUID id, long now) {
        int cadence = Math.max(1, CultivationConfig.leyPresenceCadenceTicks());
        long grid = (now / cadence) * cadence
                + Math.floorMod(id.hashCode(), (long) cadence);
        return grid > now ? grid : grid + cadence;
    }

    /**
     * One source scan around the anchor: players, beasts and herbs
     * within the radius, each baked with its type weight times falloff.
     * Only loaded chunks are read (entity sections and {@code
     * getChunkNow} never trigger a load).
     *
     * @param level the level to read (server thread)
     * @param anchor the sitter's feet block
     * @return the present sources (empty when nothing is in range)
     */
    private static List<PresenceEquilibrium.Source> scan(ServerLevel level,
                                                         BlockPos anchor) {
        int radius = CultivationConfig.leyPresenceRadius();
        List<PresenceEquilibrium.Source> sources = new ArrayList<>();
        players(level, anchor, radius, sources);
        beasts(level, anchor, radius, sources);
        herbs(level, anchor, radius, sources);
        return sources;
    }

    /**
     * The online players in range - the sitter included, since a
     * meditating player is present too.
     *
     * @param level the level to read
     * @param anchor the sitter's feet block
     * @param radius the presence radius
     * @param out the scan's output list
     */
    private static void players(ServerLevel level, BlockPos anchor, int radius,
                                List<PresenceEquilibrium.Source> out) {
        double weight = CultivationConfig.leyPresencePlayerWeight();
        if (!(weight > 0.0D)) {
            return;
        }
        for (ServerPlayer candidate : level.players()) {
            double falloff = PresenceEquilibrium.falloff(
                    distance(anchor, candidate.blockPosition()), radius);
            if (falloff <= 0.0D) {
                continue;
            }
            PresenceEquilibrium.Source source =
                    playerSource(candidate, weight * falloff);
            if (source != null) {
                out.add(source);
            }
        }
    }

    /**
     * One player's presence: their live ki fill as the amount (how much
     * ki they carry right now, out of their maximum) and their ki
     * Purity divisor rescaled from its registered range into [0,1] -
     * issue #2's amount/purity vocabulary on the player side.
     *
     * @param player the player in range
     * @param weight the player type weight times the distance falloff
     * @return the source, or null when the player has no stats yet
     */
    private static PresenceEquilibrium.Source playerSource(
            ServerPlayer player, double weight) {
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve().orElse(null);
        if (stats == null) {
            return null;
        }
        Resources resources = stats.getResources();
        if (resources == null) {
            return null;
        }
        float maxKi = stats.getMaxEnergy();
        double amount = maxKi > 0.0F ? resources.getCurrentEnergy() / maxKi
                : 0.0D;
        return new PresenceEquilibrium.Source(clamp01(amount),
                kiPurity(player), weight);
    }

    /**
     * The player's ki Purity on the site scale: the attribute's live
     * value mapped from its registered minimum/maximum into [0,1], read
     * through the registry like {@code CultivationAttributes} does so an
     * unregistered attribute reads as no purity instead of throwing.
     *
     * @param player the player in range
     * @return the purity in [0,1] (0 when the holder has no usable one)
     */
    private static double kiPurity(Player player) {
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation(DragonMineZCultivation.MOD_ID,
                        "ki_purity"));
        AttributeInstance instance = attribute == null
                ? null : player.getAttribute(attribute);
        if (instance == null) {
            return 0.0D;
        }
        double value = instance.getValue();
        if (!(value > 0.0D) || !Double.isFinite(value)) {
            return 0.0D;
        }
        if (attribute instanceof RangedAttribute ranged) {
            double span = ranged.getMaxValue() - ranged.getMinValue();
            return span > 0.0D
                    ? clamp01((value - ranged.getMinValue()) / span) : 0.0D;
        }
        return clamp01(value);
    }

    /**
     * The spirit beasts in range: tagged mobs whose persistent stamps
     * carry their accumulated energy. The entity query only touches
     * loaded sections, so no chunk is ever pulled in by this scan.
     *
     * @param level the level to read
     * @param anchor the sitter's feet block
     * @param radius the presence radius
     * @param out the scan's output list
     */
    private static void beasts(ServerLevel level, BlockPos anchor, int radius,
                               List<PresenceEquilibrium.Source> out) {
        double weight = CultivationConfig.leyPresenceBeastWeight();
        if (!(weight > 0.0D)) {
            return;
        }
        AABB box = new AABB(anchor).inflate(radius);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, box,
                candidate -> candidate.getTags().contains(SpiritBeast.TAG))) {
            double falloff = PresenceEquilibrium.falloff(
                    distance(anchor, mob.blockPosition()), radius);
            if (falloff <= 0.0D) {
                continue;
            }
            CompoundTag stamps = mob.getPersistentData()
                    .getCompound(DragonMineZCultivation.MOD_ID);
            if (stamps.isEmpty()) {
                continue;
            }
            out.add(new PresenceEquilibrium.Source(
                    stampAmount(stamps.getFloat(SpiritStamps.ENERGY_AMOUNT)),
                    clamp01(stamps.getFloat(SpiritStamps.ENERGY_DENSITY)),
                    weight * falloff));
        }
    }

    /**
     * The spirit herbs in range: block entities of our herb blocks in
     * the loaded chunks the radius touches ({@code getChunkNow} answers
     * null for anything not fully loaded, which is skipped).
     *
     * @param level the level to read
     * @param anchor the sitter's feet block
     * @param radius the presence radius
     * @param out the scan's output list
     */
    private static void herbs(ServerLevel level, BlockPos anchor, int radius,
                              List<PresenceEquilibrium.Source> out) {
        double weight = CultivationConfig.leyPresenceHerbWeight();
        if (!(weight > 0.0D)) {
            return;
        }
        int minChunkX = (anchor.getX() - radius) >> 4;
        int maxChunkX = (anchor.getX() + radius) >> 4;
        int minChunkZ = (anchor.getZ() - radius) >> 4;
        int maxChunkZ = (anchor.getZ() + radius) >> 4;
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                LevelChunk chunk = level.getChunkSource()
                        .getChunkNow(chunkX, chunkZ);
                if (chunk == null) {
                    continue;
                }
                herbChunk(chunk, anchor, radius, weight, out);
            }
        }
    }

    /**
     * The herb pass over one loaded chunk's block entities.
     *
     * @param chunk the loaded chunk to read
     * @param anchor the sitter's feet block
     * @param radius the presence radius
     * @param weight the herb type weight
     * @param out the scan's output list
     */
    private static void herbChunk(LevelChunk chunk, BlockPos anchor,
                                  int radius, double weight,
                                  List<PresenceEquilibrium.Source> out) {
        for (Map.Entry<BlockPos, BlockEntity> entry
                : chunk.getBlockEntities().entrySet()) {
            if (!(entry.getValue() instanceof SpiritHerbBlockEntity herb)) {
                continue;
            }
            double falloff = PresenceEquilibrium.falloff(
                    distance(anchor, entry.getKey()), radius);
            if (falloff <= 0.0D) {
                continue;
            }
            SpiritRoll.Roll roll = herb.roll();
            out.add(new PresenceEquilibrium.Source(
                    stampAmount(roll.energyAmount()),
                    clamp01(roll.energyDensity()), weight * falloff));
        }
    }

    /**
     * A stamped energy amount on the site scale: issue #2's placeholder
     * ladder tops out at {@link SpiritRoll#MAX_ENERGY_AMOUNT}, so the
     * top carrier reads 1.0 and anything above (a future growth formula)
     * still clamps at the ceiling.
     *
     * @param amount the raw stamp value
     * @return the amount in [0,1]
     */
    private static double stampAmount(float amount) {
        return clamp01(amount / SpiritRoll.MAX_ENERGY_AMOUNT);
    }

    /**
     * @param from the anchor block
     * @param to the source block
     * @return the euclidean block distance between them
     */
    private static double distance(BlockPos from, BlockPos to) {
        return Math.sqrt(from.distSqr(to));
    }

    /**
     * @param value the raw reading
     * @return the value clamped into {@code [0,1]} (NaN floors at 0)
     */
    private static double clamp01(double value) {
        if (!(value > 0.0D)) {
            return 0.0D;
        }
        return Math.min(value, 1.0D);
    }
}
//?}
