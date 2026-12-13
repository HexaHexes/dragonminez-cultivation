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
}
//?}
