package org.bitwisemadness.dragonminezcultivation.realm;

import java.util.Arrays;
import java.util.List;

/**
 * The shipped colour palettes as Java tables - the BUILT-IN fallback of
 * canon A112 and the datagen source for
 * {@code data/dragonminez_cultivation/colors/<track>.json} (the
 * {@code RealmPaletteProvider} writes them through {@code runData};
 * CI's drift gate fails when the committed output is stale).
 *
 * <p>Precedence (canon A112, flagged): a datapack palette file that
 * parses overrides these tables; a missing or malformed file falls back
 * to them - the tables are therefore also the test fixture, and the
 * gametest golden pins prove the generated JSON loads back to exactly
 * these hexes.</p>
 *
 * <p>The per-path realm ladders (canons A34, A35, A36 + A70), the
 * per-path grade treatment (canon A83 + A83.1) and the grade-driven
 * layer1 ramp (A50.1): each of the three paths owns twelve DISTINCT
 * realm colours with genuinely DIVERSE hues - realm steps jump across
 * hue families instead of ramping one hue (A70) - and each path owns
 * its OWN nine grade colours, so a stamped grade reads as a colour and
 * not just a brightness step (A83: "more distinct colors ... each path
 * to have their own grade colors").</p>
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
 * <p>A103.2 re-picked the A83 table HARMONY-FIRST (the owner's live
 * view: the contrast side passed, the harmony side failed - "the
 * current ones do not seem to mesh well with the realm colors"):
 * each path's grade family now sits in the same corner of the wheel
 * as its own realm ladder (mean circular hue gap to the twelve realm
 * hues: physical 28.1, energy 68.2, spiritual 23.4 - was 103.7 /
 * 92.5 / 136.7), while the A83.1 contrast floor still holds: every
 * grade reads against every realm colour of its path at CIEDE2000
 * &gt;= 20 (worst cell 20.7, spiritual grade 1 #006AB2 against
 * spiritual realm 1 #58439D), measured in {@code RealmTintsTest}.
 * The three grade families still stay apart - worst cross-path pair
 * 18.0, physical grade 9 against spiritual grade 9 (both pale, both
 * least chromatic) - so a grade never renames a path. FLAGGED for
 * owner veto with the full 3x9 hex table.</p>
 *
 * <p>The grid behind the pick (A83.1's rubric, all four thresholds):
 * grade-to-realm dE00 &gt;= 20, adjacent-step dE00 &gt;= 4.5 (worst
 * 5.0, spiritual 6 to 7), grade 1 to grade 9 travel dE00 &gt;= 40
 * (41.8-88.3), hue travel &gt;= 15 degrees, per-path chroma caps
 * 91.4 / 72.0 / 81.9 (worst 38.2 / 68.2 / 45.3) and cross-path dE00
 * &gt;= 18.</p>
 *
 * <p>A35/A48 flagged the shared 75-100 brightness curve; A83 replaces
 * it with the per-path floor + hue-push below. The floors stay shallow
 * enough that a grade1..9 swing never grows louder than that path's
 * own mean adjacent realm step (the A48 balance, now measured per
 * path: 23.2 vs 25.2 physical, 23.2 vs 26.2 energy, 11.3 vs 12.0
 * spiritual) - FLAGGED with the palette tables.</p>
 */
public final class RealmPaletteTables {

