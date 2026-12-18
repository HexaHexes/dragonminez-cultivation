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
 * Canon A77's ONE technique price: learning, creating or importing a
 * technique costs a percent of the matching track's cultivation - ki
 * techniques drain the ENERGY track, strike techniques the PHYSICAL
 * one ({@link #trackForTechniqueId} / {@link #trackForTechnique} map
 * DMZ's registries to tracks; evasion and revive techniques belong to
 * neither named family and pay nothing - flagged).
 *
 * <p>The price is a percent of the track's TOTAL meridians
 * ({@link CultivationData#totalMeridians}): every layer of the tiers
 * below plus the live progress, one layer = one grade = 100 meridians
 * (the ladder screen's "meridians opened" line). Canon A77.1: the
 * spend may drop grade AND realm - there is no realm floor, only the
 * absolute bottom of the ladder and the 1-meridian payment minimum
 * ({@link #priceMeridians} never quotes below 1 while the knob is
 * on). Config {@code techniques.cultivationCostPercent} (default 10,
 * flagged) turns the channel off at 0; a disabled cultivation config
 * never charges.</p>
 *
 * <p>All three entry points compose through this class: the learn
 * gate ({@code SkillPurchaseMixin}), the creation payment
 * ({@code CreateTechniqueCreationMixin}) and the import gate
 * ({@code ImportTechniqueCultivationMixin}) all quote through
 * {@link #quoteOrDeny}/{@link #priceMeridians} and pay through
 * {@link #spend}/{@link #tryCharge}, so no path can double-charge or
 * charge differently.</p>
 */
public final class TechniqueCultivationCost {

    /** The refusal line (wording FLAGGED for owner). */
    public static final String DENY_KEY =
            "message.dragonminez_cultivation.technique.no_cultivation";

    private TechniqueCultivationCost() {
    }

    /**
     * The A77 track of one technique family: ki attacks pay ENERGY,
     * strike attacks PHYSICAL, every other family (evasion, revive)
     * pays nothing.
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
            default -> null;
        };
    }

    /**
     * The A77 track of a predefined technique by its skill id (the
     * learn flow's key space: {@code PredefinedTechniques.REGISTRY}
     * ids are ki, {@code STRIKE_REGISTRY} ids strike, evasion ids
     * neither).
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
        if (PredefinedTechniques.REGISTRY.containsKey(techniqueId)) {
            return Track.ENERGY;
        }
        return null;
    }

    /**
     * @return whether the A77 channel charges right now (cultivation
     *     enabled and the percent knob above zero)
     */
    public static boolean active() {
        return CultivationConfig.enabled()
                && CultivationConfig.techniqueCultivationCostPercent() > 0;
    }

    /**
     * The A77 price in meridians: the knob percent of the track's
     * total, rounded half-up, never below the 1-meridian payment
     * minimum while the channel is on (a zero-total track still owes
     * 1 - it cannot pay, so it is refused).
     *
     * @param data the buyer's cultivation state
     * @param track the track the technique pays
     * @return the price in meridians (0 when the channel is off or
     *     the family is free)
     */
    public static double priceMeridians(CultivationData data, Track track) {
        if (!active() || data == null || track == null) {
            return 0.0D;
        }
        double total = data.totalMeridians(track);
        double percent = CultivationConfig.techniqueCultivationCostPercent();
        return Math.max(1.0D, Math.round(total * percent / 100.0D));
    }

    /**
     * @param player the buyer
     * @param track the track the technique pays (null = free family)
     * @return true when the price is payable right now (or nothing is
     *     owed) - no message, no spend
     */
    public static boolean affordable(ServerPlayer player, Track track) {
        if (track == null || !active()) {
            return true;
        }
        CultivationData data = cultivation(player);
        if (data == null) {
            return false;
        }
        return data.totalMeridians(track) >= priceMeridians(data, track);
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
     * @return -1 when refused (message sent), 0 when free, the price
     *     in meridians otherwise
     */
    public static double quoteOrDeny(ServerPlayer player, Track track) {
        if (track == null || !active()) {
            return 0.0D;
        }
        CultivationData data = cultivation(player);
        double price = data == null ? 1.0D : priceMeridians(data, track);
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
     * @return true when nothing is owed or the price was paid
     */
    public static boolean tryCharge(ServerPlayer player, Track track) {
        double price = quoteOrDeny(player, track);
        if (price < 0.0D) {
            return false;
        }
        return spend(player, track, price) >= price;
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
