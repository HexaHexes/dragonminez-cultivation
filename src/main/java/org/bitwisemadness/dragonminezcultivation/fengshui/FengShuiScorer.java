package org.bitwisemadness.dragonminezcultivation.fengshui;

import java.util.Map;
import org.bitwisemadness.dragonminezcultivation.fengshui.FengShuiElements.ElementRow;

/**
 * The feng-shui score's pure math (cultivation#1 M2): a block-field
 * view plus the light flags become {@code 1 + scoreMultiplier x
 * sum(terms)}, clamped to [minScore, maxScore]. No Minecraft types -
 * the reads live in {@link FengShuiSite}, so the unit suite grades
 * this with fake fields (cultivation#1's formation-array rule: the
 * scorer stays a placed-version-ready pure component).
 *
 * <p>Weights come from the datapack rows: the five-elements presence
 * from {@link FengShuiElements} (weight x hits, capped per element,
 * and a lone dominant element halved by the monoculture factor - the
 * arranged-grotto incentive) and the form/light flags from
 * {@link FengShuiTerms} (one flat bonus each). A neutral view scores
 * exactly 1.0 - the contract the meditation payout's gametest leans
 * on - and a term the datapack zeroes simply stops reading.</p>
 */
public final class FengShuiScorer {

    private FengShuiScorer() {
    }

    /**
     * What the site scan saw around the sitter's anchor: per-element
     * block hit counts plus the six form/light flags (cultivation#1's
     * surroundings score).
     *
     * @param elementHits mapped element id to block hits in radius
     * @param backing a solid, blast-resistant column behind the sitter
     * @param openView no solid block in front at eye height
     * @param waterFront water in front at or below the sitter's feet
     * @param waterBelow water in the 3x3 underfoot ring below the feet
     * @param sky the anchor can see the sky
     * @param daylight it is day in the level
     */
    public record View(Map<String, Integer> elementHits, boolean backing,
                       boolean openView, boolean waterFront,
                       boolean waterBelow, boolean sky, boolean daylight) {
        public View {
            elementHits = elementHits == null
                    ? Map.of() : Map.copyOf(elementHits);
        }
    }

    /**
     * Scores one view: {@code 1 + multiplier x sum(terms)} floored at
     * {@code minScore} and capped at {@code maxScore}. The multiplier
     * scales the feng-shui terms only, so a neutral view stays exactly
     * 1.0 for any knob setting.
     *
     * @param view what the site scan saw
     * @param elements the five-elements rows (null reads as none)
     * @param terms the form/light weights (null reads as none)
     * @param minScore the config clamp floor
     * @param maxScore the config clamp ceiling
     * @param multiplier the config score multiplier
     * @return the clamped score
     */
    public static double score(View view, FengShuiElements elements,
                               FengShuiTerms terms, double minScore,
                               double maxScore, double multiplier) {
        double sum = elementSum(view, elements) + formSum(view, terms);
        double score = 1.0D + multiplier * sum;
        return Math.max(minScore, Math.min(maxScore, score));
    }

    /**
     * The five-elements term: every mapped element contributes
     * {@code min(weight x hits, cap)}, and when exactly one element
     * reaches {@code minCount} hits its term is scaled by
     * {@code monocultureFactor} - one element alone is a monoculture,
     * not an arrangement (cultivation#1's arranged-grottos rule).
     *
     * @param view the scan view
     * @param rows the element rows (null reads as none)
     * @return the summed element contribution
     */
    private static double elementSum(View view, FengShuiElements rows) {
        if (rows == null || rows.elements().isEmpty()) {
            return 0.0D;
        }
        int dominant = 0;
        for (Map.Entry<String, Integer> hit : view.elementHits().entrySet()) {
            if (rows.elements().containsKey(hit.getKey())
                    && hit.getValue() >= rows.minCount()) {
                dominant++;
            }
        }
        double sum = 0.0D;
        for (Map.Entry<String, Integer> hit : view.elementHits().entrySet()) {
            ElementRow row = rows.elements().get(hit.getKey());
            if (row == null || !(hit.getValue() > 0)) {
                continue;
            }
            double term = Math.min(row.weight() * hit.getValue(), row.cap());
            if (dominant == 1 && hit.getValue() >= rows.minCount()) {
                term *= rows.monocultureFactor();
            }
            sum += term;
        }
        return sum;
    }

    /**
     * The form/light terms: one flat datapack weight per flag the view
     * carries (backing, open view, water front, water below, sky and
     * daylight - decision 9's datapackable weights).
     *
     * @param view the scan view
     * @param rows the term weights (null reads as none)
     * @return the summed form/light contribution
     */
    private static double formSum(View view, FengShuiTerms rows) {
        if (rows == null) {
            return 0.0D;
        }
        double sum = 0.0D;
        if (view.backing()) {
            sum += rows.backing();
        }
        if (view.openView()) {
            sum += rows.openView();
        }
        if (view.waterFront()) {
            sum += rows.waterFront();
        }
        if (view.waterBelow()) {
            sum += rows.waterBelow();
        }
        if (view.sky()) {
            sum += rows.sky();
        }
        if (view.daylight()) {
            sum += rows.daylight();
        }
        return sum;
    }
}
