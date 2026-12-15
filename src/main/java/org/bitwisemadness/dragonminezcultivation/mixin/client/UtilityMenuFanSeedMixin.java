//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.client.gui.UtilityMenuScreen;
import com.dragonminez.client.gui.radial.RadialNode;
import com.dragonminez.common.stats.StatsData;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The radial's child-band seeding, made fan-aware (owner report:
 * "the meditation track submenus do not open or react to mouse
 * hovering"). DMZ seeds the hover chain from {@code baseSlotAt(ang)} -
 * a 45-degree bin - but a slot's level-1 children spread
 * {@code childArcDeg(1)} (~33 degrees) around the parent, so a side
 * child sits in the <i>neighbouring</i> bin. When that neighbour is
 * invisible (no forms, no stack forms - very common) the seed hits
 * {@code !isActiveSlot} and resolves to <b>nothing at all</b>: the
 * live sweep proved it - both side approaches returned
 * {@code noneL0} at every radius while the centre path cascaded
 * root -&gt; track -&gt; option perfectly.
 *
 * <p>This redirect replaces only the child-band seed (the second
 * {@code baseSlotAt} call in {@code resolveHover}; the level-0 ring
 * keeps pure bins so ring highlights stay truthful). The seed now
 * prefers whichever active base node's <b>child fan</b> owns the
 * angle - the direct bin first, then a scan - so a side child always
 * seeds its own parent. No geometry changes: DMZ's own categories
 * gain the same resolution, drawn exactly as before.</p>
 */
@Mixin(value = UtilityMenuScreen.class, remap = false)
public final class UtilityMenuFanSeedMixin {

    @Shadow
    private List<RadialNode> baseNodes;

    @Shadow
    private StatsData statsData;

    @Shadow
    private static int baseSlotAt(double angleDeg) {
        throw new AssertionError();
    }

    @Shadow
    private static float baseCenter(int index) {
        throw new AssertionError();
    }

    @Shadow
    private static float childArcDeg(int level) {
        throw new AssertionError();
    }

    @Shadow
    private static double absAngleDiff(double a, double b) {
        throw new AssertionError();
    }

    @Shadow
    private boolean isActiveSlot(RadialNode node) {
        throw new AssertionError();
    }

    @Shadow
    private List<RadialNode> visibleChildren(RadialNode node) {
        throw new AssertionError();
    }

    private UtilityMenuFanSeedMixin() {
    }

    /**
     * The child-band seed runs every frame: a ring crossing can leave a
     * <i>neighbour</i> parent in the chain (side children sit in the
     * neighbouring bin), and a stale parent resolves against its own
     * children - the owner's side tracks stayed dark even with the
     * fan-aware slot below. Clearing here hands the seed a fresh chain
     * each frame; the redirect then picks the fan owner, so the parent
     * is always the node whose children actually hold the angle.
     *
     * @param chain the (stale) hover chain
     * @return always true - the seed block must run
     */
    @Redirect(method = "resolveHover", at = @At(value = "INVOKE",
            target = "Ljava/util/List;isEmpty()Z", ordinal = 0),
            remap = false)
    private boolean cultivation$reseedEveryFrame(List<RadialNode> chain) {
        chain.clear();
        return true;
    }

    /**
     * The child-band seed picks the fan owner instead of the raw bin.
     *
     * @param ang the cursor angle in degrees
     * @return the base slot whose child fan holds the angle (the direct
     *     bin when no fan claims it - the old behaviour)
     */
    @Redirect(method = "resolveHover", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/client/gui/UtilityMenuScreen;"
                    + "baseSlotAt(D)I",
            ordinal = 1), remap = false)
    private int cultivation$seedByFan(double ang) {
        int direct = baseSlotAt(ang);
        RadialNode directNode = baseNodes.get(direct);
        if (isActiveSlot(directNode) && fanContains(direct, ang)) {
            return direct;
        }
        for (int i = 0; i < baseNodes.size(); i++) {
            if (i == direct) {
                continue;
            }
            RadialNode node = baseNodes.get(i);
            if (isActiveSlot(node) && fanContains(i, ang)) {
                return i;
            }
        }
        return direct;
    }

    /**
     * @param slot the base slot
     * @param ang the cursor angle in degrees
     * @return true when one of that slot's level-1 children sits within
     *     half an arc of the angle
     */
    private boolean fanContains(int slot, double ang) {
        RadialNode node = baseNodes.get(slot);
        if (!node.expandable(statsData)) {
            return false;
        }
        List<RadialNode> children = visibleChildren(node);
        int count = children.size();
        if (count == 0) {
            return false;
        }
        float arc = childArcDeg(1);
        for (int j = 0; j < count; j++) {
            float center = baseCenter(slot)
                    + (j - (count - 1) / 2.0F) * arc;
            if (absAngleDiff(ang, center) < arc / 2.0D) {
                return true;
            }
        }
        return false;
    }
}
//?}
