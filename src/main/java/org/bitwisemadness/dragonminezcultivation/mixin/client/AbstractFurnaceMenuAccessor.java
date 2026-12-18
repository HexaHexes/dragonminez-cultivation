//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Reads the furnace menu's private {@code container} (javap-verified:
 * {@code private final net.minecraft.world.Container container}, declared
 * on {@link AbstractFurnaceMenu} itself) so the GUI overlay mixin can
 * tell an alchemy machine's menu from a stock furnace's without
 * shadowing anything (docs/mixin-rules.md rules 1-3: an {@code @Accessor}
 * on a target-declared field is the sanctioned reader).
 */
@Mixin(AbstractFurnaceMenu.class)
public interface AbstractFurnaceMenuAccessor {

    /**
     * @return the menu's backing container - the block entity that opened it
     */
    @Accessor("container")
    Container getContainer();
}
//?}
