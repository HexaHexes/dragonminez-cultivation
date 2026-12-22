//? if forge {
package org.bitwisemadness.dragonminezcultivation.fengshui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;

/**
 * Reads the sitter's surroundings into a {@link FengShuiScorer.View}
 * and hands the score back (cultivation#1 M2's site factor): the
 * five-elements cube scan around the anchor plus the form/light
 * checks, then {@link FengShuiScorer} does the math.
 *
 * <p>Scan cost discipline (plan section 7): the radius cube is read
 * only inside the meditation cycle (100 ticks), and the score is
 * TTL-cached per player for {@code fengshui.rescanIntervalTicks}
 * (one cycle by default) - never per tick, never a chunk load (the
 * sitter's anchor chunk is loaded by definition).</p>
 *
 * <p>Blast-resistant means explosion resistance at or above
 * {@link #RESISTANCE_FLOOR}: stone, brick, wood and concrete walls
 * count as backing, wool, slime and glass do not.</p>
 */
public final class FengShuiSite {

    /**
     * The blast-resistance floor of a backing block (a real wall:
     * stone 6, planks 3, dirt 2.5 pass; wool 0.8, glass 0.3 fail).
     */
    private static final float RESISTANCE_FLOOR = 1.0F;

    /** One cached score: its value and the tick it expires on. */
    private record Cached(double score, long expiresAt) {
    }

    /** A precompiled element match: element id plus block test. */
    private record Rule(String element, Predicate<BlockState> test) {
    }

    /** Per-player score cache (server thread only, like the cycle). */
    private static final Map<UUID, Cached> CACHE = new HashMap<>();

    private FengShuiSite() {
    }

    /**
     * The cached site factor for a sitter: the fresh score rescanned
     * at most once per {@code fengshui.rescanIntervalTicks}, and
     * exactly 1.0 while the feature is off (a neutral site must stay
     * neutral - the payout's gametest contract).
     *
     * @param player the meditating player
     * @return the feng-shui score (1.0 when disabled)
     */
    public static double factor(ServerPlayer player) {
        if (player == null || !CultivationConfig.fengshuiEnabled()) {
            return 1.0D;
        }
        long now = player.level().getGameTime();
        Cached cached = CACHE.get(player.getUUID());
        if (cached != null && cached.expiresAt() > now) {
            return cached.score();
        }
        double score = scan(player);
        CACHE.put(player.getUUID(), new Cached(score,
                now + CultivationConfig.fengshuiRescanIntervalTicks()));
        return score;
    }

    /**
     * Drops one player's cached score (canon A117): a Character Slots
     * switch can teleport the body to another character's position, and
     * the cached score describes the OLD spot - the next
     * {@link #factor} call rescans instead of serving the stale entry.
     *
     * @param id the player id whose cached score drops
     */
    public static void drop(UUID id) {
        if (id != null) {
            CACHE.remove(id);
        }
    }

