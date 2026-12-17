//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.client.render.effects.KiSenseAuraRenderer;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.bitwisemadness.dragonminezcultivation.client.BeastInnerAura;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The spirit-beast inner circle's seam (canon A52): DMZ's private
 * aura pass gets one hook on every return, so their own early guards
 * (no stats copy, no aura shader) gate our draw exactly as they gate
 * theirs, and the ring lands in the same pass state they left behind.
 */
@Mixin(value = KiSenseAuraRenderer.class, remap = false)
public final class KiSenseAuraInnerMixin {

    private KiSenseAuraInnerMixin() {
    }

    /**
     * Runs after their layers on every exit of the pass.
     *
     * @param mc the client
     * @param event the level stage carrying pose, camera and frustum
     * @param iris whether their Iris branch ran
     * @param ci the injection callback
     */
    @Inject(method = "renderAuras", at = @At("RETURN"))
    private static void cultivation$innerBeastCircles(
            Minecraft mc, RenderLevelStageEvent event, boolean iris,
            CallbackInfo ci) {
        BeastInnerAura.render(mc, event);
    }
}
//?}
