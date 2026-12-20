//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.dragon;

import com.dragonminez.common.init.entities.dragon.DragonWishEntity;
import net.minecraft.server.level.ServerLevel;
import org.bitwisemadness.dragonminezcultivation.weather.StormWeather;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Canon A108.2's disappearance seam: the canon names the DRAGON's
 * disappearance as what ends the summon's thunderstorm, and DMZ's own
 * "this dragon is gone" moment is {@code DragonWishEntity#onDespawn()}
 * (private, javap-cited) - its single caller {@code remove(reason)}
 * guards it with (server side, {@code reason.shouldDestroy()}, once
 * per dragon), so every real vanish reaches it exactly once: the wish
 * flow's fade to {@code discard()}, the 12000-tick expiry and the
 * abandoned-summon sweep (both via {@code beginDespawn()}), and a
 * {@code /kill} - while chunk-unload removals (whose reason does not
 * destroy) correctly never do. DMZ posts no event for this and Forge
 * 1.20.1 has no {@code EntityRemoveEvent} ({@code
 * EntityLeaveLevelEvent} would overfire on unloads), so this mixin on
 * DMZ's own handler is the narrowest seam.
 *
 * <p>The injection sits at {@code onDespawn}'s RETURN, not HEAD,
 * because DMZ itself writes the weather there ({@code
 * setWeatherParameters(6000, 0, false, false)} - its post-despawn
 * clear): ending the storm at HEAD would restore before that write and
 * let DMZ's clear stomp it. At RETURN the shared seam's release lands
 * last, and StormWeather's pre-summon restore wins - the A108.2
 * restore-vs-clear ruling, FLAGGED for the owner.</p>
 */
@Mixin(value = DragonWishEntity.class, remap = false)
public final class DragonWishDespawnMixin {

    private DragonWishDespawnMixin() {
    }

    @Inject(method = "onDespawn", at = @At("RETURN"), remap = false)
    private void cultivation$endSummonStorm(CallbackInfo ci) {
        DragonWishEntity dragon = (DragonWishEntity) (Object) this;
        if (dragon.level() instanceof ServerLevel level) {
            StormWeather.onDragonDisappeared(level);
        }
    }
}
//?}
