package org.bitwisemadness.dragonminezcultivation.ley;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Unit suite for the presence equilibrium's pure arithmetic (the ley
 * addendum): the step toward the equilibrium the sources define, the
 * enrich-vs-drain sign under the bidirectional flag, the exact no-source
 * neutral, the [0,1] clamps (purity tops out at 1.0) and the cadence
 * clock. No Minecraft types - these grade the exact functions the
 * presence layer calls.
 */
class PresenceEquilibriumTest {

    private static final double EPSILON = 1.0E-9D;

    private static final PresenceEquilibrium.Area NEUTRAL =
            new PresenceEquilibrium.Area(0.4D, 0.4D);

    @Test
    void noSourcesHoldsTheLeyBaseExactly() {
        // The ley base is the only pull, so the base itself is a fixed
        // point: a sit with nothing present never moves an inch.
        PresenceEquilibrium.Area held = PresenceEquilibrium.step(
                NEUTRAL, NEUTRAL, List.of(), 0.1D, true);
        assertEquals(NEUTRAL.amount(), held.amount(), EPSILON,
                "an untouched area must hold its amount exactly");
        assertEquals(NEUTRAL.purity(), held.purity(), EPSILON,
                "an untouched area must hold its purity exactly");
        PresenceEquilibrium.Area advanced = PresenceEquilibrium.advance(
                NEUTRAL, NEUTRAL, List.of(), 0.1D, true, 100);
        assertEquals(NEUTRAL.amount(), advanced.amount(), EPSILON,
                "many idle steps must not drift the neutral site");
        assertEquals(NEUTRAL.purity(), advanced.purity(), EPSILON,
                "many idle steps must not drift the neutral site");
        // The read-level contract: whatever history the area carries,
        // nothing present answers the ley base exactly.
        PresenceEquilibrium.Area drifted = new PresenceEquilibrium.Area(
                0.9D, 0.1D);
        PresenceEquilibrium.Area resolved = PresenceEquilibrium.resolve(
                drifted, NEUTRAL, List.of(), 0.1D, true, 50);
        assertEquals(NEUTRAL.amount(), resolved.amount(), EPSILON,
                "an empty read must hand back the ley base amount");
        assertEquals(NEUTRAL.purity(), resolved.purity(), EPSILON,
                "an empty read must hand back the ley base purity");
    }

    @Test
    void theLeyBaseIsTheSupplySideWithoutSources() {
        // Off its base and alone, the area drifts back to the base: the
        // field supplies, presence only moves the values around it.
        PresenceEquilibrium.Area low = PresenceEquilibrium.step(
                new PresenceEquilibrium.Area(0.1D, 0.1D), NEUTRAL,
                List.of(), 0.5D, true);
        assertEquals(0.25D, low.amount(), EPSILON,
                "an under-supplied area must rise toward the base");
        PresenceEquilibrium.Area high = PresenceEquilibrium.step(
                new PresenceEquilibrium.Area(0.9D, 0.9D), NEUTRAL,
                List.of(), 0.5D, true);
        assertEquals(0.65D, high.amount(), EPSILON,
                "an over-supplied area must settle back to the base");
    }

    @Test
    void anEnrichingSourceDriftsTheAreaUpTowardTheBalance() {
        PresenceEquilibrium.Source rich = new PresenceEquilibrium.Source(
                0.8D, 0.6D, 1.0D);
        PresenceEquilibrium.Area stepped = PresenceEquilibrium.step(
                NEUTRAL, NEUTRAL, List.of(rich), 0.1D, true);
        assertEquals(0.44D, stepped.amount(), EPSILON,
                "a richer amount must raise the area's amount");
        assertEquals(0.42D, stepped.purity(), EPSILON,
                "a purer source must raise the area's purity");
        // Base weight 1 against source weight 1 settles at the midpoint.
        PresenceEquilibrium.Area settled = PresenceEquilibrium.advance(
                NEUTRAL, NEUTRAL, List.of(rich), 0.1D, true, 500);
        assertEquals(0.6D, settled.amount(), EPSILON,
                "the amount must settle halfway to the source");
        assertEquals(0.5D, settled.purity(), EPSILON,
                "the purity must settle at (base + source) / 2");
    }

