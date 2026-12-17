package org.bitwisemadness.dragonminezcultivation.item;

import java.util.Locale;

/**
 * One stamped capacity category inside a pouch (canon A3.1: a folded
 * pouch carries one {@code max_*_capacity} / {@code current_*_capacity}
 * NBT pair per category it holds). The lower-case name is the NBT key
 * segment, so {@link #RARITY_MATERIAL} owns {@code max_rarity_material_capacity}.
 *
 * <p>Loader-neutral on purpose: only the key strings live here, so the
 * unit suite can exercise the whole storage table without a game runtime.</p>
 */
public enum PouchCategory {
    /** Graded DMZ senzu beans (Pill Bag, canon A1). */
    BEAN,
    /** Non-Senzu alchemy pills (Pill Bag, canon A1). */
    PILL,
    /** Spirit herbs (Materials Pouch, canon A2). */
    HERB,
    /** Beast cores (Materials Pouch, canon A2). */
    CORE,
    /** Liquid Essence (Materials Pouch, canons A62/A64). */
    LIQUID_ESSENCE,
    /** Spirit ore (Materials Pouch, canons A63/A64). */
    SPIRIT_ORE,
    /** Spirit ingots (Materials Pouch, canons A63/A64). */
    SPIRIT_INGOT,
    /** Apotheosis rarity materials (Gem Pouch, canon A64 - moved from the Materials Pouch). */
    RARITY_MATERIAL,
    /** Apotheosis gems (Gem Pouch, canon A9.1). */
    GEM;

    private final String key = name().toLowerCase(Locale.ROOT);

    /**
     * @return the NBT key segment for this category ({@code bean}, {@code rarity_material})
     */
    public String key() {
        return key;
    }

    /**
     * @return the stamped ceiling key for this category ({@code max_bean_capacity})
     */
    public String maxKey() {
        return "max_" + key + "_capacity";
    }

    /**
     * @return the unlocked cap key for this category ({@code current_bean_capacity})
     */
    public String currentKey() {
        return "current_" + key + "_capacity";
    }
}
