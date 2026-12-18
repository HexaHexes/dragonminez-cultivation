//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.client.gui.character.SkillsMenuScreen;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The SkillsMenuScreen's TP readout speaks meridians (canon A77.2):
 * the detail panel's "%d TPS" line converts the stock TP figure
 * through the same ratio the server charges - half-up, minimum 1
 * meridian - so the screen's price line and the import statuses
 * agree on cultivation units. With the channel off (ratio 0) the
 * line reads free; with the whole config disabled it stays stock
 * (TP is the price again). Format-string identified like
 * {@code MastersSkillsMaterialCostMixin} - no ordinals; anything
 * else in the method formats as stock.
 *
 * <p>FLAGGED: the underlying figure is the stock next-level TP
 * price - for usage-driven upgrades it is informational only, and
 * the conversion reuses the A77 ratio by the owner's "the
 * SkillsMenuScreen TP display must speak meridians" ruling.</p>
 *
 * <p>Client array: the screen never loads on a dedicated server, so
 * per docs/mixin-rules.md this is verified with one {@code runClient}
 * boot, not the gametest.</p>
 */
@Mixin(value = SkillsMenuScreen.class, remap = false)
public final class SkillsMenuMeridianCostMixin {

    private SkillsMenuMeridianCostMixin() {
    }

    @Redirect(method = "renderSkillDetails", remap = false, at = @At(
            value = "INVOKE",
            target = "Ljava/lang/String;formatted([Ljava/lang/Object;)Ljava/lang/String;"))
    private String cultivation$meridianCostLine(String format, Object[] args) {
        if (format != null && format.contains("TPS") && args != null
                && args.length == 1 && args[0] instanceof Integer tp) {
            if (!CultivationConfig.enabled()) {
                return format.formatted(args);
            }
            int ratio = CultivationConfig.techniqueMeridianTpRatio();
            if (ratio <= 0) {
                return "free";
            }
            return Math.max(1, Math.round(tp / (float) ratio)) + " meridians";
        }
        return format.formatted(args);
    }
}
//?}
