//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.storage;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedcore.api.InventoryLayout;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeHandler;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.storage.BackpackSize;
import org.bitwisemadness.dragonminezcultivation.storage.BackpackTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Dynamic sizing for the Spatial Storage Backpack (canon A39): the
 * stamped {@code max_storage}/{@code max_upgrade_slots} clamped by the
 * [backpack] config ceilings IS the bag's size, computed live instead
 * of locking a fixed count.
 *
 * <p>Three seams: (1) {@code cacheSlotNumbers} - the one
 * {@code BackpackItem} cast site in Sophisticated Backpacks' wrapper -
 * supplies the construction size for our item (grow now, hold the
 * persisted {@code inventorySlots}/{@code upgradeSlots} size when it is
 * larger, so a stored size never regresses on its own); (2)
 * {@code getInventoryHandler}'s tail re-checks on every access, so a
 * raised stamp or config grows the live handler immediately and a
 * lowered ceiling shrinks it only once the overflow slots are empty -
 * items are never dropped; (3) {@code getUpgradeHandler}'s head
 * rebuilds through Sophisticated Backpacks' own lazy path for the
 * upgrade count (their {@code setSize} is neutered, so rebuild is the
 * only resize they have).
 *
 * <p>Inventory growth mirrors Sophisticated Backpacks' own
 * {@code BackpackUpgradeRecipe.expandInventoryForTierUpgrade}:
 * {@code setSlotNumbers} (wrapper fields + the persisted tags) plus
 * {@code changeSlots(delta)}. A menu built before a resize keeps its
 * old slot count until reopened (their container does not listen to
 * slot changes - flagged). Backpack items take the untouched path, so
 * Sophisticated Backpacks' own tiers behave exactly as they ship. The
 * class sits in the plugin-gated SBP config: without the mod it never
 * loads.</p>
 */
@Mixin(value = BackpackWrapper.class, remap = false)
public abstract class BackpackWrapperSlotCountMixin {

    @Shadow
    private ItemStack backpack;

    @Shadow
    private int numberOfInventorySlots;

    @Shadow
    private int numberOfUpgradeSlots;

    @Shadow
    private InventoryHandler handler;

    @Shadow
    private UpgradeHandler upgradeHandler;

    /**
     * Construction sizing: cancels Sophisticated Backpacks' cast and
     * derives both counts from the stamp (canon A39).
     *
     * @param ci the injection callback
     */
    @Inject(method = "cacheSlotNumbers", at = @At("HEAD"), cancellable = true)
    private void cultivation$sizeFromStamp(CallbackInfo ci) {
        if (backpack.getItem() instanceof BackpackItem) {
            return;
        }
        CompoundTag tag = backpack.getTag();
        if (numberOfInventorySlots < 0) {
            int stamped = cultivation$stamped(tag, BackpackTags.MAX_STORAGE,
                    CultivationConfig.backpackMaxStorage());
            numberOfInventorySlots = stamped < 0
                    ? cultivation$vanillaFallback(tag, "inventorySlots",
                            Config.SERVER.leatherBackpack
                                    .getInventorySlotCount())
                    : BackpackSize.constructionSize(stamped,
                            cultivation$stored(tag, "inventorySlots"));
            if (stamped >= 0) {
                cultivation$persist(tag, "inventorySlots",
                        numberOfInventorySlots);
            }
        }
        if (numberOfUpgradeSlots < 0) {
            int stamped = cultivation$stamped(tag,
                    BackpackTags.MAX_UPGRADE_SLOTS,
                    CultivationConfig.backpackMaxUpgradeSlots());
            numberOfUpgradeSlots = stamped < 0
                    ? cultivation$vanillaFallback(tag, "upgradeSlots",
                            Config.SERVER.leatherBackpack
                                    .getUpgradeSlotCount())
                    : BackpackSize.constructionSize(stamped,
                            cultivation$stored(tag, "upgradeSlots"));
            if (stamped >= 0) {
                cultivation$persist(tag, "upgradeSlots",
                        numberOfUpgradeSlots);
            }
        }
        ci.cancel();
    }

    /**
     * The live inventory resize (canon A39): grows to the target on
     * every handler access, shrinks only when every slot above the new
     * size is empty - so lowering a ceiling defers instead of dropping
     * items - and persists the applied size in Sophisticated Backpacks'
     * own tag.
     *
     * @param cir the callback for the handler about to be returned
     */
    @Inject(method = "getInventoryHandler", at = @At("RETURN"))
    private void cultivation$resizeInventory(
            CallbackInfoReturnable<InventoryHandler> cir) {
        InventoryHandler current = this.handler;
        if (current == null) {
            return;
        }
        CompoundTag tag = backpack.getTag();
        int target = cultivation$stamped(tag, BackpackTags.MAX_STORAGE,
                CultivationConfig.backpackMaxStorage());
        if (target < 0) {
            return;
        }
        BackpackWrapper self = (BackpackWrapper) (Object) this;
        int handlerTarget = target - InventoryLayout.getNumberOfRows(target)
                * self.getColumnsTaken();
        int currentSlots = current.getSlots();
        boolean shrink = handlerTarget < currentSlots;
        if (shrink && !cultivation$emptyAbove(current, handlerTarget,
                currentSlots)) {
            return;
        }
        if (handlerTarget != currentSlots
                || numberOfInventorySlots != target) {
            self.setSlotNumbers(target, numberOfUpgradeSlots);
        }
        if (handlerTarget != currentSlots) {
            current.changeSlots(handlerTarget - currentSlots);
            self.refreshInventoryForInputOutput();
        }
    }

    /**
     * The live upgrade resize (canon A39): Sophisticated Backpacks has
     * no in-place upgrade resize ({@code setSize} is neutered to a
     * no-op), so a changed count nulls the cached handler and their own
     * lazy path rebuilds it at the new size, deserializing the
     * installed upgrades - growth preserves them, shrink waits for the
     * overflow slot to empty. The Noop handler (a bag without a
     * contents UUID) is never touched.
     *
     * @param cir the callback for the handler about to be returned
     */
    @Inject(method = "getUpgradeHandler", at = @At("HEAD"))
    private void cultivation$rebuildUpgradeHandlerIfResized(
            CallbackInfoReturnable<UpgradeHandler> cir) {
        UpgradeHandler current = this.upgradeHandler;
        if (current == null) {
            return;
        }
        BackpackWrapper self = (BackpackWrapper) (Object) this;
        if (!self.getBackpackContents().isPresent()) {
            return;
        }
        CompoundTag tag = backpack.getTag();
        int target = cultivation$stamped(tag, BackpackTags.MAX_UPGRADE_SLOTS,
                CultivationConfig.backpackMaxUpgradeSlots());
        if (target < 0 || target == current.getSlots()) {
            return;
        }
        if (target < current.getSlots() && !cultivation$emptyAboveUpgrade(
                current, target, current.getSlots())) {
            return;
        }
        self.setSlotNumbers(numberOfInventorySlots, target);
        this.upgradeHandler = null;
    }

    /**
     * @param tag the stack tag (may be null)
     * @param key the stamped size key
     * @param ceiling the [backpack] config ceiling
     * @return the effective stamped size, or {@link BackpackSize#UNSTAMPED}
     */
    private int cultivation$stamped(CompoundTag tag, String key,
            int ceiling) {
        if (tag == null || !tag.contains(key)) {
            return BackpackSize.UNSTAMPED;
        }
        return BackpackSize.effective(tag.getInt(key), ceiling);
    }

    /**
     * @param tag the stack tag (may be null)
     * @param key Sophisticated Backpacks' stored size tag
     * @return the stored size, or -1 when absent
     */
    private int cultivation$stored(CompoundTag tag, String key) {
        if (tag == null || !tag.contains(key)) {
            return -1;
        }
        return tag.getInt(key);
    }

    /**
     * Sophisticated Backpacks' own sizing for a bag without our stamp:
     * stored size or their config default, never below the default.
     *
     * @param tag the stack tag (may be null)
     * @param key their stored size tag
     * @param fallback their basic-backpack config default
     * @return the vanilla-replica size
     */
    private int cultivation$vanillaFallback(CompoundTag tag, String key,
            int fallback) {
        int stored = cultivation$stored(tag, key);
        return stored < 0 ? fallback : Math.max(stored, fallback);
    }

    /**
     * @param tag the stack tag (non-null when a stamp exists)
     * @param key their stored size tag
     * @param value the applied size
     */
    private void cultivation$persist(CompoundTag tag, String key, int value) {
        if (tag.getInt(key) != value) {
            tag.putInt(key, value);
        }
    }

    /**
     * @param current the inventory handler
     * @param from the first slot of the prospective overflow
     * @param to the current slot count
     * @return true when every slot at or above the new size is empty
     *         (the only state a shrink may proceed in)
     */
    private boolean cultivation$emptyAbove(InventoryHandler current,
            int from, int to) {
        for (int slot = from; slot < to; slot++) {
            if (!current.getStackInSlot(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /**
     * @param current the upgrade handler
     * @param from the first slot of the prospective overflow
     * @param to the current slot count
     * @return true when every upgrade slot at or above the new size is
     *         empty
     */
    private boolean cultivation$emptyAboveUpgrade(UpgradeHandler current,
            int from, int to) {
        for (int slot = from; slot < to; slot++) {
            if (!current.getStackInSlot(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }
}
//?}
