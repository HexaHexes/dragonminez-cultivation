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
import org.bitwisemadness.dragonminezcultivation.focus.FocusOptions;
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
 * thread, sequential events). The two redirects target
 * {@code Component.translatable} - an MC method whose production name
 * is an SRG symbol - so each carries an explicit {@code remap = true}:
 * the annotation processor only honours remap values written in the
 * class file, and the class-level {@code remap = false} (which protects
 * Sparking's own {@code showLine}/{@code hintOnce} selectors) would
 * otherwise silence them - the injection then matches nothing on a
 * production launch, as the first live run proved.</p>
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
     * untouched). The aura stage resets with it - a fresh sit restarts
     * at Calm.
     *
     * @param player the player starting the sit
     * @param cir the injection callback
     */
    @Inject(method = "start", at = @At("HEAD"))
    private static void cultivation$resetSitGain(ServerPlayer player,
                                                CallbackInfoReturnable<Integer> cir) {
        SitGain.reset(player.getUUID());
        player.getCapability(CultivationData.INSTANCE).ifPresent(
                data -> data.setMeditationStage(-1));
    }

    /**
     * Every sit ending (moved, hurt, logout, stop) clears the aura
     * stage, so the outline fades with the sit.
     *
     * @param player the player whose sit ends
     * @param reason Sparking's stop reason
     * @param silent whether the end is announced
     * @param ci the injection callback
     */
    @Inject(method = "stop", at = @At("HEAD"))
    private static void cultivation$clearStageOnStop(ServerPlayer player,
                                                    String reason,
                                                    boolean silent,
                                                    CallbackInfo ci) {
        player.getCapability(CultivationData.INSTANCE).ifPresent(
                data -> data.setMeditationStage(-1));
    }

    /**
     * The sit popup's two dead lines: the TP slot becomes this sit's
     * cultivation harvest, the mastery slot the focus it lands on.
     *
     * @param key the translation key Sparking asked for
     * @param args the translation args Sparking prepared
     * @return our line for the two redirected keys, Sparking's otherwise
     */
    @Redirect(method = "showLine", remap = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"))
    private static MutableComponent cultivation$statusLine(String key, Object[] args) {
        if ("message.dmzsparking.meditation.line.head".equals(key)) {
            cultivation$recordStage(args);
        }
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
     * The popup's head line carries the sit's stage (Sparking builds it
     * from {@code MeditationRules.stage} every 20 ticks): record it on
     * the capability so the aura outline can render from the synced
     * copy. Accepts both a translatable stage key and the plain stage
     * name - Sparking's {@code stageName} hands either over.
     *
     * @param args the head line's prepared translation args
     */
    private static void cultivation$recordStage(Object[] args) {
        ServerPlayer player = cultivation$currentPlayer;
        if (player == null || args.length == 0
                || !(args[0] instanceof Component stageComponent)) {
            return;
        }
        int stage = -1;
        if (stageComponent.getContents()
                instanceof net.minecraft.network.chat.contents.TranslatableContents
                        contents) {
            String key = contents.getKey();
            stage = cultivation$stageOf(
                    key.substring(key.lastIndexOf('.') + 1));
        }
        if (stage < 0) {
            stage = cultivation$stageOf(
                    stageComponent.getString().toLowerCase(Locale.ROOT));
        }
        if (stage >= 0) {
            final int found = stage;
            player.getCapability(CultivationData.INSTANCE).ifPresent(
                    data -> data.setMeditationStage(found));
        }
    }

    /**
     * @param token the stage token ({@code calm} ... {@code transcendent})
     * @return the stage index, or -1 when unknown
     */
    private static int cultivation$stageOf(String token) {
        return switch (token) {
            case "calm" -> 0;
            case "focused" -> 1;
            case "centered" -> 2;
            case "deep" -> 3;
            case "transcendent" -> 4;
            default -> -1;
        };
    }

    /**
     * The one-time hint must not promise TP and form mastery any more.
     *
     * @param key the translation key Sparking asked for
     * @param args the translation args Sparking prepared (the keybind)
     * @return our hint for Sparking's key, Sparking's otherwise
     */
    @Redirect(method = "hintOnce", remap = true, at = @At(value = "INVOKE",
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
     * The sit's focus, stated the way the picker names it (owner
     * ruling: the popup names the focus in words, never a raw id).
     *
     * @return the focus label (empty without a stashed player)
     */
    private static Component cultivation$focusLabel() {
        ServerPlayer player = cultivation$currentPlayer;
        if (player == null) {
            return Component.literal("");
        }
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
        if (data == null) {
            return Component.literal("");
        }
        return FocusOptions.labelFor(data.focus());
    }
}
//?}
