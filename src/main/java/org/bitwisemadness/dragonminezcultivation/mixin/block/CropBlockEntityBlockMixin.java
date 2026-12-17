//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.bitwisemadness.dragonminezcultivation.block.SpiritHerbBlockEntity;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Every crop hosts our spirit block entity (issue #2, Option 1): the grade
 * roll lives on the existing crop instead of a spirit block, so vanilla's
 * own placement, worldgen and chunk-load paths create it for us. The
 * EntityBlock default ticker is null, so a crop never ticks its stamp.
 */
@Mixin(CropBlock.class)
public abstract class CropBlockEntityBlockMixin implements EntityBlock {

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpiritHerbBlockEntity(pos, state);
    }
}
//?}
