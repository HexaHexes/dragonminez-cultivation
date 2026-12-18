//? if forge {
package org.bitwisemadness.dragonminezcultivation.block;

import net.minecraft.core.BlockPos;
import net.minecraft.stats.Stats;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SmokerBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.bitwisemadness.dragonminezcultivation.registry.BlockEntities;

/**
 * The alchemy smoker block (canon A67): a vanilla smoker wearing our
 * block entity. Same three seams as the other two machines (entity,
 * ticker type, open-container instanceof gate) plus the smoker's own
 * stat - the vanilla {@code INTERACT_WITH_SMOKER} constant exists
 * (javap-verified) and the vanilla block awards it in
 * {@code openContainer}.
 */
public class AlchemySmokerBlock extends SmokerBlock {

    /**
     * @param properties the block properties (copied from the vanilla
     *     smoker: tool rules, strength and the lit light level)
     */
    public AlchemySmokerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AlchemySmokerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,
            BlockState state, BlockEntityType<T> type) {
        return createFurnaceTicker(level, type,
                BlockEntities.ALCHEMY_SMOKER.get());
    }

    @Override
    protected void openContainer(Level level, BlockPos pos, Player player) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof AlchemySmokerBlockEntity) {
            player.openMenu((MenuProvider) blockEntity);
            player.awardStat(Stats.INTERACT_WITH_SMOKER);
        }
    }
}
//?}
