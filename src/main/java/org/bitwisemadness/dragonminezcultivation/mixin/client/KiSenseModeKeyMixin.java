//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.client.events.ClientStatsEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Shift + the Ki Sense hotkey becomes the ley visualisation chord
 * (canon A28): the click is consumed as usual but swallowed while
 * Shift is down, so DMZ cycles its own sense mode only on the plain
 * press and our client tick owns the shift-chord. The target is the
 * synthetic lambda that holds DMZ's KI_SENSE consumeClick call - a
 * DMZ update that renames it fails this injection loudly, not silently.
 */
@Mixin(value = ClientStatsEvents.class, remap = false)
public final class KiSenseModeKeyMixin {

    private KiSenseModeKeyMixin() {
    }

    /**
     * @param mapping the Ki Sense key being polled
     * @return the click, unless Shift is held - then false, so DMZ's
     *     mode cycle skips this press while the chord is ours
     */
    @Redirect(method = "lambda$onClientTick$4", remap = true, at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/KeyMapping;consumeClick()Z"))
    private static boolean cultivation$leyModeChord(KeyMapping mapping) {
        boolean clicked = mapping.consumeClick();
        return clicked && !Screen.hasShiftDown();
    }
}
//?}
