//? if forge {
package org.bitwisemadness.dragonminezcultivation.storage;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.item.PouchCategory;
import org.bitwisemadness.dragonminezcultivation.item.TabMatrix;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * Every stamped NBT key the alchemy items carry - the single server-side
 * source of truth (canons A1, A3.1, A7, A11, A12, A16).
 *
 * <p>{@link #SPIRIT_RANK}, {@link #POUCH_GRADE}, {@link #PURITY} and
 * {@link #INFUSION_TYPE} duplicate four constants the client-side
 * {@code AlchemyTintHelper} owns; the tint helper stays untouched (flag
 * decision) and this class is what stamping reads and writes. The
 * {@code grade}/{@code bloodline_class}/{@code realm_stage}/
 * {@code energy_*}/{@code source_species} keys mirror the spirit-variant
 * slice's {@code SpiritStamps} (not on this base) and fold into it when
 * the slices merge.</p>
 */
public final class PouchTags {

    /** Pill grade, int 1-9 on the unified ladder (A23); stamped for A16 rarity (A26 tint reads the realm). */
    public static final String SPIRIT_RANK = "crafter_spirit_rank";
    /** Pouch grade, int 1-9 on the unified ladder (A23); stamped for A16 rarity (A26 tint reads the realm). */
    public static final String POUCH_GRADE = "pouch_grade";
    /** Pill/bean purity, float 0-1, default 0.5 (canon A7). */
    public static final String PURITY = "purity";
    /** Infusion currency, string {@code KI}/{@code DEMONIC}; layer1 trim (A7). */
    public static final String INFUSION_TYPE = "infusion_type";
    /** The {@code KI} infusion currency. */
    public static final String INFUSION_KI = "KI";
    /** The {@code DEMONIC} infusion currency. */
    public static final String INFUSION_DEMONIC = "DEMONIC";

    /**
     * A37/A37.1's infusion-to-path map off a live stack: demonic
     * infusion is the PHYSICAL (body) path, ki - and an unstamped
     * stack, which tints ki - is the ENERGY path. The spiritual path
     * is never reached by an infusion (A37.1). This is the tooltip
     * side's reading of the same rule the client tint applies.
     *
     * @param stack the stamped stack (pouch or artifact)
     * @return the path the stack's infusion maps to
     */
    public static Track infusionPath(ItemStack stack) {
        return pathOf(infusionType(stack));
    }

    /**
     * The pure string form of A37's map, kept free of item state so
     * the unit suite pins the rule headless: {@code DEMONIC} reads
     * PHYSICAL, everything else (ki, empty, unknown) reads ENERGY -
     * the same default the pouch tint colours by.
     *
     * @param infusionType the stamped currency, may be null
     * @return the mapped path
     */
    public static Track pathOf(String infusionType) {
        return INFUSION_DEMONIC.equals(infusionType) ? Track.PHYSICAL
                : Track.ENERGY;
    }
    /** Accrual ledger toward capacity expansion; canon names it, M5 grows it. */
    public static final String GROWTH_XP = "growth_xp";
    /** Pill realm stage on its path's ladder (canon A11; key name flagged). */
    public static final String PILL_REALM = "pill_realm";
    /** Pouch realm stage on its displaying ladder (canon A12; A89: ki = energy, demonic = body; key name flagged). */
    public static final String POUCH_REALM = "pouch_realm";
    /** Spirit-carrier realm stage; mirror of the spirit slice's key (issue #2). */
    public static final String REALM_STAGE = "realm_stage";
    /**
     * RETIRED (A97): mirror of {@link SpiritStamps#GRADE} - the five
     * families no longer stamp a grade, and no reader consults this
     * key. Kept as the key's name so tests can pin its absence.
     */
    public static final String SPIRIT_GRADE = "grade";
    /** Bloodline class string; mirror of the spirit slice's key (issue #2). */
    public static final String BLOODLINE_CLASS = "bloodline_class";
    /** Stored energy float; mirror of the spirit slice's key (issue #2). */
    public static final String ENERGY_AMOUNT = "energy_amount";
    /** Energy concentration float; mirror of the spirit slice's key (issue #2). */
    public static final String ENERGY_DENSITY = "energy_density";
    /** The DMZ plant a spirit herb came from; mirror of SpiritStamps (issue #2). */
    public static final String SOURCE_SPECIES = "source_species";
    /** The vanilla bundle contents list (read by the capacity account). */
    public static final String CONTENTS = "Items";

    private PouchTags() {
    }

    /**
     * @param category the capacity category
     * @return the stamped ceiling key ({@code max_bean_capacity})
     */
    public static String maxKey(PouchCategory category) {
        return category.maxKey();
    }

    /**
     * @param category the capacity category
     * @return the unlocked cap key ({@code current_bean_capacity})
     */
    public static String currentKey(PouchCategory category) {
        return category.currentKey();
    }

    /**
     * @param pouch the pouch stack
     * @return the stamped grade, 0 when unstamped (the tint's default)
     */
    public static int pouchGrade(ItemStack pouch) {
        CompoundTag tag = pouch.getTag();
        return tag != null && tag.contains(POUCH_GRADE) ? tag.getInt(POUCH_GRADE) : 0;
    }

    /**
     * @param pouch the pouch stack
     * @param grade the grade to stamp, clamped to the unified 1-9 band (A23)
     */
    public static void setPouchGrade(ItemStack pouch, int grade) {
        pouch.getOrCreateTag().putInt(POUCH_GRADE,
                Mth.clamp(grade, TabMatrix.GRADE_MIN, TabMatrix.GRADE_MAX));
    }

    /**
     * @param pouch the pouch stack
     * @return the stamped infusion currency, {@code KI} when unstamped
     */
    public static String infusionType(ItemStack pouch) {
        CompoundTag tag = pouch.getTag();
        if (tag == null) {
            return INFUSION_KI;
        }
        String type = tag.getString(INFUSION_TYPE);
        return type.isEmpty() ? INFUSION_KI : type;
    }

    /**
     * Stamps the infusion currency; unknown values are logged and skipped
     * (house rule: malformed input never crashes).
     *
     * @param pouch the pouch stack
     * @param type {@code KI} or {@code DEMONIC}
     */
    public static void setInfusionType(ItemStack pouch, String type) {
        if (!INFUSION_KI.equals(type) && !INFUSION_DEMONIC.equals(type)) {
            DragonMineZCultivation.LOGGER.warn(
                    "Skipping infusion stamp: unknown type '{}'", type);
            return;
        }
        pouch.getOrCreateTag().putString(INFUSION_TYPE, type);
    }

    /**
     * @param pouch the pouch stack
     * @return the accrued growth ledger, 0 when unstamped
     */
    public static float growthXp(ItemStack pouch) {
        CompoundTag tag = pouch.getTag();
        return tag != null && tag.contains(GROWTH_XP) ? tag.getFloat(GROWTH_XP) : 0.0F;
    }

    /**
     * @param pouch the pouch stack
     * @param amount the non-positive-excluded accrual to add
     */
    public static void addGrowthXp(ItemStack pouch, float amount) {
        if (amount <= 0.0F) {
            return;
        }
        CompoundTag tag = pouch.getOrCreateTag();
        tag.putFloat(GROWTH_XP, growthXp(pouch) + amount);
    }

    /**
     * @param pouch the pouch stack
     * @param category the capacity category
     * @return the stamped ceiling, -1 when unstamped
     */
    public static int maxCapacity(ItemStack pouch, PouchCategory category) {
        return intCapacity(pouch, maxKey(category));
    }

    /**
     * @param pouch the pouch stack
     * @param category the capacity category
     * @return the unlocked cap, -1 when unstamped (the config fallback's signal)
     */
    public static int currentCapacity(ItemStack pouch, PouchCategory category) {
        return intCapacity(pouch, currentKey(category));
    }

    /**
     * Writes one category's stamped pair; M6 stamps, M1 only reads.
     *
     * @param pouch the pouch stack
     * @param category the capacity category
     * @param max the stamped ceiling (at most the config key)
     * @param current the starting unlocked cap (below the ceiling)
     */
    public static void stampCapacity(ItemStack pouch, PouchCategory category,
                                     int max, int current) {
        CompoundTag tag = pouch.getOrCreateTag();
        tag.putInt(maxKey(category), max);
        tag.putInt(currentKey(category), current);
    }

    private static int intCapacity(ItemStack pouch, String key) {
        CompoundTag tag = pouch.getTag();
        return tag != null && tag.contains(key) ? tag.getInt(key) : -1;
    }
}
//?}
