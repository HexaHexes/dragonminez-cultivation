//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.techniques;

import com.dragonminez.common.network.C2S.UpgradeTechniqueC2S;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.common.stats.techniques.TechniqueData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Technique upgrades stop at the cultivation ceiling (decision 7: usage
 * drives the ladder, cultivation sets how far it goes).
 *
 * <p>The upgrade consumer runs with the sender and their stats in hand:
 * when the technique's bought upgrades have reached
 * {@code CultivationData.levelCeiling}, the upgrade is refused with a
 * message and the handler is cancelled - banked XP keeps accruing and the
 * upgrade resumes when cultivation grows (the WP4-B Option A ruling).
 * Upgrades already above the ceiling persist untouched (grandfathered).</p>
 */
@Mixin(value = UpgradeTechniqueC2S.class, remap = false)
public final class TechniqueUpgradeCeilingMixin {

    /** Refusal message key (our lang namespace). Mixin merges this into
     *  the target, so it must be private (non-private mixin fields are
     *  rejected at apply time). */
    private static final String CEILING_MESSAGE =
            "message.dragonminez_cultivation.technique_upgrade.ceiling";

    @Shadow
    private final String techniqueId = null;

    @Inject(method = "lambda$handle$0", remap = false, at = @At("HEAD"), cancellable = true)
    private void cultivation$enforceCeiling(ServerPlayer player, StatsData data,
                                           CallbackInfo ci) {
        TechniqueData technique = data.getTechniques()
                .getUnlockedTechniques().get(techniqueId);
        if (!(technique instanceof KiAttackData ki)) {
            return;
        }
        int upgrades = ((KiAttackDataInvoker) ki).cultivation$getTotalUpgradeCount();
        int ceiling = player.getCapability(CultivationData.INSTANCE)
                .map(cultivation -> cultivation.levelCeiling("techniques", techniqueId))
                .orElse(Integer.MAX_VALUE);
        if (upgrades >= ceiling) {
            player.sendSystemMessage(Component.translatable(CEILING_MESSAGE));
            ci.cancel();
        }
    }
}
//?}
