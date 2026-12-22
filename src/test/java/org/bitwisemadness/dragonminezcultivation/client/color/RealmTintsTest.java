package org.bitwisemadness.dragonminezcultivation.client.color;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.Set;
import org.bitwisemadness.dragonminezcultivation.realm.RealmPaletteTables;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.junit.jupiter.api.Test;

/**
 * The per-path realm palettes, the per-path grade treatment and the
 * per-path layer1 grade ladders (canons A34-A36, A48, A50.1, A70,
 * A83 + A83.1): twelve distinct realm colours per path, the three
 * paths never share a colour at the same realm, each path roams across
 * hue families (A70's diversity pin), every path owns NINE grade
 * colours of its own - no shared intensity curve (A83) - and every one
 * of those grade colours reads against all twelve realm colours of
 * its own path at a CIEDE2000 distance of at least 20 (A83.1).
 *
 * <p>The thresholds below are stated, not tuned to a lucky palette;
 * each carries the value this implementation measures beside it.</p>
 */
class RealmTintsTest {

    private static final Track[] PATHS = {
        Track.PHYSICAL, Track.ENERGY, Track.SPIRITUAL
    };

    /**
     * A83.1's read threshold: a grade swatch must sit at least 20
     * CIEDE2000 away from EVERY realm colour of its own path. The
     * published guides put "different at a glance" at 2-10, so 20 is a
     * conservative bar; the worst cell this palette measures is 20.7
     * (spiritual grade 1 #006AB2 against spiritual realm 1 #58439D).
     */
    private static final double MIN_GRADE_TO_REALM = 20.0D;

    /**
     * Adjacent grades must read apart: dE00 4.5 per step. The retired
     * A50.1 silver-to-gold ramp measured 2.7 at its worst step, and
     * this palette measures 5.0 (spiritual grade 6 to 7).
     */
    private static final double MIN_ADJACENT_GRADE_STEP = 4.5D;

    /** One path's grade 1 to grade 9 travel: at least 40 dE00 (measured 41.8-88.3; retired ramp 37.8). */
    private static final double MIN_GRADE_TRAVEL = 40.0D;

    /**
     * A grade ladder must move HUE, not only brightness (A83: "more
     * than luminance"): at least 15 degrees of CIE hue across the nine
     * steps - the retired ramp was achromatic, and the A35 layer0
     * curve was hue-neutral by construction. Measured on the CIRCULAR
     * arc the ladder occupies (360 minus the largest gap between
     * neighbouring sorted hues), so a band that crosses 0 degrees -
     * physical's 310 -&gt; 31 - is measured honestly instead of
     * reading a vacuous 350-degree linear spread. Current spans:
     * physical 89.5 (310.1 -&gt; 39.7), energy 127.4, spiritual 19.9.
     */
    private static final double MIN_GRADE_HUE_SPAN = 15.0D;

    /**
     * The three paths' grade families must stay apart (A70 path
     * identity): no cross-path pair closer than 18 dE00 (measured
     * worst pair 18.0 - physical grade 9 against spiritual grade 9,
     * the two palest, least chromatic steps).
     */
    private static final double MIN_CROSS_PATH_GRADE = 18.0D;

    /**
     * A83.1's harmony half: a grade swatch may never be more
     * saturated than the most saturated realm colour of its own path,
     * so it cannot out-shout the family it belongs to.
     */
    private static final double[] MAX_PATH_CHROMA = {
        91.4D, 72.0D, 81.9D
    };

    /**
     * A83.1's harmony half: each path's grade hues stay inside one
     * declared band - A103.2 moved the bands INTO the family's own
     * corner of the wheel (harmony-first) instead of outside the realm
     * cloud; the A83.1 contrast floor (dE00 &gt;= 20 above) is what
     * keeps the grades readable. Measured: physical 310.1-39.7 (the
     * band CROSSES 0 degrees, so {@code low > high} means "wrap" and
     * the check accepts {@code hue >= low || hue <= high}), energy
     * 1.8-129.2, spiritual 271.6-291.5. The declared bands carry a
     * few degrees of slack around those measurements.
     */
    private static final double[][] GRADE_HUE_BAND = {
        {310.0D, 40.0D},  // physical: dusky violet -> frost rose (wraps)
        {0.0D, 135.0D},   // energy: crimson -> chartreuse
        {265.0D, 298.0D}  // spiritual: azure -> pale lavender
    };

