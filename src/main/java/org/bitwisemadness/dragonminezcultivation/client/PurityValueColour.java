//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

/**
 * The stats-panel VALUE colour for a purity row (canon A78) -
 * stock's value rule, painted at both stats-panel list rows:
 * {@code hasMult ? 0xFFFF00 : 16766891} with
 * {@code hasMult = |getTotalMultiplier(key) - 1.0| > 0.01}.
 * The Sparks list row draws it at CFR StatsPage.java:428 as
 * {@code 0xFF000000 | StatsTexts.statColour(stats, i)} (the
 * condition at StatsTexts.java:228-229, the threshold in
 * {@code differs} at 127-129); the character screen's loop
 * draws it raw at CFR CharacterStatsScreen.java:548-556 (same
 * threshold). The yellow member flags a boosted composite:
 * that branch rewrites the printed text to
 * {@code modified x mult} next to the colour.
 *
 * <p>Purity rows can never take it: no system feeds a total
 * multiplier into a purity value - the realm/grade factor is
 * injected for PHYSICAL/ENERGY's six main stats only
 * (spiritual is attribute-less), forms/BonusStats and this
 * mod's every {@code MULTIPLY_*} write target main or vanilla
 * stats, and the row's points derive straight from the divisor
 * - so stock's condition is false by construction and the
 * value always sits on the neutral member. Each screen
 * composes it exactly as it composes stock's (Sparking:
 * {@code 0xFF000000 | statColour()} = {@code 0xFFFFD7AB};
 * DMZ: the raw {@code 16766891}). A purity row prints no
 * multiplier, so it must never wear the yellow that branch
 * exists to flag: A68 pivoted the pair on {@code points > 0}
 * instead, and every cultivated KPR/BPR value came out yellow
 * - canon A78's report.</p>
 *
 * <p>Deliberately free of Minecraft references (unlike
 * {@link PurityRows}, whose value accessors reach the client
 * player): this class must link in the headless unit suite,
 * which pins the literal both row mixins pass.</p>
 */
public final class PurityValueColour {

    private PurityValueColour() {
    }

    /**
     * @return stock's neutral value colour, {@code 16766891}
     *     (the {@code 16766891} else-branch of stock's
     *     {@code statColour} / {@code hasMult} ternaries)
     */
    public static int statColour() {
        return 16766891;
    }
}
//?}
