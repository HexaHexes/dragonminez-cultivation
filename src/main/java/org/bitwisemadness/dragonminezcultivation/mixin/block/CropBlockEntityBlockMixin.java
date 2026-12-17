//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import org.bitwisemadness.dragonminezcultivation.block.SpiritHerbBlockEntity;
import org.bitwisemadness.dragonminezcultivation.registry.BlockEntities;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Every crop hosts our spirit block entity (issue #2, Option 1): the grade
 * roll lives on the existing crop instead of a spirit block, so vanilla's
 * own placement, worldgen and chunk-load paths create it for us. The
 * ticker is ours (canon A54.2): server crops hand the block entity its
 * accrual cadence, client crops still tick nothing. The {@code growCrops}
 * injection is the bonemeal throttle (canon A54.5): bonemeal reaches the
 * age bump through that method and never through the grow-Pre hook the
 * random-tick path rides, so the shared gate is consulted here too.
 */
@Mixin(CropBlock.class)
public abstract class CropBlockEntityBlockMixin implements EntityBlock {

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpiritHerbBlockEntity(pos, state);
    }

    /**
     * The bonemeal throttle (canon A54.5): {@code CropBlock.performBonemeal}
     * calls this method directly (javap-verified - no grow-Pre hook on the
     * path), and this method is the age bump itself, so a stamped herb
     * whose growth window is closed swallows the bonemeal exactly like a
     * random attempt. Unstamped crops and an open window fall through to
     * stock behaviour untouched.
     *
     * @param level the level growing the crop
     * @param pos the crop's position
     * @param state the crop's state
     * @param ci the callback that cancels the age bump
     */
    @Inject(method = "growCrops(Lnet/minecraft/world/level/Level;"
            + "Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/level/block/state/BlockState;)V",
            at = @At("HEAD"), cancellable = true)
    private void cultivation$throttleBonemeal(Level level, BlockPos pos,
                                              BlockState state, CallbackInfo ci) {
        BlockEntity entity = level.getBlockEntity(pos);
        if (entity instanceof SpiritHerbBlockEntity herb && !herb.growthGate()) {
            ci.cancel();
        }
    }

    /**
     * The server-side accrual ticker: only our block entity type gets one,
     * and only on the server - the client never accrues anything.
     *
     * @param level the level asking for a ticker
     * @param state the crop's state
     * @param type the block entity type the crop would host
     * @return the accrual ticker, or null off-server or for foreign types
     */
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || !BlockEntities.SPIRIT_HERB.get().equals(type)) {
            return null;
        }
        return (tickerLevel, pos, tickerState, blockEntity) -> {
            if (blockEntity instanceof SpiritHerbBlockEntity herb) {
                herb.serverTick(tickerLevel, pos, tickerState);
            }
        };
    }
}
//?}
