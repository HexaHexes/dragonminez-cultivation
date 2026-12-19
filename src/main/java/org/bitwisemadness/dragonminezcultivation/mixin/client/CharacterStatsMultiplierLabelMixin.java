//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.client.gui.character.CharacterStatsScreen;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Canon A40: the character screen's right-panel line reads
 * {@code Multiplier}, not {@code TP Multiplier}.
 *
 * <p>The rename is a redirect, not a lang override: DMZ's bare key
 * {@code gui.dragonminez.character_stats.tp_multiplier} is shared with
 * three surfaces outside this line - the same screen's tutorial step
 * title ({@code tutorialSteps}) and the customization screen's stat
 * row - and a cross-namespace lang entry would rename those too, which
 * A40 forbids (only the right-panel line changes). It therefore points
 * the line's own {@code tr} calls at our key, whose value ships in
 * {@code assets/dragonminez_cultivation/lang/en_us.json}.</p>
 *
 * <p>The redirect covers every {@code tr} call of
 * {@code renderTpMultiplierInfo} (jar-verified: 15, all through
 * {@code this}) and swaps the key only where it equals DMZ's - so the
 * label at offset 854 and the line's gold tooltip header at offset
 * 1057 become {@code Multiplier}, while the fourteen {@code
 * tp_multiplier.tooltip.*} rows and every other line keep DMZ's text
 * byte for byte. Sibling surfaces are untouched on purpose and flagged
 * in the A40 report - except the fourth one A40 could not see: the
 * menu's STATS frame draws the same line through Sparking's
 * {@code StatsTexts.tr}, renamed by
 * {@link StatsTextsMultiplierLabelMixin} (canon A107).</p>
 */
@Mixin(value = CharacterStatsScreen.class, remap = false)
public final class CharacterStatsMultiplierLabelMixin {

    private CharacterStatsMultiplierLabelMixin() {
    }

    /**
     * Renames the line (and its tooltip header) to our key; every other
     * key of this method passes through to DMZ's own {@code tr}.
     *
     * @param screen the screen rendering the panel (the call's receiver)
     * @param key the translation key DMZ passed
     * @param args the key's format arguments
     * @return the rendered component, DMZ-styled either way
     */
    @Redirect(method = "renderTpMultiplierInfo(Lnet/minecraft/client/gui"
            + "/GuiGraphics;II)V",
            at = @At(value = "INVOKE",
                    target = "Lcom/dragonminez/client/gui/character"
                            + "/CharacterStatsScreen;tr(Ljava/lang/String;"
                            + "[Ljava/lang/Object;)"
                            + "Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent cultivation$renameMultiplier(
            CharacterStatsScreen screen, String key, Object[] args) {
        boolean isLine = "gui.dragonminez.character_stats.tp_multiplier"
                .equals(key);
        return screen.tr(isLine
                ? "gui.dragonminez_cultivation.character_stats.multiplier"
                : key, args);
    }
}
//?}
