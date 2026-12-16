//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import java.util.Locale;
import org.bitwisemadness.dragonminezcultivation.util.BonusValueFormat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The left plate's {@code Bonus:} lines print flat bonus values with
 * {@code %.0f}, so a 0.34 bonus reads as {@code +0} (owner ruling:
 * "handle two decimal cases properly, such that a bonus stat of 0.34
 * is applied fully" - the value was always applied in full by
 * {@code BonusStats.calculateBonus}, which is pure double; only the
 * display lied).
 *
 * <p>The redirect sits on the flat branch of the bonus line's ternary
 * ({@code times ? "%.2f" : "%.0f"}): the {@code *}-operation branch
 * already shows two decimals and is untouched, and the multiplier
 * lines above keep their stock formatting. The value arrives as the
 * format argument, so the raw double is reformatted before any
 * precision is lost - integers keep DMZ's whole-number look
 * ({@code +123}), fractions state two decimals ({@code +0.34}).</p>
 *
 * <p>The format call's ordinal was verified against the shipped
 * {@code dmzsparking-1.5.1.jar} ({@code stat()}'s String.format #5 of
 * 6 - offsets 259/320/381/442 are the four multiplier lines, 805 the
 * times branch, 832 the flat branch); re-verify with {@code javap -c}
 * on any Sparking update per {@code docs/mixin-rules.md}. The handler
 * is static because {@code stat} is static, and {@code StatsTexts} is
 * package-private, hence the string {@code @Mixin} form.</p>
 */
@Mixin(targets = "com.yami.dmzsparking.client.menu.frame.StatsTexts",
        remap = false)
public final class StatsTextsDecimalsMixin {

    private StatsTextsDecimalsMixin() {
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
    @Redirect(method = "stat(Lcom/dragonminez/common/stats/StatsData;I)"
            + "Lcom/yami/dmzsparking/client/menu/frame/StatsTexts$Tip;",
            at = @At(value = "INVOKE", ordinal = 5,
                    target = "Ljava/lang/String;format(Ljava/util/Locale;"
                            + "Ljava/lang/String;[Ljava/lang/Object;)"
                            + "Ljava/lang/String;"))
    private static String cultivation$bonusDecimals(Locale locale,
            String format, Object[] args) {
        if (args.length == 1 && args[0] instanceof Number value) {
            return BonusValueFormat.flat(locale, value.doubleValue());
        }
        return String.format(locale, format, args);
    }
}
//?}
