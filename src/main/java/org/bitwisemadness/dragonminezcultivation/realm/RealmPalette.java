package org.bitwisemadness.dragonminezcultivation.realm;

import java.util.List;
import java.util.Optional;

/**
 * One path's colour palette (canon A112): the twelve realm colours
 * (canons A34/A35/A36 + A70), the nine grade colours (canon A83) and
 * the grade treatment's two knobs (A83's per-path floor and hue push,
 * A35/A48) as ONE datapack-shaped value - the file
 * {@code data/dragonminez_cultivation/colors/<track>.json} parses into
 * this, and {@link RealmTints} reads it through
 * {@link RealmPaletteHolder} with {@link RealmPaletteTables} as the
 * shipped built-in fallback.
 *
 * <p>Pure data and arithmetic - no Minecraft classes - so the unit
 * suite pins the parsing, the validation and the clamp semantics
 * directly, exactly like the loader-neutral {@link Track} enum.</p>
 *
 * @param realmColors the realm colours, realm 1 first; lookup clamps
 *     into the list, so a pack may ship fewer or more than twelve and
 *     the unified 12-realm ladder still renders
 * @param gradeColors the grade colours, grade 1 first; same clamping
 * @param floor the layer0 grade-1 brightness floor in 0..1 (A83)
 * @param huePush the layer0 grade-9 push toward the path's grade
 *     swatch in 0..1 (A83)
 */
public record RealmPalette(List<Integer> realmColors, List<Integer> gradeColors,
                           double floor, double huePush) {

    /** The unified grade band (canon A23); mirrors RealmTints.GRADE_MAX. */
    public static final int GRADE_MAX = 9;

    /** The realm ladder length (canon A20: 12 realms per path). */
    public static final int REALM_MAX = 12;

    /**
     * Parses one packed-RGB literal as the datapack files carry it:
     * {@code 0xRRGGBB}, {@code #RRGGBB} or bare {@code RRGGBB}, case
     * insensitive.
     *
     * @param literal the file's colour string
     * @return the packed RGB colour, empty when the text is not a
     *     six-digit hex colour
     */
    public static Optional<Integer> parseColor(String literal) {
        String text = literal.trim();
        if (text.startsWith("#")) {
            text = text.substring(1);
        } else if (text.startsWith("0x") || text.startsWith("0X")) {
            text = text.substring(2);
        }
        if (text.length() != 6) {
            return Optional.empty();
        }
        try {
            return Optional.of(Integer.parseUnsignedInt(text, 16));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    /** @return the packed RGB as the files carry it ({@code 0xRRGGBB}) */
    public static String formatColor(int color) {
        return String.format("0x%06X", color);
    }

    /**
     * Validates the parsed shape: both colour lists non-empty and
     * fully hex, both treatment knobs inside 0..1. The manager logs
     * the message and skips the file - a malformed palette falls back
     * to the built-ins (canon A112's explicit precedence), never a
     * crash and never a partial override.
     *
     * @return empty when the palette is sound, else the complaint
     */
    public Optional<String> validate() {
        if (realmColors == null || realmColors.isEmpty()) {
            return Optional.of("palette has no realm colors");
        }
        for (int index = 0; index < realmColors.size(); index++) {
            if (realmColors.get(index) == null) {
                return Optional.of("realm color " + (index + 1) + " is not "
                        + "a valid hex colour (use 0xRRGGBB)");
            }
        }
        if (gradeColors == null || gradeColors.isEmpty()) {
            return Optional.of("palette has no grade colors");
        }
        for (int index = 0; index < gradeColors.size(); index++) {
            if (gradeColors.get(index) == null) {
                return Optional.of("grade color " + (index + 1) + " is not "
                        + "a valid hex colour (use 0xRRGGBB)");
            }
        }
        if (floor < 0.0D || floor > 1.0D) {
            return Optional.of("floor " + floor + " is outside 0..1");
        }
        if (huePush < 0.0D || huePush > 1.0D) {
            return Optional.of("huePush " + huePush + " is outside 0..1");
        }
        return Optional.empty();
    }

    /**
     * The base colour of one realm (canon A35): realm 0 or below reads
     * the first colour, overflow clamps to the last loaded colour -
     * the same clamp semantics the code tables always had, now against
     * whatever length the pack shipped.
     *
     * @param realm the stamped 1-based realm stage
     * @return the packed RGB colour for that realm
     */
    public int realmColor(int realm) {
        int index = Math.min(realmColors.size() - 1, Math.max(0, realm - 1));
        return realmColors.get(index);
    }

    /**
     * The layer1 colour of one grade (canons A50.1 + A83): grades
     * below 1 clamp to the ramp floor, grades past the ramp clamp to
     * its ceiling - never a crash, exactly the old ramp semantics.
     *
     * @param grade the stamped grade (1-9 on the unified ladder)
     * @return the packed RGB colour for that grade
     */
    public int gradeColor(int grade) {
        int index = Math.min(gradeColors.size() - 1, Math.max(0, grade - 1));
        return gradeColors.get(index);
    }
}
