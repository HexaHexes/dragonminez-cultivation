package org.bitwisemadness.dragonminezcultivation.storage;

/**
 * The pure sizing math behind the dynamic backpack resize (canon A39):
 * a bag's size is its stamp clamped by the config ceiling, computed
 * live - never a lock. Loader-neutral and Minecraft-free so the unit
 * suite grades exactly what the resize mixin computes.
 */
public final class BackpackSize {

    /** The bag carries no stamp: Sophisticated Backpacks' own sizing runs. */
    public static final int UNSTAMPED = -1;

    private BackpackSize() {
    }

    /**
     * The stamped size once the config ceiling is applied - this is the
     * size the bag must have right now.
     *
     * @param stamped the stamped value ({@code max_storage} /
     *                {@code max_upgrade_slots})
     * @param configCeiling the [backpack] config ceiling
     * @return the effective size, or {@link #UNSTAMPED} when the stamp
     *         itself is absent/negative
     */
    public static int effective(int stamped, int configCeiling) {
        if (stamped < 0) {
            return UNSTAMPED;
        }
        return Math.min(stamped, configCeiling);
    }

    /**
     * The size a freshly built wrapper starts at: grow to the target
     * immediately, hold the persisted size when it is larger - a shrink
     * waits for the live, occupancy-aware pass so stored items are
     * never dropped (canon A39: size never regresses on its own).
     *
     * @param target the effective size right now
     * @param persisted the size stored in Sophisticated Backpacks'
     *                  {@code inventorySlots} tag, or negative when absent
     * @return the construction size
     */
    public static int constructionSize(int target, int persisted) {
        if (persisted < 0) {
            return target;
        }
        return Math.max(target, persisted);
    }
}
