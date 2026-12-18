package org.bitwisemadness.dragonminezcultivation.client.color;

import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The per-path realm colour ladders (canons A34, A35, A36 + A70), the
 * per-path grade treatment (canon A83 + A83.1) and the grade-driven
 * layer1 ramp (A50.1): each of the three paths owns twelve DISTINCT
 * realm colours with genuinely DIVERSE hues - realm steps jump across
 * hue families instead of ramping one hue (A70) - and each path owns
 * its OWN nine grade colours, so a stamped grade reads as a colour and
 * not just a brightness step (A83: "more distinct colors ... each path
 * to have their own grade colors").
 *
 * <p>Two layers consume the grade (A50.1's split): layer0 keeps the
 * realm colour and receives the path's grade treatment - the realm
 * colour dimmed to the path's floor curve, then pushed a little way
 * toward the path's grade swatch - while layer1 wears the path's grade
 * swatch outright. Both layers therefore come out of ONE per-path
 * palette below; no consumer holds grade colour logic of its own.</p>
 *
 * <p>A70 keeps the three paths reading as distinct families WITHOUT
 * monochrome ramps through three identity axes (FLAGGED with the hex
 * tables): each path keeps its realm-1 ANCHOR hue (physical earth,
 * energy sky, spiritual indigo - the A57 effect anchor), a per-path
 * SATURATION/VALUE character (physical earthy-warm, energy
 * luminous-cool, spiritual deep-to-pale violet), and an overall
 * dim-to-bright arc, while the middle realms roam across families.</p>
 *
 * <p>A83 picks each path's grade hue family where that path's realm
 * ladder is NOT (FLAGGED for owner veto with the full 3x9 hex table):
 * physical realms are warm earth/fire, so their grades run steel blue
 * to frost; energy realms are cool sky/ice, so their grades run bronze
 * to gold; spiritual realms are violet/magenta, so their grades run
 * pine to spring green. That is what makes a grade READ against its
 * own path's twelve realms - measured with CIEDE2000 in
 * {@code RealmTintsTest}, worst cell 32.2 (A83.1's constraint) - and
 * the three grade families stay apart from each other (worst cross-path
 * pair 22.6) so a grade never renames a path.</p>
 *
 * <p>A35/A48 flagged the shared 75-100 brightness curve; A83 replaces
 * it with the per-path floor + hue-push below. The floors stay shallow
 * enough that a grade1..9 swing never grows louder than that path's
 * own mean adjacent realm step (the A48 balance, now measured per
 * path: 23.2 vs 25.2 physical, 23.2 vs 26.2 energy, 11.3 vs 12.0
 * spiritual) - FLAGGED with the palette tables.</p>
 *
 * <p>Pure arithmetic with no Minecraft classes beyond the loader-neutral
 * {@link Track} enum, so the unit suite pins all 36 realm colours, all
 * 27 grade colours and the per-path treatment directly.</p>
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

    /**
     * The physical path's own grade ladder (canon A83): slate steel
     * climbing to frost, hue family deliberately OUTSIDE the warm
     * earth/fire realm ladder so every step reads against it (A83.1).
     */
    private static final int[] PHYSICAL_GRADES = {
        0x385064, // 1  slate steel
        0x43617C, // 2
        0x4E7295, // 3
        0x5A83AF, // 4
        0x6895C9, // 5
        0x77A7E4, // 6
        0x88B9FF, // 7
        0xAECAFF, // 8
        0xCFDDFF  // 9  frost
    };

    /**
     * The energy path's own grade ladder (canon A83): bronze climbing
     * to rich gold, hue family deliberately OUTSIDE the cool sky/ice
     * realm ladder so every step reads against it (A83.1).
     */
    private static final int[] ENERGY_GRADES = {
        0x854D3B, // 1  bronze
        0x985C42, // 2
        0xAA6C49, // 3
        0xBC7C50, // 4
        0xCE8D57, // 5
        0xDE9F5D, // 6
        0xEEB264, // 7
        0xFCC56B, // 8
        0xFFDA8E  // 9  rich gold
    };

    /**
     * The spiritual path's own grade ladder (canon A83): pine climbing
     * to spring green, hue family deliberately OUTSIDE the violet /
     * magenta realm ladder so every step reads against it (A83.1).
     */
    private static final int[] SPIRITUAL_GRADES = {
        0x225F4A, // 1  deep pine
        0x2F7155, // 2
        0x3D8360, // 3
        0x4C956B, // 4
        0x5DA875, // 5
        0x6FBB7E, // 6
        0x82CE87, // 7
        0x97E190, // 8
        0xADF598  // 9  spring green
    };

    /**
     * Layer0's grade-1 brightness floor per path (A35's curve, now
     * owned per path by A83): physical keeps the confirmed 75%, energy
     * runs the deepest floor because its ladder is the brightest one
     * (up to L* 87.7), spiritual the shallowest because its realm steps
     * are by far the subtlest (mean CIEDE2000 12.0 vs 25.2/26.2).
     */
    private static final double PHYSICAL_FLOOR = 0.75D;
    private static final double ENERGY_FLOOR = 0.72D;
    private static final double SPIRITUAL_FLOOR = 0.86D;

    /**
     * Layer0's grade-9 hue push per path (A83: the grade adds COLOUR,
     * not only luminance): how far the realm colour is pulled toward
     * the path's grade swatch at the top of the band. Sized per path
     * so the layer0 grade1..9 swing stays under that path's mean
     * adjacent realm step (the A48 balance): 0.30 / 0.26 / 0.14 give
     * 23.2 / 23.2 / 11.3 against 25.2 / 26.2 / 12.0.
     */
    private static final double PHYSICAL_HUE_PUSH = 0.30D;
    private static final double ENERGY_HUE_PUSH = 0.26D;
    private static final double SPIRITUAL_HUE_PUSH = 0.14D;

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
     * The realm colour at its path's grade (canons A34/A35 + A83):
     * colour from path + realm, the path's own grade treatment from
     * the grade.
     *
     * @param path the cultivation path whose palette applies
     * @param realm the stamped 1-based realm stage
     * @param grade the stamped grade (1-9); 0 or below stays neutral
     * @return the packed RGB colour for that realm at that grade
     */
    public static int getRealmColor(Track path, int realm, int grade) {
        return applyGradeTreatment(path, getRealmColor(path, realm), grade);
    }

    /**
     * The path's grade treatment (canons A35, A48, A83): grades 1..9
     * first scale the colour's brightness from the PATH's floor up to
     * full, then push it toward the PATH's grade swatch by a weight
     * that grows with the grade - so a grade moves both luminance and
     * hue, and the three paths do not share one curve (A83: "3
     * separate grade palettes/designs, not one shared intensity
     * curve"). An unstamped or bad grade keeps the colour neutral.
     *
     * <p>The floors and pushes are flagged with the palette tables
     * (A35/A48 flagged the old shared 75-100 curve); each pair is
     * sized so the layer0 grade swing stays under that path's mean
     * adjacent realm step.</p>
     *
     * @param path the cultivation path whose grade treatment applies
     * @param color the packed RGB base colour
     * @param grade the stamped grade; 0 or below = neutral, 9+ = top
     * @return the colour at that path's grade
     */
    public static int applyGradeTreatment(Track path, int color, int grade) {
        if (grade < 1) {
            return color;
        }
        int top = Math.min(grade, GRADE_MAX);
        double step = (top - 1) / (double) (GRADE_MAX - 1);
        double floor = floorOf(path);
        double intensity = floor + (1.0D - floor) * step;
        double push = huePushOf(path) * step;
        int dimmed = scale(color, intensity);
        return mix(dimmed, getGradeColor(path, top), push);
    }

    /**
     * The layer1 colour of one grade (canons A50.1 + A83): the PATH's
     * own grade swatch across the unified band - layer0 keeps the
     * realm palette, layer1 wears the grade. An unstamped or
     * out-of-range grade clamps into the path's ramp, never crashes.
     *
     * <p>FLAG (owner veto): these exact 3x9 colours are this
     * implementation's choice - A83 flags the palette.</p>
     *
     * @param path the cultivation path whose grade ramp applies
     * @param grade the stamped grade (1-9)
     * @return the packed RGB colour for that grade on that path
     */
    public static int getGradeColor(Track path, int grade) {
        int[] ramp = switch (path) {
            case PHYSICAL -> PHYSICAL_GRADES;
            case ENERGY -> ENERGY_GRADES;
            case SPIRITUAL -> SPIRITUAL_GRADES;
        };
        return ramp[Math.min(GRADE_MAX, Math.max(1, grade)) - 1];
    }

    /** The path's layer0 brightness floor (A35's curve, owned per path by A83). */
    private static double floorOf(Track path) {
        return switch (path) {
            case PHYSICAL -> PHYSICAL_FLOOR;
            case ENERGY -> ENERGY_FLOOR;
            case SPIRITUAL -> SPIRITUAL_FLOOR;
        };
    }

    /** The path's layer0 hue push at the top of the grade band (A83). */
    private static double huePushOf(Track path) {
        return switch (path) {
            case PHYSICAL -> PHYSICAL_HUE_PUSH;
            case ENERGY -> ENERGY_HUE_PUSH;
            case SPIRITUAL -> SPIRITUAL_HUE_PUSH;
        };
    }

    /** Scales every channel by a factor in 0..1, rounding to the packed RGB. */
    private static int scale(int color, double factor) {
        int r = (int) Math.round((color >> 16 & 0xFF) * factor);
        int g = (int) Math.round((color >> 8 & 0xFF) * factor);
        int b = (int) Math.round((color & 0xFF) * factor);
        return (r << 16) | (g << 8) | b;
    }

    /** Blends a fraction of {@code to} into {@code from}, channel-wise. */
    private static int mix(int from, int to, double weight) {
        int r = blendChannel(from >> 16 & 0xFF, to >> 16 & 0xFF, weight);
        int g = blendChannel(from >> 8 & 0xFF, to >> 8 & 0xFF, weight);
        int b = blendChannel(from & 0xFF, to & 0xFF, weight);
        return (r << 16) | (g << 8) | b;
    }

    private static int blendChannel(int from, int to, double weight) {
        return (int) Math.round(from + (to - from) * weight);
    }
}
