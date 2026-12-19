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
 * The alchemy smoker's block entity (canon A67 - "smoker = FLAG what it
 * refines"): ships as a second herb-refining machine on the SMOKING
 * recipe type (100t, half fuel like the vanilla smoker - both halves
 * javap-verified), i.e. a faster herb-to-essence path than the furnace.
 * FLAG for the owner: the canon leaves the smoker's purpose open, so the
 * herb gate here is a proposal - re-gate it (or drop the smoking
 * recipes) on the owner's word without touching the block, GUI or
 * stamping seams.
 */
public class AlchemySmokerBlockEntity extends AbstractFurnaceBlockEntity
        implements AlchemyMachine {

    /** The GUI overlay drawn over the vanilla smoker panel (A67 art). */
    private static final ResourceLocation GUI = new ResourceLocation(
            DragonMineZCultivation.MOD_ID,
            "textures/gui/container/alchemy_smoker.png");

    /**
     * @param pos the block position
     * @param state the placed block state
     */
    public AlchemySmokerBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntities.ALCHEMY_SMOKER.get(), pos, state,
                RefiningRecipe.TYPE_SMOKING);
    }

    @Override
    public ResourceLocation guiTexture() {
        return GUI;
    }

    @Override
    public boolean refines(ItemStack stack) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && AlchemyPaths.refinesHerb(
                id.getNamespace(), id.getPath());
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable(
                "container.dragonminez_cultivation.alchemy_smoker");
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId,
            Inventory inventory) {
        return new AlchemySmokerMenu(containerId, inventory, this, this.dataAccess);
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
