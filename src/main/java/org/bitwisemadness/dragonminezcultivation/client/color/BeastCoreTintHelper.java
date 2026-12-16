//? if forge {
package org.bitwisemadness.dragonminezcultivation.client.color;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritStamps;

/**
 * Tint functions for the beast core (canon A14): layer0 carries the
 * six-tier core-rank color and layer1 the bloodline hue lerped from a
 * dark base by purity, so one item model serves all five art pairs.
 *
 * <p>NBT schema: {@code core_rank} (int 0-5, falling back to {@code
 * crafter_spirit_rank}), {@code purity} (float 0-1, default 0.5), and
 * the {@code bloodline_class} stamp read through {@link #bloodlineFromNbt}.
 * </p>
 */
public final class BeastCoreTintHelper {
    public static final String TAG_CORE_RANK = "core_rank";
    public static final String TAG_SPIRIT_RANK = "crafter_spirit_rank";
    public static final String TAG_PURITY = "purity";

    /** The five bloodline classes in canon order (SpiritRoll order). */
    public enum Bloodline {
        MORTAL, SPIRIT, DEMON, HOLY, DIVINE
    }

    private static final int[] CORE_RANK_COLORS = {
        0x9E9E9E, // Tier 0 - Mortal / Crude
        0x78C257, // Tier 1 - Low Spirit
        0x4FA3D1, // Tier 2 - Mid Spirit
        0x9B6BCE, // Tier 3 - High Spirit
        0xE0A938, // Tier 4 - Earth / Core
        0xF26D4B  // Tier 5 - Heaven / Immortal
    };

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
     * @param tintIndex 0 for layer0 (rank), 1 for layer1 (bloodline)
     * @param bloodline the stack's bloodline class
     * @return the tint color for that layer
     */
    public static int getTint(ItemStack stack, int tintIndex, Bloodline bloodline) {
        CompoundTag tag = stack.getTag();
        int rank = readCoreRank(tag);
        float purity = getPurity(tag);

        if (tintIndex == 0) {
            return getCoreRankColor(rank);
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

    private static int readCoreRank(CompoundTag tag) {
        if (tag == null) {
            return 0;
        }
        return tag.contains(TAG_CORE_RANK)
            ? tag.getInt(TAG_CORE_RANK)
            : tag.getInt(TAG_SPIRIT_RANK);
    }

    private static float getPurity(CompoundTag tag) {
        return tag != null && tag.contains(TAG_PURITY)
            ? Mth.clamp(tag.getFloat(TAG_PURITY), 0.0F, 1.0F)
            : 0.5F;
    }

    private static int getCoreRankColor(int rank) {
        return CORE_RANK_COLORS[Mth.clamp(rank, 0, CORE_RANK_COLORS.length - 1)];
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
