//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.stats;

import com.dragonminez.common.stats.StatsData;
import net.minecraft.server.level.ServerPlayer;
import org.bitwisemadness.dragonminezcultivation.attribute.PurityReset;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Canon A80 part 1's two seams: every DMZ stat-reset surface - the
 * {@code /dmzstats reset} and {@code /dmzstats relocate} commands,
 * Dende's "Reset Stats" dialogue and the {@code relocatestats} wish
 * - funnels into one of these two {@code StatsData} methods (jar
 * call sites: StatsCommand:173/190, NPCActionC2S:247,
 * RelocateStatsWish:27), so one hook per method covers all four.
 * The signatures below are javap-verified against the pinned DMZ
 * jar (2.2.1): one overload each.
 */
@Mixin(value = StatsData.class, remap = false)
public final class StatsResetPurityMixin {

    private StatsResetPurityMixin() {
    }

    /**
     * The wipe: KPR/BPR leave with the six stock stats, at the same
     * {@code keepPercentage} slice, ledger and record in step.
     *
     * @param player the reset's holder
     * @param keepPercentage DMZ's keep slice, null for a full wipe
     * @param keepSkills whether DMZ kept the skills
     * @param forceSaiyanTail whether the NPC path re-grew the tail
     * @param ci the injection callback
     */
    @Inject(method = "resetPlayerProgress", at = @At("TAIL"), remap = false)
    private void cultivation$resetPurityStats(ServerPlayer player,
            Integer keepPercentage, boolean keepSkills, boolean forceSaiyanTail,
            CallbackInfo ci) {
        PurityReset.reset(player, keepPercentage);
    }

    /**
     * The relocate: KPR/BPR go back to neutral and their AP-funded
     * share refunds as pending AP, ahead of DMZ's own six-stat
     * refund (the head hook also runs when DMZ early-returns on a
     * pure-stat-less relocate, so the purity half never strands).
     *
     * @param player the relocating holder
     * @param cir the return value DMZ computes for its six stats
     */
    @Inject(method = "relocateStats", at = @At("HEAD"), remap = false)
    private void cultivation$relocatePurityStats(ServerPlayer player,
            CallbackInfoReturnable<Integer> cir) {
        PurityReset.relocate(player);
    }
}
//?}
