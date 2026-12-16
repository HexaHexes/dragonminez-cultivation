//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.storage;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeHandler;
import org.bitwisemadness.dragonminezcultivation.storage.SpatialBackpackLocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The upgrade-slot lock (canon line 10): {@code isItemValid} is the
 * seam behind the GUI's {@code mayPlace} (the storage upgrade slot
 * delegates to it) and {@code insertItem} covers the non-GUI funnels -
 * together every upgrade insertion path. Both refuse slots at or above
 * a stamped bag's {@code current_upgrade_slots}, and both refuse the
 * Inception Upgrade outright: it exists only to enable nested storage,
 * which canon bans.
 *
 * <p>Scoped to stamped Sophisticated Backpacks wrappers only - storage
 * chests and other core users pass through untouched, and
 * {@code setStackInSlot} (the NBT load path) is deliberately not
 * gated, so upgrades already stored are never dropped.</p>
 */
@Mixin(value = UpgradeHandler.class, remap = false)
public abstract class UpgradeHandlerMixin {

    /** The wrapper whose stack carries the stamps (captured at init). */
    private IStorageWrapper cultivation$wrapper;

    /**
     * Captures the wrapper the handler was built for.
     *
     * @param size the handler's slot count
     * @param wrapper the storage wrapper whose stack carries the stamps
     * @param contentsNbt the contents NBT handed to the super constructor
     * @param saveHandler the wrapper's save callback
     * @param invalidateHandler the upgrade-cache invalidation callback
     * @param ci the injection callback
     */
    @Inject(method = "<init>", at = @At("RETURN"))
    private void cultivation$captureWrapper(int size, IStorageWrapper wrapper,
            CompoundTag contentsNbt, Runnable saveHandler,
            Runnable invalidateHandler, CallbackInfo ci) {
        this.cultivation$wrapper = wrapper;
    }

    /**
     * The GUI insertion gate: a locked slot or the Inception Upgrade
     * answers false.
     *
     * @param slot the upgrade slot index
     * @param stack the upgrade offered
     * @param cir the cancellable result
     */
    @Inject(method = "isItemValid", at = @At("HEAD"), cancellable = true)
    private void cultivation$denyLockedUpgrade(int slot, ItemStack stack,
            CallbackInfoReturnable<Boolean> cir) {
        if (SpatialBackpackLocks.upgradeInsertionDenied(
                this.cultivation$wrapper, slot, stack)) {
            cir.setReturnValue(false);
        }
    }

    /**
     * The direct-insertion gate (hoppers, funnels, packet paths): the
     * refused stack is returned untouched - nothing is consumed.
     *
     * @param slot the upgrade slot index
     * @param stack the upgrade offered
     * @param simulate whether the insert is a dry run
     * @param cir the cancellable result
     */
    @Inject(method = "insertItem(ILnet/minecraft/world/item/ItemStack;Z)"
            + "Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD"), cancellable = true)
    private void cultivation$denyLockedUpgradeInsert(int slot,
            ItemStack stack, boolean simulate,
            CallbackInfoReturnable<ItemStack> cir) {
        if (SpatialBackpackLocks.upgradeInsertionDenied(
                this.cultivation$wrapper, slot, stack)) {
            cir.setReturnValue(stack);
        }
    }
}
//?}
