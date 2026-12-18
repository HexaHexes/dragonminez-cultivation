//? if forge {
package org.bitwisemadness.dragonminezcultivation.registry;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.block.AlchemyBlastFurnaceBlock;
import org.bitwisemadness.dragonminezcultivation.block.AlchemyFurnaceBlock;
import org.bitwisemadness.dragonminezcultivation.block.AlchemySmokerBlock;

/**
 * The block registry: the three A67 alchemy machines. Each block copies
 * its vanilla counterpart's properties (referenced fully qualified -
 * this class carries the same simple name) so tool rules, strength and
 * the lit light level match stock, and each class extends the matching
 * vanilla furnace block - the inherited state (facing/lit), placement,
 * particles, use routing and stats are stock, and the machine's own
 * seams live in the block class and its block entity.
 */
public final class Blocks {

    /** The block registry under the {@code dragonminez_cultivation} namespace. */
    public static final DeferredRegister<Block> REGISTER =
            DeferredRegister.create(ForgeRegistries.BLOCKS,
                    DragonMineZCultivation.MOD_ID);

    /** Refines non-senzu spirit herbs into liquid essence (canon A62/A67). */
    public static final RegistryObject<Block> ALCHEMY_FURNACE =
            REGISTER.register("alchemy_furnace", () -> new AlchemyFurnaceBlock(
                    BlockBehaviour.Properties.copy(
                            net.minecraft.world.level.block.Blocks.FURNACE)));

    /** Refines spirit ore into spirit ingot (canon A63/A67). */
    public static final RegistryObject<Block> ALCHEMY_BLAST_FURNACE =
            REGISTER.register("alchemy_blast_furnace",
                    () -> new AlchemyBlastFurnaceBlock(BlockBehaviour.Properties
                            .copy(net.minecraft.world.level.block.Blocks
                                    .BLAST_FURNACE)));

    /** Refines herbs on the smoking type (canon A67 - FLAG: purpose proposal). */
    public static final RegistryObject<Block> ALCHEMY_SMOKER =
            REGISTER.register("alchemy_smoker", () -> new AlchemySmokerBlock(
                    BlockBehaviour.Properties.copy(
                            net.minecraft.world.level.block.Blocks.SMOKER)));

    private Blocks() {
    }
}
//?}
