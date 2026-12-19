//? if forge {
package org.bitwisemadness.dragonminezcultivation.worldgen;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.block.SpiritHerbBlockEntity;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.ley.LeyInterop;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadderManager;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.spirit.HerbAccrualMath;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritEligibility;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritRoll;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritSpawnMath;

/**
 * The spirit herb scatter (canon A51): once per chunk the local ley
 * field's quantity and purity decide how many placement attempts run,
 * each attempt plants one species' crop on the surface and stamps its
 * block entity. The stamp is ley-derived (canon A54.5): a readable field
 * maps its quantity and purity onto the accrual ladder's starting rung,
 * an unreadable one falls back to the stock random roll. The ley read is
 * position-only and the scatter rides the chunk's decoration random, so
 * placement stays deterministic per chunk seed.
 */
public class SpiritHerbFeature extends Feature<NoneFeatureConfiguration> {

    public SpiritHerbFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    /**
     * The species a wild scatter may pick: the datapack list (issue #2's
     * A51 flag), falling back to every crop species before any reload.
     *
     * @return the eligible wild species, in list order
     */
    public static List<SpiritSpecies.Entry> wildSpecies() {
        return SpiritEligibility.INSTANCE.eligible();
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;
        ChunkSite site = site(level, chunkX, chunkZ);
        int attempts = SpiritSpawnMath.attempts(
                CultivationConfig.leySpawnHerbAttemptsPerChunk(),
                site.factors(), random.nextDouble());
        List<SpiritSpecies.Entry> wild = wildSpecies();
        if (attempts <= 0 || wild.isEmpty()) {
            return false;
        }
        boolean placed = false;
        for (int attempt = 0; attempt < attempts; attempt++) {
            placed |= scatter(level, random, chunkX, chunkZ, wild, site.sample());
        }
        return placed;
    }

