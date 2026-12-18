//? if forge {
package org.bitwisemadness.dragonminezcultivation.block;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;

/**
 * The A67 machine seam: one marker per alchemy furnace family block
 * entity (canon A67 - "only the intended families refine"). The
 * stamping mixin resolves through this interface instead of concrete
 * types, so a vanilla furnace or a datapack's own furnace block entity
 * never takes the stamping path.
 *
 * <p>A86: the GUI panel is now the COMPLETE art passed to each custom
 * screen (the screens' identity check in the renderBg mixin keys off
 * the texture's namespace - the screen itself declares which machine it
 * draws).</p>
 */
public interface AlchemyMachine {

    /**
     * The complete A86 panel textures (one per machine, 176x166).
     *
     * <p>A86.1: each file name is also the widget-derivation base in
     * the renderBg mixin ({@code alchemy_blast} - not the block id
     * {@code alchemy_blast_furnace}), so panel, widgets and the block
     * texture family ({@code alchemy_blast_*}) all agree.</p>
     */
    ResourceLocation FURNACE_GUI = new ResourceLocation(
            DragonMineZCultivation.MOD_ID,
            "textures/gui/container/alchemy_furnace.png");
    ResourceLocation BLAST_GUI = new ResourceLocation(
            DragonMineZCultivation.MOD_ID,
            "textures/gui/container/alchemy_blast.png");
    ResourceLocation SMOKER_GUI = new ResourceLocation(
            DragonMineZCultivation.MOD_ID,
            "textures/gui/container/alchemy_smoker.png");

    /**
     * The GUI panel this machine's screen draws (A86: the complete
     * texture; kept on the block entity for the registration pins).
     *
     * @return the panel texture id inside this mod's namespace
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
