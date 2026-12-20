//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.meditation;

import com.yami.dmzsparking.meditation.Meditation;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Invokes {@code Meditation.stop} (cited, javap on the pinned
 * dmzsparking 9657085 mapped jar: {@code static void stop(ServerPlayer,
 * String, boolean)} - package-private, unreachable from our package).
 * Canon A111 needs it because a Sparking sit running when a
 * tribulation begins would keep running into the strikes: its hurt
 * hook ends it on the first strike, and its stop clears the shared
 * ki animation (the pose the tribulation now holds). The tribulation
 * stops the sit itself at {@code begin}, with its own reason word.
 */
@Mixin(value = Meditation.class, remap = false)
public interface MeditationStopInvoker {

    /**
     * Invokes {@code Meditation.stop} - the same terminator every
     * Sparking end path uses (session clock, hurt, logout, toggle).
     *
     * @param player the player whose sit ends
     * @param reason the stop reason (the summary's reason key suffix;
     *     our lang carries the tribulation wording)
     * @param tell whether the end is announced
     */
    @Invoker("stop")
    static void cultivation$stop(ServerPlayer player, String reason,
                                 boolean tell) {
        throw new AssertionError("mixin invoker not applied");
    }
}
//?}
