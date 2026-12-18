//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

/**
 * The stats-panel yellow gate (canon A91): stock colours a stat
 * value yellow when {@code |getTotalMultiplier(key) - 1.0| >
 * 0.01} - the {@code differs} threshold at CFR
 * StatsTexts.java:127-129, consumed by the Sparks value text
 * and colour (StatsTexts.java:222-229) and the STATISTICS
 * colour (418-421), and inlined on the character screen at
 * CharacterStatsScreen.java:548-556, 926-949 and 1221-1226.
 * The same condition reprints the value as
 * {@code modified x mult} (StatsTexts.java:225,
 * CharacterStatsScreen.java:555).
 *
 * <p>Our realm/grade factor is injected at the RETURN of
 * {@code StatsData.getTotalMultiplier} and {@code getSpeed}
 * (RealmGradeMultiplierMixin: {@code total = stock x own}),
 * so without stripping it every graded stat trips the
 * condition. {@link #gatedMultiplier} strips our own factor
 * back out for the display decision only - the injected
 * methods themselves stay untouched, so gameplay keeps the
 * realm boost:</p>
 *
 * <ul>
 *   <li>stock-only deviation (form/stack/effects/secondary)
 *       or ours combined with one: the FULL total comes back,
 *       the condition fires and both the number and the
 *       {@code x mult} reprint keep stock's truthful
 *       composite;</li>
 *   <li>ours alone: {@code 1.0} comes back, the condition
 *       reads neutral and every consumer falls back to the
 *       exact rendering stock produces for an unboosted stat
 *       - white value, raw base, no reprint. There is no
 *       stock rendering that pairs white with a
 *       {@code modified x mult} text (both ternaries bind
 *       text and colour to one condition), so suppressing the
 *       reprint together with the colour is the only
 *       stock-shaped outcome - the owner's A91 lean, decided
 *       on that citation. The realm factor keeps its own
 *       vehicle: the A65 cultivation line in the row
 *       extras.</li>
 * </ul>
 *
 * <p>Minecraft-free (like {@link PurityValueColour}) so the
 * headless unit suite can pin the three decisions: realm-only
 * reads white, a stock multiplier reads yellow, both together
 * read yellow.</p>
 */
public final class StatValueColour {

    private StatValueColour() {
    }

    /**
     * The multiplier stock's yellow condition must read after
     * our injected factor is taken back out.
     *
     * @param total the infected total
     *     ({@code stock x own} as the RETURN injects it)
     * @param ownFactor our injected factor for the same key
     *     ({@code 1.0} when no track/ladder scales it)
     * @return the full {@code total} when a stock multiplier
     *     still deviates past stock's 0.01 threshold, else
     *     {@code 1.0} - the neutral that reads stock-white
     */
    public static double gatedMultiplier(double total, double ownFactor) {
        if (ownFactor == 1.0D || ownFactor <= 0.0D) {
            return total;
        }
        double stockOnly = total / ownFactor;
        return Math.abs(stockOnly - 1.0D) > 0.01D ? total : 1.0D;
    }
}
//?}
