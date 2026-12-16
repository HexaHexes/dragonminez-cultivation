//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.training;

import com.dragonminez.common.training.MinigameSessionManager;
import net.minecraft.server.level.ServerPlayer;
import org.bitwisemadness.dragonminezcultivation.trickle.TrickleManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The session half of the training-minigame trickle (cultivation#1's
 * minigame table): {@code finish()} runs for finished runs, session
 * replacement, refusals and logouts alike, so this mixin only MARKS
 * the run being finished - the payout happens at DMZ's grant itself
 * ({@link KiGrantTrickleMixin}), which is the class's single
 * "a run really finished and was paid" call and only exists behind
 * DMZ's own gates (valid, non-challenge, positive reward).
 *
 * <p>The session type is package-private, hence {@code @Coerce Object}
 * plus the accessor interface; the stash lives on the manager, is set
 * at HEAD and dropped on RETURN, so it is live for exactly the one
 * grant between them and for nothing else (docs/mixin-rules.md: bare
 * method selectors, class-literal target, no {@code @At} target
 * strings - the annotation processor rejects non-MC member names in
 * target strings on this toolchain).</p>
 */
@Mixin(value = MinigameSessionManager.class, remap = false)
public final class MinigameTrickleMixin {

    private MinigameTrickleMixin() {
    }

    /**
     * Marks the run whose grant is about to run.
     *
     * @param player the run's player
     * @param session the session being finished
     * @param notify whether DMZ announces the end
     * @param ci the injection callback (finish returns void)
     */
    @Inject(method = "finish", at = @At("HEAD"))
    private static void cultivation$beginFinish(ServerPlayer player,
                                                @Coerce Object session,
                                                boolean notify,
                                                CallbackInfo ci) {
        TrickleManager.INSTANCE.beginFinish(session, player);
    }

    /**
     * Drops the mark when {@code finish} returns - whether or not the
     * grant happened - so a later unrelated grant pays nothing.
     *
     * @param player the run's player
     * @param session the session that was finished
     * @param notify whether DMZ announced the end
     * @param ci the injection callback (finish returns void)
     */
    @Inject(method = "finish", at = @At("RETURN"))
    private static void cultivation$endFinish(ServerPlayer player,
                                              @Coerce Object session,
                                              boolean notify,
                                              CallbackInfo ci) {
        TrickleManager.INSTANCE.endFinish();
    }
}
//?}
