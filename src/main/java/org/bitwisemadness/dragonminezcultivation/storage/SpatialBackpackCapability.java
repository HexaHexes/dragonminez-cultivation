//? if forge {
package org.bitwisemadness.dragonminezcultivation.storage;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import org.bitwisemadness.dragonminezcultivation.LoaderAccess;

/**
 * The A21 capability seam for the Spatial Storage Backpack: a fresh
 * stack of our own item gets Sophisticated Backpacks' wrapper
 * capability, so every wrapper-level piece (slot locks, upgrade locks,
 * nesting ban, colour sync) applies to our item exactly as it does to
 * theirs.
 *
 * <p>This is the guard half and never mentions a foreign type: it
 * loads with the mod constructor on every pack, so the SBP-touching
 * half ({@link SpatialBackpackWrapperProvider}) is only ever loaded
 * after {@link LoaderAccess#isLoaded} has said the mod is present -
 * the house lazy-resolution rule (LoaderAccess javadoc).</p>
 */
public final class SpatialBackpackCapability {

    private SpatialBackpackCapability() {
    }

    /**
     * Attaches the wrapper provider to our backpack stacks (no-op
     * without Sophisticated Backpacks or on any other item).
     *
     * @param event the stack-capability gather event
     */
    public static void onAttach(AttachCapabilitiesEvent<ItemStack> event) {
        if (!LoaderAccess.isLoaded("sophisticatedbackpacks")) {
            return;
        }
        SpatialBackpackWrapperProvider.attach(event);
    }
}
//?}
