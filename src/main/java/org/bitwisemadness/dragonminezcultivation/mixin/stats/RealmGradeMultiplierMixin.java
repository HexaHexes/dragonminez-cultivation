//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.stats;

import com.dragonminez.common.stats.StatsData;
import org.bitwisemadness.dragonminezcultivation.realm.RealmGradeMultiplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Realm/grade folded into DMZ's stat multipliers (owner ruling: the
 * realm/grade multipliers inject directly into
 * {@code getTotalMultiplier} like forms, everything else through
 * BonusStats). Both injections run at RETURN and scale the stock
 * result by the holder's realm factor (see {@link
 * RealmGradeMultiplier}), so the form/stack/effect/secondary/ki-share
 * chain keeps computing exactly as DMZ wrote it.
 *
 * <p>{@code getSpeed()} is a second, separate injection because DMZ
 * reads speed outside {@code getTotalMultiplier} - the SPEED form
 * multiplier only - so without it the body realm would grow health,
 * stamina, defense, strikes and battle power but never movement.
 * Both handlers stay cheap: this scales a value read per stat, so the
 * factor is one capability resolve, one ladder map read and
 * arithmetic, null-safe and early-returning 1.0.</p>
 */
@Mixin(value = StatsData.class, remap = false)
public final class RealmGradeMultiplierMixin {

    private RealmGradeMultiplierMixin() {
    }

    /**
     * Multiplies the stock total by the realm factor for the queried
     * stat key (1.0 - no related track, no ladder, no holder - leaves
     * the result untouched). Canon A72: the factor is the stat's own
     * track factor times the SPIRITUAL ladder's smaller-scale factor,
     * so the spirit path boosts every stat DMZ scales.
     *
     * @param stat the stat key DMZ is scaling
     * @param cir the callback - the target returns the multiplier, so
     *     Mixin demands the returnable form
     */
    @Inject(method = "getTotalMultiplier(Ljava/lang/String;)D",
            at = @At("RETURN"), cancellable = true)
    private void cultivation$realmFactor(String stat,
            CallbackInfoReturnable<Double> cir) {
        double factor = RealmGradeMultiplier.totalFactorForStat(stat,
                (StatsData) (Object) this);
        if (factor != 1.0D) {
            cir.setReturnValue(cir.getReturnValue() * factor);
        }
    }

    /**
     * The same scaling for speed, whose stock result DMZ computes
     * from the SPEED form multipliers alone.
     *
     * @param cir the callback - the target returns the speed factor,
     *     so Mixin demands the returnable form
     */
    @Inject(method = "getSpeed()D", at = @At("RETURN"), cancellable = true)
    private void cultivation$realmSpeed(CallbackInfoReturnable<Double> cir) {
        double factor = RealmGradeMultiplier.factorForSpeed(
                (StatsData) (Object) this);
        if (factor != 1.0D) {
            cir.setReturnValue(cir.getReturnValue() * factor);
        }
    }
}
//?}
