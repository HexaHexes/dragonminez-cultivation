//? if forge {
package org.bitwisemadness.dragonminezcultivation.client.color;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritStamps;

/**
 * Tint functions for the beast core (canons A14, A34-A37, layer split
 * by A50.1, per-path grade colours by A83, grade pin by A97.2): layer0
 * carries the KI (energy) path's realm colour at the GRADE-9 treatment
 * from {@link RealmTints} (the confirmed A36 path) and layer1 the
 * energy path's grade-9 swatch, so one item model serves all five art
 * pairs. A97 removed the core's grade dimension: the visual grade
 * layer stays but is PINNED to grade 9's appearance - only the realm
 * varies. The old layer1 bloodline x purity gleam is retired: the
 * class stays in the name (A25) and the NBT, not in the tint.
 *
 * <p>NBT schema: {@code realm_stage} (int realm stage), and the
 * {@code bloodline_class} stamp read through {@link #bloodlineFromNbt}
 * (names and the model predicate). No {@code grade} key ever rides the
 * stack (A97: absent, never 0) - the tint never reads one.
 * </p>
 */
public final class BeastCoreTintHelper {

    /**
     * The grade the visual layer is pinned at (canon A97.2): grade 9's
     * treatment, mirroring {@link RealmTints#GRADE_MAX} - the top of
     * the unified band the grade-less families render at.
     */
    private static final int GRADE_PIN = RealmTints.GRADE_MAX;

    /** The five bloodline classes in canon order (SpiritRoll order). */
    public enum Bloodline {
        MORTAL, SPIRIT, DEMON, HOLY, DIVINE
    }

    private BeastCoreTintHelper() {}

    /**
     * Colors one layer of the two-layer beast core model (A50.1 + A83,
     * pinned at grade 9 by A97.2).
     *
     * @param stack the core stack
     * @param tintIndex 0 for layer0 (ki-path realm colour at the grade-9 treatment), 1 for layer1 (the energy path's grade-9 swatch)
     * @return the tint color for that layer
     */
    public static int getTint(ItemStack stack, int tintIndex) {
        CompoundTag tag = stack.getTag();
        if (tintIndex == 0) {
            int realm = readRealm(tag);
            return RealmTints.getRealmColor(Track.ENERGY, realm, GRADE_PIN);
        }
        if (tintIndex == 1) {
            return RealmTints.getGradeColor(Track.ENERGY, GRADE_PIN);
        }
        return 0xFFFFFF;
    }

    /**
     * Reads the {@code bloodline_class} stamp off a stack. Missing or
     * unknown values fall back to {@link Bloodline#MORTAL}, silently.
     *
     * @param stack the core stack
     * @return the stamped bloodline class, defaulting to mortal
     */
    public static Bloodline bloodlineFromNbt(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        String name = tag != null ? tag.getString(SpiritStamps.BLOODLINE_CLASS) : "";
        return switch (name) {
            case "spirit" -> Bloodline.SPIRIT;
            case "demon" -> Bloodline.DEMON;
            case "holy" -> Bloodline.HOLY;
            case "divine" -> Bloodline.DIVINE;
            default -> Bloodline.MORTAL;
        };
    }

    private static int readRealm(CompoundTag tag) {
        if (tag == null) {
            return 0;
        }
        return tag.contains(SpiritStamps.REALM_STAGE)
            ? tag.getInt(SpiritStamps.REALM_STAGE)
            : 0;
    }
}
//?}