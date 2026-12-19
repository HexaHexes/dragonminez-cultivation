//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.gui.screens.recipebook.SmokingRecipeBookComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.bitwisemadness.dragonminezcultivation.block.AlchemyMachine;
import org.bitwisemadness.dragonminezcultivation.block.AlchemySmokerMenu;

/**
 * The Spirit Still's screen (A86): vanilla smoker screen shape
 * (javap-cited: SmokingRecipeBookComponent) over our menu and our
 * complete panel texture.
 */
public class AlchemySmokerScreen
        extends AbstractFurnaceScreen<AlchemySmokerMenu> {

    /**
     * @param menu our menu
     * @param inventory the player inventory
     * @param title the screen title
     */
    public AlchemySmokerScreen(AlchemySmokerMenu menu,
            Inventory inventory, Component title) {
        super(menu, new SmokingRecipeBookComponent(), inventory, title,
                AlchemyMachine.SMOKER_GUI);
    }
}
//?}
