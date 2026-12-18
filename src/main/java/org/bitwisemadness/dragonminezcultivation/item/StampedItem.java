//? if forge {
package org.bitwisemadness.dragonminezcultivation.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.client.color.RealmTints;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;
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
     * unknown class keeps the plain name. Spirit herbs never carry the
     * class segment (canon A50.4a - the "Divine" portion is retired
     * from their names; the stamp may still ride the NBT).
     *
     * @param stack the stack being named
     * @return the composed display name
     */
    @Override
    public Component getName(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        String bloodline = tag != null
                ? tag.getString(PouchTags.BLOODLINE_CLASS) : "";
        if (SpiritRoll.isBloodlineClass(bloodline) && !isSpiritHerb()) {
            return Component.literal(Character.toUpperCase(bloodline.charAt(0))
                    + bloodline.substring(1) + " ").append(super.getName(stack));
        }
        return super.getName(stack);
    }

    /**
     * @return whether this item is one of the spirit herbs (A50.4a) -
     *     the species table answers, since canon A63's
     *     {@code spirit_ore}/{@code spirit_ingot} share the prefix and
     *     are no species' herb
     */
    private boolean isSpiritHerb() {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(this);
        if (id == null || !id.getPath().startsWith(SpiritSpecies.SPIRIT_PREFIX)) {
            return false;
        }
        return SpiritSpecies.byId(id.getPath()
                .substring(SpiritSpecies.SPIRIT_PREFIX.length())).isPresent();
    }

    /**
     * The stamped realm + grade line (canons A24, A47, A50.3 + A83),
     * shared with the pouches: ONE line - the realm's ladder name in
     * its realm colour, then {@code (Grade N)} in THAT PATH's grade
     * swatch colour when the stack carries a grade. Each segment is
     * its own styled translatable so translators keep them apart; an
     * unstamped stack shows nothing (the tooltip never lies), and the
     * realm-only families of A97 (herbs, cores, ores, ingots,
     * essence) show only the realm segment - their grade key is
     * absent, never 0, so no grade segment renders for them.
     *
     * @param stack the stack being named
     * @param track the ladder the family stamps its realm on
     * @param tooltip the tooltip being built
     */
    public static void appendRealmGrade(ItemStack stack, Track track,
                                        List<Component> tooltip) {
        int realm = realmOf(stack);
        int grade = gradeOf(stack);
        if (realm < 1 && grade < 1) {
            return;
        }
        MutableComponent line = Component.empty();
        String name = realm >= 1 ? TabMatrix.realmName(track, realm) : null;
        boolean anySegment = name != null;
        if (name != null) {
            line = line.append(Component.translatable(
                    "gui.dragonminez_cultivation.tooltip.stampedRealm", name)
                    .withStyle(style -> style.withColor(
                            RealmTints.getRealmColor(track, realm))));
        }
        if (grade >= 1) {
            anySegment = true;
            line = line.append(Component.translatable(
                    "gui.dragonminez_cultivation.tooltip.stampedGrade", grade)
                    .withStyle(style -> style.withColor(
                            RealmTints.getGradeColor(track, grade))));
        }
        // A realm-only stack with a corrupt out-of-ladder realm reads
        // no name and no grade: push nothing rather than an empty line.
        if (anySegment) {
            tooltip.add(line);
        }
    }

    /**
     * The A82 infusion-path line: which path the stack's infusion
     * feeds, surfaced in the house tooltip pattern - one translatable
     * line whose name segment wears the path colour (ki = aqua,
     * body = red, spirit = light purple; FLAGGED wording and colours
     * with the owner). Every pouch kind and the spatial backpack
     * append it; the map is A37's ({@link PouchTags#infusionPath}),
     * the same rule the item tint colours by, so an unstamped stack
     * reads ki exactly as it tints.
     *
     * @param stack the stamped stack (pouch or artifact)
     * @param tooltip the tooltip being built
     */
    public static void appendInfusionPath(ItemStack stack,
                                          List<Component> tooltip) {
        appendInfusionPath(PouchTags.infusionPath(stack), tooltip);
    }

    /**
     * The track form (A82.1): oils carry no {@code infusion_type} -
     * their item identity IS the infusion (oil_ki registers the
     * energy ladder, oil_demonic the body one, A37/A37.1), so they
     * pass their registered ladder straight through - the same
     * binding {@code getOilTint}'s demonic flag uses.
     *
     * @param path the path the stack infuses
     * @param tooltip the tooltip being built
     */
    public static void appendInfusionPath(Track path,
                                          List<Component> tooltip) {
        String nameKey = switch (path) {
            case PHYSICAL -> "gui.dragonminez_cultivation.tooltip.infusion.body";
            case SPIRITUAL -> "gui.dragonminez_cultivation.tooltip.infusion.spirit";
            case ENERGY -> "gui.dragonminez_cultivation.tooltip.infusion.ki";
        };
        ChatFormatting color = switch (path) {
            case PHYSICAL -> ChatFormatting.RED;
            case SPIRITUAL -> ChatFormatting.LIGHT_PURPLE;
            case ENERGY -> ChatFormatting.AQUA;
        };
        tooltip.add(Component.translatable(
                "gui.dragonminez_cultivation.tooltip.infusionPath",
                Component.translatable(nameKey).withStyle(color)));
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
     * key the family carries. The five realm-only families (herbs,
     * cores, ores, ingots, essence - A97) carry NO grade key, so they
     * answer -1 here and their tooltip drops the grade segment; pills
     * read {@code crafter_spirit_rank}, pouches {@code pouch_grade}.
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
