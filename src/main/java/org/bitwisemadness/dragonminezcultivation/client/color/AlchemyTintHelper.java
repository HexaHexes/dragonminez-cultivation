//? if forge {
package org.bitwisemadness.dragonminezcultivation.client.color;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * Tint functions for the alchemy slice (canon A7, verbatim logic):
 * layer0 carries the grade color, layer1 the purity/infusion gleam, so
 * the two-layer item models color themselves from the stamped NBT.
 *
 * <p>NBT schema: {@code crafter_spirit_rank} (int), {@code pouch_grade}
 * (int), {@code purity} (float 0-1, default 0.5), {@code infusion_type}
 * (string {@code KI}/{@code DEMONIC}).</p>
 */
public final class AlchemyTintHelper {
    public static final String TAG_SPIRIT_RANK = "crafter_spirit_rank";
    public static final String TAG_POUCH_GRADE = "pouch_grade";
    public static final String TAG_PURITY = "purity";
    public static final String TAG_INFUSION_TYPE = "infusion_type";
    public static final String INFUSION_DEMONIC = "DEMONIC";

    private static final int[] REALM_GRADE_COLORS = {
        0x9E9E9E, // Tier 0 - Mortal / Crude
        0x78C257, // Tier 1 - Low Spirit
        0x4FA3D1, // Tier 2 - Mid Spirit
        0x9B6BCE, // Tier 3 - High Spirit
        0xE0A938, // Tier 4 - Earth / Core
        0xF26D4B  // Tier 5 - Heaven / Immortal
    };

    private AlchemyTintHelper() {}

    /** Pills: layer0 = grade color, layer1 = purity gleam */
    public static int getPillTint(ItemStack stack, int tintIndex) {
        CompoundTag tag = stack.getTag();
        int rank = tag != null ? tag.getInt(TAG_SPIRIT_RANK) : 0;
        float purity = getPurity(tag);

        if (tintIndex == 0) {
            return getGradeColor(rank);
        }
        if (tintIndex == 1) {
            return getPurityShineColor(purity, 0xFF, 0xFA, 0xE6);
        }
        return 0xFFFFFF;
    }

    /** Artifact-Nourishing Oils: shifts layer1 toward cyan (KI) or crimson (DEMONIC) */
    public static int getOilTint(ItemStack stack, int tintIndex, boolean demonic) {
        CompoundTag tag = stack.getTag();
        int rank = tag != null ? tag.getInt(TAG_SPIRIT_RANK) : 0;
        float purity = getPurity(tag);

        if (tintIndex == 0) {
            return getGradeColor(rank);
        }
        if (tintIndex == 1) {
            return demonic
                ? getPurityShineColor(purity, 0xFF, 0x52, 0x52)
                : getPurityShineColor(purity, 0x70, 0xEC, 0xFF);
        }
        return 0xFFFFFF;
    }

    /** Bundle-style pouches: layer0 = pouch_grade, layer1 = KI vs. DEMONIC trim gleam */
    public static int getPouchTint(ItemStack stack, int tintIndex) {
        CompoundTag tag = stack.getTag();
        int grade = tag != null ? tag.getInt(TAG_POUCH_GRADE) : 0;
        boolean demonic = tag != null && INFUSION_DEMONIC.equals(tag.getString(TAG_INFUSION_TYPE));

        if (tintIndex == 0) {
            return getGradeColor(grade);
        }
        if (tintIndex == 1) {
            return demonic ? 0xE5484D : 0x62D8F5;
        }
        return 0xFFFFFF;
    }

    private static float getPurity(CompoundTag tag) {
        return tag != null && tag.contains(TAG_PURITY)
            ? Mth.clamp(tag.getFloat(TAG_PURITY), 0.0F, 1.0F)
            : 0.5F;
    }

    private static int getGradeColor(int rank) {
        return REALM_GRADE_COLORS[Mth.clamp(rank, 0, REALM_GRADE_COLORS.length - 1)];
    }

    private static int getPurityShineColor(float purity, int targetR, int targetG, int targetB) {
        int r = (int) Mth.lerp(purity, 0x5A, targetR);
        int g = (int) Mth.lerp(purity, 0x52, targetG);
        int b = (int) Mth.lerp(purity, 0x48, targetB);
        return (r << 16) | (g << 8) | b;
    }
}
//?}
