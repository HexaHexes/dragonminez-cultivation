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
import org.bitwisemadness.dragonminezoverhaul.config.OverhaulConfig;
import org.bitwisemadness.dragonminezoverhaul.growth.AttributeWrites;
import org.bitwisemadness.dragonminezoverhaul.util.NoCapCurve;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The focus system's aspect vocabulary (cultivation#1's focus lists,
 * M2's aspect writers): every aspect id the picker offers maps to the
 * attribute that drives it in DMZ today, and every write runs through
 * overhaul's no-cap curve and write discipline (runtime API, one-way
 * layering).
 *
 * <p>The regen aspects have no attribute of their own yet - the stat
 * rework will give them handles - so they ride the stat their formula
 * reads: vitality drives the hp5 and the resistance the sp5 stamina
 * line, energy the ki ep5. DMZ's main stats (vitality, resistance,
 * energy, ki power) are read from their base value only, so those
 * writes accumulate onto the base; every other aspect composes as an
 * additive modifier. An unknown or unregistered id logs once and pays
 * nothing (decision 9's log-and-skip).</p>
 */
public final class AspectCatalog {

    /** One aspect: its id, the attribute it grows, and how to write it. */
    public record Aspect(String id, String attributeId, boolean mainStat) {
    }

    /** The modifier source label (stable - it keys the modifier UUID). */
    public static final String SOURCE = "dragonminez_cultivation_focus";

    /** Every aspect id, in picker order (config keys follow this list). */
    public static final List<String> IDS = List.of(
            "hp", "hp_regen", "stamina", "stamina_regen", "damage",
            "defense", "speed", "ki", "ki_regen", "ki_damage",
            "ki_density", "ki_purity");

    private static final Map<String, Aspect> ASPECTS = Map.ofEntries(
            Map.entry("hp",
                    new Aspect("hp", "minecraft:generic.max_health", false)),
            Map.entry("hp_regen",
                    new Aspect("hp_regen", "dragonminez:vitality", true)),
            Map.entry("stamina",
                    new Aspect("stamina", "dragonminez:max_stamina", false)),
            Map.entry("stamina_regen", new Aspect("stamina_regen",
                    "dragonminez:resistance", true)),
            Map.entry("damage", new Aspect("damage",
                    "minecraft:generic.attack_damage", false)),
            Map.entry("defense",
                    new Aspect("defense", "dragonminez:defense", false)),
            Map.entry("speed", new Aspect("speed",
                    "minecraft:generic.movement_speed", false)),
            Map.entry("ki",
                    new Aspect("ki", "dragonminez:max_energy", false)),
            Map.entry("ki_regen",
                    new Aspect("ki_regen", "dragonminez:energy", true)),
            Map.entry("ki_damage",
                    new Aspect("ki_damage", "dragonminez:ki_power", true)),
            Map.entry("ki_density", new Aspect("ki_density",
                    "dragonminez_overhaul:ki_density", false)),
            Map.entry("ki_purity", new Aspect("ki_purity",
                    "dragonminez_overhaul:ki_purity", false)));

    private static final Map<Track, List<String>> TRACK_ASPECTS = Map.of(
            Track.PHYSICAL, List.of("hp", "hp_regen", "stamina",
                    "stamina_regen", "damage", "defense", "speed"),
            Track.ENERGY, List.of("ki", "ki_regen", "ki_damage",
                    "ki_density", "ki_purity"),
            Track.SPIRITUAL, List.of());

    private static final Map<Track, List<String>> TRACK_GROUPS = Map.of(
            Track.PHYSICAL, List.of("vitality", "stamina"),
            Track.ENERGY, List.of("ki"),
            Track.SPIRITUAL, List.of());

    private static final Map<String, List<String>> GROUPS = Map.of(
            "vitality", List.of("hp", "hp_regen"),
            "stamina", List.of("stamina", "stamina_regen"),
            "ki", List.of("ki", "ki_regen"));

    /** Attribute ids already reported missing (log once). */
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    private AspectCatalog() {
    }

    /**
     * @param id the aspect id ({@code hp} ... {@code ki_purity})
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
     * @param track the cultivation track
     * @return that track's group ids, in picker order
     */
    public static List<String> groupIds(Track track) {
        return TRACK_GROUPS.getOrDefault(track, List.of());
    }

    /**
     * @param groupId the group id ({@code vitality}, {@code stamina},
     *     {@code ki})
     * @return the group's member aspect ids (empty when unknown)
     */
    public static List<String> group(String groupId) {
        return groupId == null ? null : GROUPS.getOrDefault(groupId, List.of());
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
        if (aspect == null || player == null || amount <= 0.0D) {
            return false;
        }
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation(aspect.attributeId()));
        if (attribute == null) {
            reportOnce(aspect.attributeId());
            return false;
        }
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            reportOnce(aspect.attributeId());
            return false;
        }
        double current = aspect.mainStat()
                ? instance.getBaseValue() : instance.getValue();
        double delta = NoCapCurve.apply(amount, current,
                OverhaulConfig.breakthroughCurveExponent(),
                OverhaulConfig.breakthroughCurveKnee());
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
     * @param attributeId the missing attribute (log once per id)
     */
    private static void reportOnce(String attributeId) {
        if (REPORTED.add(attributeId)) {
            DragonMineZCultivation.LOGGER.warn(
                    "Focus aspect attribute {} is not registered - the"
                            + " payout is skipped until a datapack or a"
                            + " later mod provides it.", attributeId);
        }
    }
}
//?}
