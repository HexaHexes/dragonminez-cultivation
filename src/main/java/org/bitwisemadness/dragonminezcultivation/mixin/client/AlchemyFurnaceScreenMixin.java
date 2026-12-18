//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import org.bitwisemadness.dragonminezcultivation.block.AlchemyMachine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The A67 GUI seam: draw our overlay over the vanilla furnace panel
 * (canon A67 - vanilla models and textures worn under the alchemical
 * art). javap-verified anatomy of {@code AbstractFurnaceScreen#renderBg}:
 * the FIRST {@code GuiGraphics.blit} draws the whole vanilla panel
 * (u=v=0, w=imageWidth, h=imageHeight, ordinal 0), then the fuel flame
 * and then the arrow progress - so this redirect re-issues the panel
 * blit and follows it with the overlay, and the vanilla flame and arrow
 * still paint ON TOP of our art afterwards (the burn/cook indicators
 * stay readable wherever the art sits). Detection goes through the
 * menu's container: only an {@link AlchemyMachine} block entity wears
 * the overlay, so stock furnaces and other mods' furnaces draw their
 * own panel untouched. x/y arrive as the screen's leftPos/topPos, so no
 * position access is needed (docs/mixin-rules.md rule 2: plain
 * bytecode, zero shadows).
 */
@Mixin(AbstractFurnaceScreen.class)
public abstract class AlchemyFurnaceScreenMixin {

    @Redirect(method = "renderBg(Lnet/minecraft/client/gui/GuiGraphics;FII)V",
            at = @At(value = "INVOKE", ordinal = 0,
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blit("
                            + "Lnet/minecraft/resources/ResourceLocation;"
                            + "IIIIII)V"))
    private void cultivation$alchemyOverlay(GuiGraphics graphics,
            ResourceLocation texture, int x, int y, int u, int v,
            int width, int height) {
        graphics.blit(texture, x, y, u, v, width, height);
        AbstractFurnaceScreen<?> self = (AbstractFurnaceScreen<?>) (Object) this;
        AbstractFurnaceMenu menu = self.getMenu();
        if (menu instanceof AbstractFurnaceMenuAccessor accessor
                && accessor.getContainer() instanceof AlchemyMachine machine) {
            graphics.blit(machine.guiTexture(), x, y, 0, 0, width, height);
        }
    }
}
//?}
