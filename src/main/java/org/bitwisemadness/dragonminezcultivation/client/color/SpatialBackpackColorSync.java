//? if forge {
package org.bitwisemadness.dragonminezcultivation.client.color;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.p3pp3rf1y.sophisticatedbackpacks.api.CapabilityBackpackWrapper;

/**
 * Owner helper from canon A15, adapted (A21): pushes our pouch colours
 * into Sophisticated Backpacks' wrapper so the backpack's storage data
 * carries our palette - layer0 ({@code pouch_grade}) becomes the
 * wrapper's main colour and layer1 ({@code KI}/{@code DEMONIC} infusion
 * trim) the accent, both through the
 * {@code CapabilityBackpackWrapper} capability's {@code setColors}.
 * Under A21 our item is not a {@code BackpackItem}, so SBP's own item
 * colour handler never touches it: the two-layer model tints itself
 * from the same stamps through our {@code ClientColorEvents}
 * registration, while these wrapper colours feed SBP-side consumers
 * (the placed-block renderer and previews).
 *
 * <p>The capability call sits behind the A9 guard: {@link #sync} only
 * touches Sophisticated Backpacks classes after
 * {@link #isLoaded()} says the mod is present, and the whole source is
 * forge-gated, so a pack without the mod never resolves a foreign
 * class. The helper loads no client-only classes (pure ItemStack/NBT
 * math through {@link AlchemyTintHelper}), so a server-side caller is
 * safe. Call sites are the stamp moment (M4b) and any re-stamp or
 * conversion path - none yet, by design.</p>
 *
 * <p>Item form is covered directly (the capability lives on the stack).
 * The placed-block form is Sophisticated Backpacks' own block path for
 * their (now unobtainable) tiers; our A21 item never places a block,
 * so today the stamp's colours travel with the stack only - pushing
 * colours into an already-placed wrapper stays flagged for M4b with
 * the stamp moment.</p>
 */
public final class SpatialBackpackColorSync {

    private SpatialBackpackColorSync() {
    }

    /**
     * @return true when Sophisticated Backpacks is loaded - the guard
     *         every call site must check before touching this class's
     *         capability path
     */
    public static boolean isLoaded() {
        return ModList.get().isLoaded("sophisticatedbackpacks");
    }

    /**
     * Writes the stamped pouch palette into the backpack wrapper's
     * colours (no-op on empty stacks or without Sophisticated
     * Backpacks).
     *
     * @param stack the spatial backpack stack carrying our stamps
     */
    public static void sync(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !isLoaded()) {
            return;
        }
        stack.getCapability(CapabilityBackpackWrapper.getCapabilityInstance())
                .resolve()
                .ifPresent(wrapper -> wrapper.setColors(
                        AlchemyTintHelper.getPouchTint(stack, 0),
                        AlchemyTintHelper.getPouchTint(stack, 1)));
    }
}
//?}
