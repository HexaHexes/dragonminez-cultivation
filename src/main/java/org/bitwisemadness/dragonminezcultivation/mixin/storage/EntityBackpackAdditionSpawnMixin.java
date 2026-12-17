//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.storage;

import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.LevelAccessor;
import net.p3pp3rf1y.sophisticatedbackpacks.common.EntityBackpackAdditionHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Canon A43: mobs never spawn wearing an Sophisticated Backpacks
 * backpack. Their whole spawn path funnels into this one
 * package-private static - CommonEventHandler's FinalizeSpawn (and
 * special-spawn) listeners both call it - so cancelling it at the head
 * closes every entry with one injection: no monster is ever equipped,
 * deferred or not. Existing mobs and their drops keep working (A21's
 * world-items stance; the legacy drop chance stays Sophisticated
 * Backpacks' own {@code entityBackpackAdditions.backpackDropChance}
 * config). Plugin-gated like the rest of the SBP config: without the
 * mod this class never loads.
 */
@Mixin(value = EntityBackpackAdditionHandler.class, remap = false)
public final class EntityBackpackAdditionSpawnMixin {

    private EntityBackpackAdditionSpawnMixin() {
    }

    /**
     * Cancels the spawn-time backpack addition outright.
     *
     * @param monster the monster that finished spawning
     * @param level the level it spawned in
     * @param ci the injection callback
     */
    @Inject(method = "handleBackpackAdditionOnSpawn",
            at = @At("HEAD"), cancellable = true)
    private static void cultivation$neverSpawnWithBackpacks(Monster monster,
            LevelAccessor level, CallbackInfo ci) {
        ci.cancel();
    }
}
//?}
