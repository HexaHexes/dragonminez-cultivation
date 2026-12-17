//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.Stats;
import org.bitwisemadness.dragonminezcultivation.attribute.CultivationAttributes;

/**
 * The octagon corner math, extracted so tests can pin it (canon
 * A68/A68.1). The stock hexagon lays its six corners at
 * {@code toRadians(60 * slot - 90)} (CFR StatsPage.java:549/567)
 * and maps angle slots to stats through {@code order[]}; our
 * octagon keeps that exact formula shape with an eight-slot, 45
 * degree step, and the order map gains slots 6 (KPR) and 7 (BPR).
 * The chart values for slots 6/7 are the purity stats in POINTS so
 * they share the stock renderer's one reference (A68.1).
 * {@link org.bitwisemadness.dragonminezcultivation.mixin.client.StatsOctagonMixin}
 * feeds the two counts, the order extension and the slot values
 * from here, so the numbers the tests pin are the numbers the
 * render uses.
 */
public final class PurityOctagonGeometry {

    /** Corner count after the octagon ruling (stock: 6). */
    public static final int CORNERS = 8;

    /** Angle step in degrees (stock: 60). */
    public static final int STEP_DEGREES = 45;

    /**
     * The STOCK corner count - the value {@code @Constant} must
     * FIND in the hexagon (the annotation matches the target's
     * constant; the handler's return is the replacement).
     */
    public static final int STOCK_CORNERS = 6;

    /** The STOCK angle step - the value {@code @Constant} must find. */
    public static final int STOCK_STEP_DEGREES = 60;

    /** The stock first-corner offset: slot 0 sits at -90 degrees. */
    public static final int FIRST_ANGLE_DEGREES = -90;

    private PurityOctagonGeometry() {
    }

    /**
     * @param slot the angle slot (0..{@link #CORNERS} - 1)
     * @return the slot's corner angle in degrees - the stock
     *     formula {@code STEP * slot - 90} (slot 0 = -90, slot 6 =
     *     180 due west, slot 7 = 225 north-west on screen y-down)
     */
    public static double angleDegrees(int slot) {
        return STEP_DEGREES * slot + FIRST_ANGLE_DEGREES;
    }

    /**
     * @param slot the angle slot
     * @return the corner angle in radians, as the render computes it
     */
    public static double angleRadians(int slot) {
        return Math.toRadians(angleDegrees(slot));
    }

    /**
     * The on-circle offset of a corner - the same trig the render
     * runs for the vertex ring.
     *
     * @param slot the angle slot
     * @param radius the corner radius
     * @return {dx, dy} from the centre
     */
    public static float[] cornerOffset(int slot, float radius) {
        double angle = angleRadians(slot);
        return new float[]{(float) (radius * Math.cos(angle)),
                (float) (radius * Math.sin(angle))};
    }

    /**
     * The angle-slot -&gt; stat map's two new entries: slots 6/7 are
     * owned by the purity stats (the stock initializer only stores
     * 0..5, so 6/7 would default to STR). Called from the mixin's
     * {@code @ModifyVariable} on the map's store.
     *
     * @param order the freshly built stock map (mutated in place)
     */
    public static void extendOrder(int[] order) {
        order[6] = 6;
        order[7] = 7;
    }

    /**
     * One slot's chart value (canon A68.1): the value the octagon's
     * {@code v[]} array holds for the slot, which the stock
     * renderer then normalizes for EVERY corner through its own
     * shared reference (CFR StatsPage.java:514-519/551). Slots 0..5
     * are the six raw stat bases - an exact replication of
     * {@code StatsTexts.base} (CFR StatsTexts.java:210-220, whose
     * method is package-private, hence the copy), slots 6/7 are the
     * purity stats in POINTS so 262 KPR enters the same chart and
     * the same reference as the stock 50s (the old purity-specific
     * divisor reference is what made our corners render smaller -
     * the owner's A68.1 report).
     *
     * @param data the viewed stats (the local player's)
     * @param slot the angle slot (0..7)
     * @return the slot's chart value
     */
    public static int slotValue(StatsData data, int slot) {
        if (slot == 6 || slot == 7) {
            return CultivationAttributes.statValue(data.getPlayer(),
                    slot == 7 ? "blood_purity" : "ki_purity");
        }
        Stats stats = data.getStats();
        return switch (slot) {
            case 0 -> stats.getStrength();
            case 1 -> stats.getStrikePower();
            case 2 -> stats.getResistance();
            case 3 -> stats.getVitality();
            case 4 -> stats.getKiPower();
            default -> stats.getEnergy();
        };
    }

    /**
     * The stock chart's shared reference (CFR StatsPage.java:519):
     * {@code max >= cap * 0.9 ? cap : max * 1.1} over the chart's
     * values - pinned here so tests can prove our fill uses the
     * stock formula; the render runs stock's own identical inline
     * copy with {@link #slotValue} feeding the values.
     *
     * @param chartMax the maximum value on the chart (all eight slots)
     * @param cap the stock stat cap
     * @return the reference every corner divides by
     */
    public static double reference(long chartMax, int cap) {
        return chartMax >= (double) cap * 0.9D ? cap : chartMax * 1.1D;
    }

    /**
     * The stock fill shape (CFR StatsPage.java:551):
     * {@code min(1, value / reference)} - how full one corner
     * renders. With {@link #slotValue} our points enter the same
     * chartMax, so a 262-point KPR fills at least as much as a
     * 50-base stock stat (the A68.1 proportion rule).
     *
     * @param value the corner's value
     * @param chartMax the chart's maximum value
     * @param cap the stock stat cap
     * @return the fill fraction, 0..1
     */
    public static double fillFraction(int value, long chartMax, int cap) {
        return Math.min(1.0D, value / reference(chartMax, cap));
    }
}
//?}
