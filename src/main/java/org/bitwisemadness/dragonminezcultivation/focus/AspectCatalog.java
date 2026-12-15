//? if forge {
package org.bitwisemadness.dragonminezcultivation.focus;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.growth.AttributeWrites;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.util.NoCapCurve;

/**
 * The focus system's aspect vocabulary (owner ruling: the focus
 * re-homes to DMZ's six main stats plus the unified ki sub-stat):
 * every aspect id the picker offers maps to the attribute that drives
 * it in DMZ today, and every write runs through our no-cap curve and
 * write discipline (one-way layering).
 *
 * <p>Physical aspects are STR, SKP, RES and VIT; energy aspects are
 * PWR, ENE and KI EFFICIENCY - the additive discount layer the ki
 * density/purity pair used to split across (density and purity aspects
 * cease to exist). DMZ's main stats are read from their base value
 * only, so those writes accumulate onto the base; ki efficiency
 * composes as an additive modifier instead. An unknown or
 * unregistered id logs once and pays nothing (decision 9's
 * log-and-skip).</p>
 */
public final class AspectCatalog {

    /** One aspect: its id, the attribute it grows, and how to write it. */
    public record Aspect(String id, String attributeId, boolean mainStat) {
    }

    /** The modifier source label (stable - it keys the modifier UUID). */
    public static final String SOURCE = "dragonminez_cultivation_focus";

    /** Every aspect id, in picker order (config keys follow this list). */
    public static final List<String> IDS = List.of(
            "str", "skp", "res", "vit", "pwr", "ene", "ki_efficiency");

    private static final Map<String, Aspect> ASPECTS = Map.ofEntries(
            Map.entry("str",
                    new Aspect("str", "dragonminez:strength", true)),
            Map.entry("skp",
                    new Aspect("skp", "dragonminez:strike_power", true)),
            Map.entry("res",
                    new Aspect("res", "dragonminez:resistance", true)),
            Map.entry("vit",
                    new Aspect("vit", "dragonminez:vitality", true)),
            Map.entry("pwr",
                    new Aspect("pwr", "dragonminez:ki_power", true)),
            Map.entry("ene",
                    new Aspect("ene", "dragonminez:energy", true)),
            Map.entry("ki_efficiency", new Aspect("ki_efficiency",
                    "dragonminez_cultivation:ki_efficiency", false)));

    private static final Map<Track, List<String>> TRACK_ASPECTS = Map.of(
            Track.PHYSICAL, List.of("str", "skp", "res", "vit"),
            Track.ENERGY, List.of("pwr", "ene", "ki_efficiency"),
            Track.SPIRITUAL, List.of());

    /** Aspect ids and attributes already reported (log once). */
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    private AspectCatalog() {
    }

    /**
     * @param id the aspect id ({@code str} ... {@code ki_efficiency})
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
     * Grows one aspect by the composed amount through the no-cap curve:
     * the higher the stat already is, the smaller the step, never a cap.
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
        double current = aspect.mainStat()
                ? instance.getBaseValue() : instance.getValue();
        double delta = NoCapCurve.apply(amount, current,
                CultivationConfig.curveExponent(),
                CultivationConfig.curveKnee());
        if (delta <= 0.0D) {
            return false;
        }
        if (aspect.mainStat()) {
            AttributeWrites.addGainToBase(instance, delta);
        } else {
            AttributeWrites.addGain(instance, SOURCE, delta);
        }
        // The menu's per-path stat line reads this: only the delta
        // that actually landed counts as this path's contribution.
        player.getCapability(CultivationData.INSTANCE).ifPresent(
                data -> data.addFocusGain(aspect.id(), delta));
        return true;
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
