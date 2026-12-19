//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import org.bitwisemadness.dragonminezcultivation.client.color.RealmTints;
import org.bitwisemadness.dragonminezcultivation.meditation.MeditationYield;
import org.bitwisemadness.dragonminezcultivation.pills.PillBoosts;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The meditation ki outline's two colour poles (canon A102.5): the
 * outline oscillates between the FOCUS PATH's realm colour and that
 * same path's grade swatch - the tables the stamped items wear, read
 * through {@link RealmTints} so no hex lives here and A103's grade
 * re-pick reaches the outline without a touch. A32's stage-colour
 * pole (DMZ's six-bucket palette) and its hand-written energy ladder
 * are gone: the path comes from the sit's own focus, the realm from
 * the sitter's tier on it, the grade from the grade being filled.
 *
 * <p>Pure Java - no Minecraft types - so the headless suite grades
 * the path resolution, both poles and the breath directly; only the
 * mixin's wiring into the shader uniforms is client-provable.</p>
 */
public final class MeditationAuraStyle {

    private MeditationAuraStyle() {
    }

    /**
     * The focus path (canon A102.5): the track the sit pays into,
     * resolved exactly the way the pill-boost seam resolves it
     * ({@code PillBoosts.pathOfFocus} - realm/general carry their own
     * track, an aspect its owning track, research/form/infusion the
     * spirit path). A stale id that resolves to no track (a removed
     * group) falls back to ENERGY: the outline is the ki outline, so
     * it wears the middle dantian's family (A34).
     *
     * @param focusId the sit's stored focus id
     * @return the focus path, never null
     */
    public static Track focusPath(String focusId) {
        Track path = PillBoosts.pathOfFocus(
                MeditationYield.parseFocus(focusId));
        return path == null ? Track.ENERGY : path;
    }

    /**
     * Pole one: the focus path's realm colour at the sitter's tier.
     * {@code CultivationData#tier} is the zero-based tier index and
     * {@link RealmTints#getRealmColor} stamps the 1-based realm
     * stage, so the two meet at {@code tier + 1}.
     *
     * @param path the focus path
     * @param tier the sitter's zero-based tier on that path
     * @return the path's realm colour for that tier
     */
    public static int realmPole(Track path, int tier) {
        return RealmTints.getRealmColor(path, tier + 1);
    }

    /**
     * Pole two: the focus path's grade swatch at the grade being
     * filled. {@code CultivationData#gradeIndex} is zero-based and
     * {@link RealmTints#getGradeColor} stamps the 1-9 grade, so the
     * two meet at {@code gradeIndex + 1} - the same figure the
     * character screen and the tribulation read.
     *
     * @param path the focus path
     * @param gradeIndex the zero-based grade being filled
     * @return the path's grade colour for that grade
     */
    public static int gradePole(Track path, int gradeIndex) {
        return RealmTints.getGradeColor(path, gradeIndex + 1);
    }

    /**
     * One breath between the two poles: {@code 0} reads the realm
     * colour, {@code 1} the grade colour, values between blend
     * channel-wise (A32's cosine driver feeds this; only these two
     * colours can ever appear).
     *
     * @param realmPole the realm colour
     * @param gradePole the grade colour
     * @param breath 0..1 (clamped)
     * @return the blended colour
     */
    public static int oscillate(int realmPole, int gradePole, float breath) {
        float t = Math.max(0.0F, Math.min(1.0F, breath));
        int r = (int) ((realmPole >> 16 & 0xFF)
                + t * ((gradePole >> 16 & 0xFF) - (realmPole >> 16 & 0xFF)));
        int g = (int) ((realmPole >> 8 & 0xFF)
                + t * ((gradePole >> 8 & 0xFF) - (realmPole >> 8 & 0xFF)));
        int b = (int) ((realmPole & 0xFF)
                + t * ((gradePole & 0xFF) - (realmPole & 0xFF)));
        return (r << 16) | (g << 8) | b;
    }
}
//?}