//? if forge {
package org.bitwisemadness.dragonminezcultivation.focus;

import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.ProgressionSyncS2C;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.BonusStats;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.growth.AttributeWrites;
import org.bitwisemadness.dragonminezcultivation.growth.StatGrowthTrickle;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.util.BonusValueFormat;
import org.bitwisemadness.dragonminezcultivation.util.NoCapCurve;

/**
 * The focus system's aspect vocabulary (owner ruling: the focus
 * re-homes to DMZ's six main stats plus the two purity sub-stats):
 * every aspect id the picker offers maps to the attribute whose
 * current value drives its no-cap curve, and every payout lands as a
 * DMZ bonus stat - except the purities, which keep their modifier.
 *
 * <p>Physical aspects are STR, SKP, RES, VIT and BLOOD PURITY; energy
 * aspects are PWR, ENE and KI PURITY (the additive discount layer the
 * ki density/purity pair used to split across - density and purity
 * aspects cease to exist). The six main-stat aspects stop writing
 * attribute bases (owner ruling: realm/grade multipliers replace the
 * flat feeding): each landed pay upserts one entry through DMZ's
 * universal {@code addBonusSplit} writer - it routes RES to DEF+STM
 * and passes every other stat through - named {@link #BONUS_NAME}
 * for every stat (owner ruling: the entry shows inside its own
 * stat's tooltip, so the name carries no stat) and valued at the
 * aspect's accumulated ledger total, so a re-pay and a reconcile
 * land on the same number. The purities' write stays an attribute
 * modifier: they are cost divisors, not stat feeding. An unknown or
 * unregistered id logs once and pays nothing (decision 9's
 * log-and-skip).</p>
 */
public final class AspectCatalog {

    /** One aspect: its id, and the attribute its curve reads. */
    public record Aspect(String id, String attributeId) {
    }

    /** The modifier source label (stable - it keys the modifier UUID). */
    public static final String SOURCE = "dragonminez_cultivation_focus";

    /** The ki Purity aspect id (the paused rename, folded in here). */
    public static final String KI_PURITY = "ki_purity";

    /** The blood Purity aspect id (the 8th-stat ruling). */
    public static final String BLOOD_PURITY = "blood_purity";

    /** Every aspect id, in picker order (config keys follow this list). */
    public static final List<String> IDS = List.of(
            "str", "skp", "res", "vit", "pwr", "ene", KI_PURITY,
            BLOOD_PURITY);

    private static final Map<String, Aspect> ASPECTS = Map.ofEntries(
            Map.entry("str",
                    new Aspect("str", "dragonminez:strength")),
            Map.entry("skp",
                    new Aspect("skp", "dragonminez:strike_power")),
            Map.entry("res",
                    new Aspect("res", "dragonminez:resistance")),
            Map.entry("vit",
                    new Aspect("vit", "dragonminez:vitality")),
            Map.entry("pwr",
                    new Aspect("pwr", "dragonminez:ki_power")),
            Map.entry("ene",
                    new Aspect("ene", "dragonminez:energy")),
            Map.entry(KI_PURITY, new Aspect(KI_PURITY,
                    "dragonminez_cultivation:ki_purity")),
            Map.entry(BLOOD_PURITY, new Aspect(BLOOD_PURITY,
                    "dragonminez_cultivation:blood_purity")));

    private static final Map<Track, List<String>> TRACK_ASPECTS = Map.of(
            Track.PHYSICAL, List.of("str", "skp", "res", "vit",
                    BLOOD_PURITY),
            Track.ENERGY, List.of("pwr", "ene", KI_PURITY),
            Track.SPIRITUAL, List.of());

    /** Aspect ids and attributes already reported (log once). */
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    private AspectCatalog() {
    }

    /**
     * @param id the aspect id ({@code str} ... {@code blood_purity})
     * @return the aspect, or null for an unknown id
     */
    public static Aspect get(String id) {
        return id == null ? null : ASPECTS.get(id);
    }

    /**
     * @param track the cultivation track
     * @return that track's aspect ids, in picker order
     */
    public static List<String> aspectIds(Track track) {
        return TRACK_ASPECTS.getOrDefault(track, List.of());
    }

    /**
     * Groups are gone (owner ruling: single aspects only) - the
     * catalog answers every id with an empty list, so a stale
     * {@code group:} save pays nothing and FocusWriters logs its
     * unknown-group warning once.
     *
     * @param groupId the group id from a stored focus
     * @return an empty list, always
     */
    public static List<String> group(String groupId) {
        return List.of();
    }

    /**
     * The BonusStats entry name for every cultivation payout (owner
     * ruling: the entry renders inside its own stat's tooltip, so
     * the name needs no stat suffix - {@code Cultivation: +0.340}
     * reads right wherever it lands). Each stat keeps its own
     * bucket, so the shared name never collides across stats, and
     * the RES split writes the same name into DEF and STM (shown
     * once by the row's name dedupe).
     */
    public static final String BONUS_NAME = "Cultivation";

