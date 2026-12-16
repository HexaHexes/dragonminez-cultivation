//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.storage;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackInventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import org.bitwisemadness.dragonminezcultivation.storage.SpatialBackpackLocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The install point for the inventory slot lock (canon line 10): the
 * handler's constructor tail wires the blocked-slot predicate while the
 * wrapper still holds a null handler field, so the handler itself is
 * handed over - calling {@code wrapper.getInventoryHandler()} here would
 * recurse into another construction.
 *
 * <p>One constructor also covers the item form and the placed-block
 * form: {@code BackpackBlockEntity} builds the same
 * {@code BackpackWrapper} over the same stack, so the stamped NBT reads
 * are identical on both sides of a place/pick-up.</p>
 *
 * <p>The same class carries the SBP-side nesting ban: {@code isAllowed}
 * is the per-item filter behind every insertion path (GUI, hoppers,
 * funnels), and it refuses pouches (any {@code BundleItem}) plus SBP
 * backpacks on a stamped bag - with or without an Inception Upgrade.
 * Unstamped bags keep vanilla behaviour.</p>
 */
@Mixin(value = BackpackInventoryHandler.class, remap = false)
public abstract class BackpackInventoryHandlerMixin {

    /** The wrapper this handler serves (captured at construction). */
    private IStorageWrapper cultivation$wrapper;

    /**
     * Captures the wrapper and installs the blocked-slot predicate.
     *
     * @param size the handler's slot count
     * @param wrapper the storage wrapper whose stack carries the stamps
     * @param contentsNbt the contents NBT handed to the super constructor
     * @param saveHandler the wrapper's save callback
     * @param baseSlotLimit the base per-slot stack limit
     * @param ci the injection callback
     */
    @Inject(method = "<init>", at = @At("RETURN"))
    private void cultivation$installSlotLock(int size, IStorageWrapper wrapper,
            CompoundTag contentsNbt, Runnable saveHandler, int baseSlotLimit,
            CallbackInfo ci) {
        this.cultivation$wrapper = wrapper;
        SpatialBackpackLocks.installInventoryLock(wrapper,
                (InventoryHandler) (Object) this);
    }

    /**
     * Refuses nested storage (pouches and backpacks) inside a stamped
     * spatial backpack. Unstamped or null context passes through to
     * Sophisticated Backpacks' own filter unchanged.
     *
     * @param stack the stack offered for insertion
     * @param cir the cancellable result
     */
    @Inject(method = "isAllowed", at = @At("HEAD"), cancellable = true)
    private void cultivation$denyNestedStorage(ItemStack stack,
            CallbackInfoReturnable<Boolean> cir) {
        if (SpatialBackpackLocks.nestedStorageDenied(
                this.cultivation$wrapper, stack)) {
            cir.setReturnValue(false);
        }
    }
}
//?}