    /**
     * A fresh, uncached scan - tests drive this directly so the TTL
     * never masks a rebuilt spot.
     *
     * @param player the sitter
     * @return the raw feng-shui score for the current surroundings
     */
    public static double scan(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return 1.0D;
        }
        if (FengShuiManager.INSTANCE.isEmpty()) {
            return 1.0D;
        }
        FengShuiElements rows = FengShuiManager.INSTANCE.elements()
                .orElse(FengShuiElements.EMPTY);
        FengShuiTerms terms = FengShuiManager.INSTANCE.terms()
                .orElse(FengShuiTerms.EMPTY);
        BlockPos anchor = player.blockPosition();
        float yaw = player.getYRot();
        FengShuiScorer.View view = new FengShuiScorer.View(
                scanElements(level, anchor, rows),
                backing(level, anchor, yaw, terms),
                openView(level, anchor, yaw, terms),
                waterFront(level, anchor, yaw, terms),
                waterBelow(level, anchor, terms),
                level.canSeeSky(anchor),
                level.isDay());
        return FengShuiScorer.score(view, rows, terms,
                CultivationConfig.fengshuiMinScore(),
                CultivationConfig.fengshuiMaxScore(),
                CultivationConfig.fengshuiScoreMultiplier());
    }

    /**
     * The five-elements cube: every block within the configured
     * radius of the anchor, matched against the element rows' block
     * and tag ids (first matching row wins).
     *
     * @param level the level to read
     * @param anchor the sitter's feet block
     * @param rows the element rows
     * @return element id to hit count
     */
    private static Map<String, Integer> scanElements(ServerLevel level,
                                                     BlockPos anchor,
                                                     FengShuiElements rows) {
        Map<String, Integer> hits = new HashMap<>();
        if (rows.elements().isEmpty()) {
            return hits;
        }
        int radius = CultivationConfig.fengshuiRadius();
        List<Rule> rules = rules(rows);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    String element = elementOf(
                            level.getBlockState(anchor.offset(dx, dy, dz)),
                            rules);
                    if (element != null) {
                        hits.merge(element, 1, Integer::sum);
                    }
                }
            }
        }
        return hits;
    }

    /**
     * Compiles the element rows' block/tag ids into matchers once
     * per scan (729 reads x a handful of ids, no per-block parsing).
     *
     * @param rows the element rows
     * @return the matchers in row order
     */
    private static List<Rule> rules(FengShuiElements rows) {
        List<Rule> rules = new ArrayList<>();
        for (Map.Entry<String, FengShuiElements.ElementRow> entry
                : rows.elements().entrySet()) {
            for (String spec : entry.getValue().blocks()) {
                if (spec.startsWith("#")) {
                    TagKey<Block> tag = TagKey.create(Registries.BLOCK,
                            new ResourceLocation(spec.substring(1)));
                    rules.add(new Rule(entry.getKey(),
                            state -> state.is(tag)));
                } else {
                    ResourceLocation blockId = new ResourceLocation(spec);
                    rules.add(new Rule(entry.getKey(),
                            state -> BuiltInRegistries.BLOCK
                                    .getKey(state.getBlock())
                                    .equals(blockId)));
                }
            }
        }
        return rules;
    }

    /**
     * @param state the block state under test
     * @param rules the compiled element matchers
     * @return the first matching element id, or null for no element
     */
    private static String elementOf(BlockState state, List<Rule> rules) {
        for (int i = 0; i < rules.size(); i++) {
            Rule rule = rules.get(i);
            if (rule.test().test(state)) {
                return rule.element();
            }
        }
        return null;
    }

    /**
     * The backing term: a solid, blast-resistant column behind the
     * sitter (opposite of the yaw's facing), {@code backingDepth}
     * blocks deep at the sitter's height and one above - a real wall,
     * not a decorative face (cultivation#1's "solid backing behind").
     *
     * @param level the level to read
     * @param anchor the sitter's feet block
     * @param yaw the sitter's facing
     * @param terms the form/light row
     * @return whether the backing column is complete
     */
    private static boolean backing(ServerLevel level, BlockPos anchor,
                                   float yaw, FengShuiTerms terms) {
        if (terms.backing() <= 0.0D) {
            return false;
        }
        Direction behind = Direction.fromYRot(yaw).getOpposite();
        for (int depth = 1; depth <= terms.backingDepth(); depth++) {
            for (int height = 0; height <= 1; height++) {
                BlockPos pos = anchor.relative(behind, depth).above(height);
                BlockState state = level.getBlockState(pos);
                if (!state.canOcclude()
                        || state.getBlock().getExplosionResistance()
                                < RESISTANCE_FLOOR) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * The open-view term: no solid block in front of the sitter at
     * eye height within {@code viewReach} (glass and slabs keep the
     * view open - they are not solid).
     *
     * @param level the level to read
     * @param anchor the sitter's feet block
     * @param yaw the sitter's facing
     * @param terms the form/light row
     * @return whether the view ahead is clear
     */
    private static boolean openView(ServerLevel level, BlockPos anchor,
                                    float yaw, FengShuiTerms terms) {
        if (terms.openView() <= 0.0D) {
            return false;
        }
        Direction front = Direction.fromYRot(yaw);
        for (int depth = 1; depth <= terms.viewReach(); depth++) {
            BlockPos pos = anchor.relative(front, depth).above(1);
            if (level.getBlockState(pos).canOcclude()) {
                return false;
            }
        }
        return true;
    }

    /**
     * The water-front term: water within {@code waterReach} blocks in
     * front, at the sitter's height or {@code waterDepth} levels
     * below it (cultivation#1's "water in front and below").
     *
     * @param level the level to read
     * @param anchor the sitter's feet block
     * @param yaw the sitter's facing
     * @param terms the form/light row
     * @return whether water fronts the spot
     */
    private static boolean waterFront(ServerLevel level, BlockPos anchor,
                                      float yaw, FengShuiTerms terms) {
        if (terms.waterFront() <= 0.0D) {
            return false;
        }
        Direction front = Direction.fromYRot(yaw);
        for (int depth = 1; depth <= terms.waterReach(); depth++) {
            for (int drop = 0; drop < terms.waterDepth(); drop++) {
                BlockPos pos = anchor.relative(front, depth).below(drop);
                if (isWater(level.getBlockState(pos))) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * The water-below term: water anywhere in the 3x3 underfoot ring
     * between one and {@code waterDepth} blocks down.
     *
     * @param level the level to read
     * @param anchor the sitter's feet block
     * @param terms the form/light row
     * @return whether water sits under the spot
     */
    private static boolean waterBelow(ServerLevel level, BlockPos anchor,
                                      FengShuiTerms terms) {
        if (terms.waterBelow() <= 0.0D) {
            return false;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int drop = 1; drop <= terms.waterDepth(); drop++) {
                    BlockPos pos = anchor.offset(dx, -drop, dz);
                    if (isWater(level.getBlockState(pos))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * @param state the block state under test
     * @return whether it holds the water fluid ({@code #minecraft:water}
     *     - source and flowing alike)
     */
    private static boolean isWater(BlockState state) {
        return state.getFluidState().is(FluidTags.WATER);
    }
}
//?}
