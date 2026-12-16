package org.bitwisemadness.dragonminezcultivation.meditation;

import java.util.Locale;
import java.util.Optional;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The meditation payout's pure math and focus vocabulary (cultivation#6,
 * M2a): the yield composition {@code base x stage factor x place factor x
 * group bonus x feng-shui score x ley rate + ley draw} and the focus id
 * parser that decides where a sit's progress lands. No Minecraft or
 * Sparking types - the unit suite grades this directly.
 *
 * <p>The stage-factor shape mirrors Sparking's {@code factor()} (linear
 * from 1.0 at Calm to the top factor at Transcendent) per #6's division of
 * labor: their engine supplies the stage ladder, our numbers scale it.</p>
 */
public final class MeditationYield {

    /** Sparking's stage ladder length (Calm, Focused, Centered, Deep, Transcendent). */
    public static final int STAGE_COUNT = 5;

    /** The focus kinds the selector can pick (cultivation#1 focus list). */
    public enum FocusKind {
        /** Direct breakthrough progress for one dantian (the default). */
        REALM,
        /** One aspect of a dantian - lands with the no-cap curve. */
        ASPECT,
        /** A group of related aspects. */
        GROUP,
        /** Everything equally - the spread target. */
        GENERAL,
        /** One alchemy family's research ladder (spirit's focus). */
        RESEARCH,
        /** The held or worn item's growth (infusion). */
        INFUSION,
        /** Form mastery for the current forms (spirit's focus). */
        FORM
    }

    /**
     * A parsed focus id.
     *
     * @param kind the focus kind
     * @param track the dantian realm progress writes to ({@code null} for
     *     non-realm kinds, whose targets are not track-scoped)
     * @param target the raw target token after the colon ({@code ""} for realm)
     */
    public record Focus(FocusKind kind, Track track, String target) {
    }

    /**
     * The site's contribution to one cycle's yield (the ley spec's stop on
     * the parameter creep): the feng-shui score as the multiplicative
     * surroundings term, the ley purity rate on top of it, and the ley
     * draw as the additive energy term. Every field is already neutral on
     * a plain spot - {@link #NEUTRAL} keeps the pre-ley numbers exactly.
     *
     * @param fengShui the surroundings score (1.0 when neutral)
     * @param leyRate the purity-scaled improvement rate (1.0 when neutral)
     * @param leyDraw the progress this cycle's pool draw bought (0 when
     *     neutral)
     */
    public record SiteFactors(double fengShui, double leyRate,
                              double leyDraw) {
        /** A plain spot: no feng-shui swing, no ley terms. */
        public static final SiteFactors NEUTRAL =
                new SiteFactors(1.0D, 1.0D, 0.0D);
    }

    private MeditationYield() {
    }

    /**
     * The stage multiplier: 1.0 at Calm, {@code topFactor} at Transcendent,
     * linear between (Sparking's {@code factor()} shape with our knob).
     *
     * @param stage the session stage (clamped into the ladder)
     * @param topFactor the Transcendent-stage multiplier ({@code >= 1.0})
     * @return the multiplier for this stage
     */
    public static double stageFactor(int stage, double topFactor) {
        int clamped = Math.max(0, Math.min(stage, STAGE_COUNT - 1));
        double top = Math.max(1.0D, topFactor);
        return 1.0D + clamped * (top - 1.0D) / (STAGE_COUNT - 1);
    }

