package org.bitwisemadness.dragonminezcultivation.util;

import java.util.Locale;

/**
 * Formats a flat bonus value for display without lying about
 * fractions (owner rulings: "handle two decimal cases properly, such
 * that a bonus stat of 0.34 is applied fully", then "bump to 3
 * decimals everywhere" - a 0.345 bonus must read as 0.345).
 *
 * <p>DMZ and Sparking both print flat bonus entries with
 * {@code %.0f}, which renders a 0.34 bonus as {@code +0} - the value
 * itself IS applied in full ({@code BonusStats.calculateBonus} is
 * pure double end-to-end), but the line made it look like nothing
 * landed. Whole numbers keep the stock look ({@code +123}); anything
 * fractional states three decimals ({@code +0.345}) at the shipped
 * default of the display-precision knob, and whatever the synced
 * {@code display.precisionDecimals} asks for once a server retunes it.
 * No Minecraft types, so the unit suite grades this directly.</p>
 */
public final class BonusValueFormat {

    private BonusValueFormat() {
    }

    /**
     * Renders a bonus value the way DMZ's {@code %.0f} did for
     * integers, and at the synced display precision for everything
     * else.
     *
     * @param locale the locale the stock formatter used
     * @param value the bonus value to render
     * @return the formatted figure ({@code 123}, {@code 0.345},
     *     {@code 1.500} at the default - {@code NaN} and infinities
     *     keep the stock spelling)
     */
    public static String flat(Locale locale, double value) {
        if (value == Math.rint(value)) {
            return String.format(locale, "%.0f", value);
        }
        return DisplayPrecision.format(locale, value);
    }
}
