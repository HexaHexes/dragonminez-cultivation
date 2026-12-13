package org.bitwisemadness.dragonminezcultivation.realm;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The shipped realm ladders as Java tables - the datagen source for
 * {@code data/dragonminez_cultivation/realms/<track>.json}.
 *
 * <p>All three tracks carry the same major-realm count by owner rule
 * (9/9/9 - the equality keeps the nine-layer symmetry and preserves the
 * energy ladder's 1:1 mapping to spirit-beast grades); names and shapes
 * are still owner-reviewed. Packs override the generated JSON per
 * decision 9. The top three tiers of every ladder are flagged for
 * tribulation events.</p>
 */
public final class RealmLadderTables {

    private RealmLadderTables() {
    }

    /**
     * Builds the ladder for a track.
     *
     * @param track the track
     * @return the full ladder with tribulation flags on the top three tiers
     */
    public static RealmLadder ladder(Track track) {
        List<Tier> tiers = new ArrayList<>();
        switch (track) {
            case PHYSICAL -> {
                tiers.add(tier("mortal_body", "Mortal Body"));
                tiers.add(tier("tempering", "Tempering"));
                tiers.add(tier("iron_sinews", "Iron Sinews"));
                tiers.add(tier("bronze_skin", "Bronze Skin"));
                tiers.add(tier("silver_bones", "Silver Bones"));
                tiers.add(tier("jade_marrow", "Jade Marrow"));
                tiers.add(tier("golden_body", "Golden Body"));
                tiers.add(tier("vajra_indestructible", "Vajra Indestructible"));
                tiers.add(tier("immortal_physique", "Immortal Physique"));
                tiers.add(divineTier("dao_physique", "Dao Physique"));
                tiers.add(divineTier("divine_physique", "Divine Physique"));
                tiers.add(divineTier("god_physique", "God Physique"));
            }
            case ENERGY -> {
                tiers.add(tier("qi_gathering", "Qi Gathering"));
                tiers.add(tier("qi_condensation", "Qi Condensation"));
                tiers.add(tier("foundation_establishment", "Foundation Establishment"));
                tiers.add(tier("golden_core", "Golden Core"));
                tiers.add(tier("nascent_soul", "Nascent Soul"));
                tiers.add(tier("soul_transformation", "Soul Transformation"));
                tiers.add(tier("tribulation_crossing", "Tribulation Crossing"));
                tiers.add(tier("great_dao", "Great Dao"));
                tiers.add(tier("ascension", "Ascension"));
                tiers.add(divineTier("true_immortal", "True Immortal"));
                tiers.add(divineTier("golden_immortal", "Golden Immortal"));
                tiers.add(divineTier("great_luo", "Great Luo"));
            }
            case SPIRITUAL -> {
                tiers.add(tier("spirit_awakening", "Spirit Awakening"));
                tiers.add(tier("perception_opening", "Perception Opening"));
                tiers.add(tier("divine_sense", "Divine Sense"));
                tiers.add(tier("spirit_sea", "Spirit Sea"));
                tiers.add(tier("spirit_platform", "Spirit Platform"));
                tiers.add(tier("nascent_spirit", "Nascent Spirit"));
                tiers.add(tier("soul_splitting", "Soul Splitting"));
                tiers.add(tier("dao_integration", "Dao Integration"));
                tiers.add(tier("primordial_spirit", "Primordial Spirit"));
                tiers.add(divineTier("dao_soul", "Dao Soul"));
                tiers.add(divineTier("divine_soul", "Divine Soul"));
                tiers.add(divineTier("god_soul", "God Soul"));
            }
            default -> throw new IllegalArgumentException("Unknown track " + track);
        }
        // Tribulation fires on the top-three thresholds - with the divine band
        // in place those are the divinity transitions.
        for (int i = Math.max(0, tiers.size() - 3); i < tiers.size(); i++) {
            Tier tier = tiers.get(i);
            tiers.set(i, new Tier(tier.id(), tier.name(), tier.layers(), true,
                    tier.crossGate(), tier.divine()));
        }
        return new RealmLadder(track, List.copyOf(tiers));
    }

    private static Tier tier(String id, String name) {
        return new Tier(id, name, Tier.DEFAULT_LAYERS, false, Optional.empty(), false);
    }

    private static Tier divineTier(String id, String name) {
        return new Tier(id, name, Tier.DEFAULT_LAYERS, false, Optional.empty(), true);
    }
}
