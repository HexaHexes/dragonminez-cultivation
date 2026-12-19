//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.gui.screens.recipebook.BlastingRecipeBookComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.bitwisemadness.dragonminezcultivation.block.AlchemyBlastFurnaceMenu;
import org.bitwisemadness.dragonminezcultivation.block.AlchemyMachine;

/**
 * The Spirit Forge's screen (A86): vanilla blast-furnace screen shape
 * (javap-cited: BlastingRecipeBookComponent) over our menu and our
 * complete panel texture.
 */
public class AlchemyBlastFurnaceScreen
        extends AbstractFurnaceScreen<AlchemyBlastFurnaceMenu> {

    /**
     * @param menu our menu
     * @param inventory the player inventory
     * @param title the screen title
     */
    public AlchemyBlastFurnaceScreen(AlchemyBlastFurnaceMenu menu,
            Inventory inventory, Component title) {
        super(menu, new BlastingRecipeBookComponent(), inventory, title,
                AlchemyMachine.BLAST_GUI);
    }
}
//?}