    /**
     * The per-cycle yield (the ley spec's composition): {@code base x
     * stage factor x (1 + group bonus) x place factor x feng-shui score x
     * ley rate + ley draw}. Sparking's group value is a fractional bonus
     * (0 for a solo sit, +0.5 for a half-group) applied as {@code 1 +
     * bonus} - the same shape its own {@code points()} uses - the place
     * factor is already a {@code >= 1.0} multiplier, and the site terms
     * arrive together in {@link SiteFactors}: feng-shui and the ley purity
     * rate multiply (both are rates of improvement), while the ley draw is
     * energy <i>drawn</i> from the nexus pool, so it adds. Every site term
     * floors at 0 and the neutral site ({@link SiteFactors#NEUTRAL}) is
     * exactly the pre-ley product. A non-positive base collapses the
     * multiplicative chain (the base knob still kills the rate side of the
     * stream); only the additive draw survives it, because that energy was
     * paid for out of the pool.
     *
     * @param base the configured base yield per cycle
     * @param stage the session stage
     * @param topFactor the Transcendent-stage multiplier
     * @param groupBonus Sparking's group bonus fraction (0 when solo)
     * @param placeFactor Sparking's named-place multiplier (1.0 for none)
     * @param site the feng-shui score and ley terms of this spot
     * @return the cultivation progress this cycle pays
     */
    public static double compose(double base, int stage, double topFactor,
                                 double groupBonus, double placeFactor,
                                 SiteFactors site) {
        if (base <= 0.0D) {
            return Math.max(0.0D, site.leyDraw());
        }
        double group = 1.0D + Math.max(0.0D, groupBonus);
        double product = base * stageFactor(stage, topFactor)
                * group * Math.max(0.0D, placeFactor)
                * Math.max(0.0D, site.fengShui())
                * Math.max(0.0D, site.leyRate());
        return product + Math.max(0.0D, site.leyDraw());
    }

    /**
     * Parses a focus id from {@code CultivationData}: {@code "realm"} (the
     * default - the qi sit), {@code "realm:<track>"}, {@code "aspect:<stat>"},
     * {@code "group:<name>"}, {@code "general"}, {@code "research:<family>"},
     * {@code "form"} or {@code "infusion"}. Unknown track tokens fall
     * back to the default dantian so a stale id never locks the stream.
     *
     * @param focusId the stored focus id (null reads as the default)
     * @return the parsed focus
     */
    public static Focus parseFocus(String focusId) {
        String id = focusId == null ? "" : focusId.trim();
        int colon = id.indexOf(':');
        String kind = colon < 0 ? id : id.substring(0, colon);
        String target = colon < 0 ? "" : id.substring(colon + 1);
        if (kind.isEmpty() || "realm".equals(kind)) {
            if (target.isEmpty()) {
                return new Focus(FocusKind.REALM, Track.ENERGY, "");
            }
            Optional<Track> track = Track.byId(target);
            return new Focus(FocusKind.REALM, track.orElse(Track.ENERGY), "");
        }
        if ("general".equals(kind)) {
            Optional<Track> track = Track.byId(target);
            return new Focus(FocusKind.GENERAL, track.orElse(null), "");
        }
        if ("aspect".equals(kind)) {
            return new Focus(FocusKind.ASPECT, null, target);
        }
        if ("group".equals(kind)) {
            return new Focus(FocusKind.GROUP, null, target);
        }
        if ("research".equals(kind)) {
            return new Focus(FocusKind.RESEARCH, null, target);
        }
        if ("form".equals(kind)) {
            return new Focus(FocusKind.FORM, null, "");
        }
        if ("infusion".equals(kind)) {
            return new Focus(FocusKind.INFUSION, null, "");
        }
        return new Focus(FocusKind.GENERAL, null, id);
    }

    /**
     * The focus as a short display label: the dantian for realm foci
     * (Energy ...), the raw target for aspect/group, the family for a
     * research focus, and the kind otherwise. Shared by the meditation
     * status popup and the cultivation menu.
     *
     * @param focusId the stored focus id
     * @return the label
     */
    public static String focusLabel(String focusId) {
        Focus focus = parseFocus(focusId);
        if (focus.track() != null) {
            // Mirrors the focus.track.* lang values (plain-text
            // fallback - this class carries no Minecraft types).
            return switch (focus.track()) {
                case PHYSICAL -> "Body Path";
                case ENERGY -> "Ki Path";
                case SPIRITUAL -> "Spirit Path";
            };
        }
        if (focus.kind() == FocusKind.RESEARCH
                && focus.target() != null && !focus.target().isEmpty()) {
            String target = focus.target();
            return Character.toUpperCase(target.charAt(0)) + target.substring(1);
        }
        if (focus.kind() == FocusKind.FORM) {
            return "Form Mastery";
        }
        if (focus.kind() == FocusKind.INFUSION) {
            return "Infusion";
        }
        if (focus.target() != null && !focus.target().isEmpty()) {
            return focus.target();
        }
        return focus.kind().name().toLowerCase(Locale.ROOT);
    }
}
