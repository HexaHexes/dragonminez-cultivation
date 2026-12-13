//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.techniques;

import com.dragonminez.common.stats.techniques.KiAttackData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Exposes KiAttackData's private upgrade tally so the ceiling check can
 * read it (private members are unreachable across classes without an
 * invoker; a no-arg METHOD needs @Invoker - @Accessor would resolve it as
 * a field lookup and fail).
 */
@Mixin(value = KiAttackData.class, remap = false)
public interface KiAttackDataInvoker {

    /**
     * @return the total upgrades bought across all stat slots
     */
    @Invoker("getTotalUpgradeCount")
    int cultivation$getTotalUpgradeCount();
}
//?}