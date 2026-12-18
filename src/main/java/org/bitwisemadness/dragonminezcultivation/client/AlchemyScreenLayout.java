//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

/**
 * A86.2 widget geometry for one alchemy machine, in panel space.
 *
 * <p>The panel blit draws the texture at the EXACT vanilla bg rect
 * ({@code leftPos..+176, topPos..+166} - owner's A86.2 spec), so the
 * texture itself carries the content scale: generate_gui_art.py
 * scales the art by s = 18/art-pitch and pre-crops it to 176x166
 * (the transform is {@code (p-88)*s+88} in 176-space for the
 * centered crops). These rects are the measured art flame/arrow
 * holes under that same transform - they are panel-relative, i.e.
 * added straight to leftPos/topPos (the A86.1 build subtracted the
 * bleed twice and pulled the fills dx px left; fixed here).</p>
 *
 * <p>Kept OUTSIDE the mixin package on purpose: the mixin config
 * declares that package, and a nested class there fails mixin's
 * package check (IllegalClassLoadError, seen in runData).</p>
 *
 * @param fx art flame rect x
 * @param fy art flame rect y
 * @param fw art flame rect width
 * @param fh art flame rect height
 * @param ax art arrow rect x
 * @param ay art arrow rect y
 * @param aw art arrow rect width
 * @param ah art arrow rect height
 */
public record AlchemyScreenLayout(int fx, int fy, int fw, int fh,
        int ax, int ay, int aw, int ah) {
}
//?}
