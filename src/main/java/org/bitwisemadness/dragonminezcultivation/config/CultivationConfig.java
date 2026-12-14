//? if forge {
package org.bitwisemadness.dragonminezcultivation.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

/**
 * Server configuration for DragonMine Z: Cultivation.
 *
 * <p>Forge-only while M1 targets the pack's loader node (the config-spec
 * class differs per loader). Registered from the mod constructor; reads
 * before the config loads fall back to defaults, so early calls behave
 * like the plan intends even before the server finishes booting.</p>
 */
public final class CultivationConfig {

    /** Server config file name ({@code config/dragonminez_cultivation-server.toml}). */
    public static final String FILE_NAME = "dragonminez_cultivation-server.toml";

    /** The server spec; registered via {@link #register()}. */
    public static final ForgeConfigSpec SPEC;

    private static final ForgeConfigSpec.BooleanValue ENABLED;
    private static final ForgeConfigSpec.DoubleValue PROGRESS_RATE_MULTIPLIER;
    private static final ForgeConfigSpec.DoubleValue CURVE_EXPONENT;
    private static final ForgeConfigSpec.DoubleValue CURVE_KNEE;
    private static final ForgeConfigSpec.DoubleValue SKILL_XP_PER_LEVEL;
    private static final ForgeConfigSpec.IntValue SKILL_USAGE_INTERVAL;
    private static final ForgeConfigSpec.DoubleValue SKILL_XP_PER_USE;
    private static final ForgeConfigSpec.DoubleValue MEDITATION_BASE_YIELD;
    private static final ForgeConfigSpec.DoubleValue MEDITATION_TOP_FACTOR;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.comment("Master switch: false makes every cultivation system").push("general");
        ENABLED = builder
                .comment("no-op (stock DragonMineZ behaviour) - the rollback knob.")
                .define("enabled", true);
        builder.pop();

        builder.comment("Realm progression").push("realm");
        PROGRESS_RATE_MULTIPLIER = builder
                .comment("Multiplier on realm progress gains (meditation, trickle).")
                .defineInRange("progressRateMultiplier", 1.0D, 0.0D, 100.0D);
        builder.pop();

        builder.comment("Growth formula foundation: the diminishing / no-cap",
                "curve shape (the tunability rule's shared curve knobs; first",
                "consumed by meditation aspect yields in M2).").push("growth");
        CURVE_EXPONENT = builder
                .comment("Exponent of the diminishing-return curve.")
                .defineInRange("curveExponent", 1.5D, 1.0D, 10.0D);
        CURVE_KNEE = builder
                .comment("The value where the curve starts biting (DMZ curveKnee pattern).")
                .defineInRange("curveKnee", 100.0D, 1.0D, 1000000.0D);
        builder.pop();

        builder.comment("Skill usage ladder (decision 7: usage drives progress,",
                "cultivation sets rate and ceiling - the rate/ceiling curves",
                "themselves live in the progression skills.json datapack).").push("skills");
        SKILL_XP_PER_LEVEL = builder
                .comment("Usage XP needed per skill level; surplus banks at the",
                        "ceiling (Option A) and pops levels when cultivation grows.")
                .defineInRange("xpPerLevel", 100.0D, 1.0D, 1000000.0D);
        SKILL_USAGE_INTERVAL = builder
                .comment("Ticks between generic usage pings for each active skill",
                        "(0 disables the generic meter; curated per-skill events",
                        "still grant).")
                .defineInRange("usageIntervalTicks", 20, 0, 12000);
        SKILL_XP_PER_USE = builder
                .comment("Base XP per usage ping before the cultivation rate scales it.")
                .defineInRange("xpPerUse", 1.0D, 0.0D, 1000.0D);
        builder.pop();

        builder.comment("Meditation payout (M2a): Sparking's TP and form-mastery",
                "payouts are redirected into focus-directed cultivation progress;",
                "yield = base x stage factor x place factor x group bonus.",
                "With general.enabled=false the redirect stands down and Sparking",
                "pays its stock rewards again (the supported rollback).").push("meditation");
        MEDITATION_BASE_YIELD = builder
                .comment("Realm progress per 5-second cycle at the Calm stage.")
                .defineInRange("baseYield", 0.05D, 0.0D, 1000.0D);
        MEDITATION_TOP_FACTOR = builder
                .comment("Yield multiplier at the Transcendent stage; the stage",
                        "factor climbs linearly from 1.0 at Calm (Sparking's",
                        "factor() shape, our number).")
                .defineInRange("topFactor", 2.0D, 1.0D, 100.0D);
        builder.pop();

        SPEC = builder.build();
    }

    private CultivationConfig() {
    }

    /** Registers the server config; called from the mod constructor. */
    public static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, SPEC, FILE_NAME);
    }

    /**
     * @return whether cultivation systems run at all
     */
    public static boolean enabled() {
        return !SPEC.isLoaded() || ENABLED.get();
    }

    /**
     * @return the realm progress rate multiplier
     */
    public static double progressRateMultiplier() {
        if (!SPEC.isLoaded()) {
            return 1.0D;
        }
        return PROGRESS_RATE_MULTIPLIER.get();
    }

    /**
     * @return the diminishing-curve exponent
     */
    public static double curveExponent() {
        if (!SPEC.isLoaded()) {
            return 1.5D;
        }
        return CURVE_EXPONENT.get();
    }

    /**
     * @return the curve knee value
     */
    public static double curveKnee() {
        if (!SPEC.isLoaded()) {
            return 100.0D;
        }
        return CURVE_KNEE.get();
    }

    /**
     * @return the usage XP needed to gain one skill level
     */
    public static double skillXpPerLevel() {
        if (!SPEC.isLoaded()) {
            return 100.0D;
        }
        return SKILL_XP_PER_LEVEL.get();
    }

    /**
     * @return ticks between generic usage pings (0 = generic meter off)
     */
    public static int skillUsageIntervalTicks() {
        if (!SPEC.isLoaded()) {
            return 20;
        }
        return SKILL_USAGE_INTERVAL.get();
    }

    /**
     * @return base XP per usage ping before the cultivation rate
     */
    /**
     * @return base XP per usage ping before the cultivation rate
     */
    public static double skillXpPerUse() {
        if (!SPEC.isLoaded()) {
            return 1.0D;
        }
        return SKILL_XP_PER_USE.get();
    }

    /**
     * @return base meditation progress per cycle at the Calm stage
     */
    public static double meditationBaseYield() {
        if (!SPEC.isLoaded()) {
            return 0.05D;
        }
        return MEDITATION_BASE_YIELD.get();
    }

    /**
     * @return the Transcendent-stage meditation yield multiplier
     */
    public static double meditationTopFactor() {
        if (!SPEC.isLoaded()) {
            return 2.0D;
        }
        return MEDITATION_TOP_FACTOR.get();
    }
}
//?}
