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
 * "options that exceed the initial menu's angle move the focus to the
 * neighboring menu"). DMZ seeds the hover chain from
 * {@code baseSlotAt(ang)} - a 45-degree bin - but children spread
 * {@code childArcDeg(level)} around their parent, so a deep option
 * sits far outside the bin that names its own slot (PHYSICAL's fan
 * reaches -80 degrees around a 0-degree slot) and both the raw bin
 * and a level-1-only fan resolved to the neighbouring menu.
 *
 * <p>This redirect replaces only the child-band seed (the second
 * {@code baseSlotAt} call in {@code resolveHover}; the level-0 ring
 * keeps pure bins so ring highlights stay truthful). The seed walks
 * every active base node's visible children down to the leaves and
 * claims the angle for the leaf whose drawn band
 * ({@code childArcDeg(level) / 2 - 1.5}, nearest leaf center wins)
 * owns it, recording that path's level-1 child in
 * {@link #cultivation$pendingLevel1} so the seed's {@code chain.add} commits the
 * owning track right after the base slot. No leaf band owns the
 * angle: the raw {@code baseSlotAt} bin, exactly as before.</p>
 */
@Mixin(value = UtilityMenuScreen.class, remap = false)
public final class UtilityMenuFanSeedMixin {

    @Shadow
    private List<RadialNode> baseNodes;

    @Shadow
    private StatsData statsData;

    @Shadow
    private List<RadialNode> chain;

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
    private int pickChildByAngle(List<RadialNode> children, float parentCenter,
            double ang, int level) {
        throw new AssertionError();
    }

    @Shadow
    private List<RadialNode> visibleChildren(RadialNode node) {
        throw new AssertionError();
    }

    /**
     * The level-1 child whose leaf band owns the seeded angle; set by
     * the seed redirect, consumed (and cleared) by the append one.
     */
    private RadialNode cultivation$pendingLevel1;

    private int cultivation$pendingSlot;

    private double cultivation$pendingDiff;

    private UtilityMenuFanSeedMixin() {
    }

    /**
     * The child-band seed runs every frame: a ring crossing can leave a
     * <i>neighbour</i> parent in the chain (side children sit in the
     * neighbouring bin), and a stale parent resolves against its own
     * children - the owner's side tracks stayed dark even with the
     * fan-aware slot below. Clearing here hands the seed a fresh chain
     * each frame; the seed then picks the leaf-band owner, so the
     * parent is always the node whose children actually hold the angle.
     *
     * @param chain the redirect receiver - always the shadowed chain
     *     field itself, cleared through the shadow
     * @return always true - the seed block must run
     */
    @Redirect(method = "resolveHover", at = @At(value = "INVOKE",
            target = "Ljava/util/List;isEmpty()Z", ordinal = 0),
            remap = false)
    private boolean cultivation$reseedEveryFrame(List<RadialNode> chain) {
        this.chain.clear();
        return true;
    }

    /**
     * The child-band seed claims the angle for the nearest leaf band
     * that owns it instead of the raw bin, and records the owning
     * path's level-1 child for the append redirect.
     *
     * @param ang the cursor angle in degrees
     * @return the base slot whose leaf bands hold the angle; the
     *     direct bin when no band claims it (the old behaviour)
     */
    @Redirect(method = "resolveHover", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/client/gui/UtilityMenuScreen;"
                    + "baseSlotAt(D)I",
            ordinal = 1), remap = false)
    private int cultivation$seedByFan(double ang) {
        int direct = baseSlotAt(ang);
        this.cultivation$pendingLevel1 = null;
        this.cultivation$pendingSlot = direct;
        this.cultivation$pendingDiff = Double.MAX_VALUE;
        for (int i = 0; i < this.baseNodes.size(); i++) {
            RadialNode base = this.baseNodes.get(i);
            if (!this.isActiveSlot(base) || !base.expandable(this.statsData)) {
                continue;
            }
            List<RadialNode> children = this.visibleChildren(base);
            int count = children.size();
            if (count == 0) {
                continue;
            }
            float center = this.baseCenter(i);
            for (int j = 0; j < count; j++) {
                this.cultivation$claimLeaf(children.get(j),
                        center + (j - (count - 1) / 2.0F) * childArcDeg(1),
                        1, children.get(j), ang, i);
            }
        }
        if (this.cultivation$pendingLevel1 == null) {
            return direct;
        }
        // Rank-1c: commit by the ring-1 button sector under the
        // cursor (vanilla's own pick) so both rings agree; deep angles
        // outside every sector keep the leaf-claim's track.
        RadialNode claimed =
                this.baseNodes.get(this.cultivation$pendingSlot);
        List<RadialNode> claimedKids = this.visibleChildren(claimed);
        int bin = this.pickChildByAngle(claimedKids,
                this.baseCenter(this.cultivation$pendingSlot), ang, 1);
        if (bin >= 0) {
            this.cultivation$pendingLevel1 = claimedKids.get(bin);
        }
        return this.cultivation$pendingSlot;
    }

    /**
     * Walks one subtree the way {@code resolveHover} descends it and
     * claims {@code ang} for the nearest leaf band that owns it.
     *
     * @param node the node at {@code level}
     * @param center the node's drawn center, accumulated like
     *     resolveHover's {@code center += ...}
     * @param level the node's radial level (a base's children are 1)
     * @param level1 the owning path's level-1 child
     * @param ang the cursor angle in degrees
     * @param slot the base slot the subtree hangs from
     */
    private void cultivation$claimLeaf(RadialNode node, float center, int level,
            RadialNode level1, double ang, int slot) {
        List<RadialNode> kids = this.visibleChildren(node);
        int count = kids.size();
        if (!node.expandable(this.statsData) || count == 0) {
            double diff = absAngleDiff(ang, center);
            if (diff < childArcDeg(level) / 2.0D - 1.5D
                    && diff < this.cultivation$pendingDiff) {
                this.cultivation$pendingDiff = diff;
                this.cultivation$pendingSlot = slot;
                this.cultivation$pendingLevel1 = level1;
            }
            return;
        }
        float arc = childArcDeg(level + 1);
        for (int j = 0; j < count; j++) {
            this.cultivation$claimLeaf(kids.get(j),
                    center + (j - (count - 1) / 2.0F) * arc,
                    level + 1, level1, ang, slot);
        }
    }

    /**
     * The seed block's {@code chain.add} (the third {@code List.add}
     * in {@code resolveHover}): vanilla appends the base slot, then
     * this appends the level-1 child owning the angle so the
     * committed-parent shortcut resolves the track without re-picking
     * level 1 against the raw cursor angle. No owner recorded: the
     * chain stays byte-for-byte vanilla's.
     *
     * @param chain the hover chain (the call site's receiver)
     * @param node the base slot node vanilla appends
     * @return true - the vanilla {@code pop} discards the result
     */
    @Redirect(method = "resolveHover", at = @At(value = "INVOKE",
            target = "Ljava/util/List;add(Ljava/lang/Object;)Z",
            ordinal = 2), remap = false)
    private boolean cultivation$appendCommittedParent(List<RadialNode> chain,
            Object node) {
        chain.add((RadialNode) node);
        if (this.cultivation$pendingLevel1 != null) {
            chain.add(this.cultivation$pendingLevel1);
        }
        this.cultivation$pendingLevel1 = null;
        return true;
    }
}
//?}
