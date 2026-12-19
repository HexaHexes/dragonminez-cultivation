//? if forge {
package org.bitwisemadness.dragonminezcultivation.block;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.FurnaceFuelSlot;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * The A86 menu seam: the owner's complete GUI textures put every frame
 * at its own coordinates (measured per machine - geometry table in the
 * A86 report), so the machines cannot keep vanilla's hardcoded slot
 * positions. The vanilla {@link AbstractFurnaceMenu} constructor adds
 * the stock furnace slots (javap-cited: plain Slot(0) at 56,17,
 * FurnaceFuelSlot at 56,53, FurnaceResultSlot at 116,35, then the 3x9
 * grid at 8+18c / 84+18r and the hotbar at 142) - this base clears that
 * list immediately and re-adds the SAME slot classes (same indices,
 * same behaviour, vanilla sync/recipe-book compatible) at the measured
 * art coordinates each machine supplies. {@code Slot.x/y} are final
 * (javap-cited), hence clear-and-readd instead of repositioning.
 *
 * <p>The menu also carries OUR {@code MenuType} through the vanilla
 * 7-arg constructor (javap-cited: the MenuType parameter lands in the
 * final {@code menuType} field) - the open-screen packet must name our
 * type so the client builds OUR menu class with OUR coordinates instead
 * of vanilla's.</p>
 */
abstract class AbstractAlchemyMenu extends AbstractFurnaceMenu {

    /** Client-only constructor: ghost container + stock data slots. */
    protected AbstractAlchemyMenu(MenuType<?> type,
            RecipeType<? extends AbstractCookingRecipe> recipeType,
            RecipeBookType bookType, int containerId, Inventory inventory) {
        this(type, recipeType, bookType, containerId, inventory,
                new SimpleContainer(3), new SimpleContainerData(4));
    }

    /** Server constructor: the real machine container + its data. */
    protected AbstractAlchemyMenu(MenuType<?> type,
            RecipeType<? extends AbstractCookingRecipe> recipeType,
            RecipeBookType bookType, int containerId, Inventory inventory,
            Container machine, ContainerData data) {
        super(type, recipeType, bookType, containerId, inventory, machine,
                data);
        relocate(machine, inventory);
    }

    /** @return {x, y} of the art's input window (slot top-left) */
    protected abstract int[] inputPosition();

    /** @return {x, y} of the art's fuel window (slot top-left) */
    protected abstract int[] fuelPosition();

    /** @return {x, y} of the art's output window (slot top-left) */
    protected abstract int[] outputPosition();

    /** @return the nine inventory column x positions (art lattice) */
    protected abstract int[] columnXs();

    /** @return the three main inventory row y positions (art lattice) */
    protected abstract int[] mainRowYs();

    /** @return the hotbar row y of the art lattice */
    protected abstract int hotbarY();

    /**
     * Swap the constructor's vanilla-coordinate slots for the same slot
     * classes at the machine's measured art coordinates. Slot indices
     * stay vanilla (0-2 machine, 3-29 grid, 30-38 hotbar) so container
     * sync, quick-move and the recipe book are untouched.
     *
     * @param machine the (client-side ghost) machine container
     * @param inventory the player inventory
     */
    /**
     * Repositions the vanilla slot set onto the measured art holes.
     *
     * <p>Slots are replaced in place through the public {@code slots}
     * list: {@link #addSlot} appends to {@code slots}, {@code lastSlots}
     * AND {@code remoteSlots} together, so a clear+re-add leaves the
     * backing lists at 78 entries and the initial sync packet crashes
     * the client (getSlot(39) OOB). Keeping the count at 39 keeps all
     * three lists in lockstep (javap: {@code Slot.index} is public
     * non-final, so the new slot can be re-stamped with its position).
     * </p>
     */
    private void relocate(Container machine, Inventory inventory) {
        int[] input = inputPosition();
        replaceSlot(0, new Slot(machine, 0, input[0], input[1]));
        int[] fuel = fuelPosition();
        replaceSlot(1, new FurnaceFuelSlot(this, machine, 1,
                fuel[0], fuel[1]));
        int[] output = outputPosition();
        replaceSlot(2, new FurnaceResultSlot(inventory.player, machine,
                2, output[0], output[1]));
        int[] columns = columnXs();
        int[] rows = mainRowYs();
        int index = 3;
        for (int row = 0; row < rows.length; row++) {
            for (int col = 0; col < columns.length; col++) {
                replaceSlot(index++, new Slot(inventory,
                        9 + row * 9 + col, columns[col], rows[row]));
            }
        }
        for (int col = 0; col < columns.length; col++) {
            replaceSlot(index++, new Slot(inventory, col, columns[col],
                    hotbarY()));
        }
    }

    /** Swaps one slot at its fixed position (count never changes). */
    private void replaceSlot(int index, Slot slot) {
        slot.index = index;
        slots.set(index, slot);
    }
}
//?}
