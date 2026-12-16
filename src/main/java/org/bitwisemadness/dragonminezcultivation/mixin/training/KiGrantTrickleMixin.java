//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.training;

import com.dragonminez.common.stats.character.Resources;
import org.bitwisemadness.dragonminezcultivation.trickle.MinigameRow;
import org.bitwisemadness.dragonminezcultivation.trickle.TrickleManager;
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
 * travel TP). The original always runs: DMZ's cancellable
 * {@code TPGainEvent} pipeline must keep working.
 */
@Mixin(value = Resources.class, remap = false)
public final class KiGrantTrickleMixin {

    private KiGrantTrickleMixin() {
    }

    /**
     * Pays the finished run's row for the boosted points DMZ is about
     * to grant; no stashed run means no payout.
     *
     * @param amount the boosted training points about to be granted
     * @param ci the injection callback (the grant runs regardless)
     */
    @Inject(method = "addBoostedTrainingPoints", at = @At("HEAD"))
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
    }
}
//?}
