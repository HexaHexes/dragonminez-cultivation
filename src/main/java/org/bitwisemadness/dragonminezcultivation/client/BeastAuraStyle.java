package org.bitwisemadness.dragonminezcultivation.client;

import org.bitwisemadness.dragonminezcultivation.client.color.RealmTints;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The spirit-beast inner aura's numbers (canon A52): the ring radius
 * mirrors Ki Sense's own aura scale - DMZ's body radius times its
 * battle-power multiplier - so the circle always sits inside the
 * innermost layer DMZ draws, and the colour is the beast's realm on
 * the energy ladder at the energy path's OWN grade treatment (canon
 * A83 - beasts wear the ki ladder, so they wear its grade colours).
 * Pure arithmetic with no Minecraft classes, so the unit suite pins
 * the geometry and the colour directly.
 */
public final class BeastAuraStyle {

    /** Ring outer radius as a share of the normal aura's scale. */
    public static final double RING_SHARE = 0.45D;

    /** Ring thickness as a share of its outer radius. */
    public static final double RING_THICKNESS = 0.22D;

    private BeastAuraStyle() {
    }

    /**
     * The ring's outer radius for one body: DMZ's aura scale
     * ({@code max(width, height) * 0.9 + 0.6} times the battle-power
     * multiplier {@code clamp(1 + 0.5 x log10(ratio), 1, 3)}, the
     * exact {@code KiSenseAuraRenderer} formula) times the ring share,
     * which keeps it inside the {@code 0.66 x} inner layer.
     *
     * @param width the body's width in blocks
     * @param height the body's height in blocks
     * @param ratio the beast's battle power over the viewer's
     * @return the ring's outer radius in blocks
     */
    public static double ringRadius(double width, double height,
                                    double ratio) {
        double base = Math.max(width, height) * 0.9D + 0.6D;
        double power = 1.0D + 0.5D * Math.log10(Math.max(1.0D, ratio));
        double scale = base * Math.min(3.0D, Math.max(1.0D, power));
        return scale * RING_SHARE;
    }

    /**
     * @param realm the stamped 1-based energy-ladder realm stage
     * @return that realm's colour on the ki path ladder (A52 default)
     */
    public static int ringColor(int realm) {
        return RealmTints.getRealmColor(Track.ENERGY, realm);
    }

    /**
     * The ring colour at one grade (canons A52.1 + A83): the realm
     * hue on the energy ladder run through the ENERGY path's own grade
     * treatment - grade 1 lands at that path's brightness floor, grade
     * 9 at full brightness pushed toward the path's bronze-to-gold
     * swatch, so an unstamped grade reads exactly the A52 colour and
     * an older beast visibly brightens AND warms as it grows. Pure
     * arithmetic, so the unit suite pins the treatment beside the
     * geometry.
     *
     * @param realm the stamped 1-based energy-ladder realm stage
     * @param grade the stamped grade (1-9); 0 or below stays neutral
     * @return that realm's colour at that path's grade
     */
    public static int ringColor(int realm, int grade) {
        return RealmTints.applyGradeTreatment(Track.ENERGY, ringColor(realm), grade);
    }
}
