//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.client.gui.character.util.ScaledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Reaches ScaledScreen's protected UI-size accessors. They are
 * declared ON ScaledScreen itself, so an invoker here is legitimate
 * (rule 1 only forbids reaching members a class inherits); callers hop
 * through Object to satisfy SpotBugs' unconfirmed-cast detector - the
 * runtime merge is invisible to static analysis.
 */
@Mixin(value = ScaledScreen.class, remap = false)
public interface ScaledScreenInvoker {

    /**
     * @return the UI-space width the menus lay out in
     */
    @Invoker("getUiWidth")
    int cultivation$getUiWidth();

    /**
     * @return the UI-space height the menus lay out in
     */
    @Invoker("getUiHeight")
    int cultivation$getUiHeight();
}
//?}
