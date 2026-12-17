//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.wish;

import com.dragonminez.common.wish.WishManager;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.bitwisemadness.dragonminezcultivation.wish.DragonWishInjector;

/**
 * Canon A31.3 seam, config half: after WishManager merges the datapack
 * wishes with the world's per-dragon config files (which replace each
 * list wholesale), our material wishes are appended - the idempotent
 * injector keeps them present exactly once on every load path.
 */
@Mixin(value = WishManager.class, remap = false)
public final class WishLoadMixin {

    private WishLoadMixin() {
    }

    @Inject(method = "loadWishes", at = @At("TAIL"), remap = false)
    private static void cultivation$appendMaterialWishes(MinecraftServer server,
            CallbackInfo ci) {
        DragonWishInjector.inject();
    }
}
//?}
