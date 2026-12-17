//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.wish;

import com.dragonminez.common.wish.DragonWishRegistry;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.bitwisemadness.dragonminezcultivation.wish.DragonWishInjector;

/**
 * Canon A31.3 seam, datapack half: whenever DMZ rebuilds its wish map
 * from the dragonballs definitions, our material wishes are appended
 * right after - so a plain {@code /reload} can never drop them.
 */
@Mixin(value = DragonWishRegistry.class, remap = false)
public final class WishApplyMixin {

    private WishApplyMixin() {
    }

    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/"
            + "ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At("TAIL"), remap = false)
    private void cultivation$appendMaterialWishes(Map<ResourceLocation, ?> datapackWishes,
            ResourceManager resources, ProfilerFiller profiler, CallbackInfo ci) {
        DragonWishInjector.inject();
    }
}
//?}
