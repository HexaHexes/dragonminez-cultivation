//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.training;

import com.dragonminez.common.stats.character.Resources;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.trickle.MinigameRow;
import org.bitwisemadness.dragonminezcultivation.trickle.TrickleManager;
import org.bitwisemadness.dragonminezcultivation.wish.TpApConversion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The grant half of the training-minigame trickle (cultivation#1's
 * minigame table): DMZ funnels every finished run's reward through
 * this one method - {@code finish}'s only call of it - so its HEAD
 * pays the run's datapack row whenever a {@code finish} is in flight
 * (the stash from {@link MinigameTrickleMixin}) and pays nothing for
 * the six unrelated grant sites (combat, craft, break, passive,
 * travel TP).
 *
 * <p>Canon A113 (via the A31 pattern): the same HEAD also converts a
 * finished run's reward from training points to attribute points.
 * This mixin is the minigame member of the {@code reward.*} A31
 * family's shape ({@code AttributeRewardApMixin}, {@code
 * TpsRewardApMixin}, {@code TpsWishApMixin}) - extended in place
 * rather than duplicated as a fourth file because it ALREADY targets
 * the exact grant method with the exact discriminator: a second
 * mixin on {@code Resources#addBoostedTrainingPoints} would re-read
 * the same stash to separate minigame grants from the other five
 * call sites, and two HEAD injectors on one method would only add an
 * ordering question the single handler cannot have. The conversion
 * follows {@code TpsRewardApMixin}'s documented anchor: a minigame
 * reward is a RAW TP grant (DMZ prices it in training points, not
 * attributes), so it converts on the reference curve - the same
 * number a preview would quote, at the derived A31.2 rate - and the
 * credit lands on the SAME wallet the whole family pays
 * ({@code Resources#addPendingAttributePoints}), never a separate
 * pool. Config off ({@code CultivationConfig.enabled()} false) stands
 * the conversion down entirely: the stock TP credit (and its
 * cancellable {@code TPGainEvent}) runs exactly as DMZ shipped it.
 * The datapack trickle below keeps paying in both states - it is a
 * cultivation channel of its own, not the reward.</p>
 */
@Mixin(value = Resources.class, remap = false)
public final class KiGrantTrickleMixin {

    private KiGrantTrickleMixin() {
    }

    /**
     * Pays the finished run's row for the boosted points DMZ is about
     * to grant, then - while the config is on and the run is a
     * minigame's - pays the converted AP instead of the training
     * points; no stashed run means no payout and no conversion.
     *
     * @param amount the boosted training points about to be granted
     * @param ci the injection callback (the grant runs unless the
     *     conversion replaced it)
     */
    @Inject(method = "addBoostedTrainingPoints", at = @At("HEAD"),
            cancellable = true)
    private void cultivation$trickle(double amount, CallbackInfo ci) {
        TrickleManager.Pending pending =
                TrickleManager.INSTANCE.pendingFinish();
        if (pending == null || !(amount > 0.0D)) {
            return;
        }
        if (!(pending.session() instanceof MinigameSessionAccessor accessor)) {
            return;
        }
        String game = accessor.cultivation$minigameId();
        if (!game.isEmpty()) {
            TrickleManager.INSTANCE.payMinigame(pending.player(),
                    MinigameRow.PREFIX + game, amount);
        }
        if (!CultivationConfig.enabled()) {
            return;
        }
        int ap = TpApConversion.toAp(amount);
        if (ap > 0) {
            ((Resources) (Object) this).addPendingAttributePoints(ap);
        }
        // A31's shape: the TP never lands while the conversion stands -
        // and with it the TPGainEvent whose TP figure no longer exists.
        ci.cancel();
    }
}
//?}
