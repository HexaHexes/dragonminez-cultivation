//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.wish;

import com.dragonminez.common.wish.Wish;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Canon A31.1: the wish texts that name training points are rewritten
 * to AP. DMZ stores translation KEYS on the wish, so the swap happens
 * here - one deterministic redirect onto our own keys, no lang-merge
 * ordering gamble against DMZ's file. The reads go through
 * {@link WishTextAccessors}; DMZ's generated world-config wishes carry
 * no key at all, and a null key passes through untouched.
 */
@Mixin(value = Wish.class, remap = false)
public final class WishTextApMixin {

    /** DMZ wish description keys -> our AP-worded replacements. */
    private static final Map<String, String> DESCRIPTIONS = Map.of(
            "wish.shenron.attributes.desc",
            "wish.dragonminez_cultivation.power_boost_shenron.desc",
            "wish.porunga.attributes.desc",
            "wish.dragonminez_cultivation.power_boost_porunga.desc",
            "wish.shenron.tps.desc",
            "wish.dragonminez_cultivation.training_points_shenron.desc",
            "wish.porunga.tps.desc",
            "wish.dragonminez_cultivation.training_points_porunga.desc");

    /** DMZ wish name keys -> our AP-worded replacements. */
    private static final Map<String, String> NAMES = Map.of(
            "wish.shenron.tps.name",
            "wish.dragonminez_cultivation.training_points.name",
            "wish.porunga.tps.name",
            "wish.dragonminez_cultivation.training_points.name");

    private WishTextApMixin() {
    }

    @Inject(method = "getName", at = @At("HEAD"), cancellable = true, remap = false)
    private void cultivation$apName(CallbackInfoReturnable<String> cir) {
        String key = ((WishTextAccessors) (Object) this).cultivation$name();
        if (key == null) {
            return;
        }
        String mapped = NAMES.get(key);
        if (mapped != null) {
            cir.setReturnValue(mapped);
        }
    }

    @Inject(method = "getDescription", at = @At("HEAD"), cancellable = true,
            remap = false)
    private void cultivation$apDescription(CallbackInfoReturnable<String> cir) {
        String key = ((WishTextAccessors) (Object) this).cultivation$description();
        if (key == null) {
            return;
        }
        String mapped = DESCRIPTIONS.get(key);
        if (mapped != null) {
            cir.setReturnValue(mapped);
        }
    }
}
//?}
