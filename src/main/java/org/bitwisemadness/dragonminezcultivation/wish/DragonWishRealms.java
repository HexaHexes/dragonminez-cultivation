//? if forge {
package org.bitwisemadness.dragonminezcultivation.wish;

import java.util.List;
import java.util.Random;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;

/**
 * The realm band a dragon's material wishes stamp (canon A31): the
 * configured [min, max] pair, clamped into the 12-realm ladder with
 * min &lt;= max so an invalid config can never reach a grant. Shenron
 * ships 1-5, Porunga and Porunga (Daima) ship 6-9.
 */
public final class DragonWishRealms {

    /** The lowest realm the ladder defines (1-based). */
    public static final int MIN_REALM = 1;

    /** The highest realm the ladder defines (12: 9 mortal + 3 divine). */
    public static final int MAX_REALM = 12;

    private DragonWishRealms() {
    }

    /**
     * @param dragonId {@code shenron}, {@code porunga} or {@code porunga_daima}
     * @return that dragon's configured band, clamped to a legal pair
     */
    public static RealmRange forDragon(String dragonId) {
        List<? extends Integer> raw = CultivationConfig.wishRealmRange(dragonId);
        return clamped(raw.get(0), raw.get(1));
    }

    /**
     * Clamps any candidate pair into the ladder: each bound lands in
     * 1..12 and the max never dips below the min (a reversed pair
     * collapses to the min, never crashes).
     *
     * @param min the candidate lower bound
     * @param max the candidate upper bound
     * @return the legal band
     */
    public static RealmRange clamped(int min, int max) {
        int low = Math.max(MIN_REALM, Math.min(min, MAX_REALM));
        int high = Math.max(low, Math.min(max, MAX_REALM));
        return new RealmRange(low, high);
    }

    /**
     * One dragon's legal realm band.
     *
     * @param min the lowest stampable realm, 1-based inclusive
     * @param max the highest stampable realm, 1-based inclusive
     */
    public record RealmRange(int min, int max) {

        /**
         * @param random the source of the roll
         * @return a uniformly chosen realm inside the band
         */
        public int roll(Random random) {
            return min + random.nextInt(max - min + 1);
        }
    }
}
//?}
