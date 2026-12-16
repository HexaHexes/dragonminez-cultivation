//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.client.gui.character.TechniqueCreatorScreen;
import com.dragonminez.client.gui.character.TechniqueDraft;
import java.util.List;
import net.minecraft.network.chat.Component;
import org.bitwisemadness.dragonminezcultivation.client.PriceCache;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The creator's lock tooltip tells the truth (WP4-D2): the stock line
 * "not enough TP: have X, need Y" is replaced by the synced
 * cultivation price - progress on the track plus the ki/hp amount.
 * Until a sync arrives the stock line passes through untouched.
 */
@Mixin(value = TechniqueCreatorScreen.class, remap = false)
public final class CreatorLockTooltipMixin {

    @Shadow
    private TechniqueDraft draft;

    private CreatorLockTooltipMixin() {
    }

    @Redirect(method = "renderLockedTooltip", remap = false, at = @At(
            value = "INVOKE",
            target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private boolean cultivation$priceLine(List<Object> lines, Object stockLine) {
        PriceCache.CreationPrice price = PriceCache.creationFor(draft.typeKey());
        if (price == null) {
            return lines.add(stockLine);
        }
        lines.add(Component.translatable(
                "message.dragonminez_cultivation.creation.price_line",
                num(price.progress()),
                Component.translatable(Track.labelKey(price.track())),
                num(price.amount()), price.resource()));
        return true;
    }

    private static String num(double value) {
        return value == Math.floor(value) && !Double.isInfinite(value)
                ? Long.toString((long) value) : Double.toString(value);
    }
}
//?}
