//? if forge {
package org.bitwisemadness.dragonminezcultivation.storage;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import org.bitwisemadness.dragonminezcultivation.LoaderAccess;

/**
 * A101.6's open seam: the GUARD half of the right-click fix - a plain
 * {@code Item.use} answered PASS and the spatial backpack did nothing
 * on right-click (the concrete repro behind A101.2). This class never
 * mentions a foreign type (the {@link LoaderAccess} javadoc rule): it
 * checks the player shape and the SBP gate, then hands the SBP half
 * ({@link SbpBackpackScreen}) a ServerPlayer - that class only ever
 * loads when Sophisticated Backpacks is present, exactly like the
 * capability seam's guard/provider split.
 *
 * <p>The SBP half mirrors {@code BackpackItem.use} byte-for-byte
 * (javap): hand/slot {@code BackpackContext.Item} + Forge's
 * {@code NetworkHooks.openScreen}; SBP's menu resolves the stack by
 * capability, not by item class, so our wrapper-carrying stack opens
 * the same inventory.</p>
 */
public final class SpatialBackpackMenu {

    private SpatialBackpackMenu() {
    }

    /**
     * Opens the backpack inventory for a right-click (server side
     * only, SBP present); no-op otherwise.
     *
     * @param player the clicking player
     * @param hand the hand holding the backpack
     * @return true when the open path ran (the caller reports SUCCESS)
     */
    public static boolean open(Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer serverPlayer)
                || !LoaderAccess.isLoaded(SbpGate.SBP_NAMESPACE)) {
            return false;
        }
        SbpBackpackScreen.open(serverPlayer, hand);
        return true;
    }
}
//?}
