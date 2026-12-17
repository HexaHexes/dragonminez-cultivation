package org.bitwisemadness.dragonminezcultivation.util;

import java.util.Locale;

/**
 * The decimal count every fractional figure we format prints through
 * (issue #4 box 4's display precision knob).
 *
 * <p>The value itself is the server config key
 * {@code display.precisionDecimals} (0..4, default {@link #DEFAULT}), and it
 * reaches the render side through Forge's own SERVER-config sync: the login
 * handshake ships the server's config file bytes to the client, which applies
 * them with {@code ModConfig#acceptSyncedConfig} and thereby fires the mod-bus
 * config event {@code CultivationConfig#onConfigEvent} that writes this
 * holder. Render code reads the holder only, so a client never formats
 * against its own local config file, and a client that has not joined yet
 * formats at the shipped default.</p>
 *
 * <p>Pure Java, no Minecraft or Forge types, so the unit suite grades it
 * directly.</p>
 */
public final class DisplayPrecision {

    /**
     * The decimals the shipped code hardcodes, so the default output is
     * byte-for-byte the current one.
     */
    public static final int DEFAULT = 3;

    /** The knob's floor (fractions print whole numbers). */
    public static final int MIN = 0;

    /** The knob's ceiling. */
    public static final int MAX = 4;

    private static volatile int decimals = DEFAULT;

    private DisplayPrecision() {
    }

    /**
     * @return the decimals a fraction shows right now
     */
    public static int decimals() {
        return decimals;
    }

    /**
     * Adopt a configured value, clamped to the knob's range so a hand-edited
     * config cannot format outside it.
     *
     * @param value the configured decimals
     */
    public static void setDecimals(int value) {
        decimals = Math.max(MIN, Math.min(MAX, value));
    }

    /**
     * Format one figure at the current precision.
     *
     * @param locale the locale the caller's stock formatter used
     * @param value the value to render
     * @return the formatted figure ({@code 0.345} at the default)
     */
    public static String format(Locale locale, double value) {
        return String.format(locale, "%." + decimals + "f", value);
    }
}
