//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.storage;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackInventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import org.bitwisemadness.dragonminezcultivation.storage.SpatialBackpackLocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The nesting ban on the inventory path (canon line 12/26, kept by A39
 * - it is a refusal, not a slot lock): the handler's constructor tail
 * captures the wrapper while it is still a constructor parameter, and
 * {@code isAllowed} - the per-item filter behind every insertion path
 * (GUI, hoppers, funnels) - refuses pouches (any {@code BundleItem}),
 * Sophisticated Backpacks' own tiers and our spatial backpack on a
 * stamped bag, with or without an Inception Upgrade. Unstamped bags
 * keep vanilla behaviour.
 *
 * <p>The blocked-slot predicate this mixin used to install is retired
 * by canon A39 (dynamic resize instead of locks): sizes now come from
 * {@code BackpackWrapperSlotCountMixin}. One constructor still covers
 * the item form and the placed-block form - both build the same
 * {@code BackpackWrapper} over the same stack.</p>
 */
@Mixin(value = BackpackInventoryHandler.class, remap = false)
public abstract class BackpackInventoryHandlerMixin {

    /** The wrapper this handler serves (captured at construction). */
    private IStorageWrapper cultivation$wrapper;

    /**
     * Captures the wrapper for the nesting-ban check.
     *
     * @param size the handler's slot count
     * @param wrapper the storage wrapper whose stack carries the stamps
     * @param contentsNbt the contents NBT handed to the super constructor
     * @param saveHandler the wrapper's save callback
     * @param baseSlotLimit the base per-slot stack limit
     * @param ci the injection callback
     */
    @Inject(method = "<init>", at = @At("RETURN"))
    private void cultivation$captureWrapper(int size, IStorageWrapper wrapper,
            CompoundTag contentsNbt, Runnable saveHandler, int baseSlotLimit,
            CallbackInfo ci) {
        this.cultivation$wrapper = wrapper;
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
