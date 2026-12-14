//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.client.gui.UtilityMenuScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The radial hover seeds its chain from 45-degree slot bins, but a
 * slot's level-1 children were spaced by {@code childArcDeg(1)} = 33
 * degrees - three children spread +/-33 degrees, past the bin's
 * +/-22.5, so the outer ones seeded into the neighbouring slot and
 * never registered as hovered (their clicks then hit the expandable
 * parent, which by design does nothing).
 *
 * <p>Capping the level-1 arc at 21 degrees keeps three children inside
 * their own slot (draw and pick use the same helper, so sectors and
 * hit tests stay in step) while higher levels - which never seed from
 * an angle - keep DMZ's original spacing.</p>
 */
@Mixin(value = UtilityMenuScreen.class, remap = false)
public final class UtilityMenuScreenArcMixin {

    private UtilityMenuScreenArcMixin() {
    }

    /**
     * The arc helper with the level-1 cap applied.
     *
     * @param level the child band level
     * @return the arc in degrees
     */
    private static float cultivation$childArc(int level) {
        float midRadius = 86.0F + (level - 1) * 42.0F + 21.0F;
        float fullDeg = (float) Math.toDegrees(1.25F
                * (63.0F * (float) Math.toRadians(45.0)) / midRadius);
        float arc = Math.min(fullDeg, 45.0F);
        return level == 1 ? Math.min(arc, 21.0F) : arc;
    }

    /**
     * Drawn child sectors use the capped arc. Instance handlers: mixin
     * requires a redirect handler's static modifier to match the
     * enclosing method, and these three targets are instance methods.
     *
     * @param level the child band level
     * @return the arc in degrees
     */
    @Redirect(method = "drawChildSectors", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/client/gui/UtilityMenuScreen;childArcDeg(I)F"))
    private float cultivation$arcWhenDrawing(int level) {
        return cultivation$childArc(level);
    }

    /**
     * The hover chain's deepest-angle bookkeeping uses the capped arc.
     *
     * @param level the child band level
     * @return the arc in degrees
     */
    @Redirect(method = "resolveHover", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/client/gui/UtilityMenuScreen;childArcDeg(I)F"))
    private float cultivation$arcWhenHovering(int level) {
        return cultivation$childArc(level);
    }

    /**
     * The pick uses the capped arc, matching the drawn sectors.
     *
     * @param level the child band level
     * @return the arc in degrees
     */
    @Redirect(method = "pickChildByAngle", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/client/gui/UtilityMenuScreen;childArcDeg(I)F"))
    private float cultivation$arcWhenPicking(int level) {
        return cultivation$childArc(level);
    }

    /**
     * The drawn half-width follows the capped arc.
     *
     * @param level the child band level
     * @return the arc in degrees
     */
    @Redirect(method = "childDrawnHalfDeg", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/client/gui/UtilityMenuScreen;childArcDeg(I)F"))
    private static float cultivation$arcWhenSizing(int level) {
        return cultivation$childArc(level);
    }
}
//?}
