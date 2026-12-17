//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.client.gui.character.CharacterStatsScreen;
import java.util.Locale;
import org.bitwisemadness.dragonminezcultivation.util.BonusValueFormat;
import org.bitwisemadness.dragonminezcultivation.util.DisplayPrecision;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * DMZ's own character screen prints bonus entries short (owner
 * rulings: a 0.34 bonus must not read as {@code +0}, then "bump to
 * 3 decimals everywhere") - so the Bonus section's two format calls
 * become ours: the flat branch prints through
 * {@link BonusValueFormat} (whole numbers keep DMZ's stock look,
 * fractions state three decimals: {@code +0.345}), and the
 * multiplier ({@code times}) branch prints three decimals for every
 * entry in the loop - Sacred Water, the realm entry, all of them
 * ({@code x1.015}), one consistent format. The value is applied in
 * full by {@code BonusStats.calculateBonus} either way; only the
 * display changes.
 *
 * <p>Both format calls' ordinals were verified against the shipped
 * {@code dragonminez-2.2.1.jar} ({@code renderStatsInfo} has 17
 * {@code String.format(Locale, ...)} calls: #16 of 17 - offset 3551
 * - is the {@code %.0f} branch of the {@code StatBonus} loop after
 * {@code BonusNameFormatter.display} at 3484; #15 of 17 - offset
 * 3524, its {@code %.2f} times branch at 3506 - is the one this
 * mixin now redirects; the earlier calls are the multiplier and
 * curve tooltips and stay stock); re-verify with {@code javap -c}
 * on any DMZ update per {@code docs/mixin-rules.md}. The method is
 * an instance method, so the handlers are instance methods; the
 * class is public, hence the class-literal {@code @Mixin} with
 * {@code remap = false} (mod members all round - the
 * {@code String.format} target is a JDK member and never
 * remapped).</p>
 */
@Mixin(value = CharacterStatsScreen.class, remap = false)
public final class CharacterStatsDecimalsMixin {

    private CharacterStatsDecimalsMixin() {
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
    @Redirect(method = "renderStatsInfo(Lnet/minecraft/client/gui"
            + "/GuiGraphics;II)V",
            at = @At(value = "INVOKE", ordinal = 15,
                    target = "Ljava/lang/String;format(Ljava/util/Locale;"
                            + "Ljava/lang/String;[Ljava/lang/Object;)"
                            + "Ljava/lang/String;"))
    private String cultivation$bonusTimes(Locale locale,
            String format, Object[] args) {
        if (args.length == 1 && args[0] instanceof Number value) {
            return DisplayPrecision.format(locale, value.doubleValue());
        }
        return String.format(locale, format, args);
    }
}
//?}