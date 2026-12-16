//? if forge {
package org.bitwisemadness.dragonminezcultivation.focus;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.BonusStats;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;

/**
 * Rebuilds the cultivation bonuses from the focus ledger on login
 * (spec 2c's self-healing): DMZ's {@code resetPlayerProgress ->
 * clearAllStats()} wipes every bonus entry while the ledger survives
 * in our capability, so the next login re-adds each accumulated gain
 * and pushes the result to the client. Death needs no reconcile -
 * DMZ clones StatsData with the bonuses inside.
 *
 * <p>ki Purity is skipped: its modifier lives on the AttributeMap,
 * persists across relogs and is rebuilt by the clone path - adding
 * it here would stack a second divisor on every login.</p>
 */
public final class FocusReconcile {

    private FocusReconcile() {
    }

    /**
     * The login hook, wired next to CultivationSyncS2C's.
     *
     * @param event the login event
     */
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.getCapability(CultivationData.INSTANCE)
                    .ifPresent(data -> reconcile(player, data));
        }
    }

    /**
     * Clears the cultivation entries a reset may have left behind and
     * re-adds every ledgered gain, one entry per aspect.
     *
     * @param player the bonus holder
     * @param data their cultivation state (carries the ledger)
     */
    public static void reconcile(Player player, CultivationData data) {
        if (player == null || data == null) {
            return;
        }
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve().orElse(null);
        if (stats == null) {
            return;
        }
        BonusStats bonuses = stats.getBonusStats();
        for (String aspectId : AspectCatalog.IDS) {
            if (!AspectCatalog.KI_PURITY.equals(aspectId)) {
                bonuses.removeAllBonuses(AspectCatalog.bonusName(aspectId));
            }
        }
        for (Map.Entry<String, Double> gain : data.focusGains().entrySet()) {
            if (gain.getValue() > 0.0D) {
                AspectCatalog.payBonus(bonuses, gain.getKey(),
                        gain.getValue());
            }
        }
        AspectCatalog.syncBonuses(player);
    }
}
//?}
