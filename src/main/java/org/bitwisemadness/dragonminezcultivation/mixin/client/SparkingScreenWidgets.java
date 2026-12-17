//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.yami.dmzsparking.client.menu.SparkingScreen;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Reaches {@code SparkingScreen.left} - the frame's own widget
 * placement (column bookkeeping plus the listener list), which the
 * KPR/BPR {@code +} buttons must go through exactly like the stock
 * ones. The method is {@code protected} on a class in another
 * package, so neither {@code @Shadow} (inherited members are not
 * resolvable against the target - mixin-rules rule 1) nor a plain
 * call compiles from our package; the interface targets the class
 * that DECLARES it and the generated implementation lives inside
 * that class, where the protected call is legal. The repository's
 * {@code @Invoker} precedent ({@code UpdateSkillC2SInvoker},
 * {@code KiAttackDataInvoker}) is registered in the mixin config
 * the same way.
 *
 * <p>The target method is generic ({@code <T extends AbstractWidget>
 * T left(T)}); the invoker declares its erasure, which is the
 * descriptor the annotation processor resolves.</p>
 */
@Mixin(value = SparkingScreen.class, remap = false)
public interface SparkingScreenWidgets {

    /**
     * Places a widget in the frame's left column.
     *
     * @param widget the widget to place
     * @return the same widget (stock return value)
     */
    @Invoker("left")
    AbstractWidget cultivation$left(AbstractWidget widget);
}
//?}
