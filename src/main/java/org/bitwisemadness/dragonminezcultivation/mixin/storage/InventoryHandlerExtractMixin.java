//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.storage;

import java.util.function.IntPredicate;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import org.bitwisemadness.dragonminezcultivation.storage.SpatialBackpackLocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Keeps extraction open on locked inventory slots (canon line 10's
 * "never truncated or lost"): core's blocked-slot predicate gates
 * insertion and the GUI display, but it also refuses extraction - so a
 * slot that becomes locked while holding items would strand them
 * forever if the predicate ran unchecked.
 *
 * <p>Backpack handlers only ever carry our
 * {@link SpatialBackpackLocks.BackpackLockPredicate} (nobody in SBP or
 * core installs one), so the redirect passes our predicate straight
 * through to the extraction path and delegates every other predicate -
 * the stock default and any third-party install - unchanged. The
 * selector names the one-argument-set overload explicitly because
 * {@code extractItem} has two shapes.</p>
 */
@Mixin(value = InventoryHandler.class, remap = false)
public final class InventoryHandlerExtractMixin {

    private InventoryHandlerExtractMixin() {
    }

    /**
     * @param predicate the blocked-slot predicate under test
     * @param slot the slot being extracted from
     * @return false for our lock (extraction proceeds), the predicate's
     *         own answer for anything else
     */
    @Redirect(method = "extractItem(ILnet/minecraft/world/item/ItemStack;Z)"
            + "Lnet/minecraft/world/item/ItemStack;",
            at = @At(value = "INVOKE",
                    target = "Ljava/util/function/IntPredicate;test(I)Z"))
    private boolean cultivation$openLockedExtraction(IntPredicate predicate,
            int slot) {
        return !(predicate
                instanceof SpatialBackpackLocks.BackpackLockPredicate)
                && predicate.test(slot);
    }
}
//?}
