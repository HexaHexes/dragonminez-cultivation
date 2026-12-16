//? if forge {
package org.bitwisemadness.dragonminezcultivation.storage;

import java.util.function.IntPredicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.inception.InceptionUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;

/**
 * The Sophisticated Backpacks glue behind the stamped slot locks (canon
 * line 10): installs the blocked-slot predicate that core's
 * {@code InventoryHandler} already understands - it gates insertion
 * ({@code insertItemInternal}/{@code isItemValid}), the server-synced
 * GUI inaccessible set ({@code isSlotAccessible}) and the empty-slot
 * background - so one predicate covers the item form, the placed-block
 * form (both build a {@code BackpackWrapper} over the same stack) and
 * every insertion path (GUI, hoppers, upgrade funnels) with no resize,
 * hence no truncation.
 *
 * <p>The predicate reads the stamped {@code current_storage} from the
 * stack's NBT on every test, so re-stamps and config changes are picked
 * up live and nothing is ever rebuilt or dropped. Everything here is
 * behind the SBP mixin plugin - the class only loads when Sophisticated
 * Backpacks is present.</p>
 */
public final class SpatialBackpackLocks {

    private SpatialBackpackLocks() {
    }

    /**
     * Wires the blocked-slot predicate onto a freshly built backpack
     * inventory handler (called from the handler's constructor tail, so
     * the wrapper has not cached its handler field yet - the handler is
     * passed in to avoid recursing through {@code getInventoryHandler}).
     *
     * @param wrapper the storage wrapper whose stack carries the stamps
     * @param handler the handler to lock
     */
    public static void installInventoryLock(IStorageWrapper wrapper,
                                            InventoryHandler handler) {
        BackpackLockPredicate predicate = new BackpackLockPredicate(wrapper);
        handler.setSlotBlockedPredicate(predicate, predicate);
    }

    /**
     * The nesting ban (canon line 12/26): pouches (bundle subclasses)
     * and SBP backpacks may never go inside a stamped spatial backpack,
     * with or without an Inception Upgrade. Unstamped bags keep vanilla
     * behaviour (flagged default).
     *
     * @param wrapper the containing bag's wrapper (may be null mid-load)
     * @param candidate the stack offered for insertion
     * @return true when the candidate must be refused
     */
    public static boolean nestedStorageDenied(IStorageWrapper wrapper,
                                              ItemStack candidate) {
        if (!isStamped(wrapper) || candidate == null
                || candidate.isEmpty()) {
            return false;
        }
        return candidate.getItem() instanceof BundleItem
                || candidate.getItem() instanceof BackpackItem;
    }

    /**
     * The upgrade-slot lock plus the Inception Upgrade ban: a stamped
     * bag refuses upgrades at or above {@code current_upgrade_slots} and
     * refuses the Inception Upgrade outright (it exists only to enable
     * nested storage, which canon bans).
     *
     * @param wrapper the containing bag's wrapper (may be null mid-load)
     * @param slot the upgrade slot index being written
     * @param stack the upgrade offered for insertion (may be empty)
     * @return true when the insertion must be refused
     */
    public static boolean upgradeInsertionDenied(IStorageWrapper wrapper,
                                                 int slot, ItemStack stack) {
        if (!isStamped(wrapper)) {
            return false;
        }
        if (stack != null && !stack.isEmpty()
                && stack.getItem() instanceof InceptionUpgradeItem) {
            return true;
        }
        return BackpackSlotLock.upgradeSlotLocked(slot,
                stampedInt(wrapper, BackpackTags.CURRENT_UPGRADE_SLOTS));
    }

    /**
     * @param wrapper the containing bag's wrapper (may be null)
     * @param slot the upgrade slot index being rendered
     * @return true when the GUI must show the slot as inaccessible
     */
    public static boolean upgradeSlotLocked(IStorageWrapper wrapper, int slot) {
        return isStamped(wrapper) && BackpackSlotLock.upgradeSlotLocked(slot,
                stampedInt(wrapper, BackpackTags.CURRENT_UPGRADE_SLOTS));
    }

    private static boolean isStamped(IStorageWrapper wrapper) {
        return wrapper != null && stampedTag(wrapper) != null;
    }

    private static CompoundTag stampedTag(IStorageWrapper wrapper) {
        CompoundTag tag = wrapper.getWrappedStorageStack().getTag();
        return tag != null && tag.contains(BackpackTags.CURRENT_STORAGE)
                ? tag : null;
    }

    private static int stampedInt(IStorageWrapper wrapper, String key) {
        CompoundTag tag = stampedTag(wrapper);
        return tag == null
                ? BackpackSlotLock.UNSTAMPED : tag.getInt(key);
    }

    /**
     * The blocked-slot predicate installed on backpack inventory
     * handlers. Its class identity is also the extract-pass marker
     * (inventory locks must never strand items - extraction stays open
     * while insertion and display stay locked).
     */
    public static final class BackpackLockPredicate implements IntPredicate {

        private final IStorageWrapper wrapper;

        private BackpackLockPredicate(IStorageWrapper wrapper) {
            this.wrapper = wrapper;
        }

        @Override
        public boolean test(int slot) {
            return BackpackSlotLock.inventorySlotLocked(slot,
                    stampedInt(wrapper, BackpackTags.CURRENT_STORAGE));
        }
    }
}
//?}
