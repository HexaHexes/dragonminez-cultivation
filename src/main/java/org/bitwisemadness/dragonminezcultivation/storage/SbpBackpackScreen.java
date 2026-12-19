//? if forge {
package org.bitwisemadness.dragonminezcultivation.storage;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraftforge.network.NetworkHooks;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContainer;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContext;

/**
 * The SBP half of A101.6's open seam (loaded only when Sophisticated
 * Backpacks is present - {@link SpatialBackpackMenu} guards it): a
 * javap mirror of {@code BackpackItem.use} - the hand/slot
 * {@code BackpackContext.Item}, Forge's {@code NetworkHooks.openScreen}
 * with the {@code BackpackContainer} menu constructor and the
 * context's buffer writer.
 *
 * <p>SBP's menu resolves the held stack through
 * {@code PlayerInventoryHandler} + the {@code CapabilityBackpackWrapper}
 * capability (javap: no {@code instanceof BackpackItem} check), so our
 * own wrapper-carrying stack opens the very same inventory.</p>
 */
public final class SbpBackpackScreen {

    private SbpBackpackScreen() {
    }

    /**
     * Opens SBP's backpack screen for the stack in the player's hand.
     *
     * @param player the server player clicking the backpack
     * @param hand the hand holding it (main/offhand drives the context)
     */
    public static void open(ServerPlayer player, InteractionHand hand) {
        String handler = hand == InteractionHand.MAIN_HAND ? "main" : "offhand";
        int slot = hand == InteractionHand.MAIN_HAND
                ? player.getInventory().selected : 0;
        BackpackContext.Item context = new BackpackContext.Item(handler, slot);
        NetworkHooks.openScreen(player,
                new SimpleMenuProvider(
                        (windowId, inventory, owner) ->
                                new BackpackContainer(windowId, owner, context),
                        context.getDisplayName(player)),
                buf -> context.toBuffer(buf, player));
    }
}
//?}
