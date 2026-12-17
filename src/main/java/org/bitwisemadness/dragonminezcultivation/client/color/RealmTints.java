package org.bitwisemadness.dragonminezcultivation.client.color;

import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The per-path realm colour ladders (canons A34, A35, A36) and the
 * grade-driven layer1 ramp (A50.1): each of the three paths owns
 * twelve DISTINCT realm colours - a smooth progression along its hue
 * family - and the stamped grade modulates layer0's INTENSITY (grade 1
 * dimmest at 75%, grade 9 full at 100%). layer1 reads the grade's own
 * colour from the silver-to-gold ramp below; every layer0 tint
 * consumer passes its path plus realm and grade, so pills, oils, beast
 * cores, spirit herbs and pouches colour per realm and brighten per
 * grade; future spatial artifacts (the backpack) inherit this helper.
 *
 * <p>A35 flags the exact curve: the floor sat at 60% until A48 found
 * that a 40-point grade swing drowned the much finer realm steps (the
 * grade reads ~2x louder than an adjacent realm), so the ramp now runs
 * 75-100 - FLAGGED for owner veto with the palette tables. The layer1
 * grade colours are likewise FLAGGED (A50.1).</p>
 *
 * <p>Pure arithmetic with no Minecraft classes beyond the loader-neutral
 * {@link Track} enum, so the unit suite pins all 36 colours and the
 * intensity ramp directly.</p>
 */
public final class RealmTints {

    /** The unified grade band (canon A23); mirrors TabMatrix.GRADE_MAX. */
    public static final int GRADE_MAX = 9;

    /** The realm ladder length (canon A20: 12 realms per path). */
    public static final int REALM_MAX = 12;

    /** Physical path: pale earth climbing to hot red (A34). */
    private static final int[] PHYSICAL_COLORS = {
        0xA08468, // 1  pale earth
        0xB08457, // 2  sandstone
        0xBE8349, // 3  ochre
        0xC9813D, // 4  copper
        0xD37E33, // 5  bronze
        0xDC7A2C, // 6  amber
        0xE47426, // 7  burnt orange
        0xEB6D22, // 8  ember
        0xF0641F, // 9  flame
        0xF25A1E, // 10 red flame
        0xF04E1F, // 11 deep ember
        0xEC4222  // 12 hot red
    };

    /** Energy (ki) path: deep sky climbing to electric ice cyan (A34/A36). */
    private static final int[] ENERGY_COLORS = {
        0x3E6FA3, // 1  deep sky
        0x3F7AB0, // 2  azure
        0x4086BE, // 3  sky blue
        0x4292CB, // 4  bright blue
        0x459ED7, // 5  ki blue
        0x48A9E1, // 6  cyan blue
        0x4CB5E9, // 7  cyan
        0x51C1EF, // 8  bright cyan
        0x57CCF3, // 9  ki cyan
        0x5FD6F6, // 10 pale cyan
        0x68DFF8, // 11 ice cyan
        0x73E7FA  // 12 electric ice
    };

    /** Spiritual path: deep indigo climbing to pale mystic violet (A34). */
    private static final int[] SPIRITUAL_COLORS = {
        0x5E4A8C, // 1  deep indigo
        0x6C4F9E, // 2  violet
        0x7A54AE, // 3  amethyst
        0x875ABB, // 4  purple
        0x9361C6, // 5  royal purple
        0x9F68CF, // 6  bright violet
        0xA972D6, // 7  orchid purple
        0xB37DDB, // 8  lilac
        0xBD89E0, // 9  bright lilac
        0xC795E5, // 10 pale orchid
        0xD1A2EA, // 11 mist orchid
        0xDBB0EF  // 12 pale mystic
    };

    /** Layer1's grade ramp (A50.1): neutral silver climbing to rich gold, grades 1-9. */
    private static final int[] GRADE_LAYER1 = {
        0x9BA3AD, // 1  silver
        0xA8A9A1, // 2  warm silver
        0xB4AF94, // 3  pale champagne
        0xC1B588, // 4
        0xCDBB7C, // 5  half gold
        0xDAC06F, // 6
        0xE6C663, // 7
        0xF3CC56, // 8
        0xFFD24A  // 9  rich gold
    };

    private RealmTints() {
    }

    /**
     * The base colour of one realm on one path (canon A35: twelve
     * distinct colours per path). Realm 0 or below reads the first
     * colour; overflow clamps to the twelfth.
     *
     * @param path the cultivation path whose palette applies
     * @param realm the stamped 1-based realm stage
     * @return the packed RGB colour for that realm
     */
    public static int getRealmColor(Track path, int realm) {
        int[] palette = switch (path) {
            case PHYSICAL -> PHYSICAL_COLORS;
            case ENERGY -> ENERGY_COLORS;
            case SPIRITUAL -> SPIRITUAL_COLORS;
        };
        int index = Math.min(REALM_MAX - 1, Math.max(0, realm - 1));
        return palette[index];
    }

    /**
     * The realm colour at a grade's intensity (canons A34/A35): colour
     * from path + realm, brightness from the grade.
     *
     * @param path the cultivation path whose palette applies
     * @param realm the stamped 1-based realm stage
     * @param grade the stamped grade (1-9); 0 or below stays neutral
     * @return the packed RGB colour for that realm at that intensity
     */
    public static int getRealmColor(Track path, int realm, int grade) {
        return applyGradeIntensity(getRealmColor(path, realm), grade);
    }

    /**
     * Grade as intensity (canons A35, A48): grades 1..9 scale the
     * colour's brightness linearly from 75% (dimmest) to 100% (full),
     * and an unstamped grade keeps the colour neutral. The 75% floor
     * keeps the grade swing under the realm step's visual weight -
     * FLAGGED with the palette tables (A35 flags the exact curve).
     *
     * @param color the packed RGB base colour
     * @param grade the stamped grade; 0 or below = neutral, 9+ = full
     * @return the colour at that intensity
     */
    public static int applyGradeIntensity(int color, int grade) {
        if (grade < 1) {
            return color;
        }
        int percent = 75 + 25 * (Math.min(grade, GRADE_MAX) - 1)
                / (GRADE_MAX - 1);
        int r = (color >> 16 & 0xFF) * percent / 100;
        int g = (color >> 8 & 0xFF) * percent / 100;
        int b = (color & 0xFF) * percent / 100;
        return (r << 16) | (g << 8) | b;
    }

    /**
     * The layer1 colour of one grade (canon A50.1): a neutral-to-rich
     * silver/gold progression across the unified band - layer0 keeps
     * the realm palette, layer1 wears its grade. An unstamped or
     * out-of-range grade clamps into the ramp, never crashes.
     *
     * <p>FLAG (owner veto): these exact colours are this
     * implementation's choice - A50 flags the ramp.</p>
     *
     * @param grade the stamped grade (1-9)
     * @return the packed RGB colour for that grade
     */
    public static int getGradeColor(int grade) {
        return GRADE_LAYER1[Math.min(GRADE_MAX, Math.max(1, grade)) - 1];
    }
}
