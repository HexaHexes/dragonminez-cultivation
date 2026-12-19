//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import org.bitwisemadness.dragonminezcultivation.client.color.RealmTints;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.techniques.TechniqueCultivationCost;

/**
 * Client display text for meridian cost lines (canons A102.3 +
 * A109.1): the line reads {@code Cost: X meridians (Path)} - the
 * path token in parentheses after the unit, COLORED with the path's
 * own identity color from {@link RealmTints}' per-path realm
 * palette (the path's realm-1 signature color - the tables are the
 * one color vocabulary we own, so the token follows them and
 * A103.2's grade re-pick cannot desync it). The {@code Cost:} label
 * appears once per line: {@link #costLine} for surfaces that draw
 * the whole line inline, {@link #figure} for surfaces whose header
 * label already says it. Pathless tracks keep the plain shape.
 *
 * <p>Client array: never loads on a dedicated server, so per
 * docs/mixin-rules.md the surfaces using it verify with one
 * {@code runClient} boot, not the gametest - the gametests grade
 * the pure {@code TechniqueCultivationCost} text instead.</p>
 */
public final class MeridianLineText {

    private MeridianLineText() {
    }

    /**
     * @param track the cost's owning track
     * @return the track's display label, or null for no track
     */
    public static String trackLabel(Track track) {
        return track == null ? null
                : Component.translatable(track.labelKey()).getString();
    }

    /**
     * The whole cost line, colored: {@code Cost: X meridians (Path)}.
     * Null when the config wants the stock TP text back.
     *
     * @param tpCost the stock TP figure
     * @param track  the cost's owning track (null = plain line)
     * @return the colored line, or null for stock display
     */
    public static MutableComponent costLine(int tpCost, Track track) {
        return build(TechniqueCultivationCost.meridianLine(tpCost,
                trackLabel(track)), track);
    }

    /**
     * The cost figure without its {@code Cost:} label, colored:
     * {@code X meridians (Path)} - for surfaces whose label element
     * already says Cost. Null for stock display.
     *
     * @param tpCost the stock TP figure
     * @param track  the cost's owning track (null = plain figure)
     * @return the colored figure, or null for stock display
     */
    public static MutableComponent figure(int tpCost, Track track) {
        return build(TechniqueCultivationCost.meridianFigure(tpCost,
                trackLabel(track)), track);
    }

    /**
     * Colors the path token: splits the pure text at its
     * {@code (Path)} tail, tints the label with the track's
     * realm-1 palette color, and leaves the rest unstyled.
     */
    private static MutableComponent build(String text, Track track) {
        if (text == null) {
            return null;
        }
        String label = trackLabel(track);
        String tail = label == null ? "" : " (" + label + ")";
        if (label != null && text.endsWith(tail)) {
            return Component.literal(text.substring(0,
                    text.length() - tail.length()))
                    .append(Component.literal(label).withStyle(style ->
                            style.withColor(TextColor.fromRgb(
                                    RealmTints.getRealmColor(track, 1)
                                            & 0xFFFFFF))))
                    .append(Component.literal(")"));
        }
        return Component.literal(text);
    }
}
//?}