    @Test
    void everyPathHasTwelveDistinctRealmColors() {
        for (Track path : PATHS) {
            Set<Integer> seen = new HashSet<>();
            for (int realm = 1; realm <= RealmTints.REALM_MAX; realm++) {
                seen.add(RealmTints.getRealmColor(path, realm));
            }
            assertEquals(RealmTints.REALM_MAX, seen.size(),
                    path + " must show twelve distinct realm colours");
        }
    }

    @Test
    void theThreePathsNeverShareAColorAtTheSameRealm() {
        for (int realm = 1; realm <= RealmTints.REALM_MAX; realm++) {
            int physical = RealmTints.getRealmColor(Track.PHYSICAL, realm);
            int energy = RealmTints.getRealmColor(Track.ENERGY, realm);
            int spiritual = RealmTints.getRealmColor(Track.SPIRITUAL, realm);
            assertNotEquals(physical, energy, "realm " + realm + " physical vs energy");
            assertNotEquals(energy, spiritual, "realm " + realm + " energy vs spiritual");
            assertNotEquals(physical, spiritual, "realm " + realm + " physical vs spiritual");
        }
    }

    /**
     * A70's diversity pin: every path must roam across hue families,
     * not ramp one hue. The honest thresholds - stated, not tuned to
     * a lucky palette - are at least THREE of the eight 45-degree hue
     * families per path, a circular hue span of at least 90 degrees,
     * and at least one ladder step crossing 45 degrees. The current
     * palettes measure 4/166/126 (physical), 4/118/80 (energy) and
     * 3/94/53 (spiritual).
     */
    @Test
    void eachPathRoamsAcrossHueFamilies() {
        for (Track path : PATHS) {
            int[] hues = new int[RealmTints.REALM_MAX];
            for (int realm = 1; realm <= RealmTints.REALM_MAX; realm++) {
                hues[realm - 1] = hueOf(RealmTints.getRealmColor(path, realm));
            }
            Set<Integer> families = new HashSet<>();
            for (int hue : hues) {
                families.add(Math.floorMod(hue, 360) / 45);
            }
            assertTrue(families.size() >= 3,
                    path + " must span at least 3 hue families (45-degree"
                            + " buckets), got " + families.size());
            int[] sorted = hues.clone();
            java.util.Arrays.sort(sorted);
            int largestGap = 0;
            for (int i = 0; i < sorted.length; i++) {
                int gap = (sorted[(i + 1) % sorted.length] - sorted[i] + 360) % 360;
                largestGap = Math.max(largestGap, gap);
            }
            int span = 360 - largestGap;
            assertTrue(span >= 90,
                    path + " must span at least 90 degrees of hue, got " + span);
            int largestStep = 0;
            for (int i = 1; i < hues.length; i++) {
                int step = Math.abs(hues[i] - hues[i - 1]);
                largestStep = Math.max(largestStep, Math.min(step, 360 - step));
            }
            assertTrue(largestStep >= 45,
                    path + " must have a ladder step crossing 45 degrees,"
                            + " got " + largestStep);
        }
    }

    /** The packed RGB's hue in degrees (0-359), pure arithmetic. */
    private static int hueOf(int color) {
        int r = color >> 16 & 0xFF;
        int g = color >> 8 & 0xFF;
        int b = color & 0xFF;
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        int delta = max - min;
        if (delta == 0) {
            return 0;
        }
        double hue;
        if (max == r) {
            hue = ((g - b) / (double) delta) % 6.0D;
        } else if (max == g) {
            hue = (b - r) / (double) delta + 2.0D;
        } else {
            hue = (r - g) / (double) delta + 4.0D;
        }
        hue *= 60.0D;
        if (hue < 0.0D) {
            hue += 360.0D;
        }
        return (int) Math.round(hue);
    }

