//? if forge {
package org.bitwisemadness.dragonminezcultivation.block;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.registry.BlockEntities;
import org.bitwisemadness.dragonminezcultivation.registry.Items;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritRoll;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritStamps;

/**
 * The one block entity every spirit-stamped crop carries (issue #2): blocks
 * cannot carry NBT, so the grade roll lives here from convert or place time
 * until the harvest drop reads it back - one roll, one source of truth.
 *
 * <p>Unstamped crops - every crop the mixin hosts by default - serialize no
 * roll at all, which is what keeps the per-position chunk cost down.</p>
 */
public class SpiritHerbBlockEntity extends BlockEntity {

    private boolean stamped;
    private int grade = SpiritRoll.MIN_GRADE;
    private String bloodlineClass = SpiritRoll.BLOODLINE_CLASSES.get(0);
    private int realmStage = SpiritRoll.MIN_GRADE;
    private float energyAmount;
    private float energyDensity;

    public SpiritHerbBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntities.SPIRIT_HERB.get(), pos, state);
    }

    /**
     * Stores the roll the convert or place command made for this plant.
     *
     * @param roll the resolved grade and class
     */
    public void stamp(SpiritRoll.Roll roll) {
        stamped = true;
        grade = roll.grade();
        bloodlineClass = roll.bloodlineClass();
        realmStage = roll.realmStage();
        energyAmount = roll.energyAmount();
        energyDensity = roll.energyDensity();
        setChanged();
    }

    /**
     * @return true once a convert or place command stamped this plant
     */
    public boolean isStamped() {
        return stamped;
    }

    /**
     * @return the stored roll, exactly as it was stamped
     */
    public SpiritRoll.Roll roll() {
        return new SpiritRoll.Roll(grade, bloodlineClass, realmStage,
                energyAmount, energyDensity);
    }

    /**
     * The harvest drop: this plant's spirit item carrying this plant's
     * stored stamps, so the material keeps what the block showed.
     *
     * @return the stamped spirit item, empty when unstamped or foreign
     */
    public ItemStack toItemStack() {
        Optional<String> species = speciesId();
        if (!stamped || species.isEmpty()) {
            return ItemStack.EMPTY;
        }
        Optional<Item> item = Items.spiritItem(species.get());
        if (item.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item.get());
        stack.setTag(SpiritStamps.withSpecies(roll(), species.get()));
        return stack;
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (!tag.contains(SpiritStamps.GRADE)) {
            return;
        }
        stamped = true;
        grade = tag.getInt(SpiritStamps.GRADE);
        bloodlineClass = tag.getString(SpiritStamps.BLOODLINE_CLASS);
        realmStage = tag.getInt(SpiritStamps.REALM_STAGE);
        energyAmount = tag.getFloat(SpiritStamps.ENERGY_AMOUNT);
        energyDensity = tag.getFloat(SpiritStamps.ENERGY_DENSITY);
        if (!SpiritRoll.isGrade(grade)) {
            grade = SpiritRoll.MIN_GRADE;
        }
        if (!SpiritRoll.isBloodlineClass(bloodlineClass)) {
            bloodlineClass = SpiritRoll.BLOODLINE_CLASSES.get(0);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        // An unstamped crop writes no roll: the default load state is exactly
        // what it already is, so the fields would only grow every chunk file.
        if (!stamped) {
            return;
        }
        tag.putInt(SpiritStamps.GRADE, grade);
        tag.putString(SpiritStamps.BLOODLINE_CLASS, bloodlineClass);
        tag.putInt(SpiritStamps.REALM_STAGE, realmStage);
        tag.putFloat(SpiritStamps.ENERGY_AMOUNT, energyAmount);
        tag.putFloat(SpiritStamps.ENERGY_DENSITY, energyDensity);
    }

    /**
     * @return the species this crop's spirit form carries, empty when the
     *         block mirrors no registered species
     */
    private Optional<String> speciesId() {
        ResourceLocation blockId = ForgeRegistries.BLOCKS.getKey(getBlockState().getBlock());
        return blockId == null ? Optional.empty()
                : SpiritSpecies.bySourceBlock(blockId).map(SpiritSpecies.Entry::id);
    }
}
//?}