    @Test
    void aSourceBelowTheAreaDrainsItOnlyWhenBidirectional() {
        PresenceEquilibrium.Source poor = new PresenceEquilibrium.Source(
                0.1D, 0.1D, 1.0D);
        PresenceEquilibrium.Area drained = PresenceEquilibrium.step(
                NEUTRAL, NEUTRAL, List.of(poor), 0.1D, true);
        assertEquals(0.37D, drained.amount(), EPSILON,
                "the bidirectional balance must let a poorer source drain");
        PresenceEquilibrium.Area held = PresenceEquilibrium.step(
                NEUTRAL, NEUTRAL, List.of(poor), 0.1D, false);
        assertEquals(NEUTRAL.amount(), held.amount(), EPSILON,
                "upward-only mode must ignore a source below the area");
        assertEquals(NEUTRAL.purity(), held.purity(), EPSILON,
                "upward-only mode must ignore a source below the area");
        // The same source still enriches a site below it in that mode.
        PresenceEquilibrium.Area enriched = PresenceEquilibrium.step(
                new PresenceEquilibrium.Area(0.05D, 0.05D), NEUTRAL,
                List.of(poor), 0.1D, false);
        assertTrue(enriched.amount() > 0.05D,
                "upward-only mode must still pull a poorer area up");
    }

    @Test
    void theSidesMoveIndependentlyPerSource() {
        // Rich in amount, poor in purity: one source, opposite signs.
        PresenceEquilibrium.Source split = new PresenceEquilibrium.Source(
                0.9D, 0.1D, 1.0D);
        PresenceEquilibrium.Area both = PresenceEquilibrium.step(
                NEUTRAL, NEUTRAL, List.of(split), 0.1D, true);
        assertEquals(0.45D, both.amount(), EPSILON,
                "the amount side must rise toward the rich source");
        assertEquals(0.37D, both.purity(), EPSILON,
                "the purity side must fall toward the poor source");
        // Upward-only gates each side on its own comparison.
        PresenceEquilibrium.Area gated = PresenceEquilibrium.step(
                NEUTRAL, NEUTRAL, List.of(split), 0.1D, false);
        assertEquals(0.45D, gated.amount(), EPSILON,
                "an exceeding amount still pulls up in upward-only mode");
        assertEquals(NEUTRAL.purity(), gated.purity(), EPSILON,
                "a purity below the area never pulls in upward-only mode");
    }

    @Test
    void bothValuesClampIntoTheSiteScale() {
        // A stacked pull can overshoot the scale: it clamps, never rides
        // past 1.0 into the rate term.
        PresenceEquilibrium.Source ceiling = new PresenceEquilibrium.Source(
                1.0D, 1.0D, 10.0D);
        PresenceEquilibrium.Area capped = PresenceEquilibrium.step(
                new PresenceEquilibrium.Area(0.9D, 0.9D),
                new PresenceEquilibrium.Area(1.0D, 1.0D),
                List.of(ceiling), 1.0D, true);
        assertEquals(1.0D, capped.amount(), EPSILON,
                "the amount clamps at 1.0");
        assertEquals(1.0D, capped.purity(), EPSILON,
                "the purity clamps at 1.0");
        PresenceEquilibrium.Source floor = new PresenceEquilibrium.Source(
                0.0D, 0.0D, 10.0D);
        PresenceEquilibrium.Area bottomed = PresenceEquilibrium.step(
                new PresenceEquilibrium.Area(0.05D, 0.05D),
                new PresenceEquilibrium.Area(0.0D, 0.0D),
                List.of(floor), 1.0D, true);
        assertEquals(0.0D, bottomed.amount(), EPSILON,
                "a draining amount floors at 0, never negative");
        assertEquals(0.0D, bottomed.purity(), EPSILON,
                "a draining purity floors at 0, never negative");
        // A perfect site stays perfect: purity never climbs past 1.0.
        PresenceEquilibrium.Area perfect = PresenceEquilibrium.advance(
                new PresenceEquilibrium.Area(1.0D, 1.0D),
                new PresenceEquilibrium.Area(1.0D, 1.0D),
                List.of(new PresenceEquilibrium.Source(1.0D, 1.0D, 1.0D)),
                0.5D, true, 100);
        assertEquals(1.0D, perfect.purity(), EPSILON,
                "purity must stay exactly 1.0 at the ceiling");
    }

