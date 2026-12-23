//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.sparking;

import com.yami.dmzsparking.openworld.Discovery;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Invokes {@code Discovery.title} (cited, javap on the pinned
 * dmzsparking 9657085 mapped jar: {@code static void title(ServerPlayer,
 * Component, Component)} - package-private, unreachable from our
 * package): Sparking's own milestone announcer - the vanilla title
 * packet trio (animation 10/50/20 ticks, the title GOLD, the subtitle
 * YELLOW) its world-discovery milestones ride. Canon A116 reuses the
 * exact channel for cultivation's big events, so a breakthrough
 * announces the way every other Sparking milestone does - same pace,
 * same colors, one announcer.
 */
@Mixin(value = Discovery.class, remap = false)
public interface DiscoveryTitleInvoker {

    /**
     * Invokes {@code Discovery.title} - the milestone announcer.
     *
     * @param player the holder to announce to
     * @param title the headline (Discovery styles it GOLD)
     * @param subtitle the detail line (Discovery styles it YELLOW)
     */
    @Invoker("title")
    static void cultivation$title(ServerPlayer player, Component title,
                                  Component subtitle) {
        throw new AssertionError("mixin invoker not applied");
    }
}
//?}
