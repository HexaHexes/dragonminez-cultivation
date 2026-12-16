package org.bitwisemadness.dragonminezcultivation.ley;

import java.util.List;

/**
 * The presence equilibrium's pure arithmetic (the ley addendum's
 * equilibrium model): one cadence step of an area's two site values -
 * energy amount and purity, both on the {@code [0,1]} site scale -
 * toward the equilibrium its present sources define. The ley base is
 * always present as the supply side (weight 1), so an area with no
 * sources is fixed at the base and never drifts.
 *
 * <p>Each source pulls with its own weight (type weight times distance
 * falloff, baked in by the scanner) and only on the side it exceeds
 * when the pull is upward-only; with the bidirectional reading on, a
 * source below the area drains it at the same rate (the spec's "balance
 * against" flag). The amount and purity sides run the same rule
 * independently, and both values clamp into {@code [0,1]} every step -
 * a purity above 1.0 never reaches the rate term.</p>
 *
 * <p>No Minecraft types: the unit suite grades this directly with fake
 * sources.</p>
 */
public final class PresenceEquilibrium {

    /**
     * The steps one read may apply (the backlog cap): a sitter who was
     * never read for a long stretch still advances at most this far per
     * call, so a tiny cadence cannot queue unbounded work.
     */
    public static final int MAX_STEPS_PER_READ = 100;

    /**
     * One present source: both site values it carries (normalized to
     * {@code [0,1]} by the scanner) and its pull weight.
     *
     * @param amount the source's energy amount on the site scale
     * @param purity the source's energy purity on the site scale
     * @param weight the type weight times the distance falloff
     */
    public record Source(double amount, double purity, double weight) {
    }

    /**
     * The area's two site values.
     *
     * @param amount the energy amount (the ley base is the raw field
     *     strength, so an untouched area draws exactly what it did
     *     before the presence layer existed)
     * @param purity the ley purity (the nexus share of the field)
     */
    public record Area(double amount, double purity) {
    }

    private PresenceEquilibrium() {
    }

    /**
     * One cadence step toward the equilibrium: the ley base pulls back
     * with weight 1, every present source pulls with its own weight, and
     * {@code pullRate} scales the whole delta - so with no sources the
     * area holds at the base exactly, and with sources it settles where
     * the weighted pulls balance. A source only pulls a side it exceeds
     * when the reading is upward-only; the bidirectional reading lets a
     * source below the area drain that side too.
     *
     * @param current the area's values before the step
     * @param base the ley base values (the supply side)
     * @param sources the present sources with their weights
     * @param pullRate the share of the gap one step closes (clamped to
     *     {@code [0,1]})
     * @param bidirectional whether a source below the area may drain it
     * @return the area's values after the step, both clamped to [0,1]
     */
    public static Area step(Area current, Area base, List<Source> sources,
                            double pullRate, boolean bidirectional) {
        double rate = clamp01(pullRate);
        double amountDelta = base.amount() - current.amount();
        double purityDelta = base.purity() - current.purity();
        for (Source source : sources) {
            double weight = Math.max(0.0D, source.weight());
            if (weight > 0.0D
                    && (bidirectional || source.amount() > current.amount())) {
                amountDelta += weight * (source.amount() - current.amount());
            }
            if (weight > 0.0D
                    && (bidirectional || source.purity() > current.purity())) {
                purityDelta += weight * (source.purity() - current.purity());
            }
        }
        return new Area(clamp01(current.amount() + rate * amountDelta),
                clamp01(current.purity() + rate * purityDelta));
    }

    /**
     * The values one read hands back: with nothing present the area
     * answers the ley base exactly - the neutrality contract, so a
     * moved, off-line or freshly joined sitter reads the pre-presence
     * numbers regardless of its history - otherwise every cadence step
     * that came due applies.
     *
     * @param current the area's values before the read
     * @param base the ley base values (the supply side)
     * @param sources the present sources with their weights
     * @param pullRate the share of the gap one step closes
     * @param bidirectional whether a source below the area may drain it
     * @param steps the already-capped number of steps that came due
     * @return the area's values for this read, clamped to [0,1]
     */
    public static Area resolve(Area current, Area base, List<Source> sources,
                               double pullRate, boolean bidirectional,
                               int steps) {
        if (sources.isEmpty()) {
            return base;
        }
        return advance(current, base, sources, pullRate, bidirectional, steps);
    }

    /**
     * Applies every cadence step that came due since the last advance:
     * one {@link #step} per elapsed cadence, capped at
     * {@link #MAX_STEPS_PER_READ} by {@link #dueSteps}.
     *
     * @param current the area's values before the steps
     * @param base the ley base values (the supply side)
     * @param sources the present sources with their weights
     * @param pullRate the share of the gap one step closes
     * @param bidirectional whether a source below the area may drain it
     * @param steps the already-capped number of steps to apply
     * @return the area's values after the steps
     */
    public static Area advance(Area current, Area base, List<Source> sources,
                               double pullRate, boolean bidirectional,
                               int steps) {
        Area area = current;
        for (int i = 0; i < steps; i++) {
            area = step(area, base, sources, pullRate, bidirectional);
        }
        return area;
    }

    /**
     * The cadence steps that came due between two reads, capped at
     * {@link #MAX_STEPS_PER_READ} so an unread backlog cannot queue
     * unbounded work (the deficit drains a capful per later read).
     *
     * @param steppedAt the tick the last step was applied on
     * @param now the current game time
     * @param cadenceTicks the configured ticks per step (0 or less reads
     *     as "no drift")
     * @return the number of steps to apply (never negative)
     */
    public static int dueSteps(long steppedAt, long now, int cadenceTicks) {
        if (cadenceTicks <= 0 || now <= steppedAt) {
            return 0;
        }
        long steps = (now - steppedAt) / cadenceTicks;
        return (int) Math.min(steps, MAX_STEPS_PER_READ);
    }

    /**
     * The linear distance falloff of a source's pull: full weight at the
     * sitter, falling to nothing at the radius edge (and anything at or
     * beyond the radius contributes nothing at all).
     *
     * @param distance the blocks between the sitter and the source
     * @param radius the configured presence radius (0 or less disables)
     * @return the falloff factor in {@code [0,1]} (0 when unusable)
     */
    public static double falloff(double distance, double radius) {
        if (!(radius > 0.0D) || !(distance >= 0.0D)) {
            return 0.0D;
        }
        return Math.max(0.0D, 1.0D - distance / radius);
    }

    /**
     * @param value the raw reading
     * @return the value clamped into {@code [0,1]} (NaN floors at 0)
     */
    private static double clamp01(double value) {
        if (!(value > 0.0D)) {
            return 0.0D;
        }
        return Math.min(value, 1.0D);
    }
}
