//? if forge {
package org.bitwisemadness.dragonminezcultivation.alchemy;

import java.util.List;

/**
 * The default alchemy research ladders - the five craft families of
 * cultivation#1's alchemy focus track. Datagen owns this table (the
 * datagen half of decision 9): {@code AlchemyProvider} writes it to
 * {@code src/generated/resources}, packs override the JSON, and CI's
 * drift gate fails when the committed output is stale.
 *
 * <p>Owners retune names and ladder lengths through the datapack; the
 * five ids ({@code pills}, {@code improvements}, {@code potions},
 * {@code charms}, {@code growing}) are the focus vocabulary
 * ({@code research:<id>}) and stay stable.</p>
 */
public final class AlchemyTables {

    private AlchemyTables() {
    }

    /** @return the five families in pane display order */
    public static List<AlchemyFamily> families() {
        return List.of(
                family("pills", 0,
                        tier("apprentice_mixture", "Apprentice Mixture"),
                        tier("adept_tonic", "Adept Tonic"),
                        tier("master_elixir", "Master Elixir"),
                        tier("grandmaster_pill", "Grandmaster Pill"),
                        tier("immortal_pill", "Immortal Pill")),
                family("improvements", 1,
                        tier("tempered", "Tempered"),
                        tier("refined", "Refined"),
                        tier("enchanted", "Enchanted"),
                        tier("artifact_forged", "Artifact-Forged"),
                        tier("ascendant", "Ascendant")),
                family("potions", 2,
                        tier("simple_brew", "Simple Brew"),
                        tier("strong_draught", "Strong Draught"),
                        tier("fine_philter", "Fine Philter"),
                        tier("grand_potion", "Grand Potion"),
                        tier("mythic_potion", "Mythic Potion")),
                family("charms", 3,
                        tier("paper_charm", "Paper Charm"),
                        tier("jade_charm", "Jade Charm"),
                        tier("talisman", "Talisman"),
                        tier("grand_talisman", "Grand Talisman"),
                        tier("celestial_charm", "Celestial Charm")),
                family("growing", 4,
                        tier("seedling_gear", "Seedling Gear"),
                        tier("growing_gear", "Growing Gear"),
                        tier("mature_gear", "Mature Gear"),
                        tier("perfect_gear", "Perfect Gear"),
                        tier("immortal_gear", "Immortal Gear")));
    }

    private static AlchemyFamily family(String id, int order,
                                        AlchemyTier... tiers) {
        return new AlchemyFamily(id, order, List.of(tiers));
    }

    private static AlchemyTier tier(String id, String name) {
        return new AlchemyTier(id, name);
    }
}
//?}
