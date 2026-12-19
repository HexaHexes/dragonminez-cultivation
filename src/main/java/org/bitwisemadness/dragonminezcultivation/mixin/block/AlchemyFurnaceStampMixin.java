//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.block;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.bitwisemadness.dragonminezcultivation.block.AlchemyMachine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The A67 merge guard, reduced by canon A98 to exactly what still has
 * to live on vanilla's private {@code canBurn}. Stamping itself moved
 * into {@code RefiningRecipe.assemble} (recipe-side, self-contained),
 * and the recipe-type coexistence decision makes that complete: our
 * machines' lookup asks OUR {@code refining*} types only, so every row
 * that can cook on them is a {@code RefiningRecipe} and every such
 * {@code assemble} copies slot 0's stamps (a six-key superset of what
 * the retired {@code burn}/{@code canBurn} stamping redirects added).
 * A datapack cannot route a vanilla-typed row onto our machines, and
 * vanilla furnaces never asked for our stamps - so both redirects are
 * gone and no mixin sits on {@code burn} any more.
 *
 * <p>The guard cannot follow the stamping recipe-side: vanilla's
 * {@code canBurn} compares the assembled candidate with the output
 * slot through {@link ItemStack#isSameItem}, which is item-identity
 * only and tag-blind, and the subsequent {@code grow} merge lives in
 * vanilla's private {@code burn} - neither is a seam a recipe callback
 * can reach. The redirect therefore keeps differently-stamped results
 * from merging while falling through to stock behaviour when the block
 * entity is not one of our machines, so vanilla furnaces keep
 * byte-identical semantics.</p>
 */
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class AlchemyFurnaceStampMixin {

    @Redirect(method = "canBurn(Lnet/minecraft/core/RegistryAccess;"
            + "Lnet/minecraft/world/item/crafting/Recipe;"
            + "Lnet/minecraft/core/NonNullList;I)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/"
                    + "item/ItemStack;isSameItem(Lnet/minecraft/world/"
                    + "item/ItemStack;Lnet/minecraft/world/item/ItemStack;)"
                    + "Z"))
    private boolean cultivation$strictMerge(ItemStack left, ItemStack right) {
        if ((Object) this instanceof AlchemyMachine) {
            return ItemStack.isSameItemSameTags(left, right);
        }
        return ItemStack.isSameItem(left, right);
    }
}
//?}