    @Test
    void realmEdgesClampIntoTheLadder() {
        for (Track path : PATHS) {
            int first = RealmTints.getRealmColor(path, 1);
            int last = RealmTints.getRealmColor(path, RealmTints.REALM_MAX);
            assertEquals(first, RealmTints.getRealmColor(path, 0),
                    "unstamped realm 0 reads the first colour");
            assertEquals(first, RealmTints.getRealmColor(path, -3),
                    "a bad realm stamp clamps low, never crashes");
            assertEquals(last, RealmTints.getRealmColor(path, 99),
                    "overflow clamps to the twelfth colour");
        }
    }

    /**
     * A35's neutral contract survives A83: an unstamped or bad grade
     * still leaves the realm colour alone, and overflow clamps to the
     * top of the path's own treatment instead of crashing.
     */
    @Test
    void gradeTreatmentIsNeutralWhenUnstampedAndClampsAtTheTop() {
        for (Track path : PATHS) {
            int base = RealmTints.getRealmColor(path, 6);
            assertEquals(base, RealmTints.getRealmColor(path, 6, 0),
                    path + ": an unstamped grade stays neutral");
            assertEquals(base, RealmTints.getRealmColor(path, 6, -4),
                    path + ": a bad grade stamp clamps to neutral, never crashes");
            assertEquals(RealmTints.getRealmColor(path, 6, RealmTints.GRADE_MAX),
                    RealmTints.getRealmColor(path, 6, 99),
                    path + ": overflow clamps to the top grade treatment");
            assertEquals(base, RealmTints.applyGradeTreatment(path, base, -1),
                    path + ": the treatment itself is neutral below grade 1");
        }
    }

    /**
     * A83's core ruling - "3 separate grade palettes/designs, not one
     * shared intensity curve". Feed the SAME base colour through all
     * three paths: a shared curve would return one colour, the
     * per-path treatment returns three, at every grade from 1 to 9.
     * Each path's own layer0 ladder is also nine distinct colours for
     * every realm, and brightness still climbs with the grade (A52.1's
     * "an older beast visibly brightens").
     */
    @Test
    void gradeTreatmentIsOwnedPerPathNotOneSharedCurve() {
        int base = 0x646464;
        for (int grade = 1; grade <= RealmTints.GRADE_MAX; grade++) {
            int physical = RealmTints.applyGradeTreatment(Track.PHYSICAL, base, grade);
            int energy = RealmTints.applyGradeTreatment(Track.ENERGY, base, grade);
            int spiritual = RealmTints.applyGradeTreatment(Track.SPIRITUAL, base, grade);
            assertNotEquals(physical, energy, "grade " + grade + " physical vs energy");
            assertNotEquals(energy, spiritual, "grade " + grade + " energy vs spiritual");
            assertNotEquals(physical, spiritual, "grade " + grade + " physical vs spiritual");
        }

        for (Track path : PATHS) {
            for (int realm = 1; realm <= RealmTints.REALM_MAX; realm++) {
                Set<Integer> ladder = new HashSet<>();
                int previousSum = -1;
                for (int grade = 1; grade <= RealmTints.GRADE_MAX; grade++) {
                    int colored = RealmTints.getRealmColor(path, realm, grade);
                    assertTrue(ladder.add(colored),
                            path + " realm " + realm + " grade " + grade
                                    + " must differ from the steps beside it");
                    int sum = colored >> 16 & 0xFF;
                    sum += colored >> 8 & 0xFF;
                    sum += colored & 0xFF;
                    assertTrue(sum >= previousSum,
                            path + " realm " + realm + " grade " + grade
                                    + " must not dim the colour below the step below");
                    previousSum = sum;
                }
            }
        }
    }

