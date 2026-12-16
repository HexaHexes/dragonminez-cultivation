//? if forge {
package org.bitwisemadness.dragonminezcultivation.growth;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.util.NoCapCurve;

/**
 * Breakthrough gains: what a realm ladder advance writes onto the
 * holder's attributes (ours since the focus re-home - written for
 * overhaul#1 WP3 and moved here with the other shared primitives).
 * Each track's configured amounts pass through {@link NoCapCurve} -
 * the higher the attribute already is, the smaller the step, never a
 * cap - and land through {@link AttributeWrites}'s additive-modifier
 * discipline (DMZ owns the health base; we compose).
 *
 * <p>The track ids are the contract with cultivation's realm ladders
 * ({@code physical} / {@code energy} / {@code spiritual}); an unknown
 * id logs once and skips (decision 9's log-and-skip). Every amount is
 * a config knob in {@code [breakthrough.*]} and the curve shape is
 * {@code [growth.*]}; DMZ's ki attributes are looked up by id so a DMZ
 * without them degrades to a logged skip instead of a crash. Ordinary
 * attributes land as additive modifiers; DMZ's main stats
 * ({@code ki_power}) accumulate onto their base instead, because that
 * is the only value DMZ reads - see {@link AttributeWrites}.</p>
 */
public final class BreakthroughGains {

    /**
     * The modifier source label (stable - it keys the modifier UUID).
     * Deliberately still the legacy overhaul label: saves carry the
     * accumulated breakthrough modifiers under it, and a new label
     * would orphan those into a second, stacking modifier.
     */
    public static final String SOURCE = "dragonminez_overhaul_breakthrough";

    private static final ResourceLocation MAX_ENERGY =
            new ResourceLocation("dragonminez", "max_energy");
    private static final ResourceLocation KI_POWER =
            new ResourceLocation("dragonminez", "ki_power");

    /** Tracks and attributes already reported missing (log once). */
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    private BreakthroughGains() {
    }

    /**
     * Applies this breakthrough's configured gains for one ladder track.
     *
     * @param entity the breakthrough's holder
     * @param trackId {@code physical} / {@code energy} / {@code spiritual}
     */
    public static void apply(LivingEntity entity, String trackId) {
        if (entity == null) {
            return;
        }
        double exponent = CultivationConfig.curveExponent();
        double knee = CultivationConfig.curveKnee();
        String track = trackId == null ? "" : trackId;
        switch (track) {
            case "physical" -> {
                write(entity, Attributes.MAX_HEALTH,
                        CultivationConfig.breakthroughHealth(),
                        exponent, knee);
                write(entity, Attributes.ARMOR,
                        CultivationConfig.breakthroughArmor(),
                        exponent, knee);
                write(entity, Attributes.MOVEMENT_SPEED,
                        CultivationConfig.breakthroughSpeed(),
                        exponent, knee);
                write(entity, Attributes.ATTACK_DAMAGE,
                        CultivationConfig.breakthroughDamage(),
                        exponent, knee);
            }
            case "energy" -> {
                write(entity, lookup(MAX_ENERGY),
                        CultivationConfig.breakthroughKi(),
                        exponent, knee);
                // PWR is a DMZ main stat read from its base value only,
                // so this one accumulates onto the base - a modifier
                // gain would never reach damage, BP or the stats screen.
                writeBase(entity, lookup(KI_POWER),
                        CultivationConfig.breakthroughKiPower(),
                        exponent, knee);
            }
            case "spiritual" -> {
                // No attribute: spiritual gains ARE the ladder rungs
                // (owner ruling) - cultivation advances the realm and
                // M4's effects read realm and grade, never a live value.
            }
            default -> reportOnce("track:" + track,
                    "Unknown breakthrough track '{}' - gains skipped"
                            + " (physical/energy/spiritual are the contract).", track);
        }
    }

    /**
     * Curves one configured amount by the attribute's current value and
     * writes it through the additive-modifier discipline.
     */
    private static void write(LivingEntity entity, Attribute attribute,
                              double base, double exponent, double knee) {
        if (attribute == null || base <= 0.0D) {
            return;
        }
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) {
            reportOnce("missing:" + attribute,
                    "Attribute {} is missing on this entity - breakthrough"
                            + " gain skipped.", attribute);
            return;
        }
        double delta = NoCapCurve.apply(base, instance.getValue(), exponent, knee);
        if (delta > 0.0D) {
            AttributeWrites.addGain(instance, SOURCE, delta);
        }
    }

    /**
     * The main-stat path: curves the amount against the attribute's
     * <b>base value</b> and accumulates it there. DMZ reads its main
     * stats ({@code ki_power} above all - ki damage, battle power and
     * the stats screen all round the base) through base-only helpers,
     * so a modifier gain would exist but never show.
     */
    private static void writeBase(LivingEntity entity, Attribute attribute,
                                  double base, double exponent, double knee) {
        if (attribute == null || base <= 0.0D) {
            return;
        }
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) {
            reportOnce("missing:" + attribute,
                    "Attribute {} is missing on this entity - breakthrough"
                            + " gain skipped.", attribute);
            return;
        }
        double delta = NoCapCurve.apply(base, instance.getBaseValue(),
                exponent, knee);
        if (delta > 0.0D) {
            AttributeWrites.addGainToBase(instance, delta);
        }
    }

    private static Attribute lookup(ResourceLocation id) {
        return ForgeRegistries.ATTRIBUTES.getValue(id);
    }

    private static void reportOnce(String key, String message, Object... args) {
        if (REPORTED.add(key)) {
            DragonMineZCultivation.LOGGER.info(message, args);
        }
    }
}
//?}
