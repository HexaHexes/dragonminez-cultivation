//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.meditation;

import com.yami.dmzsparking.meditation.Meditation;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.focus.FocusOptions;
import org.bitwisemadness.dragonminezcultivation.meditation.MeditationTimeText;
import org.bitwisemadness.dragonminezcultivation.meditation.MeditationYield;
import org.bitwisemadness.dragonminezcultivation.meditation.SitGain;
import org.bitwisemadness.dragonminezcultivation.pills.PillBoosts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The meditation status popup speaks cultivation (cultivation#6,
 * directive "update the meditation status popup"): Sparking's per-20-tick
 * sit popup showed session TP and form mastery - both dead since M2a's
 * payout redirect - so those lines now carry this sit's cultivation
 * harvest and the focus it lands on, and the once-per-player hint drops
 * its "pays TP and form mastery" claim.
 *
 * <p>The player is stashed at {@code tick} HEAD: {@code showLine} is
 * always called from inside that same dispatch, so the redirect pairs
 * with the right player even with several sits running (one server
 * thread, sequential events). The message redirects target
 * {@code Component.translatable} - an MC method whose production name
 * is an SRG symbol - so each carries an explicit {@code remap = true}:
 * the annotation processor only honours remap values written in the
 * class file, and the class-level {@code remap = false} (which protects
 * Sparking's own {@code showLine}/{@code hintOnce} selectors) would
 * otherwise silence them - the injection then matches nothing on a
 * production launch, as the first live run proved.</p>
 *
 * <p>Three of Sparking's messages are reworded here: the sit popup's
 * gain line, the end-of-sit summary and the daily-limit line. The
 * focus line no longer waits on Sparking's mastery gate - it rides the
 * gain add in {@code showLine} instead, so it renders for every sit.
 *
 * <p>The session-limit line is not a reword: session time at 0 ends
 * the sit (owner ruling), through Sparking's own {@code stop} with the
 * stock reason slot carrying our {@code reason.session} wording. The
 * day limit still only announces - the sit continues.</p>
 */
@Mixin(value = Meditation.class, remap = false)
public final class MeditationStatusMixin {

    /** The player whose tick dispatch is running (overwritten every event). */
    private static ServerPlayer cultivation$currentPlayer;

    /** The player whose sit is ending (stashed at stop HEAD, read once). */
    private static ServerPlayer cultivation$stoppingPlayer;

    private MeditationStatusMixin() {
    }

    /**
     * Sparking's session budget in seconds ({@code SESSION_MINUTES * 60}).
     * A 0-minute config means "no rewards" (MeditationConfig's own
     * comment), not an exhausted session, so the session-limit redirect
     * must read this before it terminates a sit.
     *
     * @return the configured session length in seconds
     */
    @Shadow
    private static int sessionSeconds() {
        throw new AssertionError();
    }

    /**
     * Sparking's sit terminator: drops the session from {@code ACTIVE},
     * ends the float, stamps the budget's cooldown and sends the
     * end-of-sit summary when {@code tell} is set. Shadowed so the
     * session-limit redirect can end a sit exactly like every other
     * stop reason does.
     *
     * @param player the player whose sit ends
     * @param reason Sparking's stop reason
     * @param tell whether the end is announced
     */
    @Shadow
    static void stop(ServerPlayer player, String reason, boolean tell) {
        throw new AssertionError();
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
     * The outline-state sweep (canon A74.1): the aura stage is session
     * state, so it exists exactly while Sparking's {@code ACTIVE} map
     * carries a session for this player. Every end path - manual
     * {@code toggle}, the session clock, and the automatic ones
     * (javap-cited: {@code tick} -> {@code interruption} returning
     * {@code dimension}/{@code moved}/{@code fight}/{@code form}/
     * {@code training}, plus {@code onHurt}/{@code onAttack}/
     * {@code onDeath}/{@code onDimension}/{@code onLogout}/
     * {@code onStopping}) - ends up dropping that entry, and this sweep
     * clears a stage that outlived it. One map lookup per player tick,
     * and it fires for whichever hook ran, so no end path can leave the
     * client fading nothing.
     *
     * @param event the player tick event
     * @param ci the injection callback
     */
    @Inject(method = "tick", at = @At("HEAD"))
    private static void cultivation$sweepEndedSessionStage(
            TickEvent.PlayerTickEvent event, CallbackInfo ci) {
        if (!(event.player instanceof ServerPlayer player)
                || Meditation.meditating(player.getUUID())) {
            return;
        }
        player.getCapability(CultivationData.INSTANCE).ifPresent(data -> {
            if (data.meditationStage() >= 0) {
                data.setMeditationStage(-1);
            }
        });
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
     * stage, so the outline fades with the sit. The player is stashed
     * for the summary redirect below - stop also fires from hurt,
     * death, dimension and logout events, where the tick-stashed player
     * may be a different one.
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
        cultivation$stoppingPlayer = player;
        player.getCapability(CultivationData.INSTANCE).ifPresent(
                data -> data.setMeditationStage(-1));
    }

    /**
     * The end-of-sit summary's two dead slots: the stock "+0 TP,
     * mastery +0.00" args become this sit's cultivation harvest and the
     * focus it landed on, and the reward section reads
     * {@code +<gain> <focus>} - "+1.54 Realm Breakthrough", no TP unit
     * and no mastery clause bolted on (canon A33). The wording is ours
     * too - Sparking's stock line claims TP and mastery in exactly
     * those slots. The player comes from the stop HEAD stash (the
     * tick-stashed one may belong to another player), so the harvest
     * and focus are read from the sit that is actually ending.
     *
     * <p>A74.3: with {@code meditation.noTimeLimits} on, the summary
     * switches to the key without the "Today ... left / session ...
     * left" tail - the time-left segment is a time-limit mention, and
     * the ruling strips every one of them while the knob stands.</p>
     *
     * @param key the translation key Sparking asked for
     * @param args the translation args Sparking prepared (7 slots)
     * @return our summary for Sparking's summary key, Sparking's otherwise
     */
    @Redirect(method = "stop", remap = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"))
    private static MutableComponent cultivation$summaryLine(String key, Object[] args) {
        if (!"message.dmzsparking.meditation.summary".equals(key)) {
            return Component.translatable(key, args);
        }
        ServerPlayer player = cultivation$stoppingPlayer;
        args[3] = String.format(Locale.ROOT, "%.2f",
                SitGain.of(player == null ? null : player.getUUID()));
        args[4] = cultivation$focusLabel(player);
        return Component.translatable(CultivationConfig.meditationNoTimeLimits()
                        ? "message.dragonminez_cultivation.meditation"
                                + ".summary.unlimited"
                        : "message.dragonminez_cultivation.meditation.summary",
                args);
    }

    /**
     * The daily-limit line: Sparking's cooldown clock is dropped and
     * the day wording becomes ours. The session-limit line ends the
     * sit instead (owner ruling: session time at 0 terminates) - the
     * stock yellow once-line is replaced by the end-of-sit summary,
     * whose reason slot carries our {@code reason.session} wording.
     * Every other key passes through with its original args.
     *
     * <p>A74.3: neither line may fire while {@code noTimeLimits} is
     * on - the {@code pays} redirect below already keeps the budgets
     * out of the announcement path, and these guards are the
     * belt-and-braces that no limit wording can reach a player with
     * the knob set.</p>
     *
     * @param key the translation key Sparking asked for
     * @param args the translation args Sparking prepared
     * @return our line for Sparking's day key, empty once a session
     *         is stopped or the knob is on, Sparking's otherwise
     */
    @Redirect(method = "cycle", remap = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"))
    private static MutableComponent cultivation$limitLine(String key, Object[] args) {
        boolean noTimeLimits = CultivationConfig.meditationNoTimeLimits();
        if ("message.dmzsparking.meditation.limit.day".equals(key)) {
            return noTimeLimits ? Component.empty() : Component.translatable(
                    "message.dragonminez_cultivation.meditation.limit.day");
        }
        // A 0-minute config reads as an exhausted session too; it means
        // "no rewards", so it must keep the announce-and-sit behaviour.
        if ("message.dmzsparking.meditation.limit.session".equals(key)
                && !noTimeLimits && sessionSeconds() > 0) {
            ServerPlayer player = cultivation$currentPlayer;
            if (player == null) {
                // Never stop a wrong player: log, keep the stock line.
                DragonMineZCultivation.LOGGER.warn(
                        "Session limit reached with no ticking player stashed;"
                        + " leaving the meditation session running");
            } else {
                stop(player, "session", true);
                return Component.empty();
            }
        }
        return Component.translatable(key, args);
    }

    /**
     * The budget status line (canon A74.3): {@code /dmzsparking
     * meditate status} prints today's left, the session's left and the
     * cooldown clock - three time-limit mentions. With the knob on they
     * are replaced by one line that states there is no clock at all;
     * with it off, Sparking's line stands as it ships.
     *
     * @param key the translation key Sparking asked for
     * @param args the translation args Sparking prepared
     * @return the unlimited line for Sparking's status key, Sparking's
     *         otherwise
     */
    @Redirect(method = "status", remap = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"))
    private static MutableComponent cultivation$statusBudgetLine(String key,
                                                                Object[] args) {
        if (CultivationConfig.meditationNoTimeLimits()
                && "message.dmzsparking.meditation.status".equals(key)) {
            return Component.translatable(
                    "message.dragonminez_cultivation.meditation.status"
                            + ".unlimited");
        }
        return Component.translatable(key, args);
    }

    /**
     * The sit popup's dead TP slot: it becomes this sit's cultivation
     * harvest. The stock mastery slot passes through - it only renders
     * for players whose UI mastery still grows, and the focus line is
     * appended by {@code cultivation$focusAfterGain} instead.
     *
     * @param key the translation key Sparking asked for
     * @param args the translation args Sparking prepared
     * @return our line for the redirected key, Sparking's otherwise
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
        return Component.translatable(key, args);
    }

    /**
     * The focus line must always render: Sparking only adds its mastery
     * line when {@code session.mastery > 0}, and decision 7 keeps that
     * at zero for everyone - the last Ultra Instinct channel is
     * redirected in the payout mixin too. The focus therefore rides the
     * gain add (the popup's first element), so every sit shows it right
     * after the harvest, and an active pill
     * boost on the sit's own path appends its line (canon A11).
     *
     * @param parts the popup's lines, gain first
     * @param gain the gain element Sparking is adding
     * @return true - the gain element was added
     */
    @Redirect(method = "showLine", remap = false, at = @At(value = "INVOKE",
            ordinal = 0,
            target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private static boolean cultivation$focusAfterGain(List<Object> parts,
                                                      Object gain) {
        parts.add(gain);
        parts.add(cultivation$focusLabel());
        Component boost = cultivation$boostLine();
        if (boost != null) {
            parts.add(boost);
        }
        return true;
    }

    /**
     * The info popup's time-limit lines (canon A102.1): Sparking's
     * {@code showLine} builds the board's body out of seven {@code
     * List.add} calls - ordinal 4 the {@code line.unpaid.*} notice,
     * 5 {@code line.today} ("Today %s left"), 6 {@code line.session}
     * ("Session %s left") - and joins the parts with {@code " . "}
     * (javap: adds at offsets 290/321/349, keys at 301/329, unpaid
     * concat bootstrap #8). A74.3's sweep hung on {@code status},
     * never on {@code showLine}, so these two kept their clocks;
     * with {@code meditation.noTimeLimits} on they are dropped from
     * the list entirely (never rendered as empty parts, which would
     * leave stray separators in the board), and off they stand as
     * Sparking ships them.
     *
     * @param parts the popup's lines
     * @param line the line about to be added
     * @return false while the knob drops the line, else the add
     */
    @Redirect(method = "showLine", remap = false, at = @At(value = "INVOKE",
            ordinal = 4, target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private static boolean cultivation$skipUnpaidLine(List<Object> parts,
                                                      Object line) {
        return cultivation$addUnlessTimeLimit(parts, line);
    }

    /** The popup's "Today %s left" line (A102.1, {@code showLine} ordinal 5). */
    @Redirect(method = "showLine", remap = false, at = @At(value = "INVOKE",
            ordinal = 5, target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private static boolean cultivation$skipTodayLine(List<Object> parts,
                                                     Object line) {
        return cultivation$addUnlessTimeLimit(parts, line);
    }

    /** The popup's "Session %s left" line (A102.1, {@code showLine} ordinal 6). */
    @Redirect(method = "showLine", remap = false, at = @At(value = "INVOKE",
            ordinal = 6, target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private static boolean cultivation$skipSessionLine(List<Object> parts,
                                                       Object line) {
        return cultivation$addUnlessTimeLimit(parts, line);
    }

    /**
     * Adds one popup line unless the A102.1 rule suppresses its key
     * - the line arrives as the translatable component Sparking just
     * built, so its key is readable here.
     *
     * @param parts the popup's lines
     * @param line the line about to be added
     * @return false while the knob drops it, else the add's answer
     */
    private static boolean cultivation$addUnlessTimeLimit(List<Object> parts,
                                                          Object line) {
        if (line instanceof Component component
                && component.getContents()
                        instanceof net.minecraft.network.chat.contents
                                .TranslatableContents contents
                && MeditationTimeText.suppressed(contents.getKey())) {
            return false;
        }
        return parts.add(line);
    }

    /**
     * The active pill boost line (canon A11): only for an unexpired
     * boost whose path is this sit's focus path - a boost that pays
     * nothing this sit is not announced.
     *
     * @return the line, or null when no boost covers this sit
     */
    private static Component cultivation$boostLine() {
        ServerPlayer player = cultivation$currentPlayer;
        if (player == null || !CultivationConfig.pillsEnabled()) {
            return null;
        }
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
        if (data == null) {
            return null;
        }
        CultivationData.PillBoost boost = data.pillBoost(
                player.level().getGameTime());
        if (boost == null || boost.path() != PillBoosts.pathOfFocus(
                MeditationYield.parseFocus(data.focus()))) {
            return null;
        }
        int percent = (int) Math.round((boost.multiplier() - 1.0D) * 100.0D);
        int seconds = (int) Math.ceil(
                (boost.expiresAt() - player.level().getGameTime()) / 20.0D);
        return Component.translatable(
                "message.dragonminez_cultivation.meditation.pill",
                Component.translatable(boost.path().labelKey()), percent,
                seconds);
    }

    /**
     * The popup's head line carries the sit's stage (Sparking builds it
     * from {@code MeditationRules.stage} every 20 ticks): record it on
     * the capability so the aura outline can render from the synced
     * copy. Accepts both a translatable stage key and the plain stage
     * name - Sparking's {@code stageName} hands either over.
     *
     * <p>A74.1: the record is refused unless Sparking still carries a
     * session for this player. {@code tick} keeps running after its own
     * {@code cycle} call has stopped the sit (javap: {@code cycle} at
     * offset 226 may {@code stop} on the session-limit line, and the
     * {@code showLine} at offset 250 still follows with the stale local
     * session) - that re-record is what left the outline up after an
     * automatic end, with no later {@code stop} left to clear it.</p>
     *
     * @param args the head line's prepared translation args
     */
    private static void cultivation$recordStage(Object[] args) {
        ServerPlayer player = cultivation$currentPlayer;
        if (player == null || args.length == 0
                || !(args[0] instanceof Component stageComponent)) {
            return;
        }
        if (!Meditation.meditating(player.getUUID())) {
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
     * @return the ticking player's focus label (empty without one)
     */
    private static Component cultivation$focusLabel() {
        return cultivation$focusLabel(cultivation$currentPlayer);
    }

    /**
     * @param player the player whose focus is named (may be null)
     * @return that player's focus label (empty without one)
     */
    private static Component cultivation$focusLabel(ServerPlayer player) {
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
