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
 * The alchemy furnace's block entity (canon A67): a stock furnace
 * carrying our machine seam. It refines non-senzu spirit herbs into
 * liquid essence (A62), stamps the output from the input through the
 * stamping mixin's {@link AlchemyMachine} verdict (A67: realm, grade and
 * source_species transfer), and keeps every stock furnace behaviour -
 * fuel, recipe book and hopper faces - with the XP payout re-cast as
 * SPIRITUAL cultivation (A99). The type must be ours, and
 * vanilla's concrete furnace entities hardcode their own type in the
 * constructor (javap-verified), so this extends the shared abstract base;
 * the inherited menu, name and fuel behaviour are re-declared here to
 * match the vanilla furnace line exactly.
 */
public class AlchemyFurnaceBlockEntity extends AbstractFurnaceBlockEntity
        implements AlchemyMachine {

    /** The GUI overlay drawn over the vanilla furnace panel (A67 art). */
    private static final ResourceLocation GUI = new ResourceLocation(
            DragonMineZCultivation.MOD_ID,
            "textures/gui/container/alchemy_furnace.png");

    /**
     * @param pos the block position
     * @param state the placed block state
     */
    public AlchemyFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntities.ALCHEMY_FURNACE.get(), pos, state,
                RefiningRecipe.TYPE);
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
                "container.dragonminez_cultivation.alchemy_furnace");
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId,
            Inventory inventory) {
        return new AlchemyFurnaceMenu(containerId, inventory, this, this.dataAccess);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_INPUT && !refines(stack)) {
            return false;
        }
        return super.canPlaceItem(slot, stack);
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
