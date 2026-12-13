//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.client.gui.character.SkillsMenuScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The TP skill-upgrade button is gone (decision 7, issue #4 WP4-D1):
 * skill levels grow through usage now, and the server refuses the
 * UPGRADE action - keeping the button would only offer a refusal. The
 * button's cost read happens inside this method, so cancelling at HEAD
 * removes the control and its TP cost line together.
 *
 * <p>Client array: the target screen never loads on a dedicated
 * server, and per docs/mixin-rules.md client mixins are verified with
 * one {@code runClient} boot, not the gametest.</p>
 */
@Mixin(value = SkillsMenuScreen.class, remap = false)
public final class SkillsMenuUpgradeButtonMixin {

    private SkillsMenuUpgradeButtonMixin() {
    }

    @Inject(method = "initUpgradeButton", at = @At("HEAD"), cancellable = true)
    private void cultivation$removeTpUpgradeButton(CallbackInfo ci) {
        ci.cancel();
    }
}
//?}
