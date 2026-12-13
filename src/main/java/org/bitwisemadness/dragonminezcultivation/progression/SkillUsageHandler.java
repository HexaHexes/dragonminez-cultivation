//? if forge {
package org.bitwisemadness.dragonminezcultivation.progression;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.skills.Skill;
import java.util.Map;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;

/**
 * The generic half of skill usage (WP4-B ruling 1: mixed generic +
 * curated): every {@code usageIntervalTicks} a skill the player has
 * switched on banks usage XP - on means in use. The curated half is
 * per-skill events (combat procs, condition hits) landing with their
 * content; both grant through {@link SkillProgress}, so one engine
 * serves both sources.
 *
 * <p>Skills start inactive (DMZ's {@code Skill} default), so passive
 * skills only progress while the player has them toggled - the meter
 * never runs for a skill nobody enabled.</p>
 */
public final class SkillUsageHandler {

    private SkillUsageHandler() {
    }

    /**
     * Server-side generic usage meter (game bus, player tick).
     *
     * @param event the player tick (END phase only - START would double
     *     the grant within the same tick count)
     */
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Player player = event.player;
        if (player.level().isClientSide || !CultivationConfig.enabled()) {
            return;
        }
        int interval = CultivationConfig.skillUsageIntervalTicks();
        if (interval <= 0 || player.tickCount % interval != 0) {
            return;
        }
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElse(null);
        if (stats == null) {
            return;
        }
        double perUse = CultivationConfig.skillXpPerUse();
        boolean levelled = false;
        for (Map.Entry<String, Skill> entry : stats.getSkills().getAllSkills().entrySet()) {
            if (entry.getValue().isActive()) {
                levelled |= SkillProgress.grant(player, entry.getKey(), perUse);
            }
        }
        if (levelled) {
            SkillProgress.syncIfServer(player);
        }
    }
}
//?}