    /**
     * The gain line's exact text (canon A95): byte-for-byte the
     * shape {@code StatsTexts.stat}'s bonus loop composes for the six
     * main stats - its concat recipe is {@code "  <name>:
     * <op><value>"} (javap {@code -v}, bootstrap #10), the name is
     * {@link #BONUS_NAME} run through DMZ's
     * {@code BonusNameFormatter.display} (which answers a constant
     * with no underscore unchanged), the op is our {@code "+"} (the
     * loop only rewrites {@code "*"} to {@code x}), and the figure is
     * the stock FLAT branch ({@code String.format(Locale.US, "%.0f",
     * v)} at offset 811, redirected by our
     * {@code StatsTextsDecimalsMixin} into
     * {@link BonusValueFormat#flat}): whole numbers keep the stock
     * {@code +2}, fractions state the synced display precision
     * ({@code +0.345} at the default of three, {@code +0.25} when a
     * server retunes the knob to two).
     *
     * <p>Lives here rather than on the client row helper because the
     * purity rows hand-build their extras and the headless suite
     * must grade this text: this class carries no client type, so a
     * dedicated server can load it ({@code PurityRows} cannot - its
     * methods reach {@code Minecraft}).
     * </p>
     *
     * @param total the ledger total this line states
     * @return the line's text ({@code "  Cultivation: +0.345"})
     */
    public static String gainLineText(double total) {
        return "  " + BONUS_NAME + ": +" + BonusValueFormat.flat(
                Locale.US, total);
    }

    /**
     * Upserts one main-stat aspect's bonus entry through DMZ's
     * universal writer (owner ruling: all six go through
     * {@code addBonusSplit} - RES splits into DEF+STM, every other
     * stat passes through; the writer upserts by name, so re-paying
     * replaces instead of stacking). Values are ledger totals, which
     * is what a reconcile re-adds.
     *
     * @param bonuses the holder's bonus stats
     * @param aspectId the aspect id
     * @param total the accumulated gain this entry must read
     */
    public static void payBonus(BonusStats bonuses, String aspectId,
                                double total) {
        if (bonuses == null || aspectId == null || total <= 0.0D) {
            return;
        }
        switch (aspectId) {
            case "str", "skp", "res", "vit", "pwr", "ene" ->
                bonuses.addBonusSplit(aspectId.toUpperCase(Locale.ROOT),
                        BONUS_NAME, "+", total, true);
            default -> {
                // The purities pay their modifier, never a bonus entry.
            }
        }
    }

    /**
     * Grows one aspect by the composed amount through the no-cap curve:
     * the higher the stat already is, the smaller the step, never a cap.
     * The attribute stays the stat's storage - the curve reads its
     * current value, the bonus writes land beside it (owner ruling:
     * realm/grade multipliers replace the flat base feeding).
     *
     * @param player the aspect's holder
     * @param aspectId the aspect id
     * @param amount the composed yield this payout pays
     * @return true when the amount actually landed
     */
    public static boolean pay(Player player, String aspectId, double amount) {
        Aspect aspect = get(aspectId);
        if (aspect == null) {
            reportOnce("aspect:" + aspectId,
                    "Unknown focus aspect '{}' - the payout is skipped"
                            + " (repick the focus).", aspectId);
            return false;
        }
        if (player == null || amount <= 0.0D) {
            return false;
        }
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation(aspect.attributeId()));
        if (attribute == null) {
            reportOnce(aspect.attributeId(),
                    "Focus aspect attribute {} is not registered - the"
                            + " payout is skipped until a datapack or a"
                            + " later mod provides it.", aspect.attributeId());
            return false;
        }
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            reportOnce(aspect.attributeId(),
                    "Focus aspect attribute {} is missing on this player"
                            + " - the payout is skipped.",
                    aspect.attributeId());
            return false;
        }
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve().orElse(null);
        if (data == null || stats == null) {
            return false;
        }
        double delta = NoCapCurve.apply(amount, instance.getValue(),
                CultivationConfig.curveExponent(),
                CultivationConfig.curveKnee());
        if (delta <= 0.0D) {
            return false;
        }
        if (KI_PURITY.equals(aspect.id())
                || BLOOD_PURITY.equals(aspect.id())) {
            // The purities pay their modifier, never a bonus entry.
            AttributeWrites.addGain(instance, SOURCE, delta);
        } else {
            payBonus(stats.getBonusStats(), aspect.id(),
                    data.focusGain(aspect.id()) + delta);
        }
        // The menu's per-path stat line reads this: only the delta
        // that actually landed counts as this path's contribution.
        data.addFocusGain(aspect.id(), delta);
        // Canon A88: this growth also trickles into its path's realm.
        StatGrowthTrickle.onStatGrowth(player, aspect.id(),
                StatGrowthTrickle.growthPoints(aspect.id(), delta));
        syncBonuses(player);
        return true;
    }

    /**
     * Pushes the changed bonuses to the holder's client - DMZ's own
     * pattern after every BonusStats write (BonusCommand L113-116).
     * Mock players carry no connection and are skipped.
     *
     * @param player the bonus holder
     */
    static void syncBonuses(Player player) {
        if (player instanceof ServerPlayer server
                && server.connection != null) {
            NetworkHandler.sendToTrackingEntityAndSelf(
                    new ProgressionSyncS2C(server), server);
        }
    }

    /**
     * @param key the once-per-reason key
     * @param message the log line
     * @param args the message arguments
     */
    private static void reportOnce(String key, String message, Object... args) {
        if (REPORTED.add(key)) {
            DragonMineZCultivation.LOGGER.warn(message, args);
        }
    }
}
//?}
