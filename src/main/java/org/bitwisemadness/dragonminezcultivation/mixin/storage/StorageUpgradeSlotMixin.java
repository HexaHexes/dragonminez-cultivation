//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.storage;

import com.mojang.datafixers.util.Pair;
import net.minecraft.resources.ResourceLocation;
import net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeHandler;
import org.bitwisemadness.dragonminezcultivation.storage.SpatialBackpackLocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The upgrade-slot GUI display lock (canon line 10's "GUI display"):
 * {@code getNoItemIcon} is the slot's empty-background seam - SBP's
 * storage upgrade slot answers it with
 * {@code EMPTY_UPGRADE_SLOT_BACKGROUND} - and a locked slot answers
 * with the menu's {@code INACCESSIBLE_SLOT_BACKGROUND} instead, the
 * same sprite core paints on locked storage slots. Client-array only:
 * the icon is read from the screen's slot renderer, never the server.
 *
 * <p>The menu reference is captured at slot construction (the outer
 * instance is passed to every inner-class constructor) but the wrapper
 * is read lazily at render time, long after the menu finished building
 * its fields. The selector {@code getNoItemIcon} is a vanilla
 * {@code Slot} member whose production name is an SRG symbol, so it
 * carries the explicit {@code remap = true} of the
 * MeditationStatusMixin rule (class-level false would silence it).</p>
 */
@Mixin(value = StorageContainerMenuBase.StorageUpgradeSlot.class,
        remap = false)
public abstract class StorageUpgradeSlotMixin {

    /** The menu that owns this slot (captured at construction). */
    private StorageContainerMenuBase<?> cultivation$menu;

    /** The upgrade slot's index within the upgrade handler. */
    private int cultivation$lockedSlotIndex;

    /**
     * Captures the menu and slot index for the icon decision.
     *
     * @param menu the owning menu
     * @param upgradeHandler the upgrade handler behind the slot
     * @param slotIndex the slot's index in the handler
     * @param ci the injection callback
     */
    @Inject(method = "<init>", at = @At("RETURN"))
    private void cultivation$captureContext(StorageContainerMenuBase<?> menu,
            UpgradeHandler upgradeHandler, int slotIndex, CallbackInfo ci) {
        this.cultivation$menu = menu;
        this.cultivation$lockedSlotIndex = slotIndex;
    }

    /**
     * Swaps the empty-slot background for the inaccessible background
     * when the slot sits at or above the stamped
     * {@code current_upgrade_slots}.
     *
     * @param cir the cancellable icon pair
     */
    @Inject(method = "getNoItemIcon", at = @At("HEAD"), cancellable = true,
            remap = true)
    private void cultivation$lockedUpgradeBackground(
            CallbackInfoReturnable<Pair<ResourceLocation, ResourceLocation>>
                    cir) {
        if (this.cultivation$menu != null
                && SpatialBackpackLocks.upgradeSlotLocked(
                        this.cultivation$menu.getStorageWrapper(),
                        this.cultivation$lockedSlotIndex)) {
            cir.setReturnValue(
                    StorageContainerMenuBase.INACCESSIBLE_SLOT_BACKGROUND);
        }
    }
}
//?}
