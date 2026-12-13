//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.purchase;

import com.dragonminez.common.network.C2S.UpdateSkillC2S;
import com.dragonminez.common.stats.StatsData;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Static invokers for the purchase packet's private statics: the gate
 * needs the original form-lock check and the original cost computation.
 * Static targets mean static invoker methods - callers invoke them
 * directly, so no cast (and no SpotBugs unconfirmed-cast) is involved.
 */
@Mixin(value = UpdateSkillC2S.class, remap = false)
public interface UpdateSkillC2SInvoker {

    /**
     * Invokes {@code UpdateSkillC2S.isFormLocked}.
     *
     * @param player the buyer
     * @param data their stats
     * @param skillName the skill
     * @param level the level being bought
     * @return whether the form is story-locked at that level
     */
    @Invoker("isFormLocked")
    static boolean cultivation$isFormLocked(ServerPlayer player, StatsData data,
                                            String skillName, int level) {
        throw new AssertionError("mixin invoker not applied");
    }

    /**
     * Invokes {@code UpdateSkillC2S.computeTpCost}.
     *
     * @param data the buyer's stats
     * @param skillName the skill
     * @param level the level being bought
     * @return the stock TP cost, or -1 when not purchasable
     */
    @Invoker("computeTpCost")
    static int cultivation$computeTpCost(StatsData data, String skillName, int level) {
        throw new AssertionError("mixin invoker not applied");
    }
}
//?}
