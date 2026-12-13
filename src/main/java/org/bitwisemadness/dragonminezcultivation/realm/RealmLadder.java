package org.bitwisemadness.dragonminezcultivation.realm;

import java.util.List;

/**
 * One track's realm ladder: an ordered list of tiers, lowest first.
 *
 * <p>The ladder list is datapack data (decision 9); this record is the
 * parsed, validated shape the game reads. Progress state lives on the
 * player's {@code CultivationData}, never here.</p>
 *
 * @param track the track this ladder belongs to
 * @param tiers ordered tiers, lowest first (never empty - the loader
 *     rejects empty ladders)
 */
public record RealmLadder(Track track, List<Tier> tiers) {

    /**
     * @param tierIndex the zero-based tier index
     * @return the tier at that index
     * @throws IndexOutOfBoundsException when the index is past the ladder
     */
    public Tier tier(int tierIndex) {
        return tiers.get(tierIndex);
    }

    /** @return the index of the last tier (breakthrough ceiling) */
    public int lastIndex() {
        return tiers.size() - 1;
    }

    /**
     * @param tierId a tier id
     * @return the index of that tier, or -1 when absent
     */
    public int indexOf(String tierId) {
        for (int i = 0; i < tiers.size(); i++) {
            if (tiers.get(i).id().equals(tierId)) {
                return i;
            }
        }
        return -1;
    }
}
