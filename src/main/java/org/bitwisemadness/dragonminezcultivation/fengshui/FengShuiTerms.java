package org.bitwisemadness.dragonminezcultivation.fengshui;

/**
 * The form/light row of {@code data/<ns>/fengshui/site.json}
 * (cultivation#1 M2): one weight per surroundings term plus the scan
 * depths/reaches the site reader uses. Pure record - no Minecraft or
 * codec types (the DFU wiring lives in {@link FengShuiCodec}); the
 * decided defaults are the plan's scoring table, and packs retune
 * them per file (decision 9).
 *
 * @param backing weight for the solid column behind the sitter (0.25)
 * @param openView weight for the clear view in front (0.15)
 * @param waterFront weight for water in front (0.15)
 * @param waterBelow weight for water underfoot (0.10)
 * @param sky weight for sky access (0.15)
 * @param daylight weight for daylight (0.05)
 * @param backingDepth blocks of wall depth the backing needs (2)
 * @param viewReach reach of the open-view check (3)
 * @param waterReach reach of the water-front check (3)
 * @param waterDepth levels below the feet the water checks read (3)
 */
public record FengShuiTerms(double backing, double openView,
                            double waterFront, double waterBelow,
                            double sky, double daylight,
                            int backingDepth, int viewReach,
                            int waterReach, int waterDepth) {

    /** No rows: every form/light term reads zero (decision 9). */
    public static final FengShuiTerms EMPTY = new FengShuiTerms(
            0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 1, 1, 1, 1);
}
