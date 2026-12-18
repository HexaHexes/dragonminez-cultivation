//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.block;

import net.minecraft.core.RegistryAccess;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.bitwisemadness.dragonminezcultivation.block.AlchemyMachine;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritStamps;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The A67 stamping seam: the vanilla furnace assembles a FIXED result
 * stack, so the output must carry the input's realm, grade and source
 * species (A62/A67). {@code burn} and {@code canBurn} are private on
 * {@link AbstractFurnaceBlockEntity} (javap-verified - which is why the
 * own-BE override route is dead), and each holds exactly one
 * {@code Recipe#assemble} call, so a {@code @Redirect} stamps the result
 * the moment it is built. The same redirects ALSO stamp
 * {@code canBurn}'s comparison result, and a third redirect tightens
 * that comparison from item-only {@code ItemStack.isSameItem} to
 * {@code isSameItemSameTags} - so a different-stamped result can never
 * merge into an existing output (the vanilla {@code grow} merge in
 * {@code burn} only runs after the tag-strict {@code canBurn} passed
 * with the identical assembled stack). Every handler falls through to
 * stock behaviour when the block entity is not one of our machines, so
 * vanilla furnaces keep byte-identical semantics.
 */
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class AlchemyFurnaceStampMixin {

    @Redirect(method = "burn(Lnet/minecraft/core/RegistryAccess;"
            + "Lnet/minecraft/world/item/crafting/Recipe;"
            + "Lnet/minecraft/core/NonNullList;I)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/"
                    + "item/crafting/Recipe;assemble(Lnet/minecraft/world/"
                    + "Container;Lnet/minecraft/core/RegistryAccess;)"
                    + "Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack cultivation$stampBurn(Recipe recipe,
            Container container, RegistryAccess access) {
        ItemStack output = recipe.assemble(container, access);
        if ((Object) this instanceof AlchemyMachine) {
            return SpiritStamps.transferRefined(container.getItem(0), output);
        }
        return output;
    }

    @Redirect(method = "canBurn(Lnet/minecraft/core/RegistryAccess;"
            + "Lnet/minecraft/world/item/crafting/Recipe;"
            + "Lnet/minecraft/core/NonNullList;I)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/"
                    + "item/crafting/Recipe;assemble(Lnet/minecraft/world/"
                    + "Container;Lnet/minecraft/core/RegistryAccess;)"
                    + "Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack cultivation$stampCanBurn(Recipe recipe,
            Container container, RegistryAccess access) {
        ItemStack output = recipe.assemble(container, access);
        if ((Object) this instanceof AlchemyMachine) {
            return SpiritStamps.transferRefined(container.getItem(0), output);
        }
        return output;
    }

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
