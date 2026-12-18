//? if forge {
package org.bitwisemadness.dragonminezcultivation.client.color;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritStamps;

/**
 * Tint functions for the beast core (canons A14, A34-A37, layer split
 * by A50.1, per-path grade colours by A83): layer0 carries the KI
 * (energy) path's realm colour at that path's own grade from
 * {@link RealmTints} (the confirmed A36 path) and layer1 the energy
 * path's grade swatch, so one item model serves all five art pairs.
 * The old layer1 bloodline x purity gleam is retired: the class stays
 * in the name (A25) and the NBT, not in the tint.
 *
 * <p>NBT schema: {@code realm_stage} (int realm stage), {@code grade}
 * (int 1-9 - the layer0 intensity input and the layer1 colour index),
 * {@code purity} (float 0-1, default 0.5), and the
 * {@code bloodline_class} stamp read through {@link #bloodlineFromNbt}
 * (names and the model predicate).
 * </p>
 */
public final class BeastCoreTintHelper {

    /** The five bloodline classes in canon order (SpiritRoll order). */
    public enum Bloodline {
        MORTAL, SPIRIT, DEMON, HOLY, DIVINE
    }

    private BeastCoreTintHelper() {}

    /**
     * Colors one layer of the two-layer beast core model (A50.1 + A83).
     *
     * @param stack the core stack
     * @param tintIndex 0 for layer0 (ki-path realm colour at the energy path's grade), 1 for layer1 (the energy path's grade swatch)
     * @return the tint color for that layer
     */
    public static int getTint(ItemStack stack, int tintIndex) {
        CompoundTag tag = stack.getTag();
        if (tintIndex == 0) {
            int realm = readRealm(tag);
            int grade = tag != null ? tag.getInt(SpiritStamps.GRADE) : 0;
            return RealmTints.getRealmColor(Track.ENERGY, realm, grade);
        }
        if (tintIndex == 1) {
            int grade = tag != null ? tag.getInt(SpiritStamps.GRADE) : 0;
            return RealmTints.getGradeColor(Track.ENERGY, grade);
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