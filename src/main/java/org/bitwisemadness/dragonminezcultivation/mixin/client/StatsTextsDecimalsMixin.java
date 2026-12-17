//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import java.util.Locale;
import org.bitwisemadness.dragonminezcultivation.util.BonusValueFormat;
import org.bitwisemadness.dragonminezcultivation.util.DisplayPrecision;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The left plate's {@code Bonus:} lines print bonus entries short
 * (owner rulings: a 0.34 bonus must not read as {@code +0}, then
 * "bump to 3 decimals everywhere") - so the section's two format
 * calls become ours: the flat branch prints through
 * {@link BonusValueFormat} (whole numbers keep DMZ's whole-number
 * look, fractions state three decimals: {@code +0.345}), and the
 * multiplier ({@code times}) branch prints three decimals for every
 * entry in the loop - Sacred Water, the realm entry, all of them
 * ({@code x1.015}), one consistent format. The value was always
 * applied in full by {@code BonusStats.calculateBonus}, which is
 * pure double; only the display changes.
 *
 * <p>Both format calls' ordinals were verified against the shipped
 * {@code dmzsparking-1.5.1.jar} ({@code stat()}'s six
 * {@code String.format(Locale, ...)} calls: offsets 259/320/381/442
 * are the four multiplier lines (#0..#3, stock), 805 the times
 * branch (#4 - the one this mixin now redirects), 832 the flat
 * branch (#5)); re-verify with {@code javap -c} on any Sparking
 * update per {@code docs/mixin-rules.md}. The handler is static
 * because {@code stat} is static, and {@code StatsTexts} is
 * package-private, hence the string {@code @Mixin} form (the
 * {@code String.format} target is a JDK member and never
 * remapped).</p>
 */
@Mixin(targets = "com.yami.dmzsparking.client.menu.frame.StatsTexts",
        remap = false)
public final class StatsTextsDecimalsMixin {

    private StatsTextsDecimalsMixin() {
    }

    /**
     * Reformats the flat-bonus figure: three decimals when the
     * value has a fractional part, DMZ's whole-number look
     * otherwise.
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

    /**
     * Reformats the multiplier ({@code times}) figure at the synced
     * display precision (three decimals, {@code x1.015}, at the
     * default) - the stock {@code %.2f} collapsed a 0.005-grade realm
     * step (owner: "bump to 3 decimals everywhere"). Every entry in
     * the Bonus loop rides this one call, so Sacred Water and the
     * stock entries follow along.
     *
     * @param locale the stock formatter's locale ({@code Locale.US})
     * @param format the stock format string ({@code %.2f})
     * @param args the format arguments - the bonus value at index 0
     * @return the reformatted figure
     */
    @Redirect(method = "stat(Lcom/dragonminez/common/stats/StatsData;I)"
            + "Lcom/yami/dmzsparking/client/menu/frame/StatsTexts$Tip;",
            at = @At(value = "INVOKE", ordinal = 4,
                    target = "Ljava/lang/String;format(Ljava/util/Locale;"
                            + "Ljava/lang/String;[Ljava/lang/Object;)"
                            + "Ljava/lang/String;"))
    private static String cultivation$bonusTimes(Locale locale,
            String format, Object[] args) {
        if (args.length == 1 && args[0] instanceof Number value) {
            return DisplayPrecision.format(locale, value.doubleValue());
        }
        return String.format(locale, format, args);
    }
}
//?}