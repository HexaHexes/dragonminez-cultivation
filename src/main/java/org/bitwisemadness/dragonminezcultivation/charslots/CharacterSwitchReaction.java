//? if forge {
package org.bitwisemadness.dragonminezcultivation.charslots;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.fengshui.FengShuiSite;
import org.bitwisemadness.dragonminezcultivation.focus.FocusReconcile;
import org.bitwisemadness.dragonminezcultivation.meditation.SitGain;
import org.bitwisemadness.dragonminezcultivation.network.CultivationSyncS2C;
import org.bitwisemadness.dragonminezcultivation.trickle.TrickleTravel;

/**
 * The cultivation half of a Character Slots switch (canon A117): the
 * per-character persistence rides the mod's snapshot by itself - our
 * capability, the pouches' item NBT, the custom attributes all serialize
 * into {@code player.saveWithoutId}, which is exactly what the mod's
 * {@code PlayerSnapshotService.capture} calls - but the state that does
 * NOT ride needs an explicit reaction the moment a character change is
 * detected:
 *
 * <ul>
 *   <li>{@code SitGain}'s per-sit harvest bank is account-keyed - the
 *       old character's sit total must not show on the new character's
 *       popup;</li>
 *   <li>{@code TrickleTravel}'s travel pool is account-keyed - the
 *       pooled distance belongs to the old character's walk (the
 *       position restore reads as a teleport gap anyway; the drop makes
 *       the reset deterministic instead of emergent);</li>
 *   <li>{@code FengShuiSite}'s score cache describes the OLD position -
 *       a switch can teleport the body to another site;</li>
 *   <li>{@code meditationStage} is transient and unserialized - it
 *       would keep the old character's stage until Sparking's next
 *       cycle tick;</li>
 *   <li>{@code FocusReconcile} re-runs (idempotent) so the DMZ bonus
 *       buckets match the restored ledger whatever order the login
 *       listeners ran in;</li>
 *   <li>one forced {@link CultivationSyncS2C#push} - the snapshot
 *       restore swaps the capability's NBT without setting the dirty
 *       flag, so the dirty-drain tick never notices the swap and the
 *       client would keep the old character's HUD, outline and
 *       screens.</li>
 * </ul>
 *
 * <p>The reaction is idempotent and safe on any player: every step
 * either clears a map entry or re-derives from the current state. The
 * push is synchronous - the detection point is the mod's
 * {@code refreshFor}, the LAST step of its switch flow, so the restore
 * has already completed and the packet serializes the new character's
 * state (the mod's own client resync is synchronous for the same
 * reason).</p>
 */
public final class CharacterSwitchReaction {

    private CharacterSwitchReaction() {
    }

    /**
     * Runs the full reaction for one switched-in character: the state
     * teardown, then the forced client sync. Only ever called for a
     * {@link ServerPlayer} - the network push needs one.
     *
     * @param player the player whose character just changed
     */
    public static void onSwitch(ServerPlayer player) {
        teardown(player);
        CultivationSyncS2C.push(player);
    }

    /**
     * The state teardown alone - everything that needs no network.
     * Package-visible split so the GameTest suite can drive the pure
     * half with a mock player and the client protocol proves the push
     * live (the repo's runClient rule).
     *
     * @param player the player whose character just changed
     */
    public static void teardown(Player player) {
        if (player == null) {
            return;
        }
        SitGain.reset(player.getUUID());
        TrickleTravel.reset(player.getUUID());
        FengShuiSite.drop(player.getUUID());
        player.getCapability(CultivationData.INSTANCE).ifPresent(data -> {
            // Stale transient stage: the restored NBT never carries it,
            // so the old character's stage would ride the same instance.
            data.setMeditationStage(-1);
            // Idempotent: rebuilds the DMZ bonus buckets from the ledger
            // that just rode the snapshot.
            FocusReconcile.reconcile(player, data);
        });
    }
}
//?}
