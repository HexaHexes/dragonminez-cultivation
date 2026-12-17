//? if forge {
package org.bitwisemadness.dragonminezcultivation.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritRoll;
import org.bitwisemadness.dragonminezcultivation.storage.PouchTags;

/**
 * The stamped item base (canons A16, A24, A25): realm-driven rarity on
 * every stack, the stamped realm + grade tooltip lines for the families
 * that carry a realm axis (A24), and the beast core's bloodline name
 * (A25).
 *
 * <p>Oils and the spirit materials pass their realm ladder; pills pass
 * none - A24 keeps their rows and tooltips plain (flagged asymmetry).
 * Pouches stay BundleItems (canon A3.3) and reuse the static helpers.</p>
 */
public class StampedItem extends Item {

    private static final Rarity[] BAND_RARITIES = {
        Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC
    };

    /** -2 = not resolved yet; the ladder may only exist after a datapack reload. */
    private static volatile int cachedTierCount = -2;

    /** The realm axis this family stamps for its tooltip (A24); null = plain tooltip. */
    private final Track realmTrack;

    /**
     * A stamped item whose tooltip stays plain (canon A24: pills).
     *
     * @param properties the item properties
     */
    public StampedItem(Properties properties) {
        this(properties, null);
    }

    /**
     * A stamped item showing its realm + grade lines (canon A24).
     *
     * @param properties the item properties
     * @param realmTrack the ladder its realm stamp reads, null for no lines
     */
    public StampedItem(Properties properties, Track realmTrack) {
        super(properties);
        this.realmTrack = realmTrack;
    }

    /**
     * The vanilla tooltip plus the stamped realm and grade lines (canon
     * A24); unstamped stacks get no extra lines - the tooltip never
     * lies and never crashes.
     *
     * @param stack the stack being named
     * @param level the level
     * @param tooltip the tooltip being built
     * @param flag the tooltip flag
     */
    @Override
    public void appendHoverText(ItemStack stack, Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        if (realmTrack != null) {
            appendRealmGrade(stack, realmTrack, tooltip);
        }
    }

    /**
     * The beast core names itself by its stamped bloodline (canon A25):
     * "Mortal Beast Core" through "Divine Beast Core", composed from the
     * shared {@link SpiritRoll} vocabulary over the base lang name; an
     * unknown class keeps the plain name.
     *
     * @param stack the stack being named
     * @return the composed display name
     */
    @Override
    public Component getName(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        String bloodline = tag != null
                ? tag.getString(PouchTags.BLOODLINE_CLASS) : "";
        if (SpiritRoll.isBloodlineClass(bloodline)) {
            return Component.literal(Character.toUpperCase(bloodline.charAt(0))
                    + bloodline.substring(1) + " ").append(super.getName(stack));
        }
        return super.getName(stack);
    }

    /**
     * The stamped realm + grade lines (canon A24), shared with the
     * pouches: the realm's ladder name and the grade; each line only
     * appears when its stamp exists.
     *
     * @param stack the stack being named
     * @param track the ladder the family stamps its realm on
     * @param tooltip the tooltip being built
     */
    public static void appendRealmGrade(ItemStack stack, Track track,
                                        List<Component> tooltip) {
        int realm = realmOf(stack);
        if (realm >= 1) {
            String name = TabMatrix.realmName(track, realm);
            if (name != null) {
                tooltip.add(Component.translatable(
                        "gui.dragonminez_cultivation.tooltip.stampedRealm", name)
                        .withStyle(ChatFormatting.GRAY));
            }
        }
        int grade = gradeOf(stack);
        if (grade >= 1) {
            tooltip.add(Component.translatable(
                    "gui.dragonminez_cultivation.tooltip.stampedGrade", grade)
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    /**
     * The stamped realm (1-based) off whichever realm key the family
     * carries - {@code pill_realm}, {@code pouch_realm} or
     * {@code realm_stage} - the same chain the A16 rarity reader uses.
     *
     * @param stack the stack
     * @return the realm stage, -1 when the stack carries none
     */
    public static int realmOf(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return -1;
        }
        if (tag.contains(PouchTags.PILL_REALM)) {
            return tag.getInt(PouchTags.PILL_REALM);
        }
        if (tag.contains(PouchTags.POUCH_REALM)) {
            return tag.getInt(PouchTags.POUCH_REALM);
        }
        if (tag.contains(PouchTags.REALM_STAGE)) {
            return tag.getInt(PouchTags.REALM_STAGE);
        }
        return -1;
    }

    /**
     * The stamped grade (1-9 on the unified ladder) off whichever grade
     * key the family carries.
     *
     * @param stack the stack
     * @return the grade, -1 when the stack carries none
     */
    public static int gradeOf(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return -1;
        }
        if (tag.contains(PouchTags.SPIRIT_RANK)) {
            return tag.getInt(PouchTags.SPIRIT_RANK);
        }
        if (tag.contains(PouchTags.SPIRIT_GRADE)) {
            return tag.getInt(PouchTags.SPIRIT_GRADE);
        }
        if (tag.contains(PouchTags.POUCH_GRADE)) {
            return tag.getInt(PouchTags.POUCH_GRADE);
        }
        return -1;
    }

    /**
     * Realm-driven rarity (canon A16), shared with the pouches: the
     * four bands divide the realm ladder's tier count (shipped 12-tier
     * ladder: 0-2 COMMON, 3-5 UNCOMMON, 6-8 RARE, 9+ EPIC). Pouches
     * cannot extend this class - BundleItem owns the vanilla bundle
     * behavior (canon A3.3) - so both read through these statics.
     *
     * @param stack the stack being named
     * @return the stack's rarity
     */
    public static Rarity rarityOf(ItemStack stack) {
        int realm = realmOf(stack);
        if (realm < 0) {
            return Rarity.COMMON;
        }
        return BAND_RARITIES[RealmRarity.band(realm, tierCount())];
    }

    @Override
    public Rarity getRarity(ItemStack stack) {
        return rarityOf(stack);
    }

    private static int tierCount() {
        int count = cachedTierCount;
        if (count == -2) {
            count = 0;
            for (Track track : Track.values()) {
                count = Math.max(count, TabMatrix.realmCount(track));
            }
            cachedTierCount = count;
        }
        return count;
    }
}
//?}
