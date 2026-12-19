//? if forge {
package org.bitwisemadness.dragonminezcultivation.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.recipe.RefiningRecipe;
import org.bitwisemadness.dragonminezcultivation.alchemy.AlchemyPaths;
import org.bitwisemadness.dragonminezcultivation.registry.BlockEntities;

/**
 * The alchemy blast furnace's block entity (canon A67): refines spirit
 * ore into spirit ingot (A63's ore/ingot family, gated by the exact
 * string id so this branch compiles and runs without the parallel
 * branch - FLAG dependency). The A81 ruling gave the machines their OWN
 * recipe type ({@code refining_blasting}), so vanilla's blast furnace
 * can never see our rows; the halved fuel duration and the blast menu
 * mirror vanilla's blast furnace line (javap-verified:
 * {@code getBurnDuration / 2} on the vanilla entity).
 */
public class AlchemyBlastFurnaceBlockEntity extends AbstractFurnaceBlockEntity
        implements AlchemyMachine {

    /** The complete A86.1 panel texture (A86.1: alchemy_blast.png). */
    private static final ResourceLocation GUI = new ResourceLocation(
            DragonMineZCultivation.MOD_ID,
            "textures/gui/container/alchemy_blast.png");

    /**
     * @param pos the block position
     * @param state the placed block state
     */
    public AlchemyBlastFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntities.ALCHEMY_BLAST_FURNACE.get(), pos, state,
                RefiningRecipe.TYPE_BLASTING);
    }

    @Override
    public ResourceLocation guiTexture() {
        return GUI;
    }

    @Override
    public boolean refines(ItemStack stack) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && AlchemyPaths.refinesSpiritOre(
                id.getNamespace(), id.getPath());
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable(
                "container.dragonminez_cultivation.alchemy_blast_furnace");
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId,
            Inventory inventory) {
        return new AlchemyBlastFurnaceMenu(containerId, inventory, this,
                this.dataAccess);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_INPUT && !refines(stack)) {
            return false;
        }
        return super.canPlaceItem(slot, stack);
    }

    @Override
    protected int getBurnDuration(ItemStack stack) {
        return super.getBurnDuration(stack) / 2;
    }

    /**
     * Canon A99: the extraction payout (vanilla's seam, called from
     * {@code FurnaceResultSlot}) lands as SPIRITUAL cultivation XP
     * through {@link AlchemyMachineXp} instead of experience orbs -
     * accumulation, trigger and hopper behaviour stay vanilla.
     *
     * @param player the player extracting the result
     */
    @Override
    public void awardUsedRecipesAndPopExperience(ServerPlayer player) {
        AlchemyMachineXp.awardSpiritual(this, player);
    }
}
//?}
