//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.yami.dmzsparking.client.menu.MenuPaint;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Canon A107's rename on the surface A40 never covered: the menu's
 * STATS frame ({@code FramePages.create(Page.STATS) -> new
 * StatsPage()}, jar-verified) draws its right-plate line through
 * {@code StatsTexts.tr} with DMZ's bare
 * {@code gui.dragonminez.character_stats.tp_multiplier} key, so A40's
 * redirect on {@code CharacterStatsScreen.renderTpMultiplierInfo}
 * never fires there - that second surface is why the old label still
 * showed (root cause in the A107 report).
 *
 * <p>The guard is A40's, moved to the helper every Sparking stats row
 * translates through: only the bare label key swaps to our {@code
 * gui.dragonminez_cultivation.character_stats.multiplier} value, whose
 * "Multiplier" ships in {@code assets/dragonminez_cultivation/lang/
 * en_us.json}. The line's own hover header rides the same helper
 * ({@code StatsTexts.tpMultiplier} builds its tip through
 * {@code tr}), so it renames with the line, while the {@code
 * ...tp_multiplier.tooltip.*} rows, the prestige line's
 * {@code dmzrevamp} key and every other row keep DMZ's/Sparking's
 * text byte for byte. The DMZ tutorial step titles and the
 * customization stat row stay untouched on purpose (A40's ruling,
 * flagged again in the A107 report). The target is named, not a
 * class literal: {@code StatsTexts} is package-private, and the
 * mixin config's root package keeps this class where it is.</p>
 */
@Mixin(targets = "com.yami.dmzsparking.client.menu.frame.StatsTexts",
        remap = false)
public final class StatsTextsMultiplierLabelMixin {

    private StatsTextsMultiplierLabelMixin() {
    }

    /**
     * Renames the line (and its tooltip header) to our key; every
     * other key this helper translates passes through to Sparking's
     * own {@code tr} unchanged.
     *
     * @param key the translation key Sparking passed
     * @param args the key's format arguments
     * @return the rendered component, Sparking-styled either way
     */
    @Redirect(method = "tr", at = @At(value = "INVOKE",
            target = "Lcom/yami/dmzsparking/client/menu/MenuPaint;tr("
                    + "Ljava/lang/String;[Ljava/lang/Object;)"
                    + "Lnet/minecraft/network/chat/MutableComponent;"))
    private static MutableComponent cultivation$renameMultiplier(
            String key, Object[] args) {
        boolean isLine = "gui.dragonminez.character_stats.tp_multiplier"
                .equals(key);
        return MenuPaint.tr(isLine
                ? "gui.dragonminez_cultivation.character_stats.multiplier"
                : key, args);
    }
}
//?}