    /**
     * The exact layer0 treatment numbers, pinned so a tuning change
     * cannot slip through: the same neutral base 0x646464 through the
     * three floors (grade 1) and the three hue pushes (grade 9).
     */
    @Test
    void gradeTreatmentFloorsAndPushesArePinnedPerPath() {
        int base = 0x646464;
        assertEquals(0x4B4B4B, RealmTints.applyGradeTreatment(Track.PHYSICAL, base, 1),
                "physical keeps A35's confirmed 75% floor");
        assertEquals(0x484848, RealmTints.applyGradeTreatment(Track.ENERGY, base, 1),
                "energy runs the deepest floor (its ladder is the brightest)");
        assertEquals(0x565656, RealmTints.applyGradeTreatment(Track.SPIRITUAL, base, 1),
                "spiritual runs the shallowest floor (its realm steps are the subtlest)");

        assertEquals(0x938885, RealmTints.applyGradeTreatment(Track.PHYSICAL, base, 9),
                "physical grade 9 pushes the hue toward its frost-rose swatch");
        assertEquals(0x7A8C6C, RealmTints.applyGradeTreatment(Track.ENERGY, base, 9),
                "energy grade 9 pushes the hue toward its chartreuse swatch");
        assertEquals(0x75757A, RealmTints.applyGradeTreatment(Track.SPIRITUAL, base, 9),
                "spiritual grade 9 pushes the hue toward its pale-lavender swatch");

        // The A57 anchor values stay byte-identical to what shipped:
        // the bare realm-1 entries (see Effects.EFFECT_REALM_ANCHOR).
        assertEquals(0xB69472, RealmTints.getRealmColor(Track.PHYSICAL, 1));
        assertEquals(0x4076B5, RealmTints.getRealmColor(Track.ENERGY, 1));
        assertEquals(0x58439D, RealmTints.getRealmColor(Track.SPIRITUAL, 1));
    }

    /**
     * A83: twenty-seven distinct grade colours - nine per path, and no
     * colour shared between two paths' ladders - with the clamp
     * semantics the ramp always had (0/-4 read the floor, 99 the
     * ceiling).
     */
    @Test
    void everyPathOwnsNineDistinctGradeColorsAndNoTwoPathsShareOne() {
        Set<Integer> all = new HashSet<>();
        for (Track path : PATHS) {
            Set<Integer> seen = new HashSet<>();
            for (int grade = 1; grade <= RealmTints.GRADE_MAX; grade++) {
                int color = RealmTints.getGradeColor(path, grade);
                assertTrue(seen.add(color),
                        path + " grade " + grade + " must be a distinct colour");
                assertTrue(all.add(color),
                        "grade colour " + Integer.toHexString(color) + " on " + path
                                + " must not be reused by another path or grade");
            }
            assertEquals(RealmTints.GRADE_MAX, seen.size(),
                    path + " must own nine grade colours");
            assertEquals(RealmTints.getGradeColor(path, 1), RealmTints.getGradeColor(path, 0),
                    path + ": an unstamped grade clamps to the ramp floor");
            assertEquals(RealmTints.getGradeColor(path, 1), RealmTints.getGradeColor(path, -4),
                    path + ": a bad grade stamp clamps low, never crashes");
            assertEquals(RealmTints.getGradeColor(path, RealmTints.GRADE_MAX),
                    RealmTints.getGradeColor(path, 99),
                    path + ": overflow clamps to the ramp ceiling");
        }
        assertEquals(3 * RealmTints.GRADE_MAX, all.size(),
                "twenty-seven distinct grade colours across the three paths");
    }