    @Test
    void aZeroWeightSourceNeverPulls() {
        PresenceEquilibrium.Source weightedOut = new PresenceEquilibrium.Source(
                1.0D, 1.0D, 0.0D);
        PresenceEquilibrium.Area held = PresenceEquilibrium.step(
                NEUTRAL, NEUTRAL, List.of(weightedOut), 0.5D, true);
        assertEquals(NEUTRAL.amount(), held.amount(), EPSILON,
                "a zero-weight source contributes nothing");
        assertEquals(NEUTRAL.purity(), held.purity(), EPSILON,
                "a zero-weight source contributes nothing");
    }

    @Test
    void advanceAppliesExactlyTheDueSteps() {
        PresenceEquilibrium.Source rich = new PresenceEquilibrium.Source(
                0.8D, 0.6D, 1.0D);
        List<PresenceEquilibrium.Source> sources = List.of(rich);
        PresenceEquilibrium.Area twice = PresenceEquilibrium.step(
                PresenceEquilibrium.step(NEUTRAL, NEUTRAL, sources,
                        0.1D, true),
                NEUTRAL, sources, 0.1D, true);
        PresenceEquilibrium.Area advanced = PresenceEquilibrium.advance(
                NEUTRAL, NEUTRAL, sources, 0.1D, true, 2);
        assertEquals(twice.amount(), advanced.amount(), EPSILON,
                "two due steps must equal two single steps");
        assertEquals(twice.purity(), advanced.purity(), EPSILON,
                "two due steps must equal two single steps");
        assertEquals(NEUTRAL, PresenceEquilibrium.advance(NEUTRAL, NEUTRAL,
                        sources, 0.1D, true, -1),
                "a negative step count must apply nothing");
    }

    @Test
    void dueStepsCountsTheCadenceAndCapsTheBacklog() {
        assertEquals(1, PresenceEquilibrium.dueSteps(0L, 100L, 100),
                "one cadence of elapsed time is one step");
        assertEquals(2, PresenceEquilibrium.dueSteps(0L, 250L, 100),
                "the elapsed time floors into whole steps");
        assertEquals(0, PresenceEquilibrium.dueSteps(100L, 100L, 100),
                "the same tick owes no step");
        assertEquals(0, PresenceEquilibrium.dueSteps(100L, 50L, 100),
                "time never runs backwards");
        assertEquals(0, PresenceEquilibrium.dueSteps(0L, 1000L, 0),
                "a disabled cadence never steps");
        assertEquals(PresenceEquilibrium.MAX_STEPS_PER_READ,
                PresenceEquilibrium.dueSteps(0L, 1_000_000L, 100),
                "an unread backlog is capped, not queued forever");
    }

    @Test
    void falloffFallsLinearlyToTheRadiusEdge() {
        assertEquals(1.0D, PresenceEquilibrium.falloff(0.0D, 16.0D), EPSILON,
                "a source at the sitter carries full weight");
        assertEquals(0.5D, PresenceEquilibrium.falloff(8.0D, 16.0D), EPSILON,
                "halfway out carries half the weight");
        assertEquals(0.0D, PresenceEquilibrium.falloff(16.0D, 16.0D), EPSILON,
                "the radius edge carries nothing");
        assertEquals(0.0D, PresenceEquilibrium.falloff(20.0D, 16.0D), EPSILON,
                "beyond the radius carries nothing");
        assertEquals(0.0D, PresenceEquilibrium.falloff(5.0D, 0.0D), EPSILON,
                "a zero radius disables the scan's weight");
        assertEquals(0.0D, PresenceEquilibrium.falloff(-1.0D, 16.0D), EPSILON,
                "a bad distance reads 0, never negative");
    }
}
