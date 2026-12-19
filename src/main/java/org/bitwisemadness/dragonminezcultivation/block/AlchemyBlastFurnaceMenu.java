//? if forge {
package org.bitwisemadness.dragonminezcultivation.block;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.item.crafting.RecipeType;
import org.bitwisemadness.dragonminezcultivation.registry.MenuTypes;

/**
 * The Spirit Forge's menu (A86): vanilla blast-furnace behaviour at the
 * measured art coordinates. Geometry (176x166 panel space): input
 * window c(57,23), fuel c(57,62.5) (both ~6.5px left of vanilla),
 * output c(123.5,43.5) - vanilla-equal; grid cell centers 17.5..156.5
 * (pitch ~17.2), main rows 96/113/129.5, hotbar 150 (vanilla-equal).
 *
 * <p>A86.1/A86.2: art grid pitch ~17.5 vs vanilla 18, so the
 * TEXTURE content is scaled by s=181/176 and pre-cropped to 176x166
 * (draw = exact bg rect); constants are the art holes under
 * t=(p-88)*s+88 - grid pitch 18, columns 7..150 vs vanilla 8..152.</p>
 */
public class AlchemyBlastFurnaceMenu extends AbstractAlchemyMenu {

    private static final int[] INPUT = {49, 14};
    private static final int[] FUEL = {49, 54};
    private static final int[] OUTPUT = {118, 34};
    private static final int[] COLUMNS = {7, 25, 43, 61, 78, 97, 114, 133,
            150};
    private static final int[] ROWS = {89, 106, 123};
    private static final int HOTBAR_Y = 145;

    /** Server constructor: the real forge container + its data. */
    public AlchemyBlastFurnaceMenu(int containerId, Inventory inventory,
            Container machine, ContainerData data) {
        super(MenuTypes.ALCHEMY_BLAST_FURNACE.get(), RecipeType.BLASTING,
                RecipeBookType.BLAST_FURNACE, containerId, inventory, machine,
                data);
    }

    /** Client constructor (MenuType factory): ghost container. */
    public AlchemyBlastFurnaceMenu(int containerId, Inventory inventory) {
        super(MenuTypes.ALCHEMY_BLAST_FURNACE.get(), RecipeType.BLASTING,
                RecipeBookType.BLAST_FURNACE, containerId, inventory);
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
