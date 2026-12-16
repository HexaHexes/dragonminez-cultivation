//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.client.gui.character.CharacterStatsScreen;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.BonusStats;
import java.util.List;
import org.bitwisemadness.dragonminezcultivation.realm.RealmGradeMultiplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The realm factor under DMZ's native {@code Bonus:} section (owner
 * ruling: "Bonus stats from Realm cultivation should be shown under
 * Bonus just like the Sacred Water stats multiplier").
 *
 * <p>Sacred Water reaches that section as a real {@code "*"}
 * {@code BonusStats} entry ({@code RelicItemsStatusHandler}
 * writes it through {@code addBonus}); the realm factor must not -
 * it is derived state injected into {@code getTotalMultiplier} (the
 * realm/grade ruling), so a stored entry would apply twice and
 * freeze into NBT. This redirect therefore appends a display-only
 * copy of the entry to the list the section renders: named for the
 * path that governs the stat (owner ruling: the entry reads
 * {@code Body Realm: x1.15} / {@code Ki Realm: x1.15} - the raw
 * name is {@code Body_Realm}/{@code Ki_Realm} and their stock
 * {@code BonusNameFormatter} does the underscore replace, the
 * Sacred Water route, no lang keys), operation {@code *} and the
 * live factor, so their own loop prints it in the stock style
 * (green line under the aqua {@code Bonus:} header, sorted with
 * the other entries). {@code BonusStats.getBonuses} returns a
 * defensive copy, so the injected entry never reaches storage or
 * {@code calculateBonus}.</p>
 *
 * <p>The redirect fires on all three {@code getBonuses} calls of
 * {@code renderStatsInfo} (jar-verified: the row's own bucket, then
 * the DEF and STM merge under RES). Each call adds at most one
 * entry for the bucket it asks about, and the RES row's name dedupe
 * keeps it to a single line - the same routing the aspect entries
 * take, since {@code addBonusSplit} writes RES into DEF and STM
 * (RES rides PHYSICAL: {@code Body Realm}). The factor reads the
 * screen's own {@code statsData} (always the local player - see
 * {@code updateStatsData}); a factor of 1.0 adds nothing, so an
 * ungraded realm leaves the section exactly as DMZ ships it.</p>
 */
@Mixin(value = CharacterStatsScreen.class, remap = false)
public final class CharacterStatsRealmBonusMixin {

    /** The screen's viewed stats (the local player's - declared here). */
    @Shadow
    private StatsData statsData;

    private CharacterStatsRealmBonusMixin() {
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
    @Redirect(method = "renderStatsInfo(Lnet/minecraft/client/gui"
            + "/GuiGraphics;II)V",
            at = @At(value = "INVOKE",
                    target = "Lcom/dragonminez/common/stats/character"
                            + "/BonusStats;getBonuses(Ljava/lang/String;)"
                            + "Ljava/util/List;"))
    private List<BonusStats.StatBonus> cultivation$realmEntry(
            BonusStats bonusStats, String stat) {
        List<BonusStats.StatBonus> bonuses = bonusStats.getBonuses(stat);
        String name = RealmGradeMultiplier.bonusName(stat);
        if (name == null) {
            return bonuses;
        }
        double factor = RealmGradeMultiplier.factorForStat(stat, statsData);
        if (factor != 1.0D) {
            bonuses.add(new BonusStats.StatBonus(name, "*", factor, true));
        }
        return bonuses;
    }
}
//?}