    /**
     * A83's "more distinct colors instead of the current ones": each
     * ladder must separate on HUE as well as brightness (the retired
     * A50.1 ramp was achromatic and the A35 layer0 curve was pure
     * luminance), step far enough apart to read at a glance, and
     * travel further from grade 1 to grade 9 than the 37.8 dE00 the
     * retired ramp managed.
     */
    @Test
    void gradeLaddersMoveHueAndNotOnlyBrightness() {
        for (Track path : PATHS) {
            double[] hues = new double[RealmTints.GRADE_MAX];
            double travel = 0.0D;
            double worstStep = Double.MAX_VALUE;
            for (int grade = 1; grade <= RealmTints.GRADE_MAX; grade++) {
                hues[grade - 1] =
                        ColourDistance.hueDegrees(RealmTints.getGradeColor(path, grade));
                if (grade > 1) {
                    worstStep = Math.min(worstStep, ColourDistance.deltaE2000(
                            RealmTints.getGradeColor(path, grade - 1),
                            RealmTints.getGradeColor(path, grade)));
                }
            }
            travel = ColourDistance.deltaE2000(RealmTints.getGradeColor(path, 1),
                    RealmTints.getGradeColor(path, RealmTints.GRADE_MAX));
            // Circular arc, not linear max-min: a ladder that crosses
            // 0 degrees (physical) would otherwise report a vacuous
            // 350-degree "span" from two ends of the same arc.
            java.util.Arrays.sort(hues);
            double largestGap = 0.0D;
            for (int index = 0; index < hues.length; index++) {
                double gap = (hues[(index + 1) % hues.length] - hues[index] + 360.0D)
                        % 360.0D;
                largestGap = Math.max(largestGap, gap);
            }
            double span = 360.0D - largestGap;
            assertTrue(span >= MIN_GRADE_HUE_SPAN,
                    path + " grade ladder must span at least "
                            + MIN_GRADE_HUE_SPAN + " degrees of hue, got "
                            + span);
            assertTrue(worstStep >= MIN_ADJACENT_GRADE_STEP,
                    path + " adjacent grades must read at least "
                            + MIN_ADJACENT_GRADE_STEP + " dE00 apart, worst "
                            + worstStep);
            assertTrue(travel >= MIN_GRADE_TRAVEL,
                    path + " grade 1 to grade 9 must travel at least "
                            + MIN_GRADE_TRAVEL + " dE00, got " + travel);
        }
    }

    /**
     * A83.1's contrast half: show EVERY grade swatch of a path against
     * ALL TWELVE realm colours of that path and require a CIEDE2000
     * distance of at least {@link #MIN_GRADE_TO_REALM} - 324 measured
     * pairs. The worst cell in this palette is spiritual grade 1
     * (#006AB2) against spiritual realm 1 (#58439D) at 20.7.
     */
    @Test
    void everyGradeColorReadsAgainstEveryRealmColorOfItsPath() {
        double worst = Double.MAX_VALUE;
        String worstCell = "none";
        for (Track path : PATHS) {
            for (int grade = 1; grade <= RealmTints.GRADE_MAX; grade++) {
                int gradeColor = RealmTints.getGradeColor(path, grade);
                for (int realm = 1; realm <= RealmTints.REALM_MAX; realm++) {
                    double distance = ColourDistance.deltaE2000(
                            gradeColor, RealmTints.getRealmColor(path, realm));
                    if (distance < worst) {
                        worst = distance;
                        worstCell = path + " grade " + grade + " (#"
                                + Integer.toHexString(gradeColor).toUpperCase()
                                + ") vs realm " + realm + " (#"
                                + Integer.toHexString(
                                        RealmTints.getRealmColor(path, realm)).toUpperCase()
                                + ")";
                    }
                }
            }
        }
        assertTrue(worst >= MIN_GRADE_TO_REALM,
                "A83.1: every grade must read against every realm colour of its"
                        + " path; worst cell " + worstCell + " at dE00 "
                        + worst + " (threshold " + MIN_GRADE_TO_REALM + ")");
    }

    /**
     * A83.1's harmony half: a grade swatch stays inside its family's
     * saturation budget (never more chromatic than the path's own
     * most chromatic realm) and inside the path's declared grade hue
     * band, so the palette reads as one design instead of neon
     * stickers.
     */
    @Test
    void gradeColorsHarmoniseWithTheirOwnPathFamily() {
        for (int index = 0; index < PATHS.length; index++) {
            Track path = PATHS[index];
            for (int grade = 1; grade <= RealmTints.GRADE_MAX; grade++) {
                int color = RealmTints.getGradeColor(path, grade);
                double chroma = ColourDistance.chroma(color);
                assertTrue(chroma <= MAX_PATH_CHROMA[index],
                        path + " grade " + grade + " chroma " + chroma
                                + " must stay under the path's realm chroma budget "
                                + MAX_PATH_CHROMA[index]);
                double hue = ColourDistance.hueDegrees(color);
                double low = GRADE_HUE_BAND[index][0];
                double high = GRADE_HUE_BAND[index][1];
                boolean inBand = low > high
                        // wrapping band (physical crosses 0 degrees)
                        ? (hue >= low || hue <= high)
                        : (hue >= low && hue <= high);
                assertTrue(inBand,
                        path + " grade " + grade + " hue " + hue
                                + " must stay inside the path's grade band ["
                                + low + ", " + high + "]");
            }
        }
    }

