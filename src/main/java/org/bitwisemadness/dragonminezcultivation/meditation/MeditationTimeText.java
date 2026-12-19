//? if forge {
package org.bitwisemadness.dragonminezcultivation.meditation;

import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;

/**
 * The meditation time-limit text rule (canons A74.3 + A102.1): with
 * {@code meditation.noTimeLimits} on, every player-facing clock is
 * dropped. A74.3 owns the end-of-sit summary (its key swaps to the
 * tail-less variant), the limit lines and the status line - those
 * actions live in their own redirects on {@code stop}/{@code cycle}/
 * {@code status}. This class owns the surface A74.3's sweep missed:
 * the INFO POPUP, which Sparking's {@code showLine} builds every 20
 * ticks out of {@code line.today} ("Today %s left"), {@code
 * line.session} ("Session %s left") and the {@code line.unpaid.*}
 * notices, joined with {@code " . "} (javap: keys at offsets 301/329
 * and the unpaid concat at bootstrap #8, adds at 321/349/290).
 *
 * <p>Pure Java, so the headless suite grades the rule directly.</p>
 */
public final class MeditationTimeText {

    private MeditationTimeText() {
    }

    /**
     * Whether this translation key's line must not reach a player
     * while the knob is on. The non-time popup lines (head, gain,
     * focus, mastery, place, group and {@code line.unpaid.training})
     * are never suppressed - the knob removes clocks, not content.
     *
     * @param key the translation key a popup line carries
     * @return true when the line must be dropped
     */
    public static boolean suppressed(String key) {
        if (key == null || !CultivationConfig.meditationNoTimeLimits()) {
            return false;
        }
        String prefix = "message.dmzsparking.meditation.";
        return key.startsWith(prefix + "line.today")
                || key.startsWith(prefix + "line.session")
                || key.equals(prefix + "line.unpaid.day")
                || key.equals(prefix + "line.unpaid.session");
    }
}
//?}