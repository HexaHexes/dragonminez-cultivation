//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.resources.ResourceLocation;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.client.AlchemyFurnaceScreen;
import org.bitwisemadness.dragonminezcultivation.client.AlchemyBlastFurnaceScreen;
import org.bitwisemadness.dragonminezcultivation.client.AlchemySmokerScreen;
import org.bitwisemadness.dragonminezcultivation.client.AlchemyScreenLayout;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The A86/A86.1/A86.2/A87 render seam: three redirects over
 * {@code AbstractFurnaceScreen#renderBg}'s three blits (javap-cited
 * ordinals: 0 panel, 1 flame, 2 arrow - all the 7-int GuiGraphics.blit
 * overload):
 *
 * <ol>
 * <li><b>Panel (ordinal 0)</b> - our custom screens pass the COMPLETE
 * A86 texture; the redirect re-issues the blit with the
 * texture-size-explicit overload at the EXACT vanilla bg rect
 * ({@code leftPos, topPos, imageWidth=176, imageHeight=166} - A86.2
 * owner spec: "the blit must cover the vanilla bg footprint",
 * verified live by border pixels at the bg rect edges). The 7-int
 * overload javap-shows hard-codes a 256x256 sheet, hence the explicit
 * texture dims; vanilla screens take the untouched branch.</li>
 * <li><b>Flame (ordinal 1)</b> - A87/A86.2: the tinted fill drawn into
 * the art's flame rect - bottom-anchored growth
 * ({@code h = round((lit+1) * fh / 14)}, {@code v = fh - h}), source
 * {@code textures/widget/<machine>_flame.png} sized to that rect.
 * Anchored at the captured panel origin + rect (A86.1 subtracted the
 * bleed twice and pulled fills dx px left - fixed).</li>
 * <li><b>Arrow (ordinal 2)</b> - A87/A86.2: the tinted fill drawn into
 * the art's arrow rect, left-anchored growth
 * ({@code w = round((progress+1) * aw / 24)}), source
 * {@code textures/widget/<machine>_arrow.png}.</li>
 * </ol>
 *
 * A86.1/A86.2 (owner: "scaled down a bit too much", then "the lever
 * is the draw size, not the texture"): the art's own lattice is
 * tighter than vanilla (pitch 17/15/17.5 vs 18), so the TEXTURE is
 * content-scaled by s = 18/pitch and pre-cropped to 176x166 by the
 * pipeline while the draw stays the exact bg rect; menu slots and
 * these widget rects are the art holes under the same transform
 * (FLAG: the Still's s is capped at 1.102 to spare its 5px frame -
 * its grid lands at ~16.5, 8% under vanilla). Layouts are keyed by
 * the texture path (same identity as the widget derivation); the
 * vanilla-shaped fallback keeps pre-A86 behaviour. The geometry
 * record lives in the client package - nested classes are illegal in
 * the mixin package (IllegalClassLoadError, seen in runData).
 *
 * Identity: the texture argument's namespace - our screens pass our
 * textures for all three blits, so no menu/title lookup is needed.
 * Vanilla machines take the untouched branch of every redirect.
 *
 * <p><b>A90</b>: the recipe book is removed for our machines only -
 * see {@code cultivation$hideRecipeBook} (create-then-hide of the
 * toggle button at init RETURN; the component stays non-null and
 * inert, vanilla furnace screens are untouched).</p>
 */
@Mixin(AbstractFurnaceScreen.class)
public abstract class AlchemyFurnaceScreenMixin {

    /** Crucible: flame (47,37,9,12), arrow (68,37,38,12). */
    private static final AlchemyScreenLayout FURNACE_LAYOUT =
            new AlchemyScreenLayout(47, 37, 9, 12, 68, 37, 38, 12);
    /** Still: flame (52,32,8,11), arrow (76,30,31,13). */
    private static final AlchemyScreenLayout SMOKER_LAYOUT =
            new AlchemyScreenLayout(52, 32, 8, 11, 76, 30, 31, 13);
    /** Forge: flame (55,39,8,12), arrow (77,40,29,11). */
    private static final AlchemyScreenLayout BLAST_LAYOUT =
            new AlchemyScreenLayout(55, 39, 8, 12, 77, 40, 29, 11);
    /** Vanilla-shaped fallback (pre-A86 geometry). */
    private static final AlchemyScreenLayout VANILLA_LAYOUT =
            new AlchemyScreenLayout(56, 35, 14, 14, 79, 34, 24, 16);

    /**
     * Panel origin captured by the ordinal-0 (panel) redirect - the
     * flame/arrow blits arrive as {@code leftPos+56}/{@code +79} with
     * vanilla's own offsets baked in, so they read the origin here
     * instead of re-deriving it (ordinals run 0,1,2 in order).
     */
    @Unique
    private int dragonminezAlchemyX;
    @Unique
    private int dragonminezAlchemyY;

    @Redirect(method = "renderBg(Lnet/minecraft/client/gui/GuiGraphics;FII)V",
            at = @At(value = "INVOKE", ordinal = 0,
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blit("
                            + "Lnet/minecraft/resources/ResourceLocation;"
                            + "IIIIII)V"))
    private void cultivation$alchemyPanel(GuiGraphics graphics,
            ResourceLocation texture, int x, int y, int u, int v,
            int width, int height) {
        if (isAlchemy(texture)) {
            dragonminezAlchemyX = x;
            dragonminezAlchemyY = y;
            graphics.blit(texture, x, y, 0, 0.0F, 0.0F, width, height,
                    width, height);
        } else {
            graphics.blit(texture, x, y, u, v, width, height);
        }
    }

    @Redirect(method = "renderBg(Lnet/minecraft/client/gui/GuiGraphics;FII)V",
            at = @At(value = "INVOKE", ordinal = 1,
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blit("
                            + "Lnet/minecraft/resources/ResourceLocation;"
                            + "IIIIII)V"))
    private void cultivation$alchemyFlame(GuiGraphics graphics,
            ResourceLocation texture, int x, int y, int u, int v,
            int width, int height) {
        if (isAlchemy(texture)) {
            AlchemyScreenLayout l = layout(texture);
            int h = Math.max(1, Math.round(height * l.fh() / 14.0F));
            int bottom = dragonminezAlchemyY + l.fy() + l.fh();
            graphics.blit(bars(texture, "_flame"),
                    dragonminezAlchemyX + l.fx(), bottom - h,
                    0, l.fh() - h, l.fw(), h, l.fw(), l.fh());
        } else {
            graphics.blit(texture, x, y, u, v, width, height);
        }
    }

    @Redirect(method = "renderBg(Lnet/minecraft/client/gui/GuiGraphics;FII)V",
            at = @At(value = "INVOKE", ordinal = 2,
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blit("
                            + "Lnet/minecraft/resources/ResourceLocation;"
                            + "IIIIII)V"))
    private void cultivation$alchemyArrow(GuiGraphics graphics,
            ResourceLocation texture, int x, int y, int u, int v,
            int width, int height) {
        if (isAlchemy(texture)) {
            AlchemyScreenLayout l = layout(texture);
            int w = Math.max(1, Math.round(width * l.aw() / 24.0F));
            graphics.blit(bars(texture, "_arrow"),
                    dragonminezAlchemyX + l.ax(),
                    dragonminezAlchemyY + l.ay(),
                    0, 0, w, l.ah(), l.aw(), l.ah());
        } else {
            graphics.blit(texture, x, y, u, v, width, height);
        }
    }

    /**
     * A90: no recipe book on our three machines (vanilla furnaces
     * keep theirs). {@code AbstractFurnaceScreen.init} javap-shows the
     * whole recipe-book block: {@code recipeBookComponent.init(...)},
     * {@code updateScreenPosition(...)}, then {@code new ImageButton}
     * ({@code textures/gui/recipe_button.png}) registered via
     * {@code addRenderableWidget}. The component itself cannot be
     * skipped or nulled: every recipe-book method on this class
     * dereferences {@code recipeBookComponent} unconditionally
     * (init/containerTick/render/mouseClicked/slotClicked/keyPressed/
     * hasClickedOutside/charTyped/recipesUpdated - a null component
     * NPEs at init), so the seam is create-then-hide: for our screens
     * only, the toggle button's {@code visible} flag goes false.
     *
     * <p>That flag gates both paths (bytecode-cited):
     * {@code AbstractWidget.render} starts with {@code getfield
     * visible; ifeq} and {@code AbstractWidget.mouseClicked} checks
     * {@code active && visible}. With the button dead the book can
     * never become visible - {@code toggleVisibility}'s only caller
     * for furnace screens is the button's onPress lambda (client-jar
     * scan: RecipeBookComponent, InventoryScreen, CraftingScreen,
     * AbstractFurnaceScreen - no keybind), and while invisible
     * {@code slotClicked} skips ghost-recipe population and
     * {@code keyPressed}/{@code charTyped} fall through to the screen
     * unchanged (both gate on {@code isVisible()} first).</p>
     *
     * @param ci mixin callback
     */
    @Inject(method = "init()V", at = @At("RETURN"))
    private void cultivation$hideRecipeBook(CallbackInfo ci) {
        if (!isOurMachineScreen(this)) {
            return;
        }
        for (GuiEventListener child : ((Screen) (Object) this).children()) {
            if (child instanceof ImageButton button) {
                button.visible = false;
            }
        }
    }

    /**
     * The A90 guard, behind an {@code Object} parameter on purpose:
     * {@code this} in a mixin handler is statically the mixin class, so
     * an inline {@code instanceof} trips SpotBugs BC_IMPOSSIBLE_INSTANCEOF
     * (at runtime the merge makes {@code this} the screen itself).
     *
     * @param screen the screen instance ({@code this} after mixin merge)
     * @return true only for our three machine screens
     */
    private static boolean isOurMachineScreen(Object screen) {
        return screen instanceof AlchemyFurnaceScreen
                || screen instanceof AlchemyBlastFurnaceScreen
                || screen instanceof AlchemySmokerScreen;
    }

    /**
     * @param texture the texture argument of the blit
     * @return true when the screen draws one of our machine panels
     */
    private static boolean isAlchemy(ResourceLocation texture) {
        return DragonMineZCultivation.MOD_ID.equals(texture.getNamespace());
    }

    /**
     * @param gui the panel texture ({@code textures/gui/container/<m>.png})
     * @return the bare machine name {@code <m>} (widget/layout key)
     */
    private static String base(ResourceLocation gui) {
        String path = gui.getPath();
        return path.substring(path.lastIndexOf('/') + 1, path.length() - 4);
    }

    /**
     * @param gui the panel texture ({@code textures/gui/container/<m>.png})
     * @param suffix {@code _flame} or {@code _arrow}
     * @return the widget fill texture ({@code textures/widget/<m><suffix>})
     */
    private static ResourceLocation bars(ResourceLocation gui,
            String suffix) {
        return new ResourceLocation(gui.getNamespace(),
                "textures/widget/" + base(gui) + suffix + ".png");
    }

    /**
     * @param gui the panel texture of the drawing screen
     * @return the A86.2 layout for that machine (vanilla default)
     */
    private static AlchemyScreenLayout layout(ResourceLocation gui) {
        switch (base(gui)) {
            case "alchemy_furnace":
                return FURNACE_LAYOUT;
            case "alchemy_smoker":
                return SMOKER_LAYOUT;
            case "alchemy_blast":
                return BLAST_LAYOUT;
            default:
                return VANILLA_LAYOUT;
        }
    }
}
//?}
