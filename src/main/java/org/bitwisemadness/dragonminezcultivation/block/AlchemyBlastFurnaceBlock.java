//? if forge {
package org.bitwisemadness.dragonminezcultivation.block;

import net.minecraft.core.BlockPos;
import net.minecraft.stats.Stats;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BlastFurnaceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.bitwisemadness.dragonminezcultivation.registry.BlockEntities;

/**
 * The alchemy blast furnace block (canon A67): a vanilla blast furnace
 * wearing our block entity. The same three seams as the alchemy furnace
 * - entity, ticker type and the open-container instanceof gate - plus
 * the blast furnace's own stat (javap-verified: the vanilla block's
 * {@code openContainer} awards {@code INTERACT_WITH_BLAST_FURNACE} and
 * opens a blast menu).
 */
public class AlchemyBlastFurnaceBlock extends BlastFurnaceBlock {

    /**
     * @param properties the block properties (copied from the vanilla
     *     blast furnace: tool rules, strength and the lit light level)
     */
    public AlchemyBlastFurnaceBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AlchemyBlastFurnaceBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,
            BlockState state, BlockEntityType<T> type) {
        return createFurnaceTicker(level, type,
                BlockEntities.ALCHEMY_BLAST_FURNACE.get());
    }

    @Override
    protected void openContainer(Level level, BlockPos pos, Player player) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof AlchemyBlastFurnaceBlockEntity) {
            player.openMenu((MenuProvider) blockEntity);
            player.awardStat(Stats.INTERACT_WITH_BLAST_FURNACE);
        }
    }
}
//?}
