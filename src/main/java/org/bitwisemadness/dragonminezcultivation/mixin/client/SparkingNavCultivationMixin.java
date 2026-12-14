//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.yami.dmzsparking.client.menu.MenuBar;
import com.yami.dmzsparking.client.menu.SparkingScreen;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import org.bitwisemadness.dragonminezcultivation.client.CultivationScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The classic Sparking navigation bar gains the cultivation entry
 * (owner ruling: a Sparking-hub page): the bar is built in
 * {@code SparkingScreen.initNavigationButtons} from
 * {@code MenuBar.widgets(...)}, and the redirect hands the list they
 * return to {@link CultivationScreen#placeNavEntry} - which takes
 * Sparking's appearance slot where the bar carries one (the classic
 * area bar does not, so the entry lands after their last widget on
 * the first row) and opens the menu through their own screen-open
 * consumer.
 */
@Mixin(value = SparkingScreen.class, remap = false)
public final class SparkingNavCultivationMixin {

    private SparkingNavCultivationMixin() {
    }

    /**
     * Places the cultivation entry on the classic navigation bar.
     *
     * @param screen the screen the bar sits on
     * @param x the bar's ui width hint
     * @param y the bar's ui height hint
     * @param open their screen-open consumer
     * @return the bar's widgets with our entry in place
     */
    @Redirect(method = "initNavigationButtons", at = @At(value = "INVOKE",
            target = "Lcom/yami/dmzsparking/client/menu/MenuBar;widgets(Lnet/minecraft/client/gui/screens/Screen;IILjava/util/function/Consumer;)Ljava/util/List;"))
    private List<AbstractWidget> cultivation$cultivationEntry(Screen screen, int x,
                                                              int y,
                                                              Consumer<Screen> open) {
        List<AbstractWidget> widgets = MenuBar.widgets(screen, x, y, open);
        CultivationScreen.placeNavEntry(widgets, open);
        return widgets;
    }
}
//?}
