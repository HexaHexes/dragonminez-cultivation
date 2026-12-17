//? if forge {
package org.bitwisemadness.dragonminezcultivation.client.color;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * Tint functions for the alchemy slice (canon A7, unified by A34-A37):
 * layer0 of every family reads its PATH's realm palette with the
 * stamped grade's intensity from {@link RealmTints} - pills/oils on
 * their own path, herbs and cores on the ki path, pouches by infusion
 * (ki = energy, demonic = physical) - while layer1 keeps each family's
 * own gleam (purity, infusion trim, herb blank).
 *
 * <p>NBT schema: {@code pill_realm}/{@code pouch_realm}/{@code realm_stage}
 * (int realm stage), {@code crafter_spirit_rank}/{@code pouch_grade}/{@code
 * grade} (int grade 1-9 - the intensity input and the A16 rarity stamp),
 * {@code purity} (float 0-1, default 0.5), {@code infusion_type}
 * (string {@code KI}/{@code DEMONIC}). The key strings duplicate the
 * server-side PouchTags/SpiritStamps (flag decision: the tint helper
 * stays independent of server classes).</p>
 */
public final class AlchemyTintHelper {
    public static final String TAG_SPIRIT_RANK = "crafter_spirit_rank";
    public static final String TAG_POUCH_GRADE = "pouch_grade";
    /** Mirror of the spirit slice's {@code SpiritStamps.GRADE} (herb/core intensity). */
    public static final String TAG_SPIRIT_GRADE = "grade";
    public static final String TAG_PURITY = "purity";
    public static final String TAG_INFUSION_TYPE = "infusion_type";
    public static final String INFUSION_DEMONIC = "DEMONIC";
    /** The realm keys the shared colour reads (canon A26). */
    public static final String TAG_PILL_REALM = "pill_realm";
    public static final String TAG_POUCH_REALM = "pouch_realm";
    public static final String TAG_REALM_STAGE = "realm_stage";

    private AlchemyTintHelper() {}

    /** Pills: layer0 = own path's realm colour at grade intensity, layer1 = purity gleam (A36). */
    public static int getPillTint(ItemStack stack, int tintIndex, Track path) {
        CompoundTag tag = stack.getTag();
        int realm = tag != null ? tag.getInt(TAG_PILL_REALM) : 0;
        int grade = tag != null ? tag.getInt(TAG_SPIRIT_RANK) : 0;
        float purity = getPurity(tag);

        if (tintIndex == 0) {
            return RealmTints.getRealmColor(path, realm, grade);
        }
        if (tintIndex == 1) {
            return getPurityShineColor(purity, 0xFF, 0xFA, 0xE6);
        }
        return 0xFFFFFF;
    }

    /** Artifact-Nourishing Oils: layer0 = their infusion's path (A37.1: ki=energy, demonic=physical), layer1 shifts cyan/crimson (A36). */
    public static int getOilTint(ItemStack stack, int tintIndex, boolean demonic) {
        CompoundTag tag = stack.getTag();
        int realm = tag != null ? tag.getInt(TAG_PILL_REALM) : 0;
        int grade = tag != null ? tag.getInt(TAG_SPIRIT_RANK) : 0;
        float purity = getPurity(tag);
        Track path = demonic ? Track.PHYSICAL : Track.ENERGY;

        if (tintIndex == 0) {
            return RealmTints.getRealmColor(path, realm, grade);
        }
        if (tintIndex == 1) {
            return demonic
                ? getPurityShineColor(purity, 0xFF, 0x52, 0x52)
                : getPurityShineColor(purity, 0x70, 0xEC, 0xFF);
        }
        return 0xFFFFFF;
    }

    /**
     * Bundle-style pouches: layer0 = the infusion's path palette (canon
     * A37: ki = energy, demonic = physical) at grade intensity, layer1 =
     * the KI vs. DEMONIC trim (A7).
     */
    public static int getPouchTint(ItemStack stack, int tintIndex) {
        CompoundTag tag = stack.getTag();
        int realm = tag != null ? tag.getInt(TAG_POUCH_REALM) : 0;
        int grade = tag != null ? tag.getInt(TAG_POUCH_GRADE) : 0;
        boolean demonic = tag != null && INFUSION_DEMONIC.equals(tag.getString(TAG_INFUSION_TYPE));
        Track path = demonic ? Track.PHYSICAL : Track.ENERGY;

        if (tintIndex == 0) {
            return RealmTints.getRealmColor(path, realm, grade);
        }
        if (tintIndex == 1) {
            return demonic ? 0xE5484D : 0x62D8F5;
        }
        return 0xFFFFFF;
    }

    /**
     * Spirit herbs (canons A26/A36): layer0 recolours the DMZ plant
     * texture with the KI path's realm colour at grade intensity - that
     * IS the herb's glow; every other layer and any unstamped stack read
     * blank white.
     *
     * @param stack the herb stack
     * @param tintIndex the model layer
     * @return the tint colour for that layer
     */
    public static int getHerbTint(ItemStack stack, int tintIndex) {
        if (tintIndex != 0) {
            return 0xFFFFFF;
        }
        CompoundTag tag = stack.getTag();
        int realm = tag != null ? tag.getInt(TAG_REALM_STAGE) : 0;
        if (realm < 1) {
            return 0xFFFFFF;
        }
        int grade = tag != null ? tag.getInt(TAG_SPIRIT_GRADE) : 0;
        return RealmTints.getRealmColor(Track.ENERGY, realm, grade);
    }

    private static float getPurity(CompoundTag tag) {
        return tag != null && tag.contains(TAG_PURITY)
            ? Mth.clamp(tag.getFloat(TAG_PURITY), 0.0F, 1.0F)
            : 0.5F;
    }

    private static int getPurityShineColor(float purity, int targetR, int targetG, int targetB) {
        int r = (int) Mth.lerp(purity, 0x5A, targetR);
        int g = (int) Mth.lerp(purity, 0x52, targetG);
        int b = (int) Mth.lerp(purity, 0x48, targetB);
        return (r << 16) | (g << 8) | b;
    }
}
//?}
