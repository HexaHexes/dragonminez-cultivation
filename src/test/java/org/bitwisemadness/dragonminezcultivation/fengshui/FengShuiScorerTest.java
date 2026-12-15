package org.bitwisemadness.dragonminezcultivation.fengshui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bitwisemadness.dragonminezcultivation.fengshui.FengShuiElements.ElementRow;
import org.junit.jupiter.api.Test;

/**
 * Unit suite for the pure feng-shui scorer (cultivation#1 M2): the
 * neutral view, each term's contribution, the five-element weight/cap
 * and monoculture rules, and the clamps. No Minecraft runtime - these
 * grade the exact function the site reader feeds (the formation-array
 * rule: the scorer must stay pure).
 */
class FengShuiScorerTest {

    private static final double EPSILON = 1.0E-9D;

    private static final FengShuiTerms TERMS = new FengShuiTerms(
            0.25D, 0.15D, 0.15D, 0.10D, 0.15D, 0.05D, 2, 3, 3, 3);

    private static final double MIN = 0.25D;

    private static final double MAX = 2.5D;

    private static final double ONE = 1.0D;

    /**
     * The open view, sky and daylight baseline every helper view
     * carries: 1.0 + 0.15 + 0.15 + 0.05 = 1.35.
     */
    private static final double BASELINE = 1.35D;

    /**
     * @return the shipped-shaped element table: five elements at
     *     weight 0.02 / cap 0.20, minCount 3, monoculture 0.5
     */
    private static FengShuiElements elements() {
        Map<String, ElementRow> rows = new LinkedHashMap<>();
        for (String id : List.of("wood", "fire", "earth", "metal", "water")) {
            rows.put(id, new ElementRow(0.02D, 0.20D,
                    List.of("minecraft:" + id)));
        }
        return new FengShuiElements(3, 0.5D, rows);
    }

    /**
     * @param hits the element hit counts
     * @param backing the backing flag
     * @param waterFront the water-front flag
     * @return a view with the open view, sky and daylight lit
     */
    private static FengShuiScorer.View view(Map<String, Integer> hits,
                                            boolean backing,
                                            boolean waterFront) {
        return new FengShuiScorer.View(hits, backing, true, waterFront,
                false, true, true);
    }

    /**
     * @param view the view under test
     * @return the score against the shipped-shaped rows
     */
    private static double score(FengShuiScorer.View view) {
        return FengShuiScorer.score(view, elements(), TERMS,
                MIN, MAX, ONE);
    }

    @Test
    void neutralViewScoresExactlyOne() {
        FengShuiScorer.View neutral = new FengShuiScorer.View(
                Map.of(), false, false, false, false, false, false);
        assertEquals(1.0D, score(neutral), EPSILON,
                "a neutral spot must score exactly 1.0 (the payout"
                        + " gametest's contract)");
        assertEquals(1.0D,
                FengShuiScorer.score(neutral, FengShuiElements.EMPTY,
                        FengShuiTerms.EMPTY, MIN, MAX, ONE),
                EPSILON,
                "empty rows (both files deleted) must stay neutral");
        assertEquals(1.0D,
                FengShuiScorer.score(neutral, null, null,
                        MIN, MAX, ONE),
                EPSILON,
                "null rows must read as no terms, not crash");
    }

    @Test
    void everyFormTermAddsItsDecidedWeight() {
        assertEquals(BASELINE, score(view(Map.of(), false, false)),
                EPSILON, "open view + sky + daylight must add 0.35");
        assertEquals(BASELINE + 0.25D, score(view(Map.of(), true, false)),
                EPSILON, "the backing column must add 0.25");
        assertEquals(BASELINE + 0.15D, score(view(Map.of(), false, true)),
                EPSILON, "water in front must add 0.15");
        assertEquals(BASELINE + 0.40D, score(view(Map.of(), true, true)),
                EPSILON, "backing + water front must sum to 0.40");
    }

    @Test
    void waterBelowIsItsOwnTerm() {
        FengShuiScorer.View pool = new FengShuiScorer.View(
                Map.of(), false, false, false, true, false, false);
        assertEquals(1.10D, score(pool), EPSILON,
                "water underfoot must add 0.10 on its own");
    }

    @Test
    void fiveElementsWeighHitsAndCapPerElement() {
        assertEquals(BASELINE + 0.02D,
                score(view(Map.of("wood", 1), false, false)), EPSILON,
                "one hit must add weight 0.02 above the form terms");
        // Two dominant elements: no monoculture halving, so the cap
        // and the per-hit weight show through cleanly.
        assertEquals(BASELINE + 0.26D,
                score(view(Map.of("wood", 10, "fire", 3), false, false)),
                EPSILON, "ten hits must add the capped 0.20, three the"
                        + " weight 0.06");
        assertEquals(BASELINE + 0.26D,
                score(view(Map.of("wood", 20, "fire", 3), false, false)),
                EPSILON, "hits past the cap must not push the term"
                        + " higher");
        assertEquals(BASELINE + 0.04D,
                score(view(Map.of("wood", 1, "fire", 1), false, false)),
                EPSILON, "each mapped element must contribute its own"
                        + " term");
    }

    @Test
    void monocultureHalvesTheLoneDominantElement() {
        assertEquals(BASELINE + 0.05D,
                score(view(Map.of("wood", 5), false, false)), EPSILON,
                "one dominant element alone must score 5 x 0.02 x 0.5"
                        + " = 0.05 (monocultureFactor)");
        assertEquals(BASELINE + 0.20D,
                score(view(Map.of("wood", 5, "fire", 5), false, false)),
                EPSILON, "two dominant elements must both pay full"
                        + " weight (no monoculture)");
        assertEquals(BASELINE + 0.04D,
                score(view(Map.of("wood", 2), false, false)), EPSILON,
                "hits below minCount 3 must never be halved");
    }

    @Test
    void clampsAndMultiplierStayAuthoritative() {
        FengShuiScorer.View grotto = view(Map.of(), true, true);
        double scored = FengShuiScorer.score(grotto, elements(), TERMS,
                MIN, MAX, 10.0D);
        assertEquals(MAX, scored, EPSILON,
                "the multiplier must not escape the maxScore clamp");
        double floored = FengShuiScorer.score(
                new FengShuiScorer.View(Map.of(), false, false, false,
                        false, false, false),
                FengShuiElements.EMPTY, FengShuiTerms.EMPTY,
                1.5D, MAX, ONE);
        assertEquals(1.5D, floored, EPSILON,
                "a score under minScore must floor at minScore");
        double scaled = FengShuiScorer.score(grotto, elements(), TERMS,
                MIN, MAX, 0.0D);
        assertEquals(1.0D, scaled, EPSILON,
                "multiplier 0 must leave the neutral baseline 1.0");
    }
}
