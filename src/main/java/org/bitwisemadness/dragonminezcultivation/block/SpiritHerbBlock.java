//? if forge {
package org.bitwisemadness.dragonminezcultivation.block;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/**
 * The one plant-shaped block every spirit herb shares (issue #2): no
 * collision, no light, and its own drop path - vanilla loot tables cannot
 * read block entities, so the harvest item comes from the stored roll.
 */
public class SpiritHerbBlock extends Block implements EntityBlock {

    public SpiritHerbBlock() {
        super(BlockBehaviour.Properties.of()
                .noCollission()
                .noOcclusion()
                .instabreak()
                .sound(SoundType.CROP));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpiritHerbBlockEntity(pos, state);
    }

    /**
     * The harvest drop: the species' spirit item carrying this plant's stored
     * stamps, never a re-roll. The block entity rides in the loot context on
     * every drop path - mining, explosion and block update alike.
     *
     * @param state the state being dropped
     * @param params the loot context the vanilla drop path built
     * @return the stamped herb stack, empty when the store is gone
     */
    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        SpiritHerbBlockEntity herb = storedHerb(params);
        return herb == null ? List.of() : List.of(herb.toItemStack());
    }

    private static SpiritHerbBlockEntity storedHerb(LootParams.Builder params) {
        BlockEntity entity = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (entity instanceof SpiritHerbBlockEntity found) {
            return found;
        }
        Vec3 origin = params.getOptionalParameter(LootContextParams.ORIGIN);
        if (origin == null) {
            return null;
        }
        BlockEntity atOrigin = params.getLevel().getBlockEntity(
                BlockPos.containing(origin.x, origin.y, origin.z));
        return atOrigin instanceof SpiritHerbBlockEntity found ? found : null;
    }
}
//?}
