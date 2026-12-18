//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.client.gui.character.CharacterStatsScreen;
import com.dragonminez.common.stats.StatsData;
import org.bitwisemadness.dragonminezcultivation.client.StatValueColour;
import org.bitwisemadness.dragonminezcultivation.realm.RealmGradeMultiplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The character screen's yellow sites, realm-free (canon A91):
 * stock colours a value yellow when
 * {@code |getTotalMultiplier - 1.0| > 0.01} and our realm/
 * grade factor is injected at the RETURN of
 * {@code StatsData.getTotalMultiplier}/{@code getSpeed}, so
 * every graded stat tripped the condition. Each redirect
 * returns {@link StatValueColour#gatedMultiplier} - our factor
 * stripped for the display read only, so a stock multiplier
 * (form/stack/effects/secondary) keeps its yellow and its
 * {@code modified x mult} reprint while a realm-only deviation
 * reads stock-white with the raw base (the owner's A91 lean:
 * both suppressed, since stock binds text and colour to one
 * condition).
 *
 * <p>Sites, ordinals javap-verified against the shipped DMZ
 * jar: {@code renderStatsInfo} getTotalMultiplier 0 (the
 * six-stat list - colour, modified number and reprint all flow
 * from this one read); {@code renderStatisticsInfoList}
 * getTotalMultiplier 2-8 (the combat block's seven colours -
 * ordinals 0-1 are the regen/sec values, which must keep the
 * realm boost) and getSpeed 0 (the block's speed colour);
 * {@code renderStatisticsInfoHexagon} getSpeed 0 (the hex
 * view's speed line). The regen reads and the tooltip
 * extras' Base/Modified pair are deliberately untouched -
 * they are values/tooltips, not the value line this ruling
 * names.</p>
 */
@Mixin(value = CharacterStatsScreen.class, remap = false)
public final class CharacterStatsRealmColourMixin {

    private CharacterStatsRealmColourMixin() {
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
     * The six-stat list read (colour at553, modified number at
     * 550 and the reprint at 555 all consume it).
     *
     * @param statsData the holder's stats
     * @param stat the queried key (STR..ENE)
     * @return the gated multiplier
     */
    @Redirect(method = "renderStatsInfo", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/StatsData;getTotalMultiplier(Ljava/lang/String;)D",
            ordinal = 0))
    private double cultivation$gatedStatListTotal(StatsData statsData,
                                                  String stat) {
        return CharacterStatsRealmColourMixin
                .cultivation$gatedTotal(statsData, stat);
    }

    /**
     * The combat block's seven colour reads (ordinals 2-8;
     * 0-1 are the regen values and stay boosted).
     *
     * @param statsData the holder's stats
     * @param stat the queried key
     * @return the gated multiplier
     */
    @Redirect(method = "renderStatisticsInfoList", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/StatsData;getTotalMultiplier(Ljava/lang/String;)D",
            ordinal = 2))
    private double cultivation$gatedMeleeTotal(StatsData statsData,
                                               String stat) {
        return CharacterStatsRealmColourMixin
                .cultivation$gatedTotal(statsData, stat);
    }

    /** Combat block strike damage colour (SKP), ordinal 3. */
    @Redirect(method = "renderStatisticsInfoList", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/StatsData;getTotalMultiplier(Ljava/lang/String;)D",
            ordinal = 3))
    private double cultivation$gatedStrikeTotal(StatsData statsData,
                                                String stat) {
        return CharacterStatsRealmColourMixin
                .cultivation$gatedTotal(statsData, stat);
    }

    /** Combat block stamina colour (STM), ordinal 4. */
    @Redirect(method = "renderStatisticsInfoList", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/StatsData;getTotalMultiplier(Ljava/lang/String;)D",
            ordinal = 4))
    private double cultivation$gatedStaminaTotal(StatsData statsData,
                                                 String stat) {
        return CharacterStatsRealmColourMixin
                .cultivation$gatedTotal(statsData, stat);
    }

    /** Combat block defense colour (DEF), ordinal 5. */
    @Redirect(method = "renderStatisticsInfoList", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/StatsData;getTotalMultiplier(Ljava/lang/String;)D",
            ordinal = 5))
    private double cultivation$gatedDefenseTotal(StatsData statsData,
                                                 String stat) {
        return CharacterStatsRealmColourMixin
                .cultivation$gatedTotal(statsData, stat);
    }

    /** Combat block health colour (VIT), ordinal 6. */
    @Redirect(method = "renderStatisticsInfoList", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/StatsData;getTotalMultiplier(Ljava/lang/String;)D",
            ordinal = 6))
    private double cultivation$gatedHealthTotal(StatsData statsData,
                                                String stat) {
        return CharacterStatsRealmColourMixin
                .cultivation$gatedTotal(statsData, stat);
    }

    /** Combat block ki damage colour (PWR), ordinal 7. */
    @Redirect(method = "renderStatisticsInfoList", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/StatsData;getTotalMultiplier(Ljava/lang/String;)D",
            ordinal = 7))
    private double cultivation$gatedKiDamageTotal(StatsData statsData,
                                                  String stat) {
        return CharacterStatsRealmColourMixin
                .cultivation$gatedTotal(statsData, stat);
    }

    /** Combat block energy colour (ENE), ordinal 8. */
    @Redirect(method = "renderStatisticsInfoList", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/StatsData;getTotalMultiplier(Ljava/lang/String;)D",
            ordinal = 8))
    private double cultivation$gatedEnergyTotal(StatsData statsData,
                                                String stat) {
        return CharacterStatsRealmColourMixin
                .cultivation$gatedTotal(statsData, stat);
    }

    /**
     * The combat block's speed colour read (the percent text
     * keeps stock's effective-value rendering).
     *
     * @param statsData the holder's stats
     * @return the gated speed factor
     */
    @Redirect(method = "renderStatisticsInfoList", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/StatsData;getSpeed()D",
            ordinal = 0))
    private double cultivation$gatedListSpeed(StatsData statsData) {
        return CharacterStatsRealmColourMixin
                .cultivation$gatedSpeed(statsData);
    }

    /**
     * The hex view's speed-line colour read.
     *
     * @param statsData the holder's stats
     * @return the gated speed factor
     */
    @Redirect(method = "renderStatisticsInfoHexagon",
            at = @At(value = "INVOKE",
                    target = "Lcom/dragonminez/common/stats/StatsData;getSpeed()D",
                    ordinal = 0))
    private double cultivation$gatedHexSpeed(StatsData statsData) {
        return CharacterStatsRealmColourMixin
                .cultivation$gatedSpeed(statsData);
    }
}
//?}
