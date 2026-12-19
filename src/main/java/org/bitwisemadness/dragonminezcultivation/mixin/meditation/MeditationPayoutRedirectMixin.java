//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.meditation;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.Resources;
import com.yami.dmzsparking.meditation.Meditation;
import com.yami.dmzsparking.meditation.MeditationRules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.focus.FocusWriters;
import org.bitwisemadness.dragonminezcultivation.fengshui.FengShuiSite;
import org.bitwisemadness.dragonminezcultivation.ley.LeyInterop;
import org.bitwisemadness.dragonminezcultivation.meditation.MeditationYield;
import org.bitwisemadness.dragonminezcultivation.meditation.SitGain;
import org.bitwisemadness.dragonminezcultivation.meditation.TrainingZones;
import org.bitwisemadness.dragonminezcultivation.pills.PillBoosts;
import org.bitwisemadness.dragonminezcultivation.util.MultiplierStat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Sparking's meditation payouts become focus-directed cultivation progress
 * (cultivation#6 M2a). Sparking is All Rights Reserved, so this is pure
 * runtime integration: no code is copied, only its payout seams are
 * redirected - exactly the division of labor #6 prescribes.
 *
 * <p>The seams, all on {@code Meditation.cycle}'s pay path (one server
 * thread, so the two static captures are written and read within a single
 * cycle): the TP write ({@code Resources.addTrainingPoints}), the
 * form-mastery write ({@code MeditationRules.mastery}) and the Ultra
 * Instinct rate ({@code MeditationRules.uiMastery} inside {@code instinct},
 * cycle's second mastery channel) die - decision 7 bans all three as payout
 * channels - and the yield {@code base x stage x place x group x feng-shui x
 * ley rate + ley draw} lands on the sit's focus in {@link CultivationData}
 * instead (the ley terms come from {@link LeyInterop}, which reserves the
 * nexus pool once per paying cycle and debits it only once the payout
 * lands). Sparking's
 * budget gate ({@code pays}), its session bookkeeping and its named-place
 * bonus keep running untouched; with our config off every handler calls the
 * original through, so Sparking pays its stock rewards again (the
 * supported rollback). A40.1 adds the character screen's Multiplier as
 * one factor of that yield product, composed after the pill boost;
 * canon A107 moves that composition to the accrual seam
 * ({@code CultivationData.speedFactor}), so this site pays the raw
 * yield and reads the figure only for the popup's sit total; A75/A75.1
 * add the training-zone gate redirect (the "already training"
 * block that used to zero meditation in the time chamber) and compose
 * the chamber's HTC rate bonus on top of the unblocked yield.</p>
 */
@Mixin(value = Meditation.class, remap = false)
public final class MeditationPayoutRedirectMixin {

    /** The player whose cycle is running (server thread; one cycle at a time). */
    private static ServerPlayer cultivation$currentPlayer;

    /** The cycle's named-place factor, captured for the points branch. */
    private static double cultivation$currentPlaceFactor = 1.0D;

    private MeditationPayoutRedirectMixin() {
    }

    /**
     * Captures the cycle's player (Sparking keeps its session state
     * package-private, so the yield writer reaches the player through this
     * public call site instead).
     */
    @Redirect(method = "cycle", remap = false, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;getPersistentData()Lnet/minecraft/nbt/CompoundTag;"))
    private static CompoundTag cultivation$stashPlayer(ServerPlayer player) {
        cultivation$currentPlayer = player;
        return player.getPersistentData();
    }

    /**
     * Captures Sparking's named-place factor (one multiplier inside our
     * yield product per #6; the {@code points} branch does not receive it
     * as an argument, the {@code statPoints} branch does).
     */
    @Redirect(method = "cycle", remap = false, at = @At(value = "INVOKE",
            target = "Lcom/yami/dmzsparking/meditation/MeditationRules;placeFactor(Lcom/yami/dmzsparking/meditation/MeditationRules$Place;I)D"))
    private static double cultivation$stashPlaceFactor(MeditationRules.Place place,
                                                      int bonus) {
        double factor = MeditationRules.placeFactor(place, bonus);
        cultivation$currentPlaceFactor = factor;
        return factor;
    }

    /**
     * The TP-per-minute branch: the composed yield goes to the focus, and
     * the returned value only rides Sparking's {@code points > 0} guard and
     * session accounting (the TP write itself is redirected below, so the
     * session's TP delta stays zero).
     */
    @Redirect(method = "cycle", remap = false, at = @At(value = "INVOKE",
            target = "Lcom/yami/dmzsparking/meditation/MeditationRules;points(DDIDD)I"))
    private static int cultivation$pointsToCultivation(double tpPerMinute, double share,
                                                       int stage, double topFactor,
                                                       double group) {
        if (!CultivationConfig.enabled()) {
            return MeditationRules.points(tpPerMinute, share, stage, topFactor, group);
        }
        return cultivation$grant(stage, group) > 0.0D ? 1 : 0;
    }

    /**
     * The stat-points branch: same redirection; this branch already
     * receives the place factor as an argument, but the stash holds the
     * identical value captured earlier in the cycle.
     */
    @Redirect(method = "cycle", remap = false, at = @At(value = "INVOKE",
            target = "Lcom/yami/dmzsparking/meditation/MeditationRules;statPoints(DDIDDD)I"))
    private static int cultivation$statPointsToCultivation(double costPerPoint,
                                                           double statPointRate,
                                                           int stage, double topFactor,
                                                           double group,
                                                           double placeFactor) {
        if (!CultivationConfig.enabled()) {
            return MeditationRules.statPoints(costPerPoint, statPointRate, stage,
                    topFactor, group, placeFactor);
        }
        return cultivation$grant(stage, group) > 0.0D ? 1 : 0;
    }

    /**
     * The budget gate - the one {@code pays} call in {@code cycle}
     * (javap offset 164) now answers both owners' knobs, because two
     * redirects cannot share one call site (the alpha.89 merge proved
     * it: the second starved the first, 0/1 injection).
     *
     * <p>Canon A75/A75.1 first: {@link TrainingZones} drops the
     * training-zone flag when {@code meditation.allowTrainingZones} is
     * on (default) so the budget alone decides, and passes it
     * untouched when off - stock Sparking behaviour, byte for byte.
     * The chamber's rate bonus rides a separate mechanism (the HTC TP
     * multiplier) and composes in the grant below.</p>
     *
     * <p>Canon A74.3 second: with {@code meditation.noTimeLimits} on,
     * the budgets handed to that gate are {@link Integer#MAX_VALUE} -
     * {@code Budget.rewards} then always answers yes, so a sit never
     * runs out and never announces a clock. Composition (both default
     * on): the zone gate decides, the budget substitution only widens
     * the answer - in a zone with both on, the gate ignores the flag
     * and the unlimited budget pays; with {@code allowTrainingZones}
     * off, the stock zone block stands regardless of the budget.</p>
     *
     * @param budget the session budget
     * @param dailySeconds the daily limit
     * @param sessionSeconds the session limit
     * @param trainingZone the cycle's training-zone flag
     * @return whether this cycle may pay
     */
    @Redirect(method = "cycle", remap = false, at = @At(value = "INVOKE",
            target = "Lcom/yami/dmzsparking/meditation/MeditationRules;pays(Lcom/yami/dmzsparking/meditation/MeditationRules$Budget;IIZ)Z"))
    private static boolean cultivation$trainingZonePays(
            MeditationRules.Budget budget, int dailySeconds,
            int sessionSeconds, boolean trainingZone) {
        if (CultivationConfig.meditationNoTimeLimits()) {
            return TrainingZones.pays(budget, Integer.MAX_VALUE,
                    Integer.MAX_VALUE, trainingZone);
        }
        return TrainingZones.pays(budget, dailySeconds, sessionSeconds,
                trainingZone);
    }

    /**
     * The TP write dies (decision 7: no stat grows through TP). The yield
     * was already granted by the points redirect; config-off calls the
     * original so Sparking pays TP again.
     */
    @Redirect(method = "cycle", remap = false, at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/character/Resources;addTrainingPoints(FZ)V"))
    private static void cultivation$noTrainingPoints(Resources resources, float amount,
                                                     boolean boosted) {
        if (!CultivationConfig.enabled()) {
            resources.addTrainingPoints(amount, boosted);
        }
    }

    /**
     * The form-mastery payout dies (decision 7: ladders are usage-driven,
     * meditation feeds realms and aspects). Returning zero skips Sparking's
     * whole {@code gainMastery} block; the deep-stage bonus arrives through
     * our stage curve instead. Config-off calls the original.
     */
    @Redirect(method = "cycle", remap = false, at = @At(value = "INVOKE",
            target = "Lcom/yami/dmzsparking/meditation/MeditationRules;mastery(IDDD)D"))
    private static double cultivation$masteryToCultivation(int stage, double deepFactor,
                                                           double transcendentFactor,
                                                           double group) {
        if (!CultivationConfig.enabled()) {
            return MeditationRules.mastery(stage, deepFactor, transcendentFactor, group);
        }
        return 0.0D;
    }

    /**
     * The Ultra Instinct payout dies with the rest of decision 7's
     * form-mastery channel: {@code instinct} reads its rate here, so a zero
     * return skips the whole write - the {@code gainMastery} call and the
     * session total the popup's mastery line rides. Config-off calls the
     * original, so Sparking's stock {@code ultraInstinctPerMinute} runs.
     */
    @Redirect(method = "instinct", remap = false, at = @At(value = "INVOKE",
            target = "Lcom/yami/dmzsparking/meditation/MeditationRules;uiMastery(IDDDZZ)D"))
    private static double cultivation$uiMasteryToCultivation(int stage, double perMinute,
                                                             double bonus, double place,
                                                             boolean owns, boolean worn) {
        if (!CultivationConfig.enabled()) {
            return MeditationRules.uiMastery(stage, perMinute, bonus, place, owns, worn);
        }
        return 0.0D;
    }

    /**
     * Composes the cycle's yield and writes it to the sit's focus: the
     * feng-shui site factor (cultivation#1 M2) and the ley terms (the ley
     * spec) arrive as one {@link MeditationYield.SiteFactors} value - the
     * purity rate scales the product, and the pool draw is sized and
     * reserved here, once per paying cycle, through the cached field
     * reader, then settled with the payout below (spent when it lands,
     * returned to raw when it refuses).
     *
     * @param stage the session stage Sparking computed
     * @param group Sparking's group bonus
     * @return the granted progress (0 when disabled or unfocusable)
     */
    private static double cultivation$grant(int stage, double group) {
        ServerPlayer player = cultivation$currentPlayer;
        if (player == null) {
            return 0.0D;
        }
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
        if (data == null) {
            return 0.0D;
        }
        MeditationYield.Focus focus = MeditationYield.parseFocus(data.focus());
        // The aspect foci carry their own base yield (one knob per
        // aspect); every other kind composes on the meditation base.
        double base = focus.kind() == MeditationYield.FocusKind.ASPECT
                ? CultivationConfig.focusAspectYield(focus.target())
                : CultivationConfig.meditationBaseYield();
        MeditationYield.SiteFactors site = new MeditationYield.SiteFactors(
                FengShuiSite.factor(player),
                LeyInterop.rate(player),
                LeyInterop.draw(player));
        double yield = MeditationYield.compose(
                base, stage,
                CultivationConfig.meditationTopFactor(), group,
                cultivation$currentPlaceFactor,
                site);
        // The pill boost's one multiply (canon A11): only a focus on
        // the boosted path scales, and only here - never in the writers.
        yield = PillBoosts.boosted(yield, data, focus,
                player.level().getGameTime());
        // Canon A40.1/A107: the Multiplier composes ONCE, at the accrual
        // seam (CultivationData.speedFactor) - the pay path therefore
        // carries the raw yield; this read only feeds the sit total below.
        double figure = MultiplierStat.of(player);
        // Canon A75.1: the chamber's HTC TP-rate bonus (default
        // 1.75) composes on top of the unblocked progress; it reads
        // 1.0 in every other dimension, so this is a no-op outside.
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve().orElse(null);
        if (stats != null) {
            yield = yield * stats.getTpHTCMultiplier();
        }
        // The reservation settles with the payout: only a landed payout
        // spends it, a refused one returns it to the pool (ley v1.1).
        boolean paid = yield > 0.0D
                && FocusWriters.pay(player, data, focus, yield);
        LeyInterop.settleDraw(paid);
        if (paid) {
            SitGain.record(player.getUUID(), yield * figure);
            return yield;
        }
        return 0.0D;
    }
}
//?}
