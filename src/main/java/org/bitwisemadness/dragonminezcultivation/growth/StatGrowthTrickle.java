//? if forge {
package org.bitwisemadness.dragonminezcultivation.growth;

import net.minecraft.world.entity.player.Player;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.realm.RealmGradeMultiplier;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * Canon A88/A88.1: stat dynamic growth trickles into the related
 * path's realm cultivation - one stat point of growth pays
 * {@code growth.statTrickleRatio} meridians (the owner's 1:1
 * default) of {@link CultivationData#addProgress} on that stat's
 * track, so the A77 spend side's {@code totalMeridians} grows with
 * every growth channel automatically.
 *
 * <p><b>Mapping</b> (the established one, {@link
 * RealmGradeMultiplier#trackForAspect}): {@code str/skp/res/vit}
 * -&gt; PHYSICAL, {@code pwr/ene} -&gt;
 * ENERGY. The spiritual path owns no stat aspects (canon A72 makes
 * it a factor on OTHER stats instead), so this channel never pays
 * SPIRITUAL - FLAGGED for the owner.</p>
 *
 * <p><b>Hook placement</b> (canon A88.2 - one call, flagged): the
 * ONLY hook is {@code AspectCatalog.pay}, which carries aspect-focus
 * yields and the herb permanent
 * gains - both funnel through it. AP purchases are EXCLUDED
 * (DMZ's six main stats): they
 * grow the stat but never trickle. No double count: a sit's yield
 * pays EXACTLY ONE focus target ({@code FocusWriters}' switch -
 * realm accrual and aspect growth are mutually exclusive), the
 * login rebuild replays the ledger through {@code payBonus} (never
 * {@code pay}), and the realm/trickle writers never enter this
 * seam.</p>
 */
public final class StatGrowthTrickle {

    private StatGrowthTrickle() {
    }

    /**
     * Pays one landed stat-growth event forward into its path's realm
     * progress (canon A88). A null holder, an unmapped aspect
     * (spiritual has none) or a zero/off knob pays nothing.
     *
     * @param player the growth's holder
     * @param aspectId the aspect that grew ({@code str} ... {@code ene})
     * @param growthPoints the growth in the stat's row vocabulary
     */
    public static void onStatGrowth(Player player, String aspectId,
                                    double growthPoints) {
        if (player == null || aspectId == null || !(growthPoints > 0.0D)) {
            return;
        }
        double ratio = CultivationConfig.statTrickleRatio();
        if (!(ratio > 0.0D)) {
            return;
        }
        Track track = RealmGradeMultiplier.trackForAspect(aspectId);
        if (track == null) {
            return;
        }
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
        if (data != null) {
            data.addProgress(track, growthPoints * ratio);
        }
    }

    /**
     * One landed delta in the stat's row vocabulary (canon A88's
     * "stat point"): the main stats grow in their own units, so a
     * landed delta passes through unchanged.
     *
     * @param aspectId the aspect that grew
     * @param delta the landed growth in the aspect's stored units
     * @return the growth in row points (never negative)
     */
    public static double growthPoints(String aspectId, double delta) {
        return delta;
    }
}
//?}
