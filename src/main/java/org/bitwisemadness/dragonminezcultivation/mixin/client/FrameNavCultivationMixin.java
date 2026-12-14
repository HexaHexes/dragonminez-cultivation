//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.yami.dmzsparking.client.menu.frame.MenuFrame;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.gui.components.AbstractWidget;
import org.bitwisemadness.dragonminezcultivation.client.CultivationScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The frame navigation bar carries the cultivation entry (owner
 * ruling: a Sparking-hub page): {@code MenuFrame.initNavigationButtons}
 * iterates {@code FrameBar.widgets(...)}'s list exactly once, and
 * {@code FrameBar} itself is package-private - so the redirect hooks
 * the iteration instead, handing the list to
 * {@link CultivationScreen#placeNavEntry} before their bar walks it.
 * The entry takes Sparking's appearance slot in the character page
 * row where that slot exists; the frame bar carries no screen-open
 * consumer we can reach, so a direct open is passed along.
 */
@Mixin(value = MenuFrame.class, remap = false)
public final class FrameNavCultivationMixin {

    private FrameNavCultivationMixin() {
    }

    /**
     * Places the cultivation entry before the frame bar iterates.
     *
     * @param widgets the bar's widgets
     * @return their iterator, over the list with our entry in place
     */
    @Redirect(method = "initNavigationButtons", at = @At(value = "INVOKE",
            target = "Ljava/util/List;iterator()Ljava/util/Iterator;"))
    private Iterator<AbstractWidget> cultivation$cultivationEntry(
            List<AbstractWidget> widgets) {
        CultivationScreen.placeNavEntry(widgets, null);
        return widgets.iterator();
    }
}
//?}