    /** Physical path: earth and jade roaming to incandescent red (A70). */
    static final int[] PHYSICAL_COLORS = {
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
    static final int[] ENERGY_COLORS = {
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
    static final int[] SPIRITUAL_COLORS = {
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
     * The physical path's own grade ladder (canons A83 + A103.2's
     * harmony re-pick): dusky violet climbing through rose to pale
     * frost-pink - a hue family that sits CLOSE to the path's warm
     * earth/fire realm hues (mean circular hue gap 28.1 degrees, was
     * 103.7 on the contrast-first A83 table) while every step still
     * reads against all twelve realms at CIEDE2000 &gt;= 20. The band
     * crosses 0 degrees (310 -&gt; 31), which is why the test's band
     * check accepts a wrapping {@code [low, high]}.
     */
    static final int[] PHYSICAL_GRADES = {
        0x694D89, // 1  dusky violet
        0x865A92, // 2
        0xA2699B, // 3
        0xBC79A3, // 4
        0xD48BAB, // 5
        0xEB9DB4, // 6
        0xFFB2BD, // 7
        0xFFC7C7, // 8
        0xFFDCD3  // 9  frost rose
    };

    /**
     * The energy (ki) path's own grade ladder (canons A83 + A103.2):
     * crimson climbing through gold to chartreuse - the warm side of
     * the wheel, opposite the cool sky/ice realm ladder it has to read
     * against (mean hue gap 68.2, was 92.5), with the widest travel of
     * the three (88.3 dE00) and the highest chroma (68.2 against the
     * path's 72.0 realm budget).
     */
    static final int[] ENERGY_GRADES = {
        0x8B0D46, // 1  crimson
        0xA52941, // 2
        0xBA453B, // 3
        0xC96335, // 4
        0xD28230, // 5
        0xD5A133, // 6
        0xD2C041, // 7
        0xC8E05B, // 8
        0xB7FF81  // 9  chartreuse
    };

    /**
     * The spiritual path's own grade ladder (canons A83 + A103.2):
     * azure blue climbing to pale lavender - the coolest family of the
     * three, hugging the indigo/violet end of its own realm ladder
     * (mean hue gap 23.4, was 136.7) while staying the tightest ramp
     * (41.8 dE00 travel, 5.0 worst step).
     */
    static final int[] SPIRITUAL_GRADES = {
        0x006AB2, // 1  azure blue
        0x2878BF, // 2
        0x4E85CD, // 3
        0x6B94DA, // 4
        0x84A2E8, // 5
        0x9CB1F5, // 6
        0xB4C0FF, // 7
        0xCAD0FF, // 8
        0xE0E0FF  // 9  pale lavender
    };

    /**
     * Layer0's grade-1 brightness floor per path (A35's curve, now
     * owned per path by A83): physical keeps the confirmed 75%, energy
     * runs the deepest floor because its ladder is the brightest one
     * (up to L* 87.7), spiritual the shallowest because its realm steps
     * are by far the subtlest (mean CIEDE2000 12.0 vs 25.2/26.2).
     */
    static final double PHYSICAL_FLOOR = 0.75D;
    static final double ENERGY_FLOOR = 0.72D;
    static final double SPIRITUAL_FLOOR = 0.86D;

    /**
     * Layer0's grade-9 hue push per path (A83: the grade adds COLOUR,
     * not only luminance): how far the realm colour is pulled toward
     * the path's grade swatch at the top of the band. Sized per path
     * so the layer0 grade1..9 swing stays under that path's mean
     * adjacent realm step (the A48 balance): 0.30 / 0.26 / 0.14 give
     * 23.2 / 23.2 / 11.3 against 25.2 / 26.2 / 12.0.
     */
    static final double PHYSICAL_HUE_PUSH = 0.30D;
    static final double ENERGY_HUE_PUSH = 0.26D;
    static final double SPIRITUAL_HUE_PUSH = 0.14D;

    private RealmPaletteTables() {
    }

    /**
     * The built-in palette of one path - what {@code RealmTints} reads
     * when no datapack palette loaded, and what {@code runData} writes
     * into the shipped JSON files.
     *
     * @param track the cultivation path
     * @return that path's built-in palette
     */
    public static RealmPalette palette(Track track) {
        return switch (track) {
            case PHYSICAL -> new RealmPalette(
                    toList(PHYSICAL_COLORS), toList(PHYSICAL_GRADES),
                    PHYSICAL_FLOOR, PHYSICAL_HUE_PUSH);
            case ENERGY -> new RealmPalette(
                    toList(ENERGY_COLORS), toList(ENERGY_GRADES),
                    ENERGY_FLOOR, ENERGY_HUE_PUSH);
            case SPIRITUAL -> new RealmPalette(
                    toList(SPIRITUAL_COLORS), toList(SPIRITUAL_GRADES),
                    SPIRITUAL_FLOOR, SPIRITUAL_HUE_PUSH);
        };
    }

    private static List<Integer> toList(int[] colors) {
        return Arrays.stream(colors).boxed().toList();
    }
}
