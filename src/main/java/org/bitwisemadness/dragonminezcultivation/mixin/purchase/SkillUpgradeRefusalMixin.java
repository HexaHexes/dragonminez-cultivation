//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.purchase;

import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.network.C2S.UpdateSkillC2S;
import com.dragonminez.common.stats.StatsData;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Refuses TP upgrades for everything but forms: the tree's form nodes
 * purchase levels through this action, all other skills level by usage
 * (decision 7, the WP4-B2 ladder owns level-ups).
 *
 * <p>Split out of {@link SkillPurchaseMixin} for issue #67: that class
 * now carries the pricing redirects and yields them to
 * dragonminez_lightmans while it ships, but this refusal is a flow
 * gate, not a price - it dual-owns nothing, so it stays applied in
 * every pack and "TP can no longer buy skills" (issue #4 WP4-C)
 * survives the precedence ruling. With lightmans loaded a refused
 * UPGRADE cancels at HEAD before any of its payment redirects run.</p>
 *
 * <p>The {@code action}/{@code skillName} shadows deliberately carry
 * NO initializer: Mixin merges a shadow field's initializer into
 * every target constructor, and the old {@code = null} overwrote the
 * caller's action with null right after it was stored - every packet
 * then died in {@code encode}'s {@code writeEnum} (the live pack
 * crash, cultivation#38). A field without an initialiser injects
 * nothing; the shadows are annotated {@code @Final} to match the
 * target's modifiers but left non-final in Java (no initialiser is
 * possible on a final field outside a constructor) - the exact shape
 * dmzsparking's own {@code SkillPurchaseGateMixin} ships.</p>
 */
@Mixin(value = UpdateSkillC2S.class, remap = false)
public abstract class SkillUpgradeRefusalMixin {

    @Shadow
    @Final
    private UpdateSkillC2S.SkillAction action;

    @Shadow
    @Final
    private String skillName;

    /**
     * Refuses TP upgrades for everything but forms: the tree's form
     * nodes purchase levels through this action, all other skills
     * level by usage (decision 7).
     *
     * @param player the buyer
     * @param data the buyer's stats
     * @param ci the callback - cancelled for refused non-form upgrades
     */
    @Inject(method = "lambda$handle$0", at = @At("HEAD"), cancellable = true)
    private void cultivation$refuseTpUpgrades(ServerPlayer player, StatsData data,
                                              CallbackInfo ci) {
        if (action == UpdateSkillC2S.SkillAction.UPGRADE
                && !cultivation$isFormSkill(skillName)) {
            player.sendSystemMessage(Component.translatable(
                    "message.dragonminez_cultivation.skill_upgrade.usage_driven"));
            ci.cancel();
        }
    }

    // The race config's form-skill list, lowercased like the stock
    // reads it. A private copy of SkillPurchaseMixin's test: two
    // mixins may not merge same-named methods into one target.
    private boolean cultivation$isFormSkill(String skillName) {
        return ConfigManager.getSkillsConfig().getFormSkills()
                .contains(skillName.toLowerCase(Locale.ROOT));
    }
}
//?}
