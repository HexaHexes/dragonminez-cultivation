//? if forge {
package org.bitwisemadness.dragonminezcultivation.client.color;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritStamps;

/**
 * Tint functions for the beast core (canons A14, A34-A37): layer0
 * carries the KI (energy) path's realm colour at the stamped grade's
 * intensity from {@link RealmTints} (the confirmed A36 path) and layer1
 * the bloodline hue lerped from a dark base by purity, so one item
 * model serves all five art pairs.
 *
 * <p>NBT schema: {@code realm_stage} (int realm stage), {@code grade}
 * (int 1-9 - the intensity input), {@code purity} (float 0-1, default
 * 0.5), and the {@code bloodline_class} stamp read through
 * {@link #bloodlineFromNbt}.
 * </p>
 */
public final class BeastCoreTintHelper {

    /** The five bloodline classes in canon order (SpiritRoll order). */
    public enum Bloodline {
        MORTAL, SPIRIT, DEMON, HOLY, DIVINE
    }

    // Bloodline gleam targets for layer1: the owner's helper values
    // (RGB -> packed), e.g. MORTAL(0xD8,0xCF,0xBE).
    private static final int[] BLOODLINE_COLORS = {
        0xD8CFBE, // Mortal
        0x6CE5FF, // Spirit
        0xE8455A, // Demon
        0xFEEE99, // Holy
        0xF5D0FF  // Divine
    };

    private BeastCoreTintHelper() {}

    /**
     * Colors one layer of the two-layer beast core model.
     *
     * @param stack the core stack
     * @param tintIndex 0 for layer0 (ki-path realm colour at grade intensity), 1 for layer1 (bloodline)
     * @param bloodline the stack's bloodline class
     * @return the tint color for that layer
     */
    public static int getTint(ItemStack stack, int tintIndex, Bloodline bloodline) {
        CompoundTag tag = stack.getTag();
        float purity = getPurity(tag);

        if (tintIndex == 0) {
            int realm = readRealm(tag);
            int grade = tag != null ? tag.getInt(SpiritStamps.GRADE) : 0;
            return RealmTints.getRealmColor(Track.ENERGY, realm, grade);
        }
        if (tintIndex == 1) {
            return getBloodlineColor(purity, bloodline);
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

    private static float getPurity(CompoundTag tag) {
        return tag != null && tag.contains("purity")
            ? Mth.clamp(tag.getFloat("purity"), 0.0F, 1.0F)
            : 0.5F;
    }

    private static int getBloodlineColor(float purity, Bloodline bloodline) {
        int target = BLOODLINE_COLORS[bloodline.ordinal()];
        int r = (int) Mth.lerp(purity, 0x52, (target >> 16) & 0xFF);
        int g = (int) Mth.lerp(purity, 0x4C, (target >> 8) & 0xFF);
        int b = (int) Mth.lerp(purity, 0x46, target & 0xFF);
        return (r << 16) | (g << 8) | b;
    }
}
//?}
