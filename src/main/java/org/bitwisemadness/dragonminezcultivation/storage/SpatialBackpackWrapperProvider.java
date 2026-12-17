//? if forge {
package org.bitwisemadness.dragonminezcultivation.storage;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.registries.RegistryObject;
import net.p3pp3rf1y.sophisticatedbackpacks.api.CapabilityBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.LoaderAccess;
import org.bitwisemadness.dragonminezcultivation.registry.Items;

/**
 * The Sophisticated Backpacks half of the capability attach (canon
 * A21): their own provider is item-identity-locked inside
 * {@code BackpackItem.initCapabilities}, so a foreign stack hosts a
 * wrapper through the public construction path instead - the public
 * {@link BackpackWrapper} constructor, exposed under their registered
 * capability. The provider mirrors their own ({@code BackpackItem$2}):
 * the wrapper is built lazily on first query, the item handler answers
 * with the wrapper's input/output inventory, and a stack that is not a
 * single item answers nothing.
 *
 * <p>The wrapper's constructor reads slot counts by casting the stack's
 * item to {@code BackpackItem} ({@code cacheSlotNumbers}) - that one
 * cast site is covered by {@code BackpackWrapperSlotCountMixin}, which
 * supplies the basic-backpack defaults for our item. Fluid/energy
 * passthrough (their config-gated item fluid handler) is deferred: their
 * fluid wrapper type is a private nested class, so a tank/battery
 * upgrade's fluids stay unreachable until a later milestone flags the
 * parity.</p>
 */
public final class SpatialBackpackWrapperProvider {

    private static final ResourceLocation CAPABILITY_ID = new ResourceLocation(
            DragonMineZCultivation.MOD_ID, "spatial_backpack");

    private SpatialBackpackWrapperProvider() {
    }

    /**
     * Adds the wrapper provider for our item's stacks (callers must
     * have already checked Sophisticated Backpacks is loaded).
     *
     * @param event the stack-capability gather event
     */
    public static void attach(AttachCapabilitiesEvent<ItemStack> event) {
        if (!LoaderAccess.isLoaded("sophisticatedbackpacks")) {
            return;
        }
        ItemStack stack = event.getObject();
        if (!isSpatialBackpack(stack)) {
            return;
        }
        event.addCapability(CAPABILITY_ID, new WrapperProvider(stack));
    }

    private static boolean isSpatialBackpack(ItemStack stack) {
        Item spatial = Items.SPATIAL_BACKPACK
                .map(RegistryObject::get)
                .orElse(null);
        return spatial != null && stack.getItem() == spatial;
    }

    /** Their item-provider shape, re-hosted on our stack (canon A21). */
    private static final class WrapperProvider implements ICapabilityProvider {

        private final ItemStack stack;
        private BackpackWrapper wrapper;

        private WrapperProvider(ItemStack stack) {
            this.stack = stack;
        }

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> capability,
                Direction side) {
            if (stack.getCount() != 1) {
                return LazyOptional.empty();
            }
            if (capability
                    == CapabilityBackpackWrapper.getCapabilityInstance()) {
                return LazyOptional.of(this::wrapper).cast();
            }
            if (capability == ForgeCapabilities.ITEM_HANDLER) {
                return LazyOptional
                        .of(() -> wrapper().getInventoryForInputOutput())
                        .cast();
            }
            return LazyOptional.empty();
        }

        private BackpackWrapper wrapper() {
            if (wrapper == null) {
                wrapper = new BackpackWrapper(stack);
            }
            return wrapper;
        }
    }
}
//?}
