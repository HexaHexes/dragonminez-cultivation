package org.bitwisemadness.dragonminezcultivation.client.color;

import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The per-path realm colour ladders (canons A34, A35, A36 + A70) and
 * the grade-driven layer1 ramp (A50.1): each of the three paths owns
 * twelve DISTINCT realm colours with genuinely DIVERSE hues - realm
 * steps jump across hue families instead of ramping one hue (A70) -
 * and the stamped grade modulates layer0's INTENSITY (grade 1
 * dimmest at 75%, grade 9 full at 100%). layer1 reads the grade's own
 * colour from the silver-to-gold ramp below; every layer0 tint
 * consumer passes its path plus realm and grade, so pills, oils, beast
 * cores, spirit herbs and pouches colour per realm and brighten per
 * grade; future spatial artifacts (the backpack) inherit this helper.
 *
 * <p>A70 keeps the three paths reading as distinct families WITHOUT
 * monochrome ramps through three identity axes (FLAGGED with the hex
 * tables): each path keeps its realm-1 ANCHOR hue (physical earth,
 * energy sky, spiritual indigo - the A57 effect anchor), a per-path
 * SATURATION/VALUE character (physical earthy-warm, energy
 * luminous-cool, spiritual deep-to-pale violet), and an overall
 * dim-to-bright arc, while the middle realms roam across families.</p>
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

    /** Physical path: earth and jade roaming to incandescent red (A70). */
    private static final int[] PHYSICAL_COLORS = {
        0xB69472, // 1  pale earth (anchor)
        0x788B4B, // 2  moss olive
        0xC59D59, // 3  sandstone
        0xC16C33, // 4  copper
        0x42946B, // 5  jade vitality
        0xDEB735, // 6  amber gold
        0xD15D1A, // 7  burnt orange
        0xB4222C, // 8  crimson
        0xF04419, // 9  flame
        0xD32251, // 10 rose red
        0x7E2531, // 11 deep maroon
        0xF6331E  // 12 hot red
    };

    /** Energy (ki) path: sky roaming through teal and storm to electric ice (A70). */
    private static final int[] ENERGY_COLORS = {
        0x4076B5, // 1  deep sky (anchor)
        0x41A0C8, // 2  azure
        0x2FA4B1, // 3  teal
        0x3BB085, // 4  aurora green
        0x4562D9, // 5  ki blue
        0x5936AB, // 6  storm indigo
        0x35BCDE, // 7  cyan
        0x2ACBC0, // 8  turquoise
        0x4EA3E4, // 9  bright azure
        0x9551C2, // 10 storm violet
        0x71C2E0, // 11 ice
        0x86ECF3  // 12 electric ice
    };

    /** Spiritual path: indigo roaming through magenta to auric rose (A70). */
    private static final int[] SPIRITUAL_COLORS = {
        0x58439D, // 1  deep indigo (anchor)
        0x8345BA, // 2  violet
        0xAE54C9, // 3  amethyst
        0xCE3BB1, // 4  magenta
        0x8234B7, // 5  royal purple
        0xCE46CE, // 6  orchid
        0xD0397A, // 7  rose violet
        0xB16ECF, // 8  lilac
        0xCF78D9, // 9  bright lilac
        0xDD92D5, // 10 pale orchid
        0xD491BB, // 11 mist mauve
        0xE2657E  // 12 auric rose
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
