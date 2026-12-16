//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.client.gui.character.CharacterStatsScreen;
import java.util.Locale;
import org.bitwisemadness.dragonminezcultivation.util.BonusValueFormat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * DMZ's own character screen prints flat bonus entries with
 * {@code %.0f} ({@code CharacterStatsScreen.renderStatsInfo}'s
 * {@code bonusText} line), so a 0.34 bonus reads as {@code +0} - the
 * twin of the Sparking-frame defect fixed by
 * {@link StatsTextsDecimalsMixin}, and the screen the owner meant by
 * "update DMZ's stats system". The value is applied in full by
 * {@code BonusStats.calculateBonus} either way; only the display
 * lied.
 *
 * <p>The format call's ordinal was verified against the shipped
 * {@code dragonminez-2.2.1.jar} ({@code renderStatsInfo}'s
 * String.format #16 of 17 - offset 3551, the {@code %.0f} branch of
 * the {@code StatBonus} loop after {@code BonusNameFormatter.display}
 * at 3484; the {@code %.2f} times branch sits at 3524 and is
 * untouched); re-verify with {@code javap -c} on any DMZ update per
 * {@code docs/mixin-rules.md}. The method is an instance method, so
 * the handler is an instance method; the class is public, hence the
 * class-literal {@code @Mixin} with {@code remap = false} (mod
 * members all round).</p>
 */
@Mixin(value = CharacterStatsScreen.class, remap = false)
public final class CharacterStatsDecimalsMixin {

    private CharacterStatsDecimalsMixin() {
    }

    /**
     * Reformats the flat-bonus figure: two decimals when the value
     * has a fractional part, DMZ's whole-number look otherwise.
     *
     * @param locale the stock formatter's locale ({@code Locale.US})
     * @param format the stock format string ({@code %.0f})
     * @param args the format arguments - the bonus value at index 0
     * @return the reformatted figure
     */
    @Redirect(method = "renderStatsInfo(Lnet/minecraft/client/gui"
            + "/GuiGraphics;II)V",
            at = @At(value = "INVOKE", ordinal = 16,
                    target = "Ljava/lang/String;format(Ljava/util/Locale;"
                            + "Ljava/lang/String;[Ljava/lang/Object;)"
                            + "Ljava/lang/String;"))
    private String cultivation$bonusDecimals(Locale locale,
            String format, Object[] args) {
        if (args.length == 1 && args[0] instanceof Number value) {
            return BonusValueFormat.flat(locale, value.doubleValue());
        }
        return String.format(locale, format, args);
    }
}
//?}
