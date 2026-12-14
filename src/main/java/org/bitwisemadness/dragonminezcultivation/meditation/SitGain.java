package org.bitwisemadness.dragonminezcultivation.meditation;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The cultivation progress one meditation sit has paid so far
 * (cultivation#6 M2a): Sparking's popup used to show session TP and
 * form mastery here; the redirect shows this stream instead. Keyed by
 * player, recorded by the payout redirect, read by the status popup,
 * and reset when a new sit starts.
 *
 * <p>Pure holder - no Minecraft types - so the unit suite can grade it
 * alongside {@link MeditationYield}.</p>
 */
public final class SitGain {

    private static final Map<UUID, Double> GAIN = new ConcurrentHashMap<>();

    private SitGain() {
    }

    /**
     * Adds a payout to the player's current sit total.
     *
     * @param player the sitting player (null is ignored)
     * @param amount the progress this payout paid
     */
    public static void record(UUID player, double amount) {
        if (player == null || amount <= 0.0D) {
            return;
        }
        GAIN.merge(player, amount, Double::sum);
    }

    /**
     * @param player the sitting player
     * @return the progress paid so far in the current sit (0 when none)
     */
    public static double of(UUID player) {
        return player == null ? 0.0D : GAIN.getOrDefault(player, 0.0D);
    }

    /**
     * Drops the sit total - called when a new sit starts, so the popup
     * never shows a previous sit's harvest.
     *
     * @param player the sitting player (null is ignored)
     */
    public static void reset(UUID player) {
        if (player != null) {
            GAIN.remove(player);
        }
    }
}
