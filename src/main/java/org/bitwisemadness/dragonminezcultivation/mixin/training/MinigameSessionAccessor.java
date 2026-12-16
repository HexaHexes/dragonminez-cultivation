//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.training;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Reads a minigame session's id: the session class is package-private,
 * so the payout mixin reaches the field through this merged accessor
 * instead of naming the type in any signature of its own (the type
 * never appears in compiled mixin code - docs/mixin-rules.md).
 */
@Mixin(targets = "com.dragonminez.common.training."
        + "MinigameSessionManager$Session",
        remap = false)
public interface MinigameSessionAccessor {

    /**
     * @return the session's minigame id (DMZ lower-cases it at start)
     */
    @Accessor("minigameId")
    String cultivation$minigameId();
}
//?}
