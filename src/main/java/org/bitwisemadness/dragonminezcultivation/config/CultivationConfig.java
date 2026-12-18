//? if forge {
package org.bitwisemadness.dragonminezcultivation.config;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import org.bitwisemadness.dragonminezcultivation.LoaderAccess;
import org.bitwisemadness.dragonminezcultivation.focus.AspectCatalog;
import org.bitwisemadness.dragonminezcultivation.item.PouchCategory;
import org.bitwisemadness.dragonminezcultivation.storage.SbpGate;
import org.bitwisemadness.dragonminezcultivation.util.DisplayPrecision;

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

    /**
     * The shipped scale on the derived TP-to-AP function (canon A31.2):
     * 1.0 = pure derived behaviour - a reward's TP half converts to the
     * stat points that TP would buy on DMZ's rising cost curve, so an
     * attribute reward of N pays N AP at every magnitude. The owner can
     * still nudge the whole conversion with this one knob (0 turns the
     * TP half off; the TP itself is never paid either way).
     */
    public static final double DEFAULT_AP_CONVERSION_SCALE = 1.0D;

    /**
     * The shipped per-class core drop chances, mortal first through
     * divine last: commons drop rarely, divines always (issue #2).
     */
    public static final List<Double> DEFAULT_CORE_DROP_CHANCES =
            List.of(0.15D, 0.35D, 0.55D, 0.8D, 1.0D);

    /** The server spec; registered via {@link #register()}. */
    public static final ForgeConfigSpec SPEC;

    private static final ForgeConfigSpec.BooleanValue ENABLED;
    private static final ForgeConfigSpec.IntValue DISPLAY_PRECISION;
    private static final ForgeConfigSpec.DoubleValue BASE_COST_SCALE;
    private static final ForgeConfigSpec.DoubleValue KI_COST_MULTIPLIER;
    private static final ForgeConfigSpec.DoubleValue STAMINA_COST_MULTIPLIER;
    private static final ForgeConfigSpec.DoubleValue HEALTH_COST_MULTIPLIER;
    private static final ForgeConfigSpec.IntValue PURITY_STAT_ANCHOR;
    private static final ForgeConfigSpec.DoubleValue PURITY_BREAKTHROUGH_GAIN;
    private static final ForgeConfigSpec.DoubleValue PURITY_DISCOUNT_SCALE;
    private static final ForgeConfigSpec.DoubleValue PROGRESS_RATE_MULTIPLIER;
    private static final ForgeConfigSpec.DoubleValue REALM_MULTIPLIER_PER_GRADE;
    private static final ForgeConfigSpec.DoubleValue REALM_SPIRITUAL_SCALE;
    private static final ForgeConfigSpec.DoubleValue XP_BASE_XP;
    private static final ForgeConfigSpec.DoubleValue XP_REALM_MULTIPLIER;
    private static final ForgeConfigSpec.DoubleValue XP_GRADE_STEP;
    private static final ForgeConfigSpec.DoubleValue XP_DIVINE_JUMP;
    private static final ForgeConfigSpec.IntValue TECHNIQUE_MERIDIAN_TP_RATIO;
    private static final ForgeConfigSpec.DoubleValue CURVE_EXPONENT;
    private static final ForgeConfigSpec.DoubleValue CURVE_KNEE;
    private static final ForgeConfigSpec.DoubleValue STAT_TRICKLE_RATIO;
    private static final ForgeConfigSpec.DoubleValue SKILL_XP_PER_LEVEL;
    private static final ForgeConfigSpec.IntValue SKILL_USAGE_INTERVAL;
    private static final ForgeConfigSpec.DoubleValue SKILL_XP_PER_USE;
    private static final ForgeConfigSpec.DoubleValue MEDITATION_BASE_YIELD;
    private static final ForgeConfigSpec.DoubleValue MEDITATION_TOP_FACTOR;
    private static final ForgeConfigSpec.BooleanValue MEDITATION_NO_TIME_LIMITS;
    private static final ForgeConfigSpec.BooleanValue
            MEDITATION_ALLOW_TRAINING_ZONES;
    private static final ForgeConfigSpec.BooleanValue FENGSHUI_ENABLED;
    private static final ForgeConfigSpec.IntValue FENGSHUI_RADIUS;
    private static final ForgeConfigSpec.IntValue
            FENGSHUI_RESCAN_INTERVAL_TICKS;
    private static final ForgeConfigSpec.DoubleValue FENGSHUI_MIN_SCORE;
    private static final ForgeConfigSpec.DoubleValue FENGSHUI_MAX_SCORE;
    private static final ForgeConfigSpec.DoubleValue FENGSHUI_SCORE_MULTIPLIER;
    private static final ForgeConfigSpec.BooleanValue LEY_ENABLED;
    private static final ForgeConfigSpec.DoubleValue LEY_PURITY_SCALE;
    private static final ForgeConfigSpec.DoubleValue LEY_DRAW_AMOUNT;
    private static final ForgeConfigSpec.DoubleValue LEY_CONVERSION;
    private static final ForgeConfigSpec.DoubleValue LEY_REGEN_DRAW_PER_SECOND;
    private static final ForgeConfigSpec.IntValue LEY_RESCAN_TICKS;
    private static final ForgeConfigSpec.IntValue
            KISENSE_LEY_VISUALIZATION_LEVEL;
    private static final ForgeConfigSpec.IntValue KISENSE_LEY_RENDER_DISTANCE;
    private static final ForgeConfigSpec.BooleanValue PRESENCE_ENABLED;
    private static final ForgeConfigSpec.DoubleValue PRESENCE_PULL_RATE;
    private static final ForgeConfigSpec.IntValue PRESENCE_RADIUS;
    private static final ForgeConfigSpec.IntValue PRESENCE_CADENCE_TICKS;
    private static final ForgeConfigSpec.DoubleValue PRESENCE_PLAYER_WEIGHT;
    private static final ForgeConfigSpec.DoubleValue PRESENCE_BEAST_WEIGHT;
    private static final ForgeConfigSpec.DoubleValue PRESENCE_HERB_WEIGHT;
    private static final ForgeConfigSpec.BooleanValue PRESENCE_BIDIRECTIONAL;
    private static final ForgeConfigSpec.DoubleValue LEY_SPAWN_HERB_ATTEMPTS;
    private static final ForgeConfigSpec.DoubleValue LEY_SPAWN_BEAST_CHANCE;
    private static final ForgeConfigSpec.DoubleValue
            LEY_SPAWN_QUANTITY_EXPONENT;
    private static final ForgeConfigSpec.DoubleValue LEY_SPAWN_PURITY_SCALE;
    private static final ForgeConfigSpec.BooleanValue LEY_SPAWN_STOCK_FALLBACK;
    private static final ForgeConfigSpec.BooleanValue HERB_GROWTH_ENABLED;
    private static final ForgeConfigSpec.DoubleValue
            HERB_GROWTH_INTERVAL_BASE;
    private static final ForgeConfigSpec.DoubleValue HERB_GROWTH_PER_REALM;
    private static final ForgeConfigSpec.DoubleValue HERB_GROWTH_PER_GRADE;
    private static final ForgeConfigSpec.BooleanValue HERB_ACCRUAL_ENABLED;
    private static final ForgeConfigSpec.IntValue
            HERB_ACCRUAL_INTERVAL_TICKS;
    private static final ForgeConfigSpec.DoubleValue HERB_ACCRUAL_BASE_RATE;
    private static final ForgeConfigSpec.DoubleValue
            HERB_ACCRUAL_QUANTITY_EXPONENT;
    private static final ForgeConfigSpec.DoubleValue
            HERB_ACCRUAL_PURITY_SCALE;
    private static final ForgeConfigSpec.DoubleValue SPIRIT_ORE_DROP_CHANCE;
    private static final ForgeConfigSpec.BooleanValue TRICKLE_ENABLED;
    private static final ForgeConfigSpec.DoubleValue TRICKLE_RATE_MULTIPLIER;
    private static final ForgeConfigSpec.DoubleValue FOCUS_RESEARCH_COST;
    private static final ForgeConfigSpec.DoubleValue FOCUS_FORM_YIELD;
    private static final Map<String, ForgeConfigSpec.DoubleValue>
            FOCUS_ASPECT_YIELDS = new HashMap<>();
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>>
            AURA_STAGE_PRIMARY;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>>
            AURA_STAGE_SECONDARY;
    private static final ForgeConfigSpec.DoubleValue AURA_INTENSITY_FLOOR;
    private static final ForgeConfigSpec.DoubleValue AURA_MAX_THICKNESS;
    private static final ForgeConfigSpec.DoubleValue AURA_MAX_FIRE;
    private static final ForgeConfigSpec.DoubleValue AURA_MAX_GLOW;
    private static final ForgeConfigSpec.DoubleValue AURA_FADE_SECONDS;
    private static final ForgeConfigSpec.DoubleValue AURA_OSCILLATE_SECONDS;
    private static final ForgeConfigSpec.ConfigValue<String>
            SPIRIT_VARIANTS_DEFAULT_SPECIES;
    private static final ForgeConfigSpec.IntValue HERB_HIGH_REALM_THRESHOLD;
    private static final ForgeConfigSpec.DoubleValue HERB_TEMP_BASE_SECONDS;
    private static final ForgeConfigSpec.DoubleValue HERB_TEMP_SECONDS_PER_REALM;
    private static final ForgeConfigSpec.DoubleValue HERB_TEMP_REALM_STEP;
    private static final ForgeConfigSpec.DoubleValue HERB_TEMP_AMPLIFIER_PER_GRADE;
    private static final ForgeConfigSpec.DoubleValue HERB_TEMP_AMPLIFIER_PER_REALM;
    private static final ForgeConfigSpec.IntValue HERB_TEMP_AMPLIFIER_CAP;
    private static final ForgeConfigSpec.DoubleValue HERB_PERMANENT_BASE_GAIN;
    private static final ForgeConfigSpec.DoubleValue HERB_PERMANENT_REALM_STEP;
    private static final ForgeConfigSpec.DoubleValue HERB_PERMANENT_DIMINISH_STEP;
    private static final ForgeConfigSpec.DoubleValue HERB_PERMANENT_TOTAL_CAP;
    private static final ForgeConfigSpec.BooleanValue BEAST_GROWTH_ENABLED;
    private static final ForgeConfigSpec.IntValue BEAST_AGE_INTERVAL;
    private static final ForgeConfigSpec.DoubleValue BEAST_GRADE_UP_TICKS;
    private static final ForgeConfigSpec.DoubleValue BEAST_GRADE_UP_SCALE;
    private static final ForgeConfigSpec.DoubleValue BEAST_STAT_PER_GROWTH;
    private static final ForgeConfigSpec.BooleanValue BEAST_PREDATOR_ENABLED;
    private static final ForgeConfigSpec.DoubleValue BEAST_PREDATOR_GAIN;
    private static final ForgeConfigSpec.DoubleValue BEAST_PREDATOR_FLOOR;
    private static final ForgeConfigSpec.DoubleValue BEAST_PREDATOR_MAX_RATIO;
    private static final ForgeConfigSpec.BooleanValue BEAST_CORE_DROPS;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Double>>
            BEAST_CORE_CHANCES;
    private static final ForgeConfigSpec.DoubleValue BEAST_CORE_RICHNESS_PER_DAY;
    private static final ForgeConfigSpec.DoubleValue
            BEAST_CORE_RICHNESS_PER_PROGRESS;
    private static final ForgeConfigSpec.DoubleValue BEAST_CORE_RICHNESS_CAP;
    private static final ForgeConfigSpec.BooleanValue PILLS_ENABLED;
    private static final ForgeConfigSpec.DoubleValue PILLS_BASE_DURATION_SECONDS;
    private static final ForgeConfigSpec.DoubleValue PILLS_DURATION_REALM_STEP;
    private static final ForgeConfigSpec.IntValue PILLS_REALM_CAP;
    private static final ForgeConfigSpec.DoubleValue PILLS_MAX_DURATION_SECONDS;
    private static final ForgeConfigSpec.DoubleValue PILLS_BASE_POTENCY;
    private static final ForgeConfigSpec.DoubleValue PILLS_POTENCY_GRADE_STEP;
    private static final ForgeConfigSpec.IntValue PILLS_GRADE_CAP;
    private static final ForgeConfigSpec.DoubleValue PILLS_MAX_POTENCY_MULTIPLIER;
    /**
     * A71: one shared ceiling for EVERY pouch category - the gem,
     * materials and pill pouches share it exactly. 576 = nine stacks,
     * the power-fantasy scale the ruling asks for; FLAGGED default and
     * range for the owner.
     */
    private static final int SHARED_POUCH_DEFAULT = 576;
    private static final ForgeConfigSpec.IntValue MAX_POUCH_CAPACITY;
    private static final ForgeConfigSpec.IntValue BACKPACK_MAX_STORAGE;
    private static final ForgeConfigSpec.IntValue BACKPACK_MAX_UPGRADE_SLOTS;
    private static final ForgeConfigSpec.DoubleValue AP_CONVERSION_SCALE;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>>
            WISH_SHENRON_REALM_RANGE;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>>
            WISH_PORUNGA_REALM_RANGE;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>>
            WISH_PORUNGA_DAIMA_REALM_RANGE;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.comment("Master switch: false makes every cultivation system").push("general");
        ENABLED = builder
                .comment("no-op (stock DragonMineZ behaviour) - the rollback knob.")
                .define("enabled", true);
        builder.pop();

        builder.comment("Display precision (issue #4 box 4): how many decimals",
                "a fractional figure shows in the screens we format - bonus",
                "entries, realm factors, the purity divisor line. Whole numbers",
                "keep their stock look at every setting, and the value reaches",
                "the client through Forge's server-config sync, so every player",
                "sees the server's setting.").push("display");
        DISPLAY_PRECISION = builder
                .comment("Decimals for fractional figures (3 = the shipped",
                        "3-decimal ruling; 0 prints whole numbers, 4 adds a",
                        "digit past it). Range 0-4.")
                .defineInRange("precisionDecimals", DisplayPrecision.DEFAULT,
                        DisplayPrecision.MIN, DisplayPrecision.MAX);
        builder.pop();

        builder.comment("Base cost scale (canon A38: DMZ's ki, stamina and",
                "HP costs rise by this factor so Ki Purity and Blood Purity",
                "have something to offset). One composition point: each cost",
                "funnel below composes it with that resource's cost",
                "multiplier and the purity divisor - final = raw x",
                "baseScale x costMultiplier / purity - at the SAME call",
                "site, never a second redirect on one site.").push("costs");
        BASE_COST_SCALE = builder
                .comment("Multiplier on every ki, stamina and player-health",
                        "cost at its funnel (10.0 = the ruled default; the",
                        "purity divisors divide it back down).")
                .defineInRange("baseScale", 10.0D, 0.1D, 100.0D);
        builder.pop();

        builder.comment("Cost scaling (owner ruling: every stamina and health",
                "cost, and every ki cost, rises by a configurable factor so the",
                "purity divisors have something to bite on). Exactly one factor",
                "per path: the multiplier applies at its resource's funnel, the",
                "purity divisor at the technique/form computation sites (ki) or",
                "the same funnel (stamina/health) - never both ends of one path.").push("ki");
        KI_COST_MULTIPLIER = builder
                .comment("Multiplier on every ki spend (the removeEnergy funnel,",
                        "1.5 = +50% over stock - the tuning knob). The KPR",
                        "discount divides at the technique/form computation",
                        "sites, so the two compose exactly once each.")
                .defineInRange("costMultiplier", 1.5D, 0.1D, 100.0D);
        builder.pop();
        builder.push("stamina");
        STAMINA_COST_MULTIPLIER = builder
                .comment("Multiplier on every stamina spend (the removeStamina",
                        "funnel); Blood Purity divides the same spend once.")
                .defineInRange("costMultiplier", 1.5D, 0.1D, 100.0D);
        builder.pop();
        builder.push("health");
        HEALTH_COST_MULTIPLIER = builder
                .comment("Multiplier on every player health cost (the form",
                        "drains, the human charge drain and the tri-beam",
                        "follow-up - damage processing is never scaled); Blood",
                        "Purity divides the same cost once.")
                .defineInRange("costMultiplier", 1.5D, 0.1D, 100.0D);
        builder.pop();

        builder.comment("The 7th/8th stat's scale (owner ruling: stat value",
                "10000 is the full cost-divisor benefit, smooth from neutral",
                "at 0 - the anchor is this knob). The stat's storage stays",
                "the ki/blood Purity attribute: 1.0 neutral -> 10.0 ceiling,",
                "and the stat points are that span read in anchor units",
                "(0 -> 1.0, anchor -> 10.0). One composition point - the",
                "attribute - so no path is scaled twice.").push("purity");
        PURITY_STAT_ANCHOR = builder
                .comment("Stat points at which the divisor reaches the 10.0",
                        "ceiling (10000 = 1 point is 1/10000th of the span;",
                        "raise it to make each point worth less).")
                .defineInRange("statAnchor", 10000, 1, 1000000);
        PURITY_BREAKTHROUGH_GAIN = builder
                .comment("Canon A69 (dynamic KPR/BPR growth): purity divisor",
                        "units granted to the breakthrough's path purity",
                        "(physical -> blood Purity, energy -> ki Purity) when",
                        "a realm breakthrough lands, through the same no-cap",
                        "curve, ledger and modifier as a focus payout. 0.10",
                        "is about two aspect-focus cycles per breakthrough;",
                        "0 disables this channel (AP purchase and the",
                        "meditation aspect focus are unaffected).")
                .defineInRange("breakthroughGain", 0.10D, 0.0D, 100.0D);
        PURITY_DISCOUNT_SCALE = builder
                .comment("Canon A79.4.6: THE shared discount scale - the SAME",
                        "formula and value for every discount the purity stats",
                        "give: the ki, stamina and health cost funnels and the",
                        "A79 curve's accrual all divide by 1 + statPoints x",
                        "this, with the stat's full value at purity.statAnchor",
                        "points. 0.0000429 is the owner's approved 30% discount",
                        "at the full 10000: 1 / (1 + 10000 x 0.0000429)",
                        "= 0.6998.")
                .defineInRange("discountScale", 0.0000429D, 0.0D, 1.0D);
        builder.pop();

        builder.comment("Realm progression").push("realm");
        PROGRESS_RATE_MULTIPLIER = builder
                .comment("Multiplier on realm progress gains (meditation, trickle).")
                .defineInRange("progressRateMultiplier", 1.0D, 0.0D, 100.0D);
        REALM_MULTIPLIER_PER_GRADE = builder
                .comment("Realm/grade multiplier added to DMZ's total stat",
                        "multiplier per earned grade - the breakthrough reward",
                        "since the flat gains were dropped (0.005 x a full",
                        "~120-grade ladder lands near x1.6 end-game; 0 turns",
                        "the realm factor off entirely).")
                .defineInRange("multiplierPerGrade", 0.005D, 0.0D, 10.0D);
        REALM_SPIRITUAL_SCALE = builder
                .comment("Canon A72 (spirit path boosts all 8 stats): the",
                        "SPIRITUAL ladder's own per-grade step is",
                        "multiplierPerGrade x this scale, and that factor",
                        "multiplies EVERY stat DMZ scales (and both purity",
                        "divisors at their cost funnels) on top of each",
                        "stat's own track factor. 0.5 = half the physical/",
                        "energy scale (the owner's smaller-scale default);",
                        "0 turns the spirit boost off (byte-identical to",
                        "pre-A72 behaviour).")
                .defineInRange("spiritualScale", 0.5D, 0.0D, 10.0D);
        builder.pop();

        builder.comment("Per-grade per-realm experience curve (canon A79): the",
                "grade points - meridians - that fill one grade of one realm:",
                "baseXp x divineJump (realms 10-12) x realmMultiplier^realm x",
                "(1 + gradeStep)^grade, rounded to whole points and never below",
                "1. Defaults are the owner's (A79.1: base 100, realm 2.2,",
                "divine 4.0; gradeStep 0.16 approved A79.4.1). The purity",
                "discount on accrual reads the shared purity.discountScale -",
                "the SAME knob the ki/stamina/health cost funnels divide by",
                "(canon A79.4.6).").push("xpCurve");
        XP_BASE_XP = builder
                .comment("Points the first mortal grade (realm 1, grade 1)",
                        "costs: 100, the owner's default (A79.1) and the",
                        "0-100 points fill one grade rule the realm-focus",
                        "write and the meridian tooltip already state.")
                .defineInRange("baseXp", 100.0D, 1.0D, 1000000.0D);
        XP_REALM_MULTIPLIER = builder
                .comment("Growth per realm climbed (owner default 2.2, A79.1:",
                        "realm 9 costs 100 x 2.2^8 = 54,876 points per grade;",
                        "1.0 restores a flat-per-realm ladder).")
                .defineInRange("realmMultiplier", 2.2D, 0.1D, 100.0D);
        XP_GRADE_STEP = builder
                .comment("Growth per grade inside a realm (owner-implied 0.16,",
                        "A79.2: 1.16^8 = 3.2784 fits the table's g=8 cells -",
                        "grade 9 of realm 1 costs 328; FLAGGED: derived from",
                        "the table, not stated in prose; 0 flattens every",
                        "realm's grades to one price).")
                .defineInRange("gradeStep", 0.16D, 0.0D, 10.0D);
        XP_DIVINE_JUMP = builder
                .comment("Extra multiplier on every grade of the divine band",
                        "(realms 10-12, indices 9-11; owner default 4.0,",
                        "A79.1: realm 10 grade 1 = 100 x 4 x 2.2^9 = 482,908;",
                        "1.0 removes the premium).")
                .defineInRange("divineJump", 4.0D, 0.1D, 100.0D);
        builder.pop();

        builder.comment("Canon A77.2 (techniques cost path cultivation)")
                .push("techniques");
        TECHNIQUE_MERIDIAN_TP_RATIO = builder
                .comment("Meridians per TP the entry point's stock TP price",
                        "converts through: price = tp / ratio (rounded",
                        "half-up, minimum 1 meridian). 10 = the owner's 1:10",
                        "pick (canon A77.2); 0 turns the technique",
                        "cultivation price off (free techniques). Range",
                        "0-1000 FLAGGED for the owner.")
                .defineInRange("meridianTpRatio", 10, 0, 1000);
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
        STAT_TRICKLE_RATIO = builder
                .comment("Canon A88/A88.1: stat dynamic growth trickles into the",
                        "related path's realm cultivation - each stat point of growth",
                        "pays this many meridians of realm progress (1.0 = the owner's",
                        "1:1 default; 0 switches the channel off). FLAGGED range:",
                        "0-10, generous because a purity AP point is worth a full",
                        "anchor-unit meridian count.")
                .defineInRange("statTrickleRatio", 1.0D, 0.0D, 10.0D);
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
                "yield = base x stage x (1 + group) x place x fengShui - the last",
                "term is the sit's surroundings score (the fengshui section below).",
                "With general.enabled=false the redirect stands down and Sparking",
                "pays its stock rewards again (the supported rollback).").push("meditation");
        MEDITATION_BASE_YIELD = builder
                .comment("Realm progress points per 5-second cycle at the",
                        "Calm stage (points are meridians - canon A77.4 - a",
                        "grade costs its xpForGrade figure).")
                .defineInRange("baseYield", 0.05D, 0.0D, 1000.0D);
        MEDITATION_TOP_FACTOR = builder
                .comment("Yield multiplier at the Transcendent stage; the stage",
                        "factor climbs linearly from 1.0 at Calm (Sparking's",
                        "factor() shape, our number).")
                .defineInRange("topFactor", 2.0D, 1.0D, 100.0D);
        MEDITATION_NO_TIME_LIMITS = builder
                .comment("A74.3 (owner ruling, default true): drops every",
                        "meditation time limit - the session budget and the",
                        "daily budget both read as unlimited, so a sit never",
                        "stops paying and never ends on a clock - and it",
                        "strips every player-facing time-left sentence (the",
                        "end-of-sit summary's Today/session segment, the",
                        "limit lines and the status line). false restores",
                        "Sparking's stock budgets and stock wording.")
                .define("noTimeLimits", true);
        MEDITATION_ALLOW_TRAINING_ZONES = builder
                .comment("Canon A75/A75.1: Sparking refuses to pay meditation",
                        "in 'already training' zones (the Hyperbolic Time",
                        "Chamber dimension, the Whis staff dimension and any",
                        "gravity above 1) and reports the unpaid reason as",
                        "'training'. true (default) removes that block - the",
                        "sit pays normally and the chamber's HTC rate bonus",
                        "composes on top; false keeps Sparking's stock block.",
                        "The daily/session budgets still apply either way.")
                .define("allowTrainingZones", true);
        builder.pop();

        builder.comment("Meditation site factor (cultivation#1 M2): the sit's",
                "surroundings are scored - five-element balance, backing, view,",
                "water, sky and daylight - with the weights in",
                "data/<ns>/fengshui/*.json and the structure in this section.",
                "Neutral spot = exactly 1.0; the score multiplies the yield.",
                "Formation arrays (future) reuse the same pure scorer.").push("fengshui");
        FENGSHUI_ENABLED = builder
                .comment("Master switch: off keeps the site factor at exactly",
                        "1.0 and skips the surroundings scan entirely.")
                .define("enabled", true);
        FENGSHUI_RADIUS = builder
                .comment("Cube radius of the block scan around the sitter",
                        "(2r+1 cubed reads per rescan; 4 = 729).")
                .defineInRange("radius", 4, 1, 8);
        FENGSHUI_RESCAN_INTERVAL_TICKS = builder
                .comment("Ticks before a sitter's score is rescanned (100 =",
                        "one meditation cycle; the scan never runs per tick).")
                .defineInRange("rescanIntervalTicks", 100, 1, 12000);
        FENGSHUI_MIN_SCORE = builder
                .comment("Clamp floor for the composed score.")
                .defineInRange("minScore", 0.25D, 0.0D, 10.0D);
        FENGSHUI_MAX_SCORE = builder
                .comment("Clamp ceiling for the composed score.")
                .defineInRange("maxScore", 2.5D, 0.25D, 100.0D);
        FENGSHUI_SCORE_MULTIPLIER = builder
                .comment("Scales the feng-shui terms before the clamp; 1.0",
                        "ships the datapack weights as written (a neutral",
                        "spot stays exactly 1.0 at any setting).")
                .defineInRange("scoreMultiplier", 1.0D, 0.0D, 100.0D);
        builder.pop();

        builder.comment("Ley energy economy (Sky's Ley Lines): the sit's local",
                "ley field supplies two site terms - purity (the nexus's",
                "share of the field) is a RATE that scales meditation",
                "progress and all three regens, quantity (the nexus pool)",
                "funds an additive draw per cycle - and every draw debits",
                "the mod's own nexus pool, which refills on its own",
                "recharge schedule. Field ranges are known: 0 off-line, 1",
                "at a nexus centre; with the mod absent or enabled=false",
                "both terms are neutral, so the yield falls back to the",
                "feng-shui chain unchanged.").push("ley");
        LEY_ENABLED = builder
                .comment("Master switch: off keeps the ley terms exactly",
                        "neutral (rate 1, draw 0) and never touches the",
                        "nexus pool.")
                .define("enabled", true);
        LEY_PURITY_SCALE = builder
                .comment("Rate bonus at full purity, on top of 1.0: 0.5",
                        "ships a perfect nexus sit at 1.5x (improvement",
                        "and recovery alike), 1.0 would double it.")
                .defineInRange("purityScale", 0.5D, 0.0D, 10.0D);
        LEY_DRAW_AMOUNT = builder
                .comment("Raw nexus energy one paying meditation cycle may",
                        "draw, scaled by the local field and clamped to the",
                        "pool: 1.0 is 1/10000th of a default nexus per",
                        "5-second cycle (a full-strength nexus holds",
                        "10000), so a handful of sitters drains a popular",
                        "spot while a lone one never does.")
                .defineInRange("drawAmount", 1.0D, 0.0D, 1000.0D);
        LEY_CONVERSION = builder
                .comment("Cultivation progress bought per raw unit drawn -",
                        "the additive leyDraw term of the yield (energy",
                        "drawn, not a rate: it adds, never multiplies).")
                .defineInRange("conversion", 1.0D, 0.0D, 1000.0D);
        LEY_REGEN_DRAW_PER_SECOND = builder
                .comment("Raw drawn per second per regen (health, stamina,",
                        "ki) while that regen's purity boost is funded;",
                        "an empty pool falls back to the stock regen.")
                .defineInRange("regenDrawPerSecond", 0.1D, 0.0D, 1000.0D);
        LEY_RESCAN_TICKS = builder
                .comment("Ticks before a sitter's ley reading is rescanned",
                        "(100 = one meditation cycle; the field is never",
                        "read per tick).")
                .defineInRange("rescanTicks", 100, 1, 12000);

        builder.comment("Living presence equilibrium (the ley addendum):",
                "the area's two site values drift toward the equilibrium",
                "their present players, spirit beasts and spirit herbs",
                "define - each source pulls the energy amount and the",
                "purity it carries, the ley field stays the supply side,",
                "and with no sources present the values sit exactly at",
                "the ley base (the pre-presence numbers).").push("presence");
        PRESENCE_ENABLED = builder
                .comment("Master switch: off pins the area values at the ley",
                        "base, so the ley terms read exactly as before.")
                .define("enabled", true);
        PRESENCE_PULL_RATE = builder
                .comment("Share of the gap to the equilibrium one cadence",
                        "step closes: 0.05 at the 100-tick default covers",
                        "most of a gap in about 100 seconds - presence",
                        "moves slowly, as the owner ruling asks.")
                .defineInRange("pullRate", 0.05D, 0.0D, 1.0D);
        PRESENCE_RADIUS = builder
                .comment("Block radius around the sitter that gathers",
                        "sources, with the pull falling off linearly to 0",
                        "at the edge; 16 covers a beast's lair or a herb",
                        "glade and touches at most a 3x3 chunk window.")
                .defineInRange("radius", 16, 1, 64);
        PRESENCE_CADENCE_TICKS = builder
                .comment("Ticks per drift step and source rescan (100 = one",
                        "meditation cycle); each sitter's scans sit on",
                        "their own phase so one tick never scans everyone.")
                .defineInRange("cadenceTicks", 100, 1, 12000);
        PRESENCE_PLAYER_WEIGHT = builder
                .comment("Pull a player in range carries into the",
                        "equilibrium: 1.0 settles the area halfway between",
                        "the ley base and the player's own values.")
                .defineInRange("playerWeight", 1.0D, 0.0D, 100.0D);
        PRESENCE_BEAST_WEIGHT = builder
                .comment("Pull one spirit beast carries (same scale as the",
                        "player weight; its stamps read energy_amount and",
                        "energy_density).")
                .defineInRange("beastWeight", 1.0D, 0.0D, 100.0D);
        PRESENCE_HERB_WEIGHT = builder
                .comment("Pull one spirit herb carries (same scale as the",
                        "player weight).")
                .defineInRange("herbWeight", 1.0D, 0.0D, 100.0D);
        PRESENCE_BIDIRECTIONAL = builder
                .comment("Balance reads both ways: true lets a source below",
                        "the area pull it down at the same rate (the spec's",
                        "\"balance against\" reading); false makes presence",
                        "upward-only, so only enriching sources move the",
                        "area (the owner may veto to this).")
                .define("bidirectional", true);
        builder.pop();

        builder.comment("Spirit spawns on ley (canon A51): spirit herb",
                "worldgen attempts per chunk and the natural-spawn",
                "promotion chance for spirit beasts both scale with the",
                "local ley field's energy quantity and energy purity,",
                "read through Sky's Ley Lines. An unreadable ley (mod",
                "absent, ley.enabled=false) resolves through",
                "stockFallback.").push("spawns");
        LEY_SPAWN_HERB_ATTEMPTS = builder
                .comment("Expected herb attempts per chunk at full field",
                        "strength before the purity bonus: the quantity",
                        "curve sends ley-free chunks to zero.")
                .defineInRange("herbAttemptsPerChunk", 1.0D, 0.0D, 64.0D);
        LEY_SPAWN_BEAST_CHANCE = builder
                .comment("Chance a natural animal spawn promotes to a spirit",
                        "beast at full field strength before the purity",
                        "bonus (0.01 = one in a hundred).")
                .defineInRange("beastChance", 0.01D, 0.0D, 1.0D);
        LEY_SPAWN_QUANTITY_EXPONENT = builder
                .comment("Curve on the site's quantity (0..1): 1.0 scales",
                        "linearly, higher demands a stronger field for the",
                        "same rate, lower is lenient.")
                .defineInRange("quantityExponent", 1.0D, 0.1D, 10.0D);
        LEY_SPAWN_PURITY_SCALE = builder
                .comment("Bonus at full purity on top of the quantity gate",
                        "(the ley rate's own shape): 0.5 makes a pure nexus",
                        "site 1.5x the base rate.")
                .defineInRange("purityScale", 0.5D, 0.0D, 10.0D);
        LEY_SPAWN_STOCK_FALLBACK = builder
                .comment("Ley unreadable: false ships neutral - no spirit",
                        "herbs, no spirit beasts; true runs the base rates",
                        "as if the field were full.")
                .define("stockFallback", false);
        builder.pop();
        builder.pop();

        builder.comment("Spirit herb maturation (canon A54 + A97): a stamped",
                "spirit herb swallows growth attempts until its realm",
                "interval has passed (the higher the realm",
                "the longer it takes to mature - the retired grade",
                "dimension folds in as its mean factor), and a",
                "player-planted spirit crop starts at realm 1",
                "and accrues realm from the local ley field on",
                "its own cadence - ley off or Sky absent means no accrual,",
                "and the accrual never climbs past the ladder's ceiling.").push("herbs");
        HERB_GROWTH_ENABLED = builder
                .comment("Master switch: off lets every stamped herb mature",
                        "at the stock crop speed (the throttle never denies).")
                .define("growthEnabled", true);
        HERB_GROWTH_INTERVAL_BASE = builder
                .comment("Growth attempts one age step costs at realm 1,",
                        "before the realm multiplier and the folded mean",
                        "grade factor (1.0 = the stock crop speed at the",
                        "floor).")
                .defineInRange("growthIntervalBase", 1.0D, 1.0D, 1000.0D);
        HERB_GROWTH_PER_REALM = builder
                .comment("Extra attempts multiplier per realm above 1",
                        "(0.5 = realm 12 costs 6.5x the base attempts).")
                .defineInRange("growthPerRealm", 0.5D, 0.0D, 10.0D);
        HERB_GROWTH_PER_GRADE = builder
                .comment("The old per-grade multiplier, folded at the band's",
                        "mean by A97: the curve charges base x realmFactor x",
                        "(1 + this x 4), the exact mean of the old grade",
                        "span - 0.25 = x2.0 at defaults. Key name kept",
                        "(FLAG); its grade axis is gone.")
                .defineInRange("growthPerGrade", 0.25D, 0.0D, 10.0D);
        HERB_ACCRUAL_ENABLED = builder
                .comment("Master switch: off pins every stamped herb at the",
                        "realm it already carries.")
                .define("accrualEnabled", true);
        HERB_ACCRUAL_INTERVAL_TICKS = builder
                .comment("Ticks between ley accrual reads for one stamped",
                        "herb (1200 = one in-game minute; the field is",
                        "never read per tick).")
                .defineInRange("accrualIntervalTicks", 1200, 1, 12000);
        HERB_ACCRUAL_BASE_RATE = builder
                .comment("Ladder steps one accrual read buys at quantity 1",
                        "and purity 0 (0.10 at the default cadence is one",
                        "step about every 10 minutes; 0 stops accrual",
                        "without flipping the switch).")
                .defineInRange("accrualBaseRate", 0.10D, 0.0D, 100.0D);
        HERB_ACCRUAL_QUANTITY_EXPONENT = builder
                .comment("Curve on the site's quantity (0..1), the same",
                        "shape as ley.spawn.quantityExponent: higher",
                        "demands a stronger field for the same accrual.")
                .defineInRange("accrualQuantityExponent", 1.0D, 0.1D, 10.0D);
        HERB_ACCRUAL_PURITY_SCALE = builder
                .comment("Bonus at full purity on top of the quantity gate",
                        "(0.5 = a pure nexus site accrues 1.5x the rate).")
                .defineInRange("accrualPurityScale", 0.5D, 0.0D, 10.0D);
        builder.pop();

        builder.comment("Spirit ore drops (canon A66 + A97): mining a source ore",
                "block may drop a spirit ore, whose realm comes",
                "from the ley read at the mining spot through the SAME",
                "rule and the SAME curves spirit herbs start from (the",
                "herbs.accrual* shape knobs are reused - one rule, one",
                "reader - FLAGged choice); a ley that is absent or dead",
                "(quantity 0) drops nothing, matching A51's zero",
                "principle. A97 retired the grade stamp: the drop is",
                "realm-only, energy 100 x realm clamped at the top.").push("spiritOres");
        SPIRIT_ORE_DROP_CHANCE = builder
                .comment("Chance a mined source ore drops a spirit ore",
                        "(0.01 = one in a hundred, canon A66.1; 0 turns",
                        "the drop off entirely).")
                .defineInRange("dropChance", 0.01D, 0.0D, 1.0D);
        builder.pop();

        builder.comment("World trickle (decision 2): combat, mining,",
                "building, travel and quest activity pays realm progress",
                "between sits - the per-source rates and the dantian each",
                "source feeds live in data/<ns>/trickle/<source>.json.").push("trickle");
        TRICKLE_ENABLED = builder
                .comment("Master switch for the world trickle sources (the",
                        "datapack rows stay loaded; they just pay nothing).")
                .define("enabled", true);
        TRICKLE_RATE_MULTIPLIER = builder
                .comment("Multiplier on every trickle payout - the rows carry",
                        "the per-source rates, this scales them all at once.")
                .defineInRange("rateMultiplier", 1.0D, 0.0D, 100.0D);
        builder.pop();

        builder.comment("Focus writers (M2): where a directed sit's yield",
                "lands - the per-aspect base yields, the research points",
                "that tip a tier, the form-mastery share.").push("focus");
        FOCUS_RESEARCH_COST = builder
                .comment("Research points that tip one alchemy tier; the",
                        "spirit realm caps how high the points may climb.")
                .defineInRange("researchCost", 5.0D, 0.1D, 10000.0D);
        FOCUS_FORM_YIELD = builder
                .comment("Multiplier on the form-mastery share of a sit's",
                        "yield (1.0 pays the raw composed yield).")
                .defineInRange("formYield", 1.0D, 0.0D, 1000.0D);
        builder.push("aspects");
        for (String id : AspectCatalog.IDS) {
            FOCUS_ASPECT_YIELDS.put(id, builder
                    .comment("Base yield per cycle for the '" + id
                            + "' aspect focus.")
                    .defineInRange(id, 0.05D, 0.0D, 1000.0D));
        }
        builder.pop();
        builder.pop();

        builder.comment("Meditation aura (owner ruling): the ki outline around",
                "the sit - its colour is the sitter's realm colour,",
                "breathing towards the meditation stage's own pair, and its",
                "intensity ramps from a barely-there rim at Calm to Super",
                "Saiyan God's god-ki outline at Transcendent (the max values",
                "default to SSG's own outlineShader numbers).").push("aura");
        AURA_STAGE_PRIMARY = builder
                .comment("Primary outline colour per stage (Calm..Transcendent).")
                .defineList("stagePrimaryColors",
                        List.of(0xFFB8E4FF, 0xFF4FA8FF, 0xFFA87BFF,
                                0xFFFFC94F, 0xFFFFD336),
                        value -> value instanceof Integer);
        AURA_STAGE_SECONDARY = builder
                .comment("Secondary outline colour per stage (gradient partner).")
                .defineList("stageSecondaryColors",
                        List.of(0xFF4A7FD4, 0xFF1C4FA8, 0xFF4B2FA8,
                                0xFFB87A14, 0xFFFF3636),
                        value -> value instanceof Integer);
        AURA_INTENSITY_FLOOR = builder
                .comment("Fraction of the maximum outline intensity shown at",
                        "the Calm stage (0 = invisible until the sit deepens).")
                .defineInRange("intensityFloor", 0.05D, 0.0D, 1.0D);
        AURA_MAX_THICKNESS = builder
                .comment("Outline thickness at the Transcendent stage",
                        "(Super Saiyan God's outlineShader value).")
                .defineInRange("maxThickness", 2.5D, 0.0D, 10.0D);
        AURA_MAX_FIRE = builder
                .comment("Fire intensity at the Transcendent stage",
                        "(Super Saiyan God's outlineShader value).")
                .defineInRange("maxFire", 1.0D, 0.0D, 3.0D);
        AURA_MAX_GLOW = builder
                .comment("Body glow at the Transcendent stage (Super Saiyan",
                        "God's outlineShader value).")
                .defineInRange("maxGlow", 0.6D, 0.0D, 1.0D);
        AURA_FADE_SECONDS = builder
                .comment("Seconds the outline takes to fade in when a sit",
                        "begins and to fade out when it ends (the fade eases",
                        "in, so the rim creeps up rather than popping).")
                .defineInRange("fadeSeconds", 5.0D, 0.0D, 60.0D);
        AURA_OSCILLATE_SECONDS = builder
                .comment("Seconds one full colour breath takes: the outline",
                        "oscillates smoothly between the sitter's realm",
                        "colour and the meditation stage's colour (0 pins",
                        "the realm colour).")
                .defineInRange("oscillateSeconds", 4.0D, 0.1D, 60.0D);
        builder.pop();

        builder.comment("Spirit variants (issue #2): what the beast spawn",
                "command summons when no species argument is given.").push("spiritVariants");
        SPIRIT_VARIANTS_DEFAULT_SPECIES = builder
                .comment("Entity id summoned by /cultivation beast spawn with no species.")
                .define("defaultSpecies", "dragonminez:sabertooth");
        builder.pop();

        builder.comment("Spirit herb eating (issue #2 + A97.3's realm",
                "retarget): realms below the threshold give a temporary",
                "Herb Surge buff scaled by the herb's realm; realms at or",
                "above it pay a one-time",
                "aspect gain (species-keyed) with diminishing returns under a",
                "lifetime cap, always far below the same herb refined into a pill.",
                "FLAG (A97.3): the threshold, duration and permanent-gain",
                "keys moved from grade units to realm units with their",
                "defaults unchanged - realm 5 arrives about 9x later than",
                "grade 5 did (owner-accepted).").push("spiritHerbs");
        HERB_HIGH_REALM_THRESHOLD = builder
                .comment("First realm that pays the permanent gain (5 = realms",
                        "1-4 buff, 5+ permanent). FLAG: the value is unchanged",
                        "from the old grade threshold but now reads REALM units",
                        "(A97.3).")
                .defineInRange("highRealmThreshold", 5, 1, 9);
        HERB_TEMP_BASE_SECONDS = builder
                .comment("Buff seconds for a realm-1 herb.")
                .defineInRange("tempBaseSeconds", 30.0D, 0.0D, 86400.0D);
        HERB_TEMP_SECONDS_PER_REALM = builder
                .comment("Extra buff seconds per realm above 1. FLAG: the",
                        "value is unchanged from the old per-grade key but",
                        "now reads REALM units (A97.3).")
                .defineInRange("tempSecondsPerRealm", 15.0D, 0.0D, 86400.0D);
        HERB_TEMP_REALM_STEP = builder
                .comment("Extra duration fraction per stamped herb realm stage",
                        "(0.25 = a realm-4 herb lasts 1.75x the base).")
                .defineInRange("tempRealmStep", 0.25D, 0.0D, 100.0D);
        HERB_TEMP_AMPLIFIER_PER_GRADE = builder
                .comment("Buff amplifier step (0.5). FLAG (A97.3): the grade",
                        "axis this key was named for is gone - it now scales",
                        "REALM steps alongside tempAmplifierPerRealm,",
                        "key name kept to avoid a fourth rename.")
                .defineInRange("tempAmplifierPerGrade", 0.5D, 0.0D, 10.0D);
        HERB_TEMP_AMPLIFIER_PER_REALM = builder
                .comment("Buff amplifier per stamped herb realm stage.")
                .defineInRange("tempAmplifierPerRealm", 0.25D, 0.0D, 10.0D);
        HERB_TEMP_AMPLIFIER_CAP = builder
                .comment("Highest buff amplifier a herb may reach.")
                .defineInRange("tempAmplifierCap", 3, 0, 15);
        HERB_PERMANENT_BASE_GAIN = builder
                .comment("Aspect points the threshold realm's first herb grants",
                        "(pre-curve; the no-cap curve shrinks the landing).")
                .defineInRange("permanentBaseGain", 0.30D, 0.0D, 1000.0D);
        HERB_PERMANENT_REALM_STEP = builder
                .comment("Extra gain fraction per realm above the threshold",
                        "(0.25 = a realm-9 herb grants 2x the base). FLAG:",
                        "value unchanged from the old per-grade key, now",
                        "REALM units (A97.3).")
                .defineInRange("permanentRealmStep", 0.25D, 0.0D, 100.0D);
        HERB_PERMANENT_DIMINISH_STEP = builder
                .comment("Diminishing-returns step per earlier permanent herb",
                        "(gain = base / (1 + step x prior grants)).")
                .defineInRange("permanentDiminishStep", 0.25D, 0.0D, 100.0D);
        HERB_PERMANENT_TOTAL_CAP = builder
                .comment("Lifetime cap of herb-granted aspect points per player",
                        "(the landing is smaller still through the curve).")
                .defineInRange("permanentTotalCap", 5.0D, 0.0D, 100000.0D);
        builder.comment("Beast growth (issue #2 + A97.1/A97.3's realm",
                "rename): a spirit beast left alive",
                "ages while it ticks, banks within-realm cultivation progress",
                "until a realm threshold fills, and re-derives its DMZ stat",
                "boosts from the live realm plus progress - an old realm-3",
                "reads stronger than a fresh one of the same realm. The",
                "walk is the retired grade walk renamed: realm mirrored",
                "grade, so the pacing is numerically identical and caps at",
                "realm 9 (A97.3). The beastGrowth.enabled switch off leaves",
                "every beast exactly as promotion stamped it.").push("beastGrowth");
        BEAST_GROWTH_ENABLED = builder
                .comment("Master switch: off stops aging, realm-ups and the",
                        "growth stat pass (stamps already written stay).")
                .define("enabled", true);
        BEAST_AGE_INTERVAL = builder
                .comment("Ticks between one beast's aging steps: each step",
                        "ages it by this much and re-derives its stats, so",
                        "20 is one step per second per loaded beast.")
                .defineInRange("ageIntervalTicks", 20, 1, 12000);
        BEAST_GRADE_UP_TICKS = builder
                .comment("Ticks of aging one realm step costs at realm 1",
                        "(24000 = one in-game day to reach realm 2 from a",
                        "fresh realm-1). FLAG: the key still reads gradeUp",
                        "- the axis was renamed realm by A97.3 with the",
                        "numbers unchanged.")
                .defineInRange("gradeUpTicks", 24000.0D, 1.0D, 100000000.0D);
        BEAST_GRADE_UP_SCALE = builder
                .comment("Multiplier applied per realm already held, so every",
                        "further step costs this many times the last (1.5 =",
                        "realm 8 to 9 costs 1.5^7 times the base). FLAG:",
                        "key name kept (gradeUpScalePerGrade), axis renamed.")
                .defineInRange("gradeUpScalePerGrade", 1.5D, 1.0D, 100.0D);
        BEAST_STAT_PER_GROWTH = builder
                .comment("Share each growth point adds to the beast's",
                        "battle-power stats - health, attack, armor, speed",
                        "and ki damage where the mob carries them (0.1 =",
                        "+10% per point; a fresh realm-3 starts at 2 points).")
                .defineInRange("statMultiplierPerGrowth", 0.1D, 0.0D, 10.0D);
        builder.push("predator");
        BEAST_PREDATOR_ENABLED = builder
                .comment("Master switch for predation: off means only aging",
                        "and the ley field move a beast's realm.")
                .define("enabled", true);
        BEAST_PREDATOR_GAIN = builder
                .comment("Progress a kill banks at victim power equal to the",
                        "killer's (0.15 = about seven such kills per realm).")
                .defineInRange("gain", 0.15D, 0.0D, 100.0D);
        BEAST_PREDATOR_FLOOR = builder
                .comment("Share of the base a worthless victim still pays,",
                        "the diminishing-returns floor on far-weaker prey.")
                .defineInRange("weakPreyFloor", 0.1D, 0.0D, 1.0D);
        BEAST_PREDATOR_MAX_RATIO = builder
                .comment("Highest victim-power share that counts, so a much",
                        "stronger victim pays at most this many times the",
                        "base (3.0 = triple).")
                .defineInRange("strongPreyMaxRatio", 3.0D, 1.0D, 100.0D);
        builder.pop();
        builder.push("coreDrops");
        BEAST_CORE_DROPS = builder
                .comment("Master switch for the natural core drop: off means",
                        "cores still come from commands and wishes only.")
                .define("enabled", true);
        BEAST_CORE_CHANCES = builder
                .comment("Drop chance per bloodline class, mortal first",
                        "through divine last - commons drop rarely, divines",
                        "always (issue #2's chance by class).")
                .defineList("dropChances", DEFAULT_CORE_DROP_CHANCES,
                        value -> value instanceof Double);
        BEAST_CORE_RICHNESS_PER_DAY = builder
                .comment("Extra energy a core carries per in-game day the",
                        "beast lived (0.1 = a five-day-old beast yields a",
                        "core half again as rich as a fresh one's).")
                .defineInRange("richnessPerDay", 0.1D, 0.0D, 100.0D);
        BEAST_CORE_RICHNESS_PER_PROGRESS = builder
                .comment("Extra energy per full within-realm point the beast",
                        "had banked when it died.")
                .defineInRange("richnessPerProgress", 0.25D, 0.0D, 100.0D);
        BEAST_CORE_RICHNESS_CAP = builder
                .comment("Ceiling on the richness multiplier, so the oldest",
                        "beast stays a bounded multiple of a fresh one.")
                .defineInRange("richnessCap", 3.0D, 1.0D, 100.0D);
        builder.pop();
        builder.pop();

        builder.comment("Meditation pills (canon A11): swallowing one pill grants a",
                "temporary boost to ONE path's meditation yield - body, ki or",
                "spirit - matching the pill. Duration scales with the stamped",
                "pill_realm, potency with crafter_spirit_rank and purity.",
                "Off = pills are never consumed and grant nothing.").push("pills");
        PILLS_ENABLED = builder
                .comment("Master switch: off leaves pills inert - right-click use",
                        "does nothing and never eats the pill.")
                .define("enabled", true);
        PILLS_BASE_DURATION_SECONDS = builder
                .comment("Boost seconds for an unstamped pill (realm 0, purity 0.5).",
                        "Each stamped pill_realm adds this fraction again.")
                .defineInRange("baseDurationSeconds", 300.0D, 0.0D, 86400.0D);
        PILLS_DURATION_REALM_STEP = builder
                .comment("Extra duration fraction per stamped pill_realm",
                        "(0.25 = a realm-4 pill lasts 2x the base duration).")
                .defineInRange("durationRealmStep", 0.25D, 0.0D, 100.0D);
        PILLS_REALM_CAP = builder
                .comment("Highest stamped pill_realm that counts (anti-abuse clamp).")
                .defineInRange("realmCap", 10, 0, 1000);
        PILLS_MAX_DURATION_SECONDS = builder
                .comment("Hard ceiling on boosted seconds, whatever the stamp says.")
                .defineInRange("maxDurationSeconds", 3600.0D, 0.0D, 86400.0D);
        PILLS_BASE_POTENCY = builder
                .comment("Yield bonus of an unstamped pill at purity 0.5: the",
                        "boosted path's yield is x(1 + this) while the boost lasts.")
                .defineInRange("basePotency", 0.35D, 0.0D, 100.0D);
        PILLS_POTENCY_GRADE_STEP = builder
                .comment("Extra potency fraction per stamped crafter_spirit_rank",
                        "(0.08 = a grade-9 pill carries 1.72x the base bonus).")
                .defineInRange("potencyGradeStep", 0.08D, 0.0D, 10.0D);
        PILLS_GRADE_CAP = builder
                .comment("Highest stamped crafter_spirit_rank that counts (clamp).")
                .defineInRange("gradeCap", 9, 0, 1000);
        PILLS_MAX_POTENCY_MULTIPLIER = builder
                .comment("Hard ceiling on the yield multiplier (anti-abuse clamp).")
                .defineInRange("maxPotencyMultiplier", 3.0D, 1.0D, 100.0D);
        builder.pop();

        builder.comment("Pouch capacity (canon A71: no 64 ceiling). One",
                "shared value replaces the per-family keys - the gem,",
                "materials and pill pouches share it exactly - and our",
                "pouches bypass the vanilla bundle's 64-weight total, so",
                "this key is the only bound left. Stamped max_* values",
                "may never exceed it.").push("storage");
        MAX_POUCH_CAPACITY = builder
                .comment("Every category of the three pouches reads this one",
                        "ceiling (canon A71). 576 = nine stacks - the",
                        "power-fantasy scale; FLAGGED default and range.")
                .defineInRange("maxPouchCapacity", SHARED_POUCH_DEFAULT, 0, 576);
        builder.pop();

        builder.comment("Ki Sense ley visualisation (canon A28/A28.1):",
                "Shift + the Ki Sense hotkey cycles off, lines, nexus and",
                "both. The 'both' mode drives Sky's own Ley Vision grant",
                "(its styles and colours); 'lines' and 'nexus' are our",
                "gap draw, which Sky's options cannot split today. The",
                "level gates the chord, the grant and the geometry on",
                "both sides; without Sky's Ley Lines or with",
                "ley.enabled=false nothing runs.").push("kisense");
        KISENSE_LEY_VISUALIZATION_LEVEL = builder
                .comment("Ki Sense level required before the chord does",
                        "anything, any vision is granted and any geometry",
                        "syncs (DMZ's sense range is 30 + 20 x level",
                        "blocks, so the default 5 sits at its 130-block",
                        "search range).")
                .defineInRange("leyVisualizationLevel", 5, 1, 100);
        KISENSE_LEY_RENDER_DISTANCE = builder
                .comment("Block radius of the gap draw's synced ley geometry",
                        "around the viewer (Sky's own vision fades out at",
                        "its fixed 320 blocks regardless of this knob).")
                .defineInRange("leyRenderDistance", 128, 32, 384);

        builder.pop();

        // A82: without SBP no backpack registers, so the keys never
        // define and the toml stays free of them; both branches assign
        // both finals (null when gated out) to keep the spec balanced.
        if (SbpGate.sbpPresent(LoaderAccess::isLoaded)) {
            builder.comment("Spatial storage backpack (M4a/A39): the stamped",
                    "ceilings the bag's dynamic size is clamped by - the stamp",
                    "IS the size (grown live, shrunk only into empty space), so",
                    "these two keys are the global maxima a stamp may reach.",
                    "Defaults: 27 = Sophisticated Backpacks' basic backpack;",
                    "7 = their netherite ceiling, the stock game's highest",
                    "upgrade count. Canon gives no numbers (flagged).")
                    .push("backpack");
            BACKPACK_MAX_STORAGE = builder
                    .comment("Ceiling for a stamped max_storage (canon",
                            "config_max_storage); range matches Sophisticated",
                            "Backpacks' own inventorySlotCount bounds.")
                    .defineInRange("maxStorage", 27, 1, 144);
            BACKPACK_MAX_UPGRADE_SLOTS = builder
                    .comment("Ceiling for a stamped max_upgrade_slots (canon",
                            "config_max_upgrade_slots); range matches",
                            "Sophisticated Backpacks' own upgradeSlotCount",
                            "bounds (0-10, their netherite tier ships 7).")
                    .defineInRange("maxUpgradeSlots", 7, 0, 10);
            builder.pop();
        } else {
            BACKPACK_MAX_STORAGE = null;
            BACKPACK_MAX_UPGRADE_SLOTS = null;
        }

        builder.comment("TP to AP conversion (canon A31/A31.2): quests and",
                "dragon wishes never pay training points - every TP a reward",
                "would have granted converts to attribute points (AP) through",
                "the DERIVED function: AP = the stat points that TP would buy",
                "on DMZ's own rising stat-cost curve (minTPCost 16, then",
                "16 + 1.25 x stats past the discount), floored at every site.",
                "An ATTRIBUTES reward of N therefore pays exactly N AP - the",
                "flat 1/16 ratio and its large-quest overshoot are gone.",
                "This scale multiplies the derived count (1.0 = pure derived",
                "behaviour; 0 = the TP half pays nothing).").push("rewards");
        AP_CONVERSION_SCALE = builder
                .comment("Scale on the derived TP-to-AP conversion.")
                .defineInRange("apConversionScale",
                        DEFAULT_AP_CONVERSION_SCALE, 0.0D, 100.0D);
        builder.pop();

        builder.comment("Dragon wishes (canon A31): the realm band each",
                "dragon's spirit-herb and beast-core wishes stamp onto the",
                "stacks they grant, as a [min, max] pair over the 12-realm",
                "ladder. Elements must be integers; the pair is clamped to",
                "1..12 with min <= max at read time (invalid pairs never",
                "reach a grant).").push("wishes");
        WISH_SHENRON_REALM_RANGE = builder
                .comment("Shenron's wish realm band (canon default: 1 to 5).")
                .defineList("shenronRealmRange", List.of(1, 5),
                        value -> value instanceof Integer);
        WISH_PORUNGA_REALM_RANGE = builder
                .comment("Porunga's wish realm band (canon default: 6 to 9).")
                .defineList("porungaRealmRange", List.of(6, 9),
                        value -> value instanceof Integer);
        WISH_PORUNGA_DAIMA_REALM_RANGE = builder
                .comment("Porunga (Daima)'s wish realm band (canon default: 6 to 9).")
                .defineList("porungaDaimaRealmRange", List.of(6, 9),
                        value -> value instanceof Integer);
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
     * The display precision: how many decimals fractional figures print
     * (issue #4 box 4). The spec is SERVER-typed, so Forge ships its bytes
     * to every joining client and both sides read one value here; the
     * render side goes through {@link DisplayPrecision} instead of this
     * class (see {@link #onConfigEvent}).
     *
     * @return the decimals (default 3, range 0-4)
     */
    public static int displayPrecisionDecimals() {
        if (!SPEC.isLoaded()) {
            return DisplayPrecision.DEFAULT;
        }
        return DISPLAY_PRECISION.get();
    }

    /**
     * Mirrors this file's value into {@link DisplayPrecision} whenever Forge
     * loads, syncs or unloads it: the login handshake delivers the server's
     * file bytes through {@code ModConfig#acceptSyncedConfig}, which fires
     * this event on the joining client, so every render formats against the
     * server's setting rather than a local file.
     *
     * @param event the config event on the mod bus
     */
    public static void onConfigEvent(ModConfigEvent event) {
        ModConfig config = event.getConfig();
        if (config.getType() == ModConfig.Type.SERVER
                && FILE_NAME.equals(config.getFileName())) {
            DisplayPrecision.setDecimals(displayPrecisionDecimals());
        }
    }

    /**
     * The base cost scale (canon A38): the factor DMZ's raw ki,
     * stamina and player-health costs are multiplied by at their
     * funnels, so the purity divisors have real magnitude to offset.
     * Neutral-purity cost = raw x this x the resource's
     * {@code costMultiplier}; a full 10.0 divisor divides it back.
     *
     * @return the base scale (default 10.0)
     */
    public static double baseCostScale() {
        if (!SPEC.isLoaded()) {
            return 10.0D;
        }
        return BASE_COST_SCALE.get();
    }

    /**
     * The ki cost multiplier at the {@code removeEnergy} funnel (ruling
     * 5): 1.5 ships a +50% baseline the KPR discount then divides.
     *
     * @return the multiplier every ki spend carries
     */
    public static double kiCostMultiplier() {
        if (!SPEC.isLoaded()) {
            return 1.5D;
        }
        return KI_COST_MULTIPLIER.get();
    }

    /**
     * The stamina cost multiplier at the {@code removeStamina} funnel
     * (ruling 5).
     *
     * @return the multiplier every stamina spend carries
     */
    public static double staminaCostMultiplier() {
        if (!SPEC.isLoaded()) {
            return 1.5D;
        }
        return STAMINA_COST_MULTIPLIER.get();
    }

    /**
     * The health cost multiplier at the player health-cost sites
     * (ruling 5).
     *
     * @return the multiplier every health cost carries
     */
    public static double healthCostMultiplier() {
        if (!SPEC.isLoaded()) {
            return 1.5D;
        }
        return HEALTH_COST_MULTIPLIER.get();
    }

    /**
     * The 7th/8th stat's anchor (ruling 4): the stat points at which
     * the cost divisor reaches its 10.0 ceiling - stat value 0 is the
     * neutral 1.0 divisor, this value is the full benefit, and the
     * scale between them is smooth.
     *
     * @return the anchor stat value (default 10000)
     */
    public static int purityStatAnchor() {
        if (!SPEC.isLoaded()) {
            return 10000;
        }
        return PURITY_STAT_ANCHOR.get();
    }

    /**
     * Canon A69: the purity divisor units one realm breakthrough
     * grants the track's purity aspect (0 disables the channel).
     *
     * @return the breakthrough grant (default 0.10)
     */
    public static double purityBreakthroughGain() {
        if (!SPEC.isLoaded()) {
            return 0.10D;
        }
        return PURITY_BREAKTHROUGH_GAIN.get();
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
     * The realm/grade multiplier per earned grade: 0.005 lands a full
     * ~120-grade ladder near x1.6 end-game (1 + 0.005 x 120), and
     * every knob above retunes that - 0 turns the factor off.
     *
     * @return the multiplier DMZ's total gains per grade earned
     */
    public static double realmMultiplierPerGrade() {
        if (!SPEC.isLoaded()) {
            return 0.005D;
        }
        return REALM_MULTIPLIER_PER_GRADE.get();
    }

    /**
     * Canon A72: the spiritual ladder's scale against the physical/
     * energy scale - the spirit factor steps by
     * {@link #realmMultiplierPerGrade()} x this value (0.5 = half the
     * other paths' per-grade gain; 0 turns the spirit boost off).
     *
     * @return the spiritual scale (default 0.5)
     */
    public static double realmSpiritualScale() {
        if (!SPEC.isLoaded()) {
            return 0.5D;
        }
        return REALM_SPIRITUAL_SCALE.get();
    }

    /**
    /**
     * Canon A79/A79.1: the points the first mortal grade costs (the
     * curve's {@code baseXp}); 100, the owner's default.
     *
     * @return the base grade cost (default 100.0)
     */
    public static double xpBaseXp() {
        if (!SPEC.isLoaded()) {
            return 100.0D;
        }
        return XP_BASE_XP.get();
    }

    /**
     * Canon A79/A79.1: the curve's growth per realm climbed - the
     * owner's 2.2 (1.0 restores a flat-per-realm ladder).
     *
     * @return the realm multiplier (default 2.2)
     */
    public static double xpRealmMultiplier() {
        if (!SPEC.isLoaded()) {
            return 2.2D;
        }
        return XP_REALM_MULTIPLIER.get();
    }

    /**
     * Canon A79/A79.2: the curve's growth per grade inside a realm -
     * 0.16 reverse-engineered from the owner's cost table (1.16^8
     * = 3.2784 fits every g=8 cell); FLAGGED: derived from the
     * table, not stated in prose.
     *
     * @return the grade step (default 0.16)
     */
    public static double xpGradeStep() {
        if (!SPEC.isLoaded()) {
            return 0.16D;
        }
        return XP_GRADE_STEP.get();
    }

    /**
     * Canon A79/A79.1: the multiplier on the divine band's grades
     * (realms 10-12; the owner's 4.0 - realm 10 grade 1 costs
     * 100 x 4 x 2.2^9 = 482,908 points).
     *
     * @return the divine jump (default 4.0)
     */
    public static double xpDivineJump() {
        if (!SPEC.isLoaded()) {
            return 4.0D;
        }
        return XP_DIVINE_JUMP.get();
    }

    /**
     * Canon A79.4.6: THE shared purity discount scale - the same
     * value divides every purity discount: the ki/stamina/health
     * cost funnels ({@code CultivationAttributes.effectiveDivisor})
     * and the A79 curve's accrual, with the stat's full value at
     * {@link #purityStatAnchor()} points (0.0000429 = the owner's
     * approved 30% discount at 10,000).
     *
     * @return the shared discount scale (default 0.0000429)
     */
    public static double purityDiscountScale() {
        if (!SPEC.isLoaded()) {
            return 0.0000429D;
        }
        return PURITY_DISCOUNT_SCALE.get();
    }

    /**
     * Canon A77.2: the TP-to-meridian ratio a technique's price
     * converts through (price = stock TP / ratio, half-up, minimum
     * 1 meridian; 0 = techniques are free).
     *
     * @return the ratio (0-1000, default 10 = 1:10)
     */
    public static int techniqueMeridianTpRatio() {
        if (!SPEC.isLoaded()) {
            return 10;
        }
        return TECHNIQUE_MERIDIAN_TP_RATIO.get();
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
     * Canon A88/A88.1: how many meridians of realm progress one stat
     * point of dynamic growth pays (1.0 = the owner's 1:1 default,
     * 0 = the channel off).
     *
     * @return the stat-growth trickle ratio (default 1.0)
     */
    public static double statTrickleRatio() {
        if (!SPEC.isLoaded()) {
            return 1.0D;
        }
        return STAT_TRICKLE_RATIO.get();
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

    /**
     * Canon A74.3: the no-time-limits knob - on, the session and daily
     * budgets read as unlimited and every time-left sentence is dropped
     * from the player-facing text; off, Sparking's stock budgets and
     * stock wording stand.
     *
     * <p>Ships {@code true} (owner ruling A74.3); {@code false}
     * restores stock behaviour.</p>
     *
     * @return whether meditation runs without time limits
     */
    public static boolean meditationNoTimeLimits() {
        return SPEC.isLoaded() && MEDITATION_NO_TIME_LIMITS.get();
    }

    /**
     * Canon A75/A75.1: whether meditation may pay inside Sparking's
     * "already training" zones (the time-chamber dimension, the Whis
     * staff dimension, gravity above 1). false restores Sparking's
     * stock block byte-for-byte.
     *
     * @return true when the training-zone block is removed (default)
     */
    public static boolean meditationAllowTrainingZones() {
        return !SPEC.isLoaded() || MEDITATION_ALLOW_TRAINING_ZONES.get();
    }

    /**
     * @return whether the feng-shui site factor runs
     */
    public static boolean fengshuiEnabled() {
        return !SPEC.isLoaded() || FENGSHUI_ENABLED.get();
    }

    /**
     * @return the cube radius of the surroundings scan
     */
    public static int fengshuiRadius() {
        if (!SPEC.isLoaded()) {
            return 4;
        }
        return FENGSHUI_RADIUS.get();
    }

    /**
     * @return ticks between score rescans for one sitter
     */
    public static int fengshuiRescanIntervalTicks() {
        if (!SPEC.isLoaded()) {
            return 100;
        }
        return FENGSHUI_RESCAN_INTERVAL_TICKS.get();
    }

    /**
     * @return the clamp floor of the composed site score
     */
    public static double fengshuiMinScore() {
        if (!SPEC.isLoaded()) {
            return 0.25D;
        }
        return FENGSHUI_MIN_SCORE.get();
    }

    /**
     * @return the clamp ceiling of the composed site score
     */
    public static double fengshuiMaxScore() {
        if (!SPEC.isLoaded()) {
            return 2.5D;
        }
        return FENGSHUI_MAX_SCORE.get();
    }

    /**
     * @return the multiplier on the feng-shui terms
     */
    public static double fengshuiScoreMultiplier() {
        if (!SPEC.isLoaded()) {
            return 1.0D;
        }
        return FENGSHUI_SCORE_MULTIPLIER.get();
    }

    /**
     * @return whether the ley site terms run (off keeps them neutral)
     */
    public static boolean leyEnabled() {
        return !SPEC.isLoaded() || LEY_ENABLED.get();
    }

    /**
     * @return the rate bonus at full ley purity
     */
    public static double leyPurityScale() {
        if (!SPEC.isLoaded()) {
            return 0.5D;
        }
        return LEY_PURITY_SCALE.get();
    }

    /**
     * @return the raw nexus energy one meditation cycle may draw
     */
    public static double leyDrawAmount() {
        if (!SPEC.isLoaded()) {
            return 1.0D;
        }
        return LEY_DRAW_AMOUNT.get();
    }

    /**
     * @return the cultivation progress bought per raw unit drawn
     */
    public static double leyConversion() {
        if (!SPEC.isLoaded()) {
            return 1.0D;
        }
        return LEY_CONVERSION.get();
    }

    /**
     * @return the raw drawn per second per funded regen
     */
    public static double leyRegenDrawPerSecond() {
        if (!SPEC.isLoaded()) {
            return 0.1D;
        }
        return LEY_REGEN_DRAW_PER_SECOND.get();
    }

    /**
     * @return ticks between ley field rescans for one sitter
     */
    public static int leyRescanTicks() {
        if (!SPEC.isLoaded()) {
            return 100;
        }
        return LEY_RESCAN_TICKS.get();
    }

    /**
     * @return the Ki Sense level the ley visualisation is gated on
     */
    public static int kiSenseLeyVisualizationLevel() {
        if (!SPEC.isLoaded()) {
            return 5;
        }
        return KISENSE_LEY_VISUALIZATION_LEVEL.get();
    }

    /**
     * @return the block radius of synced ley vision geometry
     */
    public static int kiSenseLeyRenderDistance() {
        if (!SPEC.isLoaded()) {
            return 128;
        }
        return KISENSE_LEY_RENDER_DISTANCE.get();
    }

    /**
     * @return whether the presence layer drifts the area values
     */
    public static boolean leyPresenceEnabled() {
        if (!SPEC.isLoaded()) {
            return true;
        }
        return PRESENCE_ENABLED.get();
    }

    /**
     * @return the share of the equilibrium gap one cadence step closes
     */
    public static double leyPresencePullRate() {
        if (!SPEC.isLoaded()) {
            return 0.05D;
        }
        return PRESENCE_PULL_RATE.get();
    }

    /**
     * @return the block radius that gathers presence sources
     */
    public static int leyPresenceRadius() {
        if (!SPEC.isLoaded()) {
            return 16;
        }
        return PRESENCE_RADIUS.get();
    }

    /**
     * @return ticks per presence drift step and source rescan
     */
    public static int leyPresenceCadenceTicks() {
        if (!SPEC.isLoaded()) {
            return 100;
        }
        return PRESENCE_CADENCE_TICKS.get();
    }

    /**
     * @return the equilibrium pull one player in range carries
     */
    public static double leyPresencePlayerWeight() {
        if (!SPEC.isLoaded()) {
            return 1.0D;
        }
        return PRESENCE_PLAYER_WEIGHT.get();
    }

    /**
     * @return the equilibrium pull one spirit beast carries
     */
    public static double leyPresenceBeastWeight() {
        if (!SPEC.isLoaded()) {
            return 1.0D;
        }
        return PRESENCE_BEAST_WEIGHT.get();
    }

    /**
     * @return the equilibrium pull one spirit herb carries
     */
    public static double leyPresenceHerbWeight() {
        if (!SPEC.isLoaded()) {
            return 1.0D;
        }
        return PRESENCE_HERB_WEIGHT.get();
    }

    /**
     * @return whether a source below the area may pull it down
     */
    public static boolean leyPresenceBidirectional() {
        if (!SPEC.isLoaded()) {
            return true;
        }
        return PRESENCE_BIDIRECTIONAL.get();
    }

    /**
     * @return the expected spirit herb attempts per chunk at full field
     */
    public static double leySpawnHerbAttemptsPerChunk() {
        if (!SPEC.isLoaded()) {
            return 1.0D;
        }
        return LEY_SPAWN_HERB_ATTEMPTS.get();
    }

    /**
     * @return the spirit beast promotion chance per natural spawn
     */
    public static double leySpawnBeastChance() {
        if (!SPEC.isLoaded()) {
            return 0.01D;
        }
        return LEY_SPAWN_BEAST_CHANCE.get();
    }

    /**
     * @return the curve exponent applied to the site's quantity
     */
    public static double leySpawnQuantityExponent() {
        if (!SPEC.isLoaded()) {
            return 1.0D;
        }
        return LEY_SPAWN_QUANTITY_EXPONENT.get();
    }

    /**
     * @return the spawn-rate bonus at full ley purity
     */
    public static double leySpawnPurityScale() {
        if (!SPEC.isLoaded()) {
            return 0.5D;
        }
        return LEY_SPAWN_PURITY_SCALE.get();
    }

    /**
     * @return what an unreadable ley read pays (false = no spirit spawns)
     */
    public static boolean leySpawnStockFallback() {
        if (!SPEC.isLoaded()) {
            return false;
        }
        return LEY_SPAWN_STOCK_FALLBACK.get();
    }

    /**
     * @return whether the realm/grade growth throttle runs on stamped herbs
     */
    public static boolean herbGrowthEnabled() {
        return !SPEC.isLoaded() || HERB_GROWTH_ENABLED.get();
    }

    /**
     * @return the growth attempts one age step costs at realm 1 / grade 1
     */
    public static double herbGrowthIntervalBase() {
        if (!SPEC.isLoaded()) {
            return 1.0D;
        }
        return HERB_GROWTH_INTERVAL_BASE.get();
    }

    /**
     * @return the extra attempts multiplier per realm above 1
     */
    public static double herbGrowthPerRealm() {
        if (!SPEC.isLoaded()) {
            return 0.5D;
        }
        return HERB_GROWTH_PER_REALM.get();
    }

    /**
     * @return the extra attempts multiplier per grade above 1
     */
    public static double herbGrowthPerGrade() {
        if (!SPEC.isLoaded()) {
            return 0.25D;
        }
        return HERB_GROWTH_PER_GRADE.get();
    }

    /**
     * @return whether stamped herbs accrue realm and grade from leylines
     */
    public static boolean herbAccrualEnabled() {
        return !SPEC.isLoaded() || HERB_ACCRUAL_ENABLED.get();
    }

    /**
     * @return ticks between ley accrual reads for one stamped herb
     */
    public static int herbAccrualIntervalTicks() {
        if (!SPEC.isLoaded()) {
            return 1200;
        }
        return HERB_ACCRUAL_INTERVAL_TICKS.get();
    }

    /**
     * @return the ladder steps one accrual read buys at quantity 1 / purity 0
     */
    public static double herbAccrualBaseRate() {
        if (!SPEC.isLoaded()) {
            return 0.10D;
        }
        return HERB_ACCRUAL_BASE_RATE.get();
    }

    /**
     * @return the curve the site's quantity is raised to before gating accrual
     */
    public static double herbAccrualQuantityExponent() {
        if (!SPEC.isLoaded()) {
            return 1.0D;
        }
        return HERB_ACCRUAL_QUANTITY_EXPONENT.get();
    }

    /**
     * @return the accrual bonus at full ley purity, on top of 1.0
     */
    public static double herbAccrualPurityScale() {
        if (!SPEC.isLoaded()) {
            return 0.5D;
        }
        return HERB_ACCRUAL_PURITY_SCALE.get();
    }

    /**
     * The A66 mining-drop chance (canon A66.1: ships at 1%).
     *
     * @return the chance a mined source ore drops a spirit ore
     */
    public static double spiritOreDropChance() {
        if (!SPEC.isLoaded()) {
            return 0.01D;
        }
        return SPIRIT_ORE_DROP_CHANCE.get();
    }

    /**
     * @return whether the world trickle sources pay
     */
    public static boolean trickleEnabled() {
        return !SPEC.isLoaded() || TRICKLE_ENABLED.get();
    }

    /**
     * @return the multiplier on every trickle payout
     */
    public static double trickleRateMultiplier() {
        if (!SPEC.isLoaded()) {
            return 1.0D;
        }
        return TRICKLE_RATE_MULTIPLIER.get();
    }

    /**
     * The entity id {@code /cultivation beast spawn} summons when the
     * species argument is omitted; the spawn-roll milestone owns the real
     * per-species weights later.
     *
     * @return the configured default spirit beast species
     */
    public static String spiritVariantsDefaultSpecies() {
        if (!SPEC.isLoaded()) {
            return "dragonminez:sabertooth";
        }
        return SPIRIT_VARIANTS_DEFAULT_SPECIES.get();
    }

    /**
     * A97.3 retarget: the first REALM that pays the permanent gain
     * (key renamed from {@code highGradeThreshold}; default unchanged).
     *
     * @return the first herb realm that pays the permanent gain
     */
    public static int herbHighRealmThreshold() {
        if (!SPEC.isLoaded()) {
            return 5;
        }
        return HERB_HIGH_REALM_THRESHOLD.get();
    }

    /**
     * @return buff seconds for a realm-1 herb
     */
    public static double herbTempBaseSeconds() {
        if (!SPEC.isLoaded()) {
            return 30.0D;
        }
        return HERB_TEMP_BASE_SECONDS.get();
    }

    /**
     * A97.3 retarget: extra buff seconds per REALM above 1 (key
     * renamed from {@code tempSecondsPerGrade}; default unchanged).
     *
     * @return extra buff seconds per realm above 1
     */
    public static double herbTempSecondsPerRealm() {
        if (!SPEC.isLoaded()) {
            return 15.0D;
        }
        return HERB_TEMP_SECONDS_PER_REALM.get();
    }

    /**
     * @return extra duration fraction per stamped herb realm stage
     */
    public static double herbTempRealmStep() {
        if (!SPEC.isLoaded()) {
            return 0.25D;
        }
        return HERB_TEMP_REALM_STEP.get();
    }

    /**
     * A97.3 retarget: FLAG - the key still reads "PerGrade" but the
     * grade axis is gone; it now scales realm steps beside
     * {@link #herbTempAmplifierPerRealm()}.
     *
     * @return the buff amplifier step (per realm now)
     */
    public static double herbTempAmplifierPerGrade() {
        if (!SPEC.isLoaded()) {
            return 0.5D;
        }
        return HERB_TEMP_AMPLIFIER_PER_GRADE.get();
    }

    /**
     * @return buff amplifier per stamped herb realm stage
     */
    public static double herbTempAmplifierPerRealm() {
        if (!SPEC.isLoaded()) {
            return 0.25D;
        }
        return HERB_TEMP_AMPLIFIER_PER_REALM.get();
    }

    /**
     * @return the highest buff amplifier a herb may reach
     */
    public static int herbTempAmplifierCap() {
        if (!SPEC.isLoaded()) {
            return 3;
        }
        return HERB_TEMP_AMPLIFIER_CAP.get();
    }

    /**
     * @return aspect points the threshold realm's first herb grants
     */
    public static double herbPermanentBaseGain() {
        if (!SPEC.isLoaded()) {
            return 0.30D;
        }
        return HERB_PERMANENT_BASE_GAIN.get();
    }

    /**
     * A97.3 retarget: extra gain fraction per REALM above the
     * threshold (key renamed from {@code permanentGradeStep}; default
     * unchanged).
     *
     * @return extra gain fraction per realm above the threshold
     */
    public static double herbPermanentRealmStep() {
        if (!SPEC.isLoaded()) {
            return 0.25D;
        }
        return HERB_PERMANENT_REALM_STEP.get();
    }

    /**
     * @return the diminishing-returns step per earlier permanent herb
     */
    public static double herbPermanentDiminishStep() {
        if (!SPEC.isLoaded()) {
            return 0.25D;
        }
        return HERB_PERMANENT_DIMINISH_STEP.get();
    }

    /**
     * @return the lifetime cap of herb-granted aspect points per player
     */
    public static double herbPermanentTotalCap() {
        if (!SPEC.isLoaded()) {
            return 5.0D;
        }
        return HERB_PERMANENT_TOTAL_CAP.get();
    }

    /**
     * @return whether spirit beasts age, promote and re-derive their stats
     */
    public static boolean beastGrowthEnabled() {
        return !SPEC.isLoaded() || BEAST_GROWTH_ENABLED.get();
    }

    /**
     * @return the ticks between one beast's aging steps
     */
    public static int beastAgeIntervalTicks() {
        if (!SPEC.isLoaded()) {
            return 20;
        }
        return BEAST_AGE_INTERVAL.get();
    }

    /**
     * A97.3 renamed the axis: the ticks one REALM step costs at
     * realm 1 (key {@code gradeUpTicks} kept, numbers unchanged).
     *
     * @return the ticks one realm step costs at realm 1
     */
    public static double beastGradeUpTicks() {
        if (!SPEC.isLoaded()) {
            return 24000.0D;
        }
        return BEAST_GRADE_UP_TICKS.get();
    }

    /**
     * A97.3 renamed the axis: the multiplier each further REALM
     * applies to the step cost (key kept).
     *
     * @return the multiplier each further realm applies to the step cost
     */
    public static double beastGradeUpScale() {
        if (!SPEC.isLoaded()) {
            return 1.5D;
        }
        return BEAST_GRADE_UP_SCALE.get();
    }

    /**
     * @return the battle-power stat share each growth point adds
     */
    public static double beastStatPerGrowth() {
        if (!SPEC.isLoaded()) {
            return 0.1D;
        }
        return BEAST_STAT_PER_GROWTH.get();
    }

    /**
     * @return whether a spirit beast's kills bank growth
     */
    public static boolean beastPredatorEnabled() {
        return !SPEC.isLoaded() || BEAST_PREDATOR_ENABLED.get();
    }

    /**
     * @return the progress a kill at equal power banks
     */
    public static double beastPredatorGain() {
        if (!SPEC.isLoaded()) {
            return 0.15D;
        }
        return BEAST_PREDATOR_GAIN.get();
    }

    /**
     * @return the share of the base a far-weaker victim still pays
     */
    public static double beastPredatorWeakFloor() {
        if (!SPEC.isLoaded()) {
            return 0.1D;
        }
        return BEAST_PREDATOR_FLOOR.get();
    }

    /**
     * @return the highest victim-power share a kill may count
     */
    public static double beastPredatorMaxRatio() {
        if (!SPEC.isLoaded()) {
            return 3.0D;
        }
        return BEAST_PREDATOR_MAX_RATIO.get();
    }

    /**
     * @return whether a spirit beast's death rolls for a core drop
     */
    public static boolean beastCoreDrops() {
        return !SPEC.isLoaded() || BEAST_CORE_DROPS.get();
    }

    /**
     * The per-class drop chances, mortal first through divine last; a
     * malformed row falls back to the shipped list rather than dropping
     * nothing (or everything) by accident.
     *
     * @return the configured chances, never null
     */
    public static List<Double> beastCoreDropChances() {
        if (!SPEC.isLoaded()) {
            return DEFAULT_CORE_DROP_CHANCES;
        }
        List<? extends Double> chances = BEAST_CORE_CHANCES.get();
        return chances == null || chances.size() != DEFAULT_CORE_DROP_CHANCES.size()
                ? DEFAULT_CORE_DROP_CHANCES : List.copyOf(chances);
    }

    /**
     * @return the richness a core gains per in-game day of age
     */
    public static double beastCoreRichnessPerDay() {
        if (!SPEC.isLoaded()) {
            return 0.1D;
        }
        return BEAST_CORE_RICHNESS_PER_DAY.get();
    }

    /**
     * @return the richness a core gains per full within-grade point
     */
    public static double beastCoreRichnessPerProgress() {
        if (!SPEC.isLoaded()) {
            return 0.25D;
        }
        return BEAST_CORE_RICHNESS_PER_PROGRESS.get();
    }

    /**
     * @return the ceiling on the core richness multiplier
     */
    public static double beastCoreRichnessCap() {
        if (!SPEC.isLoaded()) {
            return 3.0D;
        }
        return BEAST_CORE_RICHNESS_CAP.get();
    }

    /**
     * The stamped {@code max_storage} ceiling for the spatial storage
     * backpack (canon {@code config_max_storage}); M4b clamps every
     * stamped value to this at the stamping moment. A82: without SBP
     * the keys never define, so the shipped default answers instead.
     *
     * @return the highest max_storage a stamp may write
     */
    public static int backpackMaxStorage() {
        if (BACKPACK_MAX_STORAGE == null || !SPEC.isLoaded()) {
            return 27;
        }
        return BACKPACK_MAX_STORAGE.get();
    }

    /**
     * The stamped {@code max_upgrade_slots} ceiling for the spatial
     * storage backpack (canon {@code config_max_upgrade_slots}). A82:
     * without SBP the keys never define, so the default answers.
     *
     * @return the highest max_upgrade_slots a stamp may write
     */
    public static int backpackMaxUpgradeSlots() {
        if (BACKPACK_MAX_UPGRADE_SLOTS == null || !SPEC.isLoaded()) {
            return 7;
        }
        return BACKPACK_MAX_UPGRADE_SLOTS.get();
    }

    /**
     * The scale on the derived TP-to-AP conversion (canon A31.2): the
     * function itself derives AP from the reward's TP magnitude and
     * DMZ's cost curve; this only nudges the result (1.0 = pure derived
     * behaviour, 0 = the TP half pays nothing).
     *
     * @return the multiplier applied to the derived AP count
     */
    public static double apConversionScale() {
        if (!SPEC.isLoaded()) {
            return DEFAULT_AP_CONVERSION_SCALE;
        }
        return AP_CONVERSION_SCALE.get();
    }

    /**
     * The raw realm band configured for a dragon's material wishes
     * (canon A31); clamping to a legal pair is {@code DragonWishRealms}'
     * job, this accessor only reads the file value or the default.
     *
     * @param dragonId {@code shenron}, {@code porunga} or {@code porunga_daima}
     * @return the configured [min, max] pair, never null
     * @throws IllegalArgumentException on an unknown dragon id
     */
    public static List<? extends Integer> wishRealmRange(String dragonId) {
        ForgeConfigSpec.ConfigValue<List<? extends Integer>> value =
                switch (dragonId) {
                    case "shenron" -> WISH_SHENRON_REALM_RANGE;
                    case "porunga" -> WISH_PORUNGA_REALM_RANGE;
                    case "porunga_daima" -> WISH_PORUNGA_DAIMA_REALM_RANGE;
                    default -> null;
                };
        if (value == null) {
            throw new IllegalArgumentException("unknown dragon id: " + dragonId);
        }
        if (!SPEC.isLoaded()) {
            return defaultWishRealmRange(dragonId);
        }
        List<? extends Integer> raw = value.get();
        return raw == null || raw.size() != 2
                ? defaultWishRealmRange(dragonId) : raw;
    }

    /**
     * The canon A31 band for a dragon, used whenever the server config
     * has not loaded (or a file carried a malformed pair).
     *
     * @param dragonId the dragon whose defaults are wanted
     * @return the shipped [min, max] pair
     */
    private static List<? extends Integer> defaultWishRealmRange(String dragonId) {
        return switch (dragonId) {
            case "porunga", "porunga_daima" -> List.of(6, 9);
            case "shenron" -> List.of(1, 5);
            default -> throw new IllegalArgumentException("unknown dragon id: " + dragonId);
        };
    }

    /**
     * @return the research points that tip one alchemy tier
     */
    public static double focusResearchCost() {
        if (!SPEC.isLoaded()) {
            return 5.0D;
        }
        return FOCUS_RESEARCH_COST.get();
    }

    /**
     * @return the multiplier on the form-mastery share
     */
    public static double focusFormYield() {
        if (!SPEC.isLoaded()) {
            return 1.0D;
        }
        return FOCUS_FORM_YIELD.get();
    }

    /**
     * @param aspectId the aspect id ({@code str} ... {@code ki_purity})
     * @return that aspect focus's base yield per cycle
     */
    public static double focusAspectYield(String aspectId) {
        ForgeConfigSpec.DoubleValue value = FOCUS_ASPECT_YIELDS.get(aspectId);
        if (value == null || !SPEC.isLoaded()) {
            return 0.05D;
        }
        return value.get();
    }

    /**
     * @param stage the meditation stage (0..4, clamped)
     * @return the aura's primary colour for that stage
     */
    public static int auraStagePrimary(int stage) {
        List<? extends Integer> colors = SPEC.isLoaded()
                ? AURA_STAGE_PRIMARY.get()
                : List.of(0xFFB8E4FF, 0xFF4FA8FF, 0xFFA87BFF,
                        0xFFFFC94F, 0xFFFFD336);
        return colors.get(Math.max(0, Math.min(stage, colors.size() - 1)));
    }

    /**
     * @param stage the meditation stage (0..4, clamped)
     * @return the aura's secondary (gradient partner) colour
     */
    public static int auraStageSecondary(int stage) {
        List<? extends Integer> colors = SPEC.isLoaded()
                ? AURA_STAGE_SECONDARY.get()
                : List.of(0xFF4A7FD4, 0xFF1C4FA8, 0xFF4B2FA8,
                        0xFFB87A14, 0xFFFF3636);
        return colors.get(Math.max(0, Math.min(stage, colors.size() - 1)));
    }

    /**
     * @return the fraction of maximum outline intensity at the Calm stage
     */
    public static double auraIntensityFloor() {
        if (!SPEC.isLoaded()) {
            return 0.05D;
        }
        return AURA_INTENSITY_FLOOR.get();
    }

    /**
     * @return the Transcendent-stage outline thickness (SSG's value)
     */
    public static double auraMaxThickness() {
        if (!SPEC.isLoaded()) {
            return 2.5D;
        }
        return AURA_MAX_THICKNESS.get();
    }

    /**
     * @return the Transcendent-stage fire intensity (SSG's value)
     */
    public static double auraMaxFire() {
        if (!SPEC.isLoaded()) {
            return 1.0D;
        }
        return AURA_MAX_FIRE.get();
    }

    /**
     * @return the Transcendent-stage body glow (SSG's value)
     */
    public static double auraMaxGlow() {
        if (!SPEC.isLoaded()) {
            return 0.6D;
        }
        return AURA_MAX_GLOW.get();
    }

    /**
     * @return the aura's fade in/out duration in seconds
     */
    public static double auraFadeSeconds() {
        if (!SPEC.isLoaded()) {
            return 5.0D;
        }
        return AURA_FADE_SECONDS.get();
    }

    /**
     * @return whether meditation pills consume and boost at all
     */
    public static boolean pillsEnabled() {
        return !SPEC.isLoaded() || PILLS_ENABLED.get();
    }

    /**
     * @return the boost seconds of an unstamped pill
     */
    public static double pillsBaseDurationSeconds() {
        if (!SPEC.isLoaded()) {
            return 300.0D;
        }
        return PILLS_BASE_DURATION_SECONDS.get();
    }

    /**
     * @return the extra duration fraction per stamped pill_realm
     */
    public static double pillsDurationRealmStep() {
        if (!SPEC.isLoaded()) {
            return 0.25D;
        }
        return PILLS_DURATION_REALM_STEP.get();
    }

    /**
     * @return the highest stamped pill_realm that counts
     */
    public static int pillsRealmCap() {
        if (!SPEC.isLoaded()) {
            return 10;
        }
        return PILLS_REALM_CAP.get();
    }

    /**
     * @return the hard ceiling on boosted seconds
     */
    public static double pillsMaxDurationSeconds() {
        if (!SPEC.isLoaded()) {
            return 3600.0D;
        }
        return PILLS_MAX_DURATION_SECONDS.get();
    }

    /**
     * @return the yield bonus of an unstamped pill at purity 0.5
     */
    public static double pillsBasePotency() {
        if (!SPEC.isLoaded()) {
            return 0.35D;
        }
        return PILLS_BASE_POTENCY.get();
    }

    /**
     * @return the extra potency fraction per crafter_spirit_rank
     */
    public static double pillsPotencyGradeStep() {
        if (!SPEC.isLoaded()) {
            return 0.08D;
        }
        return PILLS_POTENCY_GRADE_STEP.get();
    }

    /**
     * @return the highest stamped crafter_spirit_rank that counts
     */
    public static int pillsGradeCap() {
        if (!SPEC.isLoaded()) {
            return 9;
        }
        return PILLS_GRADE_CAP.get();
    }

    /**
     * @return the hard ceiling on the pill yield multiplier
     */
    public static double pillsMaxPotencyMultiplier() {
        if (!SPEC.isLoaded()) {
            return 3.0D;
        }
        return PILLS_MAX_POTENCY_MULTIPLIER.get();
    }

    /**
     * The config ceiling of one pouch capacity category (canon A71):
     * ONE shared value now backs every category of the gem, materials
     * and pill pouches - the value a stamped {@code max_*_capacity}
     * may never exceed, and the cap an unstamped pouch (creative tab /
     * pre-M6) reads instead.
     *
     * @param category the capacity category (all share the A71 ceiling)
     * @return the configured shared ceiling
     */
    public static int maxCapacity(PouchCategory category) {
        // A71: one shared ceiling for every category of the three
        // pouches; the parameter names which pouch side asks.
        if (!SPEC.isLoaded()) {
            return SHARED_POUCH_DEFAULT;
        }
        return MAX_POUCH_CAPACITY.get();
    }

    /**
     * @return the Pill Bag senzu-bean ceiling (canon A3.1 key)
     */
    public static int maxBeanCapacity() {
        return maxCapacity(PouchCategory.BEAN);
    }

    /**
     * @return the Pill Bag alchemy-pill ceiling (canon A3.1 key)
     */
    public static int maxPillCapacity() {
        return maxCapacity(PouchCategory.PILL);
    }

    /**
     * @return the Materials Pouch spirit-herb ceiling (canon A3.1 key)
     */
    public static int maxHerbCapacity() {
        return maxCapacity(PouchCategory.HERB);
    }

    /**
     * @return the Materials Pouch beast-core ceiling (canon A3.1 key)
     */
    public static int maxCoreCapacity() {
        return maxCapacity(PouchCategory.CORE);
    }

    /**
     * @return the Materials Pouch rarity-material ceiling (canon A3.1 key)
     */
    public static int maxRarityMaterialCapacity() {
        return maxCapacity(PouchCategory.RARITY_MATERIAL);
    }

    /**
     * @return the gem-pouch ceiling (canon A3.1 key, A9.1 pouch)
     */
    public static int maxGemCapacity() {
        return maxCapacity(PouchCategory.GEM);
    }

    /**
     * @return the seconds of one realm-colour to stage-colour breath
     */
    public static double auraOscillateSeconds() {
        if (!SPEC.isLoaded()) {
            return 4.0D;
        }
        return AURA_OSCILLATE_SECONDS.get();
    }
}
//?}
