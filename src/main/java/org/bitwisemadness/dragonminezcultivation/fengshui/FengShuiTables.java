//? if forge {
package org.bitwisemadness.dragonminezcultivation.fengshui;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The shipped feng-shui tables - cultivation#1 M2's decided scoring
 * defaults. Datagen owns both files (the datagen half of decision 9):
 * {@code FengShuiProvider} writes them to {@code src/generated/resources},
 * packs override the JSON, and CI's drift gate fails when the
 * committed output is stale.
 *
 * <p>Weights follow the plan's scoring table verbatim: five elements
 * at +0.02 per hit capped at +0.20 (lone dominant element halved by
 * the 0.5 monoculture factor at 3 hits), then backing 0.25, open view
 * 0.15, water front 0.15, water below 0.10, sky 0.15, daylight 0.05.</p>
 */
public final class FengShuiTables {

    private FengShuiTables() {
    }

    /**
     * The block-to-element rows: the five wuxing elements, each at
     * weight 0.02 / cap 0.20 over its material family (logs/planks,
     * fire sources, soil and stone, metal blocks, water and ice).
     *
     * @return the shipped five-elements row
     */
    public static FengShuiElements elements() {
        Map<String, FengShuiElements.ElementRow> rows =
                new LinkedHashMap<>();
        rows.put("wood", row(0.02D, 0.20D, List.of("#minecraft:logs",
                "#minecraft:planks", "#minecraft:bamboo_blocks")));
        rows.put("fire", row(0.02D, 0.20D, List.of("minecraft:magma_block",
                "minecraft:campfire", "minecraft:fire", "minecraft:lava",
                "minecraft:glowstone", "minecraft:shroomlight",
                "minecraft:torch", "minecraft:lantern")));
        rows.put("earth", row(0.02D, 0.20D, List.of("#minecraft:dirt",
                "#minecraft:stone", "#minecraft:sand",
                "#minecraft:terracotta", "#minecraft:gravel",
                "minecraft:mud", "minecraft:clay")));
        rows.put("metal", row(0.02D, 0.20D, List.of("minecraft:iron_block",
                "minecraft:gold_block", "minecraft:copper_block",
                "minecraft:raw_iron_block", "minecraft:raw_gold_block",
                "minecraft:raw_copper_block", "minecraft:iron_bars")));
        rows.put("water", row(0.02D, 0.20D, List.of("minecraft:water",
                "minecraft:flowing_water", "minecraft:ice",
                "minecraft:packed_ice", "minecraft:blue_ice")));
        return new FengShuiElements(3, 0.5D, rows);
    }

    /**
     * The form/light weights and the scan depths of the sit's
     * surroundings (the plan's decided defaults).
     *
     * @return the shipped form/light row
     */
    public static FengShuiTerms site() {
        return new FengShuiTerms(0.25D, 0.15D, 0.15D, 0.10D, 0.15D,
                0.05D, 2, 3, 3, 3);
    }

    /**
     * @param weight score per block hit
     * @param cap the term's ceiling per element
     * @param blocks the block or tag ids the element maps to
     * @return the element row
     */
    private static FengShuiElements.ElementRow row(double weight, double cap,
                                                   List<String> blocks) {
        return new FengShuiElements.ElementRow(weight, cap, blocks);
    }
}
//?}
