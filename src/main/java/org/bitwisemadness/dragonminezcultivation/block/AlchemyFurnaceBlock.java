//? if forge {
package org.bitwisemadness.dragonminezcultivation.block;

import net.minecraft.core.BlockPos;
import net.minecraft.stats.Stats;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.bitwisemadness.dragonminezcultivation.registry.BlockEntities;

/**
 * The alchemy furnace block (canon A67): a vanilla furnace wearing our
 * block entity. Everything stock is inherited - state (facing/lit),
 * placement, use routing, particles, ticker plumbing - and the three
 * overrides are the seam vanilla's type checks would otherwise close:
 * {@link #newBlockEntity} hosts our entity, {@link #getTicker} passes our
 * type to the shared furnace ticker (vanilla compares against
 * {@code BlockEntityType.FURNACE} and would return null), and
 * {@link #openContainer} checks the {@code instanceof FurnaceBlockEntity}
 * gate our abstract-based entity cannot pass (javap-verified), then
 * awards the stock furnace stat exactly like vanilla does.
 */
public class AlchemyFurnaceBlock extends FurnaceBlock {

    /**
     * @param properties the block properties (copied from the vanilla
     *     furnace: tool rules, strength and the lit light level)
     */
    public AlchemyFurnaceBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AlchemyFurnaceBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,
            BlockState state, BlockEntityType<T> type) {
        return createFurnaceTicker(level, type,
                BlockEntities.ALCHEMY_FURNACE.get());
    }

    @Override
    protected void openContainer(Level level, BlockPos pos, Player player) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof AlchemyFurnaceBlockEntity) {
            player.openMenu((MenuProvider) blockEntity);
            player.awardStat(Stats.INTERACT_WITH_FURNACE);
        }
    }
}
//?}
