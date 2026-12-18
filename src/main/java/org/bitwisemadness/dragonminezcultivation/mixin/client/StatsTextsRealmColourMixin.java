//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.common.stats.StatsData;
import org.bitwisemadness.dragonminezcultivation.client.StatValueColour;
import org.bitwisemadness.dragonminezcultivation.realm.RealmGradeMultiplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The Sparks stats list's yellow sites, realm-free (canon A91)
 * - the screen-side twin of
 * {@link CharacterStatsRealmColourMixin}. Stock's value text
 * and colour both read {@code getTotalMultiplier} and both
 * bind to {@code differs} (CFR StatsTexts.java:222-229), and
 * the STATISTICS colour reads the total or the speed factor
 * (418-421); our realm/grade RETURN inject infected all of
 * them. Each redirect returns
 * {@link StatValueColour#gatedMultiplier}, so a realm-only
 * deviation reads stock-white with the raw base (reprint
 * suppressed with the colour - stock binds them to one
 * condition) while a stock multiplier keeps its yellow and
 * its full {@code modified x mult} composite.
 *
 * <p>Ordinals javap-verified against the shipped DMZ Sparking
 * jar: {@code statText} getTotalMultiplier 0,
 * {@code statColour} getTotalMultiplier 0, {@code valueColour}
 * getSpeed 0 and getTotalMultiplier 0. The tooltip builder
 * ({@code stat}'s Base/Modified pair), the speed tooltip and
 * the regen readers are deliberately untouched - values and
 * tooltips, not the value line this ruling names.</p>
 */
@Mixin(targets = "com.yami.dmzsparking.client.menu.frame.StatsTexts",
        remap = false)
public final class StatsTextsRealmColourMixin {

    private StatsTextsRealmColourMixin() {
    }

    /**
     * The gated read for one stat key: stock's infected total
     * divided back down to what a stock multiplier drives.
     *
     * @param statsData the holder's stats
     * @param stat the stat key the call site queried
     * @return the multiplier the yellow condition must read
     */
    private static double cultivation$gatedTotal(StatsData statsData,
                                                 String stat) {
        return StatValueColour.gatedMultiplier(
                statsData.getTotalMultiplier(stat),
                RealmGradeMultiplier.totalFactorForStat(stat, statsData));
    }

    /**
     * The same gate for speed, whose RETURN inject is the
     * separate {@code getSpeed} seam.
     *
     * @param statsData the holder's stats
     * @return the speed factor the yellow condition must read
     */
    private static double cultivation$gatedSpeed(StatsData statsData) {
        return StatValueColour.gatedMultiplier(
                statsData.getSpeed(),
                RealmGradeMultiplier.factorForSpeed(statsData));
    }

    /**
     * The Sparks list's value TEXT read - the {@code modified
     * x mult} reprint at StatsTexts.java:225 falls back to the
     * raw base when the deviation is ours alone.
     *
     * @param statsData the holder's stats
     * @param stat the queried key (STR..ENE)
     * @return the gated multiplier
     */
    @Redirect(method = "statText", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/StatsData;getTotalMultiplier(Ljava/lang/String;)D",
            ordinal = 0))
    private static double cultivation$gatedStatTextTotal(StatsData statsData,
                                                  String stat) {
        return StatsTextsRealmColourMixin
                .cultivation$gatedTotal(statsData, stat);
    }

    /**
     * The Sparks list's value COLOUR read (the condition at
     * StatsTexts.java:229).
     *
     * @param statsData the holder's stats
     * @param stat the queried key
     * @return the gated multiplier
     */
    @Redirect(method = "statColour", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/StatsData;getTotalMultiplier(Ljava/lang/String;)D",
            ordinal = 0))
    private static double cultivation$gatedStatColourTotal(StatsData statsData,
                                                    String stat) {
        return StatsTextsRealmColourMixin
                .cultivation$gatedTotal(statsData, stat);
    }

    /**
     * The STATISTICS list colour's total read (the
     * {@code behind[row]} keys at StatsTexts.java:420).
     *
     * @param statsData the holder's stats
     * @param stat the queried key
     * @return the gated multiplier
     */
    @Redirect(method = "valueColour", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/StatsData;getTotalMultiplier(Ljava/lang/String;)D",
            ordinal = 0))
    private static double cultivation$gatedValueTotal(StatsData statsData,
                                               String stat) {
        return StatsTextsRealmColourMixin
                .cultivation$gatedTotal(statsData, stat);
    }

    /**
     * The STATISTICS list colour's speed read (row 7 at
     * StatsTexts.java:420).
     *
     * @param statsData the holder's stats
     * @return the gated speed factor
     */
    @Redirect(method = "valueColour", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/StatsData;getSpeed()D",
            ordinal = 0))
    private static double cultivation$gatedValueSpeed(StatsData statsData) {
        return StatsTextsRealmColourMixin
                .cultivation$gatedSpeed(statsData);
    }
}
//?}
