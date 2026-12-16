//? if forge {
package org.bitwisemadness.dragonminezcultivation.trickle;

import com.dragonminez.common.events.DMZEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;

/**
 * The world-trickle hooks (cultivation#1 decision 2): combat damage
 * dealt and taken, mining, building and quest completion each pay their
 * own datapack row through {@link TrickleManager#pay}, so one activity
 * can be retuned or silenced without touching the others.
 *
 * <p>Every hook reads the event's player only - a mob, a dummy or an
 * explosion breaking blocks pays nobody.</p>
 */
public final class TrickleEvents {

    private TrickleEvents() {
    }

    /**
     * Combat the player dealt, paid per damage point; a blocked or
     * parried blow lands nowhere, so it pays nothing.
     *
     * @param event the damage DMZ posted
     */
    public static void onDamageDealt(DMZEvent.DamageDealtEvent event) {
        if (event.isBlocked() || event.isParried()) {
            return;
        }
        Player attacker = event.getAttacker();
        if (attacker instanceof ServerPlayer) {
            TrickleManager.INSTANCE.pay(attacker, "combat", event.getAmount());
        }
    }

    /**
     * Combat the player survived, paid per point of final damage -
     * the plan's "damage dealt / taken" pair.
     *
     * @param event the mitigation DMZ posted
     */
    public static void onDamageMitigated(
            DMZEvent.PlayerDamageMitigatedEvent event) {
        TrickleManager.INSTANCE.pay(event.getVictim(), "combat",
                event.getFinalDamage());
    }

    /**
     * Mining: one unit per block a player broke.
     *
     * @param event the block break
     */
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        if (player instanceof ServerPlayer) {
            TrickleManager.INSTANCE.pay(player, "mining", 1.0D);
        }
    }

    /**
     * Building: one unit per block a player placed.
     *
     * @param event the block place
     */
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            TrickleManager.INSTANCE.pay(player, "building", 1.0D);
        }
    }

    /**
     * Quest completion: the plan's burst, one unit per finished quest.
     *
     * @param event the quest DMZ completed
     */
    public static void onQuestCompleted(DMZEvent.QuestCompletedEvent event) {
        TrickleManager.INSTANCE.pay(event.getPlayer(), "quest", 1.0D);
    }

    /**
     * Drops a leaver's banked minigame fractions - their partial stat
     * points never outlive the player who earned them.
     *
     * @param event the logout
     */
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        TrickleManager.INSTANCE.forget(event.getEntity().getUUID());
    }
}
//?}
