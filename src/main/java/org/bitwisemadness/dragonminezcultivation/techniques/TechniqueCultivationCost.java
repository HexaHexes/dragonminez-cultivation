//? if forge {
package org.bitwisemadness.dragonminezcultivation.techniques;

import com.dragonminez.common.stats.techniques.PredefinedTechniques;
import com.dragonminez.common.stats.techniques.TechniqueType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * Canon A77/A77.2/A77.3's ONE technique price: learning, creating or
 * importing a technique costs a FLAT meridian price = the entry
 * point's stock TP cost divided by the ratio knob - learn pays
 * {@code computeTpCost}'s skill price, create/import pay
 * {@code technique.getTpCost()} - converted through
 * {@link CultivationConfig#techniqueMeridianTpRatio()} (default 10 =
 * the owner's 1:10 pick; 0 = the channel is off).
 *
 * <p>The family decides which track drains (canon A77.3): ki
 * techniques the ENERGY track, strike techniques PHYSICAL, evasion
 * and revive techniques SPIRITUAL ({@link #trackForTechnique} /
 * {@link #trackForTechniqueId} map DMZ's registries to tracks);
 * unknown or unmapped ids stay free (flagged). The price rounds
 * half-up and never drops below the 1-meridian payment minimum
 * ({@link #priceFromTp}).</p>
 *
 * <p>The spend may drop grade AND realm (canon A77.1:
 * {@link CultivationData#spendMeridians} drains across tier
 * boundaries to the ladder's absolute bottom).</p>
 *
 * <p>The meridian IS the curve's absolute unit (canon A77.4): a
 * grade requires {@code xpForGrade} meridians, prices are absolute
 * currency figures (they do not scale to grade size), and the
 * minimum payment is 1 meridian. Meridian income has three sources
 * on the fill side (A88: meditation/world trickle, stat-growth
 * trickle at 1 stat point = 1 meridian, and the A79 curve's accrual
 * rates) - none of them touch this class, and the price stays flat
 * and curve-blind regardless (ratio knob only).</p>
 *
 * <p>All three entry points compose through this class: the learn
 * gate ({@code SkillPurchaseMixin}), the creation payment
 * ({@code CreateTechniqueCreationMixin}) and the import gate
 * ({@code ImportTechniqueCultivationMixin}) quote through
 * {@link #quoteOrDeny} and pay through {@link #spend}/
 * {@link #tryCharge}, so no path can double-charge or charge
 * differently.</p>
 */
public final class TechniqueCultivationCost {

    /** The refusal line (wording FLAGGED for owner). */
    public static final String DENY_KEY =
            "message.dragonminez_cultivation.technique.no_cultivation";

    private TechniqueCultivationCost() {
    }

    /**
     * The A77 track of one technique family (canon A77.3): ki
     * attacks pay ENERGY, strike attacks PHYSICAL, evasion and
     * revive attacks SPIRITUAL, every unknown family pays nothing.
     *
     * @param type DMZ's technique classification
     * @return the track to drain, or null when the family is free
     */
    public static Track trackForTechnique(TechniqueType type) {
        if (type == null) {
            return null;
        }
        return switch (type) {
            case KI_ATTACK -> Track.ENERGY;
            case STRIKE_ATTACK -> Track.PHYSICAL;
            case EVASION_ATTACK, REVIVE -> Track.SPIRITUAL;
            default -> null;
        };
    }

    /**
     * The A77 track of a predefined technique by its skill id (the
     * learn flow's key space: {@code PredefinedTechniques.REGISTRY}
     * ids are ki, {@code STRIKE_REGISTRY} ids strike,
     * {@code EVASION_REGISTRY} ids evasion). Revive techniques have
     * no skill registry (they install from items), so a revive id
     * never reaches this mapping - flagged: unmapped ids stay free.
     *
     * @param techniqueId the technique/skill id
     * @return the track to drain, or null when no technique family
     *     matches (nothing is charged)
     */
    public static Track trackForTechniqueId(String techniqueId) {
        if (techniqueId == null || techniqueId.isEmpty()) {
            return null;
        }
        if (PredefinedTechniques.STRIKE_REGISTRY.containsKey(techniqueId)) {
            return Track.PHYSICAL;
        }
        if (PredefinedTechniques.EVASION_REGISTRY.containsKey(techniqueId)) {
            return Track.SPIRITUAL;
        }
        if (PredefinedTechniques.REGISTRY.containsKey(techniqueId)) {
            return Track.ENERGY;
        }
        return null;
    }

    /**
     * @return whether the A77 channel prices right now (cultivation
     *     enabled and the ratio knob above zero)
     */
    public static boolean active() {
        return CultivationConfig.enabled()
                && CultivationConfig.techniqueMeridianTpRatio() > 0;
    }

    /**
     * Canon A77.2's conversion: the entry point's stock TP price
     * divided by the ratio, rounded half-up, never below the
     * 1-meridian payment minimum while the channel is on (so a
     * 10-TP price floors at 1 meridian for every ratio above 10).
     *
     * @param tpCost the entry point's stock TP price
     * @return the price in meridians (0 when the channel is off)
     */
    public static double priceFromTp(int tpCost) {
        if (!active()) {
            return 0.0D;
        }
        int ratio = CultivationConfig.techniqueMeridianTpRatio();
        double tp = Math.max(0, tpCost);
        return Math.max(1.0D, Math.round(tp / ratio));
    }

    /**
     * The learn/create seam's quote-and-refuse: sends the denial
     * line when the track cannot cover the price (callers abort
     * before paying anything else), returns 0 when nothing is owed,
     * and otherwise returns the exact price to hand to
     * {@link #spend} once every other price has passed - quoted
     * BEFORE the entry point's own price drains the track, so the
     * figure can never drift between check and payment.
     *
     * @param player the buyer
     * @param track the track the technique pays (null = free family)
     * @param tpCost the entry point's stock TP price
     * @return -1 when refused (message sent), 0 when free, the price
     *     in meridians otherwise
     */
    public static double quoteOrDeny(ServerPlayer player, Track track,
                                     int tpCost) {
        if (track == null || !active()) {
            return 0.0D;
        }
        CultivationData data = cultivation(player);
        double price = priceFromTp(tpCost);
        if (data != null && data.totalMeridians(track) >= price) {
            return price;
        }
        deny(player, track, price);
        return -1.0D;
    }

    /**
     * The check-and-pay entry (import): refuses with the denial line
     * when the track cannot cover the price, otherwise quotes and
     * spends it across grade and realm in one step. Call it only
     * after every other gate of the entry point has passed, so a
     * denial leaves the whole transaction untouched.
     *
     * @param player the buyer
     * @param track the track the technique pays (null = free family)
     * @param tpCost the entry point's stock TP price
     * @return true when nothing is owed or the price was paid
     */
    public static boolean tryCharge(ServerPlayer player, Track track,
                                    int tpCost) {
        double price = quoteOrDeny(player, track, tpCost);
        if (price < 0.0D) {
            return false;
        }
        return spend(player, track, price) >= price;
    }

    /**
     * The A77.2 conversion, restated as the display line every
     * converted cost row prints (canon A102.3): {@code null} when
     * the whole config is disabled (the caller keeps the stock TP
     * text), {@code "free"} at ratio 0, otherwise the converted
     * price with its unit - half-up, minimum 1 meridian, never a
     * negative figure (stock sentinel prices keep stock text).
     * Pathless shape (canon A109.1): {@code Cost: X meridians} -
     * no parentheses when the surface has no single owning path.
     *
     * @param tpCost the stock TP figure
     * @return the meridian line, or null for stock display
     */
    public static String meridianLine(int tpCost) {
        return meridianLine(tpCost, null);
    }

    /**
     * The A109.1 shape: {@code Cost: X meridians (Path)} - the path
     * token sits in parentheses AFTER the unit, and the label
     * appears exactly once per line (surfaces with a separate label
     * element render only the figure - see {@link #meridianFigure}).
     * The path label is the owning track's display name ("Body
     * Path" / "Ki Path" / "Spirit Path"), resolved client-side and
     * passed in so this stays a pure function (gametests grade the
     * shape with a literal). {@code null}/blank label keeps the
     * plain {@code Cost: X meridians} form (canon A109: surfaces
     * with no single owning path). {@code "free"} stays bare at
     * ratio 0 - it names the price, not a path-bearing figure.
     *
     * @param tpCost    the stock TP figure
     * @param pathLabel the owning path's display name, or null
     * @return the meridian line, or null for stock display
     */
    public static String meridianLine(int tpCost, String pathLabel) {
        String figure = meridianFigure(tpCost, pathLabel);
        if (figure == null) {
            return null;
        }
        // "free" names the price itself - it never takes the label.
        return "free".equals(figure) ? figure : "Cost: " + figure;
    }

    /**
     * The A109.1 figure - the cost line WITHOUT its {@code Cost:}
     * label, for surfaces that render the label as a separate
     * element (the creator/style headers): {@code X meridians
     * (Path)}, pathless {@code X meridians}. Same gates as
     * {@link #meridianLine(int, String)} - null for stock display,
     * {@code "free"} bare at ratio 0.
     *
     * @param tpCost    the stock TP figure
     * @param pathLabel the owning path's display name, or null
     * @return the meridian figure, or null for stock display
     */
    public static String meridianFigure(int tpCost, String pathLabel) {
        if (!CultivationConfig.enabled()) {
            return null;
        }
        if (tpCost < 0) {
            return null;
        }
        int ratio = CultivationConfig.techniqueMeridianTpRatio();
        if (ratio <= 0) {
            return "free";
        }
        int meridians = Math.max(1, Math.round(tpCost / (float) ratio));
        if (pathLabel == null || pathLabel.isBlank()) {
            return meridians + " meridians";
        }
        return meridians + " meridians (" + pathLabel + ")";
    }

    /**
     * @param player the buyer
     * @param track the track the technique pays (null = free family)
     * @param tpCost the entry point's stock TP price
     * @return true when nothing is owed or the track covers the
     *     price - no message, no spend
     */
    public static boolean affordable(ServerPlayer player, Track track,
                                     int tpCost) {
        if (track == null || !active()) {
            return true;
        }
        CultivationData data = cultivation(player);
        return data != null
                && data.totalMeridians(track) >= priceFromTp(tpCost);
    }

    /**
     * Pays a price quoted by {@link #quoteOrDeny} (the learn seam
     * pays this after its own quote and the material price both
     * passed; creation pays it after the datapack price). State
     * cannot change between the quote and this call on the server
     * thread except the entry point's own payment, so the spend
     * lands in full (an extreme datapack row may leave the track
     * short - the spend then clamps at what holds, never negative).
     *
     * @param player the buyer
     * @param track the track the technique pays
     * @param price the quoted price in meridians
     * @return the meridians actually spent
     */
    public static double spend(ServerPlayer player, Track track, double price) {
        CultivationData data = cultivation(player);
        if (data == null || track == null || price <= 0.0D) {
            return 0.0D;
        }
        return data.spendMeridians(track, price);
    }

    private static void deny(ServerPlayer player, Track track, double meridians) {
        player.sendSystemMessage(Component.translatable(DENY_KEY,
                Component.translatable(track.labelKey()),
                (long) Math.ceil(meridians)));
    }

    private static CultivationData cultivation(ServerPlayer player) {
        return player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElse(null);
    }
}
//?}
