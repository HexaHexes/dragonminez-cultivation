//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.wish;

import com.dragonminez.common.util.gson.WishTypeAdapterFactory;
import com.dragonminez.common.wish.Wish;
import org.bitwisemadness.dragonminezcultivation.wish.ResetCultivationWish;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Canon A80 part 2's sync seam: DMZ's wish serializer dispatches on
 * the JSON {@code type} field and throws on anything its switch
 * does not know (WishTypeAdapterFactory:73), which would fail the
 * whole wish map the moment our reset wish reaches a client. One
 * head hook answers our type with our class - javap-verified:
 * {@code classForType} is a public static on the target class, so
 * the handler is static too.
 */
@Mixin(value = WishTypeAdapterFactory.class, remap = false)
public final class WishTypeMixin {

    private WishTypeMixin() {
    }

    /**
     * Resolves our wish type ahead of DMZ's switch.
     *
     * @param type the wire type being resolved
     * @param cir the class the serializer must deserialize into
     */
    @Inject(method = "classForType", at = @At("HEAD"), cancellable = true,
            remap = false)
    private static void cultivation$resetCultivationType(String type,
            CallbackInfoReturnable<Class<? extends Wish>> cir) {
        if (ResetCultivationWish.WISH_TYPE.equals(type)) {
            cir.setReturnValue(ResetCultivationWish.class);
        }
    }
}
//?}
