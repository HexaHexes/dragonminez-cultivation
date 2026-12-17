//? if forge {
package org.bitwisemadness.dragonminezcultivation.pills;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.focus.AspectCatalog;
import org.bitwisemadness.dragonminezcultivation.meditation.MeditationYield;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The meditation pill's dose math and its one payout seam (canon A11):
 * a stamped pill's {@code pill_realm} / {@code crafter_spirit_rank} /
 * {@code purity} NBT becomes a duration and a yield multiplier for ONE
 * cultivation path, and only a focus on that path ever reads the boost.
 *
 * <p>The stamp keys mirror the alchemy tint schema ({@code
 * AlchemyTintHelper}) plus {@code pill_realm}; missing stamps read as
 * the base dose, so an unstamped pill still works. Every knob lives in
 * the {@code pills} config section (tunability rule).</p>
 */
public final class PillBoosts {

    /** The pill's stamped realm (absent = 0, the base duration). */
    public static final String TAG_PILL_REALM = "pill_realm";
    /** The crafter's spirit rank (absent = 0, the base potency). */
    public static final String TAG_GRADE = "crafter_spirit_rank";
    /** The purity gleam (absent = 0.5, the neutral dose). */
    public static final String TAG_PURITY = "purity";

    /**
     * One pill's effect.
     *
     * @param durationTicks how long the boost lasts
     * @param multiplier the yield multiplier while it lasts
     */
    public record Dose(long durationTicks, double multiplier) {
    }

    private PillBoosts() {
    }

    /**
     * Reads one pill's dose from its stamped NBT (canon A11's scaling):
     * {@code duration = baseDuration x (1 + realm x realmStep)}, capped
     * at the realm stamp and the duration ceiling; {@code multiplier =
     * 1 + basePotency x (1 + grade x gradeStep) x (0.5 + purity)},
     * floored at 1 and capped at the potency ceiling. Both curves are
     * monotonic in their stamps.
     *
     * @param stack the pill stack (null reads as the base dose)
     * @return the dose the stack carries
     */
    public static Dose dose(ItemStack stack) {
        CompoundTag tag = stack == null ? null : stack.getTag();
        int realm = Mth.clamp(stamp(tag, TAG_PILL_REALM), 0,
                CultivationConfig.pillsRealmCap());
        double seconds = CultivationConfig.pillsBaseDurationSeconds()
                * (1.0D + realm * CultivationConfig.pillsDurationRealmStep());
        long ticks = Math.max(0L, Math.round(seconds * 20.0D));
        ticks = Math.min(ticks,
                Math.round(CultivationConfig.pillsMaxDurationSeconds() * 20.0D));
        int grade = Mth.clamp(stamp(tag, TAG_GRADE), 0,
                CultivationConfig.pillsGradeCap());
        float purity = tag != null && tag.contains(TAG_PURITY)
                ? Mth.clamp(tag.getFloat(TAG_PURITY), 0.0F, 1.0F) : 0.5F;
        double raw = 1.0D + CultivationConfig.pillsBasePotency()
                * (1.0D + grade * CultivationConfig.pillsPotencyGradeStep())
                * (0.5D + purity);
        double multiplier = Mth.clamp(raw, 1.0D,
                CultivationConfig.pillsMaxPotencyMultiplier());
        return new Dose(ticks, multiplier);
    }

    /**
     * The path a focus belongs to: realm and general foci carry their
     * track, aspects map through the catalog's per-track lists, and
     * research, form and infusion are the spirit picker's (FocusOptions)
     * alone. A removed group id matches nothing.
     *
     * @param focus the parsed focus
     * @return the focus's cultivation path, or null when it has none
     */
    public static Track pathOfFocus(MeditationYield.Focus focus) {
        if (focus == null) {
            return null;
        }
        return switch (focus.kind()) {
            case REALM, GENERAL -> focus.track();
            case ASPECT -> trackOfAspect(focus.target());
            case RESEARCH, FORM, INFUSION -> Track.SPIRITUAL;
            case GROUP -> null;
        };
    }

    /**
     * The payout seam: scales one composed cycle's yield by the active
     * pill boost, but only when the boost's path is the focus's path -
     * a body-boosted sit on a ki focus pays exactly the unscaled yield.
     *
     * @param yield the composed yield before the boost
     * @param data the sitter's cultivation state (may be null)
     * @param focus the parsed focus the yield lands on
     * @param gameTime the current game time (expiry check)
     * @return the yield to pay
     */
    public static double boosted(double yield, CultivationData data,
                                 MeditationYield.Focus focus, long gameTime) {
        if (yield <= 0.0D || data == null || !CultivationConfig.pillsEnabled()) {
            return yield;
        }
        CultivationData.PillBoost boost = data.pillBoost(gameTime);
        if (boost == null || boost.path() != pathOfFocus(focus)) {
            return yield;
        }
        return yield * boost.multiplier();
    }

    /**
     * @param tag the stack tag (may be null)
     * @param key the stamp key
     * @return the stamped int, or 0 when absent
     */
    private static int stamp(CompoundTag tag, String key) {
        return tag != null && tag.contains(key) ? tag.getInt(key) : 0;
    }

    /**
     * @param aspectId the aspect id
     * @return the track owning that aspect, or null for an unknown id
     */
    private static Track trackOfAspect(String aspectId) {
        if (aspectId == null || aspectId.isEmpty()) {
            return null;
        }
        for (Track track : Track.values()) {
            if (AspectCatalog.aspectIds(track).contains(aspectId)) {
                return track;
            }
        }
        return null;
    }
}
//?}
