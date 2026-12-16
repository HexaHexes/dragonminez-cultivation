package org.bitwisemadness.dragonminezcultivation.storage;

/**
 * Stamped NBT keys for the Spatial Storage Backpack (canon A1/verbatim
 * line 9): every key lives at the root of the backpack stack's tag, the
 * same placement the pouches use, so the item and placed-block forms read
 * one copy of the data.
 *
 * <p>Sophisticated Backpacks owns the neighbouring root keys
 * ({@code inventory}, {@code upgradeInventory}, {@code backpackContents},
 * {@code contentsUuid}, {@code clothColor}, {@code borderColor},
 * {@code inventorySlots}, {@code upgradeSlots}, {@code sortBy},
 * {@code openTabId}, ...) - none of the names below collide with them, so
 * stamping never clobbers SBP's own data and vice versa. This class is
 * the single source of truth for the strings; {@code AlchemyTintHelper}
 * already names {@code pouch_grade} and {@code infusion_type} for the
 * client tint (flag: shared-constant consolidation is M1's pouch call).</p>
 */
public final class BackpackTags {

    /** Stamped grade, int 0-5; layer0 tint colour (A7 ladder). */
    public static final String POUCH_GRADE = "pouch_grade";

    /** Stamped inventory ceiling, int; <= config {@code maxStorage}. */
    public static final String MAX_STORAGE = "max_storage";

    /** Unlocked slot count, int; locks slots >= this value (M4b stamps). */
    public static final String CURRENT_STORAGE = "current_storage";

    /** Stamped upgrade-slot ceiling, int; <= config {@code maxUpgradeSlots}. */
    public static final String MAX_UPGRADE_SLOTS = "max_upgrade_slots";

    /** Unlocked upgrade-slot count, int; locks slots >= this (M4b stamps). */
    public static final String CURRENT_UPGRADE_SLOTS = "current_upgrade_slots";

    /** {@code KI} or {@code DEMONIC}; layer1 trim colour and M5 currency. */
    public static final String INFUSION_TYPE = "infusion_type";

    /** Accrual toward expansion (M5); type unstated in canon - int (flag). */
    public static final String GROWTH_XP = "growth_xp";

    private BackpackTags() {
    }
}
