//? if forge {
package org.bitwisemadness.dragonminezcultivation.growth;

import net.minecraft.world.entity.player.Player;
import org.bitwisemadness.dragonminezcultivation.attribute.CultivationAttributes;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.focus.AspectCatalog;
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
 * RealmGradeMultiplier#trackForAspect}): {@code str/skp/res/vit/
 * blood_purity} -&gt; PHYSICAL, {@code pwr/ene/ki_purity} -&gt;
 * ENERGY. The spiritual path owns no stat aspects (canon A72 makes
 * it a factor on OTHER stats instead), so this channel never pays
 * SPIRITUAL - FLAGGED for the owner.</p>
 *
 * <p><b>Hook placement</b> (canon A88.2 - one call, flagged): the
 * ONLY hook is {@code AspectCatalog.pay}, which carries aspect-focus
 * yields, the A69 breakthrough purity grants and the herb permanent
 * gains - all three funnel through it. AP purchases are EXCLUDED
 * (DMZ's six main stats and our {@code PurityPurchase.buy}): they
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
     * @param aspectId the aspect that grew ({@code str} ... {@code blood_purity})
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
     * "stat point"): main stats grow in their own units, while the
     * purity rows read anchor points over the divisor span - the
     * differential of {@code CultivationAttributes.statPoints}.
     *
     * @param aspectId the aspect that grew
     * @param delta the landed growth in the aspect's stored units
     * @return the growth in row points (never negative)
     */
    public static double growthPoints(String aspectId, double delta) {
        if (AspectCatalog.KI_PURITY.equals(aspectId)
                || AspectCatalog.BLOOD_PURITY.equals(aspectId)) {
            return Math.max(0.0D, delta) * CultivationConfig.purityStatAnchor()
                    / CultivationAttributes.DIVISOR_SPAN;
        }
        return delta;
    }
}
//?}
