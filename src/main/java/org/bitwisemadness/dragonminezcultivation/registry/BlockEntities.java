//? if forge {
package org.bitwisemadness.dragonminezcultivation.registry;

import com.mojang.datafixers.types.Type;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.block.SpiritHerbBlockEntity;

/**
 * The block entity registry: one type carried by every crop position our
 * mixin hosts (issue #2, Option 1) - the stored roll lives in the block
 * entity, never in a block state, so no grade x class state explosion.
 */
public final class BlockEntities {

    /** The shared block entity registry; later content adds entries here. */
    public static final DeferredRegister<BlockEntityType<?>> REGISTER =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES,
                    DragonMineZCultivation.MOD_ID);

    /** The one type every spirit-stamped crop shares. */
    public static final RegistryObject<BlockEntityType<SpiritHerbBlockEntity>> SPIRIT_HERB =
            REGISTER.register("spirit_herb", () -> BlockEntityType.Builder
                    .of(SpiritHerbBlockEntity::new, cropBlocks())
                    .build(noDataFixerType()));

    private BlockEntities() {
    }

    /**
     * The type's valid block set is fixed at construction, so it is taken
     * from the registry: block entity types register after every block, and
     * the mixin turns exactly the crop family into our hosts.
     *
     * @return every registered crop block
     */
    private static Block[] cropBlocks() {
        return ForgeRegistries.BLOCKS.getValues().stream()
                .filter(block -> block instanceof CropBlock)
                .toArray(Block[]::new);
    }

    /**
     * @return null: a block entity this mod invented has no legacy NBT for
     *         the data fixer to rewrite, which is what vanilla's own
     *         {@code register} helper passes for an unregistered id
     */
    private static Type<?> noDataFixerType() {
        return null;
    }
}
//?}
