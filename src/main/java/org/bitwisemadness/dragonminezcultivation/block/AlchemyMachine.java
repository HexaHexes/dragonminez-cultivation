//? if forge {
package org.bitwisemadness.dragonminezcultivation.block;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * The A67 machine seam: one marker per alchemy furnace family block
 * entity (canon A67 - "only the intended families refine"). The stamping
 * mixin and the GUI overlay mixin both resolve through this interface
 * instead of concrete types, so a vanilla furnace or a datapack's own
 * furnace block entity never takes the stamping path and never wears our
 * GUI art.
 */
public interface AlchemyMachine {

    /**
     * The GUI overlay this machine's screen draws over the vanilla
     * furnace panel (A67 art: one 176x166 overlay per machine).
     *
     * @return the overlay texture id inside this mod's namespace
     */
    ResourceLocation guiTexture();

    /**
     * The input gate for slot 0 (canon A67's "only the intended
     * families refine" - the herb gate for the furnace and smoker, the
     * spirit-ore gate for the blast furnace). The block entity ANDs this
     * with vanilla's own slot rules, so GUI insertion, hopper insertion
     * and shift-click all read the same verdict through
     * {@code canPlaceItem}.
     *
     * @param stack the candidate input stack
     * @return true when this machine refines the stack
     */
    boolean refines(ItemStack stack);
}
//?}
