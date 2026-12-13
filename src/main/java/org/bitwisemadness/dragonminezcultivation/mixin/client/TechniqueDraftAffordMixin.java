//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.client.gui.character.TechniqueDraft;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.bitwisemadness.dragonminezcultivation.client.PriceCache;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The creator's affordability gate reads the synced cultivation price
 * instead of TP (owner ruling on cultivation#1, WP4-D2): progress on
 * the price's track and the ki/hp amount - both readable client-side
 * from the local player's capabilities. Until a sync arrives the stock
 * check runs untouched, so a fresh client never locks wrongly.
 */
@Mixin(value = TechniqueDraft.class, remap = false)
public final class TechniqueDraftAffordMixin {

    private TechniqueDraftAffordMixin() {
    }

    @Inject(method = "canAfford", at = @At("HEAD"), cancellable = true)
    private void cultivation$payWithCultivation(CallbackInfoReturnable<Boolean> cir) {
        PriceCache.CreationPrice price = PriceCache.creationFor(
                ((TechniqueDraft) (Object) this).typeKey());
        if (price == null) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            cir.setReturnValue(false);
            return;
        }
        CultivationData cultivation = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElse(null);
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElse(null);
        if (cultivation == null || stats == null) {
            cir.setReturnValue(false);
            return;
        }
        Track track = Track.byId(price.track()).orElse(null);
        if (track == null
                || cultivation.layerProgress(track) < price.progress()) {
            cir.setReturnValue(false);
            return;
        }
        String resource = price.resource().toLowerCase(Locale.ROOT);
        float have = "hp".equals(resource)
                ? player.getHealth() : stats.getResources().getCurrentEnergy();
        cir.setReturnValue(have >= price.amount());
    }
}
//?}
