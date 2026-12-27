//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import com.yami.dmzsparking.client.menu.MenuPaint;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.realm.RealmGradeMultiplier;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The realm-factor line the statistics rows append to their advanced
 * section (canon A65: ONE shared builder for every panel - the text
 * comes from {@link RealmGradeMultiplier#realmLine}, byte-for-byte the
 * Bonus section's entry wording).
 *
 * <p>Deliberately OUTSIDE the mixin package: Mixin rejects any class
 * in a config-owned {@code mixin.*} namespace that is not itself a
 * mixin ("cannot be referenced directly", paid for at runtime), so the
 * shared, callable side of the bonus-line machinery lives here and
 * {@code StatsCultivationBonusMixin} calls <b>into</b> it - a mixin
 * may only merge <b>private</b> members into its target.</p>
 *
 * <p>Text goes through {@code MenuPaint#lit} so it carries the DMZ
 * smooth font the way the stock entries do; the decimals follow the
 * synced display precision - three, per the decimal ruling, at the
 * default.</p>
 */
public final class CultivationLine {

    private CultivationLine() {
    }

    /**
     * The row's cultivation line: its realm factor for the row's
     * track, or null when no realm scales the row.
     *
     * @param adds the aspects landing on this row (track lookup)
     * @return the cultivation line, or null when the row is plain
     */
    public static Component line(String[] adds) {
        CultivationData data = holderData();
        if (data == null) {
            return null;
        }
        Track track = trackFor(adds);
        if (track == null) {
            return null;
        }
        double factor = RealmGradeMultiplier.factor(track, data);
        String text = RealmGradeMultiplier.realmLine(track, factor);
        if (text == null) {
            return null;
        }
        return MenuPaint.lit("  " + text).withStyle(ChatFormatting.GREEN);
    }

    /**
     * The viewing client holder's cultivation data, or null without a
     * usable holder (the menus' null-safety shape).
     *
     * @return the capability data, or null
     */
    private static CultivationData holderData() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return null;
        }
        return minecraft.player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
    }

    /**
     * The one track a row's aspects land on (canon A69's mapping), or
     * null when no realm scales the row.
     *
     * @param adds the aspects landing on the row
     * @return the track, or null
     */
    private static Track trackFor(String[] adds) {
        for (String aspect : adds) {
            Track track = RealmGradeMultiplier.trackForAspect(aspect);
            if (track != null) {
                return track;
            }
        }
        return null;
    }
}
//?}
