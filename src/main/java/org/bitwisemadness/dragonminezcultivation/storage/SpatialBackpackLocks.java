//? if forge {
package org.bitwisemadness.dragonminezcultivation.storage;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.inception.InceptionUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import org.bitwisemadness.dragonminezcultivation.registry.Items;

/**
 * The SBP-side refusals the canon keeps after A39 retired slot locking:
 * the nesting ban (canon line 12/26) and the Inception Upgrade ban.
 * Sizes are no longer locked - {@link BackpackSize} and the resize
 * mixin drive the counts instead - so nothing here blocks a slot: the
 * two denials below answer only "may this item go in at all".
 *
 * <p>Everything here is behind the SBP mixin plugin - the class only
 * loads when Sophisticated Backpacks is present. A bag is "stamped"
 * when its tag carries {@code max_storage} (A39's size stamp); unstamped
 * bags keep vanilla behaviour (flagged default).</p>
 */
public final class SpatialBackpackLocks {

    private SpatialBackpackLocks() {
    }

    /**
     * The nesting ban (canon line 12/26): pouches (bundle
     * subclasses), Sophisticated Backpacks' own tiers and our spatial
     * backpack may never go inside a stamped spatial backpack, with or
     * without an Inception Upgrade. Unstamped bags keep vanilla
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
                || candidate.getItem() instanceof BackpackItem
                || isSpatialBackpack(candidate);
    }

    /**
     * The Inception Upgrade ban (canon line 12): a stamped bag refuses
     * it on the upgrade path - it exists only to enable nested storage,
     * which canon bans. Unstamped bags keep vanilla behaviour.
     *
     * @param wrapper the containing bag's wrapper (may be null mid-load)
     * @param stack the upgrade offered for insertion (may be empty)
     * @return true when the insertion must be refused
     */
    public static boolean upgradeInsertionDenied(IStorageWrapper wrapper,
                                                 ItemStack stack) {
        if (!isStamped(wrapper) || stack == null || stack.isEmpty()) {
            return false;
        }
        return stack.getItem() instanceof InceptionUpgradeItem;
    }

    /**
     * Our own spatial backpack (canon A21): it is not a Sophisticated
     * Backpacks item, so the {@code instanceof} above never catches it
     * - the item identity closes that hole.
     *
     * @param candidate the stack offered for insertion
     * @return true when the candidate is our spatial backpack
     */
    private static boolean isSpatialBackpack(ItemStack candidate) {
        return Items.SPATIAL_BACKPACK
                .filter(object -> candidate.getItem() == object.get())
                .isPresent();
    }

    /**
     * @param wrapper the containing bag's wrapper (may be null)
     * @return true when the bag carries the A39 size stamp
     */
    private static boolean isStamped(IStorageWrapper wrapper) {
        if (wrapper == null) {
            return false;
        }
        CompoundTag tag = wrapper.getWrappedStorageStack().getTag();
        return tag != null && tag.contains(BackpackTags.MAX_STORAGE);
    }
}
//?}
