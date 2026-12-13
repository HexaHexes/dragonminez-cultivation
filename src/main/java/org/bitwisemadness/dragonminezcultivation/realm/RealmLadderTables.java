package org.bitwisemadness.dragonminezcultivation.realm;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The shipped realm ladders as Java tables - the datagen source for
 * {@code data/dragonminez_cultivation/realms/<track>.json}.
 *
 * <p>Names and counts come from the plan's proposed ladders (owner
 * reviews them); packs override the generated JSON per decision 9. The
 * top three tiers of every ladder are flagged for tribulation events.</p>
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
                tiers.add(tier("golden_body", "Golden Body"));
                tiers.add(tier("vajra_indestructible", "Vajra Indestructible"));
                tiers.add(tier("immortal_physique", "Immortal Physique"));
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
            }
            case SPIRITUAL -> {
                tiers.add(tier("spirit_awakening", "Spirit Awakening"));
                tiers.add(tier("perception_opening", "Perception Opening"));
                tiers.add(tier("divine_sense", "Divine Sense"));
                tiers.add(tier("spirit_platform", "Spirit Platform"));
                tiers.add(tier("nascent_spirit", "Nascent Spirit"));
                tiers.add(tier("soul_splitting", "Soul Splitting"));
                tiers.add(tier("dao_integration", "Dao Integration"));
                tiers.add(tier("primordial_spirit", "Primordial Spirit"));
            }
            default -> throw new IllegalArgumentException("Unknown track " + track);
        }
        // Tribulation fires on the top-three thresholds of every ladder.
        for (int i = Math.max(0, tiers.size() - 3); i < tiers.size(); i++) {
            Tier tier = tiers.get(i);
            tiers.set(i, new Tier(tier.id(), tier.name(), tier.layers(), true, tier.crossGate()));
        }
        return new RealmLadder(track, List.copyOf(tiers));
    }

    private static Tier tier(String id, String name) {
        return new Tier(id, name, Tier.DEFAULT_LAYERS, false, Optional.empty());
    }
}