    /**
     * The chunk's ley read and the factors it resolves to: the read sits
     * at the chunk centre's surface, or is empty when ley is unreadable
     * (the factors then fall back to the configured spawn fallback).
     *
     * @param level the level being generated
     * @param chunkX the chunk's x index
     * @param chunkZ the chunk's z index
     * @return the raw sample and the attempt factors for this chunk
     */
    private static ChunkSite site(WorldGenLevel level, int chunkX, int chunkZ) {
        int centreX = (chunkX << 4) + 8;
        int centreZ = (chunkZ << 4) + 8;
        int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING,
                centreX, centreZ);
        Optional<LeyInterop.SiteSample> sample = LeyInterop.siteAt(
                level.getLevel(), new BlockPos(centreX, surface, centreZ));
        SpiritSpawnMath.Curves curves = new SpiritSpawnMath.Curves(
                CultivationConfig.leySpawnQuantityExponent(),
                CultivationConfig.leySpawnPurityScale());
        double quantity = sample.map(LeyInterop.SiteSample::quantity)
                .orElse(0.0D);
        double purity = sample.map(LeyInterop.SiteSample::purity).orElse(0.0D);
        SpiritSpawnMath.Factors factors = SpiritSpawnMath.factors(
                sample.isPresent(), quantity, purity,
                CultivationConfig.leySpawnStockFallback(), curves);
        return new ChunkSite(sample, factors);
    }

    /**
     * One placement attempt: a surface spot inside the chunk, soil
     * prepared for the picked crop when the ground is tillable, then the
     * crop placed and stamped. A spot the crop cannot survive is left
     * untouched.
     *
     * @param level the level being generated
     * @param random the chunk's decoration random
     * @param chunkX the chunk's x index
     * @param chunkZ the chunk's z index
     * @param wild the eligible species this scatter picks from
     * @param site the chunk's ley read, empty when unreadable
     * @return whether a stamped spirit herb landed
     */
    private static boolean scatter(WorldGenLevel level, RandomSource random,
                                   int chunkX, int chunkZ,
                                   List<SpiritSpecies.Entry> wild,
                                   Optional<LeyInterop.SiteSample> site) {
        int x = (chunkX << 4) + random.nextInt(16);
        int z = (chunkZ << 4) + random.nextInt(16);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        if (y <= level.getMinBuildHeight() || y >= level.getMaxBuildHeight()) {
            return false;
        }
        BlockPos plant = new BlockPos(x, y, z);
        if (!level.getBlockState(plant).isAir()) {
            return false;
        }
        SpiritSpecies.Entry species = wild.get(random.nextInt(wild.size()));
        Block block = ForgeRegistries.BLOCKS.getValue(species.sourceBlock());
        if (!(block instanceof CropBlock)) {
            return false;
        }
        BlockPos soilPos = plant.below();
        BlockState soil = level.getBlockState(soilPos);
        BlockState originalSoil = soil;
        BlockState crop = block.defaultBlockState();
        boolean tilled = false;
        if (!crop.canSurvive(level, plant) && soil.is(BlockTags.DIRT)) {
            tilled = level.setBlock(soilPos,
                    Blocks.FARMLAND.defaultBlockState(), 2);
        }
        if (!crop.canSurvive(level, plant)) {
            if (tilled) {
                level.setBlock(soilPos, originalSoil, 2);
            }
            return false;
        }
        level.setBlock(plant, crop, 2);
        if (!level.getBlockState(plant).is(block)) {
            return false;
        }
        // Worldgen chunks are proto chunks: the block entity materialises
        // on this first read and the stamp lands before anything loads it.
        BlockEntity entity = level.getBlockEntity(plant);
        if (!(entity instanceof SpiritHerbBlockEntity herb)) {
            return false;
        }
        herb.stamp(startRoll(random, site));
        return true;
    }

    /**
     * The wild start roll (canon A54.5): a readable ley maps its
     * quantity and purity onto the accrual ladder's starting rung - the
     * inverse of the shape the cultivated accrual climbs - while the
     * bloodline class still rolls as every other fresh roll rolls it.
     * An unreadable ley (feature off, Sky absent, ley disabled) falls
     * back to the stock random roll, exactly A51's pre-A54.5 stamp
     * (flagged fallback).
     *
     * @param random the chunk's decoration random
     * @param site the chunk's ley read, empty when unreadable
     * @return the roll the fresh herb is stamped with
     */
    private static SpiritRoll.Roll startRoll(RandomSource random,
                                             Optional<LeyInterop.SiteSample> site) {
        if (site.isEmpty()) {
            return SpiritRoll.roll(null, null, new Random(random.nextLong()));
        }
        HerbAccrualMath.Curves curves = new HerbAccrualMath.Curves(
                CultivationConfig.herbAccrualBaseRate(),
                CultivationConfig.herbAccrualQuantityExponent(),
                CultivationConfig.herbAccrualPurityScale());
        HerbAccrualMath.Ladder start = HerbAccrualMath.startLadder(
                site.get().quantity(), site.get().purity(), curves,
                realmCap(), SpiritRoll.MAX_GRADE);
        String bloodlineClass = SpiritRoll.BLOODLINE_CLASSES
                .get(random.nextInt(SpiritRoll.BLOODLINE_CLASSES.size()));
        return SpiritRoll.deriveAt(start.realm(), start.grade(), bloodlineClass);
    }

    /**
     * The realm ceiling a wild start may reach: the loaded energy
     * ladder's tier count, the same source the block entity's accrual
     * cap reads, falling back to the pure math's constant while no
     * ladder has loaded. A103.1: {@link HerbAccrualMath} clamps it
     * into the mortal band, so a wild start never carries a divine
     * realm.
     *
     * @return the highest realm a wild start may carry
     */
    private static int realmCap() {
        return RealmLadderManager.INSTANCE.ladder(Track.ENERGY)
                .map(ladder -> ladder.tiers().size())
                .orElse(HerbAccrualMath.FALLBACK_REALM_CAP);
    }

    /**
     * The chunk's ley read beside the factors it resolves to.
     *
     * @param sample the raw site read, empty when ley is unreadable
     * @param factors the attempt factors for the chunk
     */
    private record ChunkSite(Optional<LeyInterop.SiteSample> sample,
                             SpiritSpawnMath.Factors factors) {
    }
}
//?}
