//? if forge {
package org.bitwisemadness.dragonminezcultivation.registry;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.block.SpiritHerbBlock;

/**
 * The block registry: one spirit herb block per block-form species (the
 * senzu seeds are items only), all built from the single
 * {@link SpiritHerbBlock} class and all carrying the one spirit herb
 * block entity type.
 */
public final class Blocks {

    /** The shared block registry; later content adds its entries here. */
    public static final DeferredRegister<Block> REGISTER =
            DeferredRegister.create(ForgeRegistries.BLOCKS, DragonMineZCultivation.MOD_ID);

    private static final Map<String, RegistryObject<SpiritHerbBlock>> SPIRIT =
            new LinkedHashMap<>();

    static {
        for (SpiritSpecies.Entry entry : SpiritSpecies.ALL) {
            if (!entry.blockForm()) {
                continue;
            }
            String id = entry.id();
            SPIRIT.put(id, REGISTER.register(SpiritSpecies.spiritPath(id),
                    SpiritHerbBlock::new));
        }
    }

    private Blocks() {
    }

    /**
     * @param speciesId the species id
     * @return that species' spirit herb block, empty for an unknown species
     */
    public static Optional<Block> spiritBlock(String speciesId) {
        RegistryObject<SpiritHerbBlock> object = SPIRIT.get(speciesId);
        return object == null ? Optional.empty() : Optional.of(object.get());
    }

    /**
     * @return every registered spirit herb block, for the block entity type
     */
    public static Block[] spiritBlocks() {
        Block[] blocks = new Block[SPIRIT.size()];
        int index = 0;
        for (RegistryObject<SpiritHerbBlock> object : SPIRIT.values()) {
            blocks[index++] = object.get();
        }
        return blocks;
    }
}
//?}