    /**
     * A70 path identity through A83/A103.2's grade colours: the three
     * grade families are three different hue families (rose / chartreuse /
     * lavender) and no cross-path pair is closer than
     * {@link #MIN_CROSS_PATH_GRADE} dE00 (worst 18.0 - physical grade 9
     * against spiritual grade 9), so a grade never renames a path. The
     * realm ladder itself - layer0's base, the path's primary signal -
     * is untouched by A83.
     */
    @Test
    void gradeColorsKeepTheThreePathsApart() {
        double worst = Double.MAX_VALUE;
        String pair = "none";
        for (int i = 0; i < PATHS.length; i++) {
            for (int j = i + 1; j < PATHS.length; j++) {
                for (int grade = 1; grade <= RealmTints.GRADE_MAX; grade++) {
                    double distance = ColourDistance.deltaE2000(
                            RealmTints.getGradeColor(PATHS[i], grade),
                            RealmTints.getGradeColor(PATHS[j], grade));
                    if (distance < worst) {
                        worst = distance;
                        pair = PATHS[i] + " vs " + PATHS[j] + " grade " + grade;
                    }
                }
            }
        }
        assertTrue(worst >= MIN_CROSS_PATH_GRADE,
                "A83/A70: grade families must keep the paths apart; worst pair "
                        + pair + " at dE00 " + worst);
    }

    /**
     * Per-path independence, literally: reach into one path's grade
     * palette, change a single swatch, and prove the other two paths'
     * grade colours AND grade treatments do not move. The arrays are
     * read only through the path argument, so no path's data can leak
     * into another's; the mutation makes that observable. (Canon
     * A112: the tables live in {@link RealmPaletteTables} now - the
     * built-in fallback the façade reads.)
     */
    @Test
    void changingOnePathsGradePaletteChangesNoOtherPath() throws Exception {
        Field field = RealmPaletteTables.class.getDeclaredField("PHYSICAL_GRADES");
        field.setAccessible(true);
        int[] physical = (int[]) field.get(null);
        int saved = physical[0];

        int energyGrade = RealmTints.getGradeColor(Track.ENERGY, 1);
        int spiritualGrade = RealmTints.getGradeColor(Track.SPIRITUAL, 1);
        int energyLayer0 = RealmTints.getRealmColor(Track.ENERGY, 6, 5);
        int spiritualLayer0 = RealmTints.getRealmColor(Track.SPIRITUAL, 6, 5);
        try {
            physical[0] = 0x010203;
            assertNotEquals(saved, RealmTints.getGradeColor(Track.PHYSICAL, 1),
                    "physical must read its own palette");
            assertNotEquals(RealmTints.getRealmColor(Track.PHYSICAL, 6, 1),
                    RealmTints.getRealmColor(Track.PHYSICAL, 6, 0),
                    "physical layer0 must react to its own palette");
            assertEquals(energyGrade, RealmTints.getGradeColor(Track.ENERGY, 1),
                    "energy's grade colours must not move with physical's");
            assertEquals(spiritualGrade, RealmTints.getGradeColor(Track.SPIRITUAL, 1),
                    "spiritual's grade colours must not move with physical's");
            assertEquals(energyLayer0, RealmTints.getRealmColor(Track.ENERGY, 6, 5),
                    "energy's grade treatment must not read physical's palette");
            assertEquals(spiritualLayer0, RealmTints.getRealmColor(Track.SPIRITUAL, 6, 5),
                    "spiritual's grade treatment must not read physical's palette");
        } finally {
            physical[0] = saved;
        }
        assertEquals(saved, RealmTints.getGradeColor(Track.PHYSICAL, 1),
                "the physical palette must be restored for the next test");
    }
}
