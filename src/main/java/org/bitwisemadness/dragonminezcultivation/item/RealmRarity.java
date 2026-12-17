package org.bitwisemadness.dragonminezcultivation.item;

/**
 * The realm to rarity band mapping (canon A16) as pure arithmetic: the
 * ladder's tier count splits into four equal bands, COMMON first to EPIC
 * last, so the edges scale with the datapack instead of hardcoding one
 * ladder. Read as a 0-based ladder position (the shipped 12-tier ladder
 * gives 0-2 COMMON, 3-5 UNCOMMON, 6-8 RARE, 9+ EPIC; the ruling's
 * 0-1/2-3/4-5/6+ default is this same shape at 8 tiers).
 */
public final class RealmRarity {

    /** The four vanilla rarity tiers, COMMON first. */
    public static final int BANDS = 4;

    private RealmRarity() {
    }

    /**
     * @param realm the stamped realm stage ({@code pill_realm}, {@code pouch_realm} or {@code realm_stage})
     * @param tierCount the ladder tier count the bands divide
     * @return the rarity band 0..3 (COMMON..EPIC), 0 when the count is unusable
     */
    public static int band(int realm, int tierCount) {
        if (tierCount <= 0) {
            return 0;
        }
        int position = Math.max(0, realm);
        return Math.min(BANDS - 1, position * BANDS / tierCount);
    }
}
