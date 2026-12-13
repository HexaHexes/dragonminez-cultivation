//? if forge {
package org.bitwisemadness.dragonminezcultivation.progression;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.skills.Skills;
import java.util.Locale;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;

/**
 * The skill ladder engine (decision 7 + the WP4-B rulings): usage banks
 * XP, cultivation sets the rate (progression {@code skills.json}) and
 * the ceiling (the reachable rung), and levels pop while banked XP
 * covers a level - Option A, the technique ruling's banked-at-ceiling
 * behaviour applied to skills too.
 *
 * <p>The reachable rung is {@code min(entry max level, cultivation
 * ceiling)}: a max-level-3 skill stops at three regardless of realm
 * (issue #4's pin). XP keeps banking past the rung, so when cultivation
 * grows the backlog pops levels immediately.</p>
 */
public final class SkillProgress {

    private SkillProgress() {
    }

    /**
     * Banks usage XP for one skill and pops any levels it now covers.
     * No-ops for unknown skills, disabled config, and the client side.
     *
     * @param player the gaining player
     * @param skillId the skill (case-insensitive; DMZ keys are lowercase)
     * @param baseXp the raw usage XP (scaled by the cultivation rate)
     * @return true when at least one level was gained
     */
    public static boolean grant(Player player, String skillId, double baseXp) {
        if (baseXp <= 0.0D || player == null || player.level().isClientSide
                || !CultivationConfig.enabled()) {
            return false;
        }
        String id = skillId.toLowerCase(Locale.ROOT);
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElse(null);
        if (stats == null) {
            return false;
        }
        Skills skills = stats.getSkills();
        if (!skills.hasSkill(id)) {
            return false;
        }
        CultivationData cultivation = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElse(null);
        if (cultivation == null) {
            return false;
        }

        double xp = cultivation.skillXp(id)
                + baseXp * cultivation.usageRate("skills", id);
        double threshold = CultivationConfig.skillXpPerLevel();
        int rung = Math.min(skills.getMaxSkillLevel(id),
                cultivation.levelCeiling("skills", id));
        int level = skills.getSkillLevel(id);
        int before = level;
        while (xp >= threshold && level < rung) {
            xp -= threshold;
            level++;
        }
        if (level != before) {
            skills.setSkillLevel(id, level);
        }
        cultivation.setSkillXp(id, xp);
        return level != before;
    }

    /**
     * Syncs a level change to the client (DMZ's delta-sync pattern, the
     * same empty-keys call its own mastery grants make).
     *
     * @param player the gaining player
     */
    public static void syncIfServer(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            com.dragonminez.common.network.StatsDeltaSync.markDirty(
                    serverPlayer, new String[0]);
        }
    }
}
//?}
