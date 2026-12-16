package org.bitwisemadness.dragonminezcultivation.storage;

/**
 * The pure slot-lock predicates behind the spatial backpack's stamped
 * locks (canon line 10): a slot at or above its bag's current_* value is
 * locked for insertion and flagged in the GUI. Loader-neutral and
 * Minecraft-free so the unit suite grades exactly what the mixins call.
 */
public final class BackpackSlotLock {

    /** Stamped-NBT absent: the bag is unstamped and behaves vanilla. */
    public static final int UNSTAMPED = -1;

    private BackpackSlotLock() {
    }

    /**
     * @param slot the inventory slot index being tested
     * @param currentStorage the bag's stamped {@code current_storage},
     *                       or {@link #UNSTAMPED} when unstamped
     * @return true when the slot must refuse new items - never truncates
     *         or drops what is already there (extraction stays open)
     */
    public static boolean inventorySlotLocked(int slot, int currentStorage) {
        return currentStorage >= 0 && slot >= currentStorage;
    }

    /**
     * @param slot the upgrade slot index being tested
     * @param currentUpgradeSlots the bag's stamped
     *                            {@code current_upgrade_slots}, or
     *                            {@link #UNSTAMPED} when unstamped
     * @return true when the slot must refuse new upgrades
     */
    public static boolean upgradeSlotLocked(int slot, int currentUpgradeSlots) {
        return currentUpgradeSlots >= 0 && slot >= currentUpgradeSlots;
    }
}
