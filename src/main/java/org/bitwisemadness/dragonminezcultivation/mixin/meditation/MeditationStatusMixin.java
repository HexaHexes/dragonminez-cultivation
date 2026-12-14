//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.meditation;

import com.yami.dmzsparking.meditation.Meditation;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.meditation.MeditationYield;
import org.bitwisemadness.dragonminezcultivation.meditation.SitGain;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The meditation status popup speaks cultivation (cultivation#6,
 * directive "update the meditation status popup"): Sparking's per-20-tick
 * sit popup showed session TP and form mastery - both dead since M2a's
 * payout redirect - so those two lines now carry this sit's cultivation
 * harvest and the focus it lands on, and the once-per-player hint drops
 * its "pays TP and form mastery" claim.
 *
 * <p>The player is stashed at {@code tick} HEAD: {@code showLine} is
 * always called from inside that same dispatch, so the redirect pairs
 * with the right player even with several sits running (one server
 * thread, sequential events). These redirects target
 * {@code Component.translatable} - an MC method - so they keep the
 * default remap (the AP rewrites it to the SRG name; Sparking's own
 * method names pass through untouched).</p>
 */
@Mixin(value = Meditation.class, remap = false)
public final class MeditationStatusMixin {

    /** The player whose tick dispatch is running (overwritten every event). */
    private static ServerPlayer cultivation$currentPlayer;

    private MeditationStatusMixin() {
    }

    /**
     * Stashes the ticking player for the status redirect. Runs on both
     * phases; {@code showLine} only ever fires inside the END dispatch
     * that follows, so the pairing is exact.
     *
     * @param event the player tick event
     * @param ci the injection callback
     */
    @Inject(method = "tick", at = @At("HEAD"))
    private static void cultivation$stashTickingPlayer(TickEvent.PlayerTickEvent event,
                                                       CallbackInfo ci) {
        cultivation$currentPlayer = event.player instanceof ServerPlayer
                ? (ServerPlayer) event.player : null;
    }

    /**
     * A new sit drops the previous sit's total, so the popup never shows
     * a stale harvest. {@code start} returns its refusal code, so the
     * handler carries the required CallbackInfoReturnable (its value is
     * untouched).
     *
     * @param player the player starting the sit
     * @param cir the injection callback
     */
    @Inject(method = "start", at = @At("HEAD"))
    private static void cultivation$resetSitGain(ServerPlayer player,
                                                CallbackInfoReturnable<Integer> cir) {
        SitGain.reset(player.getUUID());
    }

    /**
     * The sit popup's two dead lines: the TP slot becomes this sit's
     * cultivation harvest, the mastery slot the focus it lands on.
     *
     * @param key the translation key Sparking asked for
     * @param args the translation args Sparking prepared
     * @return our line for the two redirected keys, Sparking's otherwise
     */
    @Redirect(method = "showLine", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"))
    private static MutableComponent cultivation$statusLine(String key, Object[] args) {
        if ("message.dmzsparking.meditation.line.tp".equals(key)) {
            return Component.translatable(
                    "message.dragonminez_cultivation.meditation.gain",
                    String.format(Locale.ROOT, "%.2f",
                            SitGain.of(cultivation$uuid())));
        }
        if ("message.dmzsparking.meditation.line.mastery".equals(key)) {
            return Component.translatable(
                    "message.dragonminez_cultivation.meditation.focus",
                    cultivation$focusLabel());
        }
        return Component.translatable(key, args);
    }

    /**
     * The one-time hint must not promise TP and form mastery any more.
     *
     * @param key the translation key Sparking asked for
     * @param args the translation args Sparking prepared (the keybind)
     * @return our hint for Sparking's key, Sparking's otherwise
     */
    @Redirect(method = "hintOnce", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"))
    private static MutableComponent cultivation$hintWording(String key, Object[] args) {
        if ("message.dmzsparking.meditation.hint".equals(key)) {
            return Component.translatable(
                    "message.dragonminez_cultivation.meditation.hint", args);
        }
        return Component.translatable(key, args);
    }

    /**
     * @return the ticking player's id, or null when none is stashed
     */
    private static UUID cultivation$uuid() {
        ServerPlayer player = cultivation$currentPlayer;
        return player == null ? null : player.getUUID();
    }

    /**
     * The sit's focus as a short label: the dantian for realm foci
     * (Energy ...), the raw target for aspect/group, the kind otherwise.
     *
     * @return the focus label (empty without a stashed player)
     */
    private static String cultivation$focusLabel() {
        ServerPlayer player = cultivation$currentPlayer;
        if (player == null) {
            return "";
        }
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
        if (data == null) {
            return "";
        }
        MeditationYield.Focus focus = MeditationYield.parseFocus(data.focus());
        if (focus.track() != null) {
            String id = focus.track().id();
            return Character.toUpperCase(id.charAt(0)) + id.substring(1);
        }
        if (focus.target() != null && !focus.target().isEmpty()) {
            return focus.target();
        }
        return focus.kind().name().toLowerCase(Locale.ROOT);
    }
}
//?}
