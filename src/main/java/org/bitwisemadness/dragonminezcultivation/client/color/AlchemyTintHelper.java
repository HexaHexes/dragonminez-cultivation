//? if forge {
package org.bitwisemadness.dragonminezcultivation.client.color;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * Tint functions for the alchemy slice (canons A7, unified by A34-A37,
 * layer split by A50.1, per-path grade colours by A83): layer0 of
 * every family reads its PATH's realm palette at that path's own grade
 * treatment from {@link RealmTints} - pills/oils on their own path,
 * pouches by infusion (ki = energy, demonic = physical) - while layer1
 * wears the PATH's grade swatch for all three families. The old layer1
 * meanings (purity gleam, infusion trim) are retired: purity/infusion
 * stay in NBT, read by the pill dose and the tooltip side respectively.
 *
 * <p>NBT schema: {@code pill_realm}/{@code pouch_realm} (int realm
 * stage), {@code crafter_spirit_rank}/{@code pouch_grade} (int grade
 * 1-9 - the layer0 intensity input, the layer1 colour index and the
 * A16 rarity stamp), {@code purity} (float 0-1, read by PillBoosts),
 * {@code infusion_type} (string {@code KI}/{@code DEMONIC} - selects
 * layer0's path). The grade-less families of A97 (herbs, essence)
 * carry {@code realm_stage} only and render through the fixed grade-9
 * pin - they never stamp or read a grade key. The key strings
 * duplicate the server-side PouchTags/SpiritStamps (flag decision:
 * the tint helper stays independent of server classes).</p>
 */
public final class AlchemyTintHelper {
    public static final String TAG_SPIRIT_RANK = "crafter_spirit_rank";
    public static final String TAG_POUCH_GRADE = "pouch_grade";
    public static final String TAG_PURITY = "purity";
    public static final String TAG_INFUSION_TYPE = "infusion_type";
    public static final String INFUSION_DEMONIC = "DEMONIC";
    /** The realm keys the shared colour reads (canon A26). */
    public static final String TAG_PILL_REALM = "pill_realm";
    public static final String TAG_POUCH_REALM = "pouch_realm";
    public static final String TAG_REALM_STAGE = "realm_stage";

    /**
     * The grade the grade-less families' visual layer is pinned at
     * (canon A97.2): grade 9's appearance, mirroring
     * {@link RealmTints#GRADE_MAX}. Herbs and essence dropped their
     * grade dimension (A97/A97.3); their tints keep the grade layer
     * but never vary it - only the realm does.
     */
    private static final int GRADE_PIN = RealmTints.GRADE_MAX;

    private AlchemyTintHelper() {}

    /** Pills: layer0 = own path's realm colour at that path's grade, layer1 = the path's grade swatch (A50.1 + A83). */
    public static int getPillTint(ItemStack stack, int tintIndex, Track path) {
        CompoundTag tag = stack.getTag();
        int realm = tag != null ? tag.getInt(TAG_PILL_REALM) : 0;
        int grade = tag != null ? tag.getInt(TAG_SPIRIT_RANK) : 0;

        if (tintIndex == 0) {
            return RealmTints.getRealmColor(path, realm, grade);
        }
        if (tintIndex == 1) {
            return RealmTints.getGradeColor(path, grade);
        }
        return 0xFFFFFF;
    }

    /** Artifact-Nourishing Oils: layer0 = their infusion's path (A37.1: ki=energy, demonic=physical) at that path's grade, layer1 = the path's grade swatch (A50.1 + A83). */
    public static int getOilTint(ItemStack stack, int tintIndex, boolean demonic) {
        CompoundTag tag = stack.getTag();
        int realm = tag != null ? tag.getInt(TAG_PILL_REALM) : 0;
        int grade = tag != null ? tag.getInt(TAG_SPIRIT_RANK) : 0;
        Track path = demonic ? Track.PHYSICAL : Track.ENERGY;

        if (tintIndex == 0) {
            return RealmTints.getRealmColor(path, realm, grade);
        }
        if (tintIndex == 1) {
            return RealmTints.getGradeColor(path, grade);
        }
        return 0xFFFFFF;
    }

    /**
     * Bundle-style pouches: layer0 = the infusion's path palette (canon
     * A37: ki = energy, demonic = physical) at that path's grade,
     * layer1 = the path's grade swatch (A50.1 + A83; the old
     * KI/DEMONIC trim is retired from layer1 - the currency stays in
     * NBT).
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
            return RealmTints.getGradeColor(path, grade);
        }
        return 0xFFFFFF;
    }

    /**
     * Liquid Essence (canons A62 + A36/A35 + A83, pinned by A97.3):
     * layer0 the KI (energy) path's realm colour at the GRADE-9
     * treatment, layer1 the energy path's grade-9 swatch. Essence
     * dropped its grade dimension with the rest of the five families
     * (A97.3) - the visual grade layer stays but is pinned to grade
     * 9's appearance (A97.2), so only the realm varies. The same
     * {@link RealmTints} bucket the beast core reads (A26's one
     * place), keyed off the shared {@code realm_stage} stamp.
     *
     * <p>A76 removed this treatment from spirit ore and spirit
     * ingot - those two register no colour handler at all and render
     * with their counterpart's native colors; essence keeps the full
     * two-layer split because its owner art ships a base/overlay
     * pair.</p>
     *
     * @param stack the refined stack
     * @param tintIndex 0 for layer0 (energy realm colour at the grade-9 treatment), 1 for layer1 (the energy path's grade-9 swatch)
     * @return the tint color for that layer
     */
    public static int getSpiritTint(ItemStack stack, int tintIndex) {
        CompoundTag tag = stack.getTag();
        int realm = tag != null ? tag.getInt(TAG_REALM_STAGE) : 0;

        if (tintIndex == 0) {
            return RealmTints.getRealmColor(Track.ENERGY, realm, GRADE_PIN);
        }
        if (tintIndex == 1) {
            return RealmTints.getGradeColor(Track.ENERGY, GRADE_PIN);
        }
        return 0xFFFFFF;
    }

    /**
     * Spirit herbs (canons A26/A36, registration retired by A50.4b,
     * grade pinned by A97.2): layer0 recolours the DMZ plant texture
     * with the KI path's realm colour at the GRADE-9 treatment - that
     * IS the herb's glow, and with the grade dimension gone (A97) only
     * the realm varies; every other layer and any unstamped stack read
     * blank white. The client registration is temporarily removed
     * (A50.4b, pending reinstatement); this helper stays so
     * reinstatement is a one-line re-register.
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
        return RealmTints.getRealmColor(Track.ENERGY, realm, GRADE_PIN);
    }
}
//?}