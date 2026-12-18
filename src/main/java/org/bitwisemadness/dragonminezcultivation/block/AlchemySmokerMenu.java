//? if forge {
package org.bitwisemadness.dragonminezcultivation.block;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.item.crafting.RecipeType;
import org.bitwisemadness.dragonminezcultivation.registry.MenuTypes;

/**
 * The Spirit Still's menu (A86): vanilla smoker behaviour at the
 * measured art coordinates - and the machine whose art lattice differs
 * most from vanilla (narrower pitch). Geometry (176x166 panel space):
 * input window c(60,21.5), fuel c(59.5,66), output c(130,44); grid
 * cell centers 28..146 (pitch ~14.8 vs vanilla 18, origin indented to
 * x20), main rows 100.5/115/131.5, hotbar 150 (vanilla-equal).
 *
 * <p>A86.1/A86.2 (owner: "scaled down a bit too much", then "the
 * lever is the draw size"): this art has the tightest lattice AND
 * the thinnest frame (~5px), so its content scale is capped at
 * s=1.102 with a top-heavy crop (spares the bottom frame; side
 * frames are pasted back by the pipeline) - the grid lands at ~16.5
 * (FLAG: 8% under vanilla 18; s=1.2 would reach 18 but cut the frame
 * and half the hotbar out of the 166px window, which the input hole
 * + hotbar bounds forbid above s=1.153). Constants are the art
 * holes under t(p)=(p-o)*s with o=(8.06,11.7).</p>
 */
public class AlchemySmokerMenu extends AbstractAlchemyMenu {

    private static final int[] INPUT = {49, 3};
    private static final int[] FUEL = {49, 52};
    private static final int[] OUTPUT = {126, 28};
    private static final int[] COLUMNS = {14, 29, 46, 62, 79, 95, 112, 129,
            144};
    private static final int[] ROWS = {89, 106, 124};
    private static final int HOTBAR_Y = 145;

    /** Server constructor: the real still container + its data. */
    public AlchemySmokerMenu(int containerId, Inventory inventory,
            Container machine, ContainerData data) {
        super(MenuTypes.ALCHEMY_SMOKER.get(), RecipeType.SMOKING,
                RecipeBookType.SMOKER, containerId, inventory, machine,
                data);
    }

    /** Client constructor (MenuType factory): ghost container. */
    public AlchemySmokerMenu(int containerId, Inventory inventory) {
        super(MenuTypes.ALCHEMY_SMOKER.get(), RecipeType.SMOKING,
                RecipeBookType.SMOKER, containerId, inventory);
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
