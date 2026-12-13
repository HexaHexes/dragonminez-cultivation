//? if forge {
package org.bitwisemadness.dragonminezcultivation.progression;

import com.dragonminez.common.stats.StatsData;
import net.minecraft.world.entity.player.Player;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;

/**
 * Rate scaling for the technique XP usage seam (decision 7 + the WP4-B
 * rulings: usage gains only, never consumables or commands).
 *
 * <p>The four DMZ usage sites all pass through
 * {@code RacialStatUtil.applyTechniqueXpBonus(StatsData, ...)} before the
 * XP reaches the technique, so the redirect handlers scale the input there
 * - the player comes from the StatsData argument, no local capture needed
 * (the pack's Forge line ships no MixinExtras).</p>
 */
public final class CultivationRates {

    private CultivationRates() {
    }

    /**
     * Scales an integer XP grant by the owner's technique rate.
     *
     * @param data the grant recipient's stats
     * @param xp the raw XP
     * @return the scaled XP (never below the original for positive input
     *     at the shipped curve, since the minimum rate is 0.5 and half-up
     *     rounding preserves 1-point grants)
     */
    public static int scaleTechniqueXp(StatsData data, int xp) {
        if (xp <= 0) {
            return xp;
        }
        return (int) Math.round(xp * techniqueRate(data));
    }

    /**
     * Scales a fractional XP grant (ki projectiles) by the owner's
     * technique rate, keeping it fractional.
     *
     * @param data the grant recipient's stats
     * @param xp the raw XP
     * @return the scaled XP
     */
    public static float scaleTechniqueXp(StatsData data, float xp) {
        if (xp <= 0.0F) {
            return xp;
        }
        return xp * (float) techniqueRate(data);
    }

    private static double techniqueRate(StatsData data) {
        Player player = data.getPlayer();
        if (player == null) {
            return 1.0D;
        }
        return player.getCapability(CultivationData.INSTANCE)
                .map(cultivation -> cultivation.usageRate("techniques"))
                .orElse(1.0D);
    }

    /**
     * Scales a form-mastery grant (decision 7: cultivation sets the rate
     * of form mastery too). Called from the {@code gainMastery} HEAD
     * mixin, so one seam covers all six DMZ call sites (StatsEvents' hit
     * dealt/received paths and TickHandler's regen path) and any future
     * one. The player comes through the Character's StatsData
     * back-reference - no local capture needed (no MixinExtras on the
     * pack's Forge line).
     *
     * @param character the gaining character
     * @param group the form group
     * @param form the form id
     * @param amount the raw mastery grant
     * @return the scaled grant (unchanged for non-positive input)
     */
    public static double scaleFormMastery(
            com.dragonminez.common.stats.character.Character character,
            String group, String form, double amount) {
        if (amount <= 0.0D) {
            return amount;
        }
        StatsData data = character.getStatsData();
        if (data == null) {
            return amount;
        }
        Player player = data.getPlayer();
        if (player == null) {
            return amount;
        }
        return amount * player.getCapability(CultivationData.INSTANCE)
                .map(cultivation -> cultivation.usageRate("forms", group + "." + form))
                .orElse(1.0D);
    }
}
//?}
