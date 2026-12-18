//? if forge {
package org.bitwisemadness.dragonminezcultivation.block;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.item.crafting.RecipeType;
import org.bitwisemadness.dragonminezcultivation.registry.MenuTypes;

/**
 * The Spirit Crucible's menu (A86): vanilla furnace behaviour at the
 * measured art coordinates. Geometry (176x166 panel space, holes
 * detected at luminance &lt;72, grid cells from the v5 edge profile):
 * input window c(55,22), fuel c(55,64.5), output c(127.5,44) - each
 * minus 8 for the 16px slot top-left; grid columns from the cell
 * edges 12..163 (centers 19..157, pitch ~17.2 vs vanilla 18), main
 * rows centers 96.5/113.5/130, hotbar center 150 (vanilla-equal).
 * Blocks keep vanilla furnace mechanics; only positions differ.
 *
 * <p>A86.1/A86.2 (owner: "scaled down a bit too much", then "the
 * lever is the draw size"): the art's grid pitch is 17 vs vanilla
 * 18, so the TEXTURE content is scaled by s=186/176 and pre-cropped
 * to 176x166 while the screen blits the exact vanilla bg rect; these
 * constants are the art holes under t=(p-88)*s+88 - the grid lands
 * on vanilla's 18px lattice (columns 7..153 vs vanilla 8..152).</p>
 */
public class AlchemyFurnaceMenu extends AbstractAlchemyMenu {

    private static final int[] INPUT = {45, 10};
    private static final int[] FUEL = {45, 55};
    private static final int[] OUTPUT = {122, 34};
    private static final int[] COLUMNS = {7, 25, 43, 61, 79, 97, 116, 135,
            153};
    private static final int[] ROWS = {89, 107, 125};
    private static final int HOTBAR_Y = 146;

    /** Server constructor: the real crucible container + its data. */
    public AlchemyFurnaceMenu(int containerId, Inventory inventory,
            Container machine, ContainerData data) {
        super(MenuTypes.ALCHEMY_FURNACE.get(), RecipeType.SMELTING,
                RecipeBookType.FURNACE, containerId, inventory, machine,
                data);
    }

    /** Client constructor (MenuType factory): ghost container. */
    public AlchemyFurnaceMenu(int containerId, Inventory inventory) {
        super(MenuTypes.ALCHEMY_FURNACE.get(), RecipeType.SMELTING,
                RecipeBookType.FURNACE, containerId, inventory);
    }

    @Override
    protected int[] inputPosition() {
        return INPUT;
    }

    @Override
    protected int[] fuelPosition() {
        return FUEL;
    }

    @Override
    protected int[] outputPosition() {
        return OUTPUT;
    }

    @Override
    protected int[] columnXs() {
        return COLUMNS;
    }

    @Override
    protected int[] mainRowYs() {
        return ROWS;
    }

    @Override
    protected int hotbarY() {
        return HOTBAR_Y;
    }
}
//?}
