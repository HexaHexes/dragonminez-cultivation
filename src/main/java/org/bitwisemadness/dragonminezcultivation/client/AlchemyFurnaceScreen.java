//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.gui.screens.recipebook.SmeltingRecipeBookComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.bitwisemadness.dragonminezcultivation.block.AlchemyFurnaceMenu;
import org.bitwisemadness.dragonminezcultivation.block.AlchemyMachine;

/**
 * The Spirit Crucible's screen (A86): a thin vanilla-style furnace
 * screen over OUR menu and OUR complete panel texture - the parent
 * stores the texture (private field) so renderBg's first blit draws the
 * A86 art, and the mixin fixes that blit's UV math (the 7-int overload
 * assumes a 256x256 sheet) plus swaps the flame/arrow sources (A87).
 * The recipe-book component mirrors vanilla FurnaceScreen exactly
 * (javap-cited: SmeltingRecipeBookComponent, no-arg).
 */
public class AlchemyFurnaceScreen
        extends AbstractFurnaceScreen<AlchemyFurnaceMenu> {

    /**
     * @param menu our menu
     * @param inventory the player inventory
     * @param title the screen title
     */
    public AlchemyFurnaceScreen(AlchemyFurnaceMenu menu,
            Inventory inventory, Component title) {
        super(menu, new SmeltingRecipeBookComponent(), inventory, title,
                AlchemyMachine.FURNACE_GUI);
    }
}
//?}
