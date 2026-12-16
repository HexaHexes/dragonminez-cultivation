//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.BonusStats;
import java.util.List;
import org.bitwisemadness.dragonminezcultivation.realm.RealmGradeMultiplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The realm factor under the Sparking frame's {@code Bonus:} section
 * (owner ruling: "Bonus stats from Realm cultivation should be shown
 * under Bonus just like the Sacred Water stats multiplier") - the
 * left-plate rows of {@code StatsPage}, whose {@code stat()} tooltip
 * builds the section from {@code BonusStats} exactly like DMZ's own
 * screen (twin of {@link CharacterStatsRealmBonusMixin}).
 *
 * <p>The entry is display-only: the realm factor is derived state
 * injected into {@code getTotalMultiplier} (the realm/grade ruling),
 * never a stored {@code BonusStats} entry, so it is appended to the
 * defensive copy {@code getBonuses} returns and never reaches NBT
 * or {@code calculateBonus}. It is named for the path that governs
 * the stat (owner ruling: the entry reads {@code Body Realm:
 * x1.15} / {@code Ki Realm: x1.15} - the raw name is
 * {@code Body_Realm}/{@code Ki_Realm} and their stock
 * {@code BonusNameFormatter} does the underscore replace, the
 * Sacred Water route, no lang keys), operation {@code *} and the
 * live factor, and their own loop prints it in the stock style -
 * green, sorted under the aqua {@code Bonus:} header.</p>
 *
 * <p>{@code stat} is static and its {@code StatsData} parameter is
 * invisible to a {@code @Redirect}, so a HEAD inject notes it in a
 * private static field first - the same render-thread note pattern
 * {@link StatsCultivationBonusMixin} uses for the row index (one
 * tooltip builds at a time). The redirect fires on both
 * {@code getBonuses} calls (jar-verified: the row's own bucket,
 * then the DEF/STM merge under RES); each adds at most one entry
 * and the RES row's name dedupe keeps it to a single line (RES
 * rides PHYSICAL: {@code Body Realm}). A factor of 1.0 adds
 * nothing, so an ungraded realm leaves the section exactly as
 * Sparking ships it.</p>
 */
@Mixin(targets = "com.yami.dmzsparking.client.menu.frame.StatsTexts",
        remap = false)
public final class StatsTextsRealmBonusMixin {

    /** The stats whose left-plate row tooltip is building (render thread). */
    private static StatsData cultivation$stats;

    private StatsTextsRealmBonusMixin() {
    }

    /**
     * Notes the stats under construction before the description list
     * is passed to the {@code Tip} record.
     *
     * @param data the viewed stats
     * @param row the attribute row (0..5)
     * @param cir the injection callback (the target returns a Tip, so
     *     Mixin demands the returnable form even though we ignore it)
     */
    @Inject(method = "stat(Lcom/dragonminez/common/stats/StatsData;I)"
            + "Lcom/yami/dmzsparking/client/menu/frame/StatsTexts$Tip;",
            at = @At("HEAD"))
    private static void cultivation$noteStats(StatsData data, int row,
            CallbackInfoReturnable<?> cir) {
        cultivation$stats = data;
    }

    /**
     * Appends the realm entry to the copy the Bonus section renders
     * for this bucket.
     *
     * @param bonusStats the holder's bonus buckets
     * @param stat the bucket this call asked for
     * @return the list to render, realm entry appended when the
     *     realm scales that stat
     */
    @Redirect(method = "stat(Lcom/dragonminez/common/stats/StatsData;I)"
            + "Lcom/yami/dmzsparking/client/menu/frame/StatsTexts$Tip;",
            at = @At(value = "INVOKE",
                    target = "Lcom/dragonminez/common/stats/character"
                            + "/BonusStats;getBonuses(Ljava/lang/String;)"
                            + "Ljava/util/List;"))
    private static List<BonusStats.StatBonus> cultivation$realmEntry(
            BonusStats bonusStats, String stat) {
        List<BonusStats.StatBonus> bonuses = bonusStats.getBonuses(stat);
        String name = RealmGradeMultiplier.bonusName(stat);
        if (name == null) {
            return bonuses;
        }
        double factor = RealmGradeMultiplier.factorForStat(stat,
                cultivation$stats);
        if (factor != 1.0D) {
            bonuses.add(new BonusStats.StatBonus(name, "*", factor, true));
        }
        return bonuses;
    }
}
//?}
