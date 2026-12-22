package org.bitwisemadness.dragonminezcultivation.client.color;

import org.bitwisemadness.dragonminezcultivation.realm.RealmPalette;
import org.bitwisemadness.dragonminezcultivation.realm.RealmPaletteHolder;
import org.bitwisemadness.dragonminezcultivation.realm.RealmPaletteTables;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The per-path realm colour ladders (canons A34, A35, A36 + A70), the
 * per-path grade treatment (canon A83 + A83.1) and the grade-driven
 * layer1 ramp (A50.1) - now DATAPACKABLE (canon A112): the hex tables
 * live in {@link RealmPaletteTables} (the shipped built-ins, datagen'd
 * into {@code data/dragonminez_cultivation/colors/<track>.json}), and
 * every lookup here resolves the loaded datapack palette first, with
 * the built-ins as the fallback when the pack omits the file or ships
 * a malformed one (logged by {@code RealmPaletteManager} - the
 * explicit precedence canon A112 demands: datapack overrides built-in,
 * missing/malformed falls back). This class stays a thin façade: the
 * three public signatures never moved, so every consumer keeps
 * working unchanged.
 *
 * <p>Pure arithmetic with no Minecraft classes beyond the loader-neutral
 * {@link Track} enum (the loaded palettes arrive through the equally
 * loader-neutral {@link RealmPaletteHolder}), so the unit suite pins
 * all 36 realm colours, all 27 grade colours and the per-path
 * treatment directly against the built-ins, and the gametest suite
 * pins the loaded-data path (defaults golden, override wins, malformed
 * falls back).</p>
 */
public final class RealmTints {

    /** The unified grade band (canon A23); mirrors TabMatrix.GRADE_MAX. */
    public static final int GRADE_MAX = RealmPalette.GRADE_MAX;

    /** The realm ladder length (canon A20: 12 realms per path). */
    public static final int REALM_MAX = RealmPalette.REALM_MAX;

    private RealmTints() {
    }

    /**
     * The palette one path currently renders with: the datapack
     * override when one loaded (canon A112 precedence), else the
     * shipped built-in table.
     *
     * @param path the cultivation path
     * @return the active palette for that path
     */
    private static RealmPalette paletteOf(Track path) {
        return RealmPaletteHolder.override(path)
                .orElseGet(() -> RealmPaletteTables.palette(path));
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
        return paletteOf(path).realmColor(realm);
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
     * adjacent realm step. Both knobs ride the palette file since
     * A112, so a pack overriding a path's grade treatment moves the
     * treatment with it.</p>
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
        RealmPalette palette = paletteOf(path);
        int top = Math.min(grade, GRADE_MAX);
        double step = (top - 1) / (double) (GRADE_MAX - 1);
        double floor = palette.floor();
        double intensity = floor + (1.0D - floor) * step;
        double push = palette.huePush() * step;
        int dimmed = scale(color, intensity);
        return mix(dimmed, palette.gradeColor(top), push);
    }

    /**
     * The layer1 colour of one grade (canons A50.1 + A83): the PATH's
     * own grade swatch across the unified band - layer0 keeps the
     * realm palette, layer1 wears the grade. An unstamped or
     * out-of-range grade clamps into the path's ramp, never crashes.
     *
     * <p>FLAG (owner veto): the exact 3x9 built-in colours are this
     * implementation's choice - A83 flags the palette, and A103.2's
     * harmony re-pick (harmony-first grid under the A83.1 rubric) is
     * what ships here: the re-picked hexes ARE the built-in table and
     * the generated {@code data/dragonminez_cultivation/colors/}
     * defaults, landed together with A112 in one PR.</p>
     *
     * @param path the cultivation path whose grade ramp applies
     * @param grade the stamped grade (1-9)
     * @return the packed RGB colour for that grade on that path
     */
    public static int getGradeColor(Track path, int grade) {
        return paletteOf(path).gradeColor(grade);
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
