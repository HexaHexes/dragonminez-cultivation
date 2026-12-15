package org.bitwisemadness.dragonminezcultivation.fengshui;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The five-elements row of {@code data/<ns>/fengshui/elements.json}
 * (cultivation#1 M2): which blocks map to wood/fire/earth/metal/water
 * and how the element term scores. Pure record - no Minecraft or
 * codec types, so the unit suite builds fake rows directly; the DFU
 * wiring lives in {@link FengShuiCodec} (the trickle/TrickleRow
 * split).
 *
 * @param minCount hits before one element counts as dominant (3)
 * @param monocultureFactor the lone dominant element's term scale
 *     (0.5 = half - monoculture scores poorly)
 * @param elements element id to its weight/cap/blocks row
 */
public record FengShuiElements(int minCount, double monocultureFactor,
                               Map<String, ElementRow> elements) {

    /** No rows: the element term reads zero (decision 9 removal). */
    public static final FengShuiElements EMPTY =
            new FengShuiElements(0, 1.0D, new LinkedHashMap<>());

    public FengShuiElements {
        elements = elements == null
                ? new LinkedHashMap<>() : new LinkedHashMap<>(elements);
    }

    /**
     * One element's scoring row and the block ids (or {@code #tag}
     * ids) it maps to.
     *
     * @param weight score per block hit (0.02 decided default)
     * @param cap the term's ceiling per element (0.20 decided default)
     * @param blocks the block or tag ids this element is made of
     */
    public record ElementRow(double weight, double cap, List<String> blocks) {
        public ElementRow {
            blocks = blocks == null ? List.of() : List.copyOf(blocks);
        }
    }
}
