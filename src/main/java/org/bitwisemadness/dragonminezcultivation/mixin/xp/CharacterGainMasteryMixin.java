//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.xp;

import org.bitwisemadness.dragonminezcultivation.progression.CultivationRates;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Form mastery scales with cultivation (decision 7). One seam at
 * {@code Character.gainMastery}'s HEAD covers every DMZ call site -
 * the incoming double argument is scaled before the racial multiplier
 * and the share-mastery split run, so both the primary form and any
 * shared forms receive the rate-scaled amount.
 *
 * <p>The player context comes from the Character's {@code statsData}
 * back-reference inside the helper - no target-args capture needed (the
 * pack's Forge line ships no MixinExtras).</p>
 */
@Mixin(value = com.dragonminez.common.stats.character.Character.class, remap = false)
public final class CharacterGainMasteryMixin {

    private CharacterGainMasteryMixin() {
    }

    @ModifyVariable(method = "gainMastery", at = @At("HEAD"), argsOnly = true,
            ordinal = 0)
    private double cultivation$scaleFormMastery(double value, String group,
                                                String form, double amount) {
        return CultivationRates.scaleFormMastery(
                (com.dragonminez.common.stats.character.Character) (Object) this,
                group, form, value);
    }
}
//?}
