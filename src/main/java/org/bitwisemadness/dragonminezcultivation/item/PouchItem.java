//? if forge {
package org.bitwisemadness.dragonminezcultivation.item;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.BundleTooltip;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.storage.PouchTags;

/**
 * The storage pouches (canon A3.3): pouch items SUBCLASS vanilla's
 * {@link BundleItem}, so click-insert, right-click extract and the bundle
 * tooltip stay vanilla behavior, not a reimplementation.
 *
 * <p>M1 adds the canon gates on the two insert hooks vanilla exposes
 * ({@code overrideOtherStackedOnMe}, {@code overrideStackedOnOther} -
 * javap-verified; 1.20.1's {@code BundleItem} has no {@code canAddItem}
 * or {@code getRemainingCapacity}): every insert runs the pouch's
 * category filter (A1/A2), the nesting ban (no pouch and no collapsed
 * backpack ever nests inside a pouch) and the per-category stamped
 * {@code current_*_capacity} bound against the config ceiling. Pouches
 * carry no slot array - the bound is recomputed from NBT and config on
 * every insert, so the size resizes dynamically and never shrinks
 * except when the config ceiling itself is lowered (canon A39).
 * Extract, drop-on-use and the tooltip are untouched.</p>
 */
public class PouchItem extends BundleItem {

    /** The pouch capacity line (A60.3): items held over the effective cap. */
    private static final String PACK_CAPACITY_KEY =
            "gui.dragonminez_cultivation.tooltip.pouchCapacity";
    /** The vanilla bundle fullness line the capacity line replaces (A60.3). */
    private static final String VANILLA_FULLNESS_KEY = "item.minecraft.bundle.fullness";

    /** Apotheosis rarity materials; the tag ships with Apotheosis and stays empty without it. */
    private static final TagKey<Item> RARITY_MATERIALS_TAG =
            TagKey.create(Registries.ITEM, new ResourceLocation("apotheosis", "rarity_materials"));

    /**
     * The Materials pouch's herb filter (canon A20.1): a plain TagKey
     * construction - no tag registry touch at class-init - so the tag may
     * be read at insert time, the only moment datapack tags exist.
     */
    private static final TagKey<Item> SPIRIT_HERBS_TAG = ItemTags.create(
            new ResourceLocation(DragonMineZCultivation.MOD_ID, "spirit_herbs"));

    /** Pouch ids no {@link PouchKind} claims yet, warned once each (FocusWriters' shape). */
    private static final Set<String> UNKNOWN_KIND_WARNED = ConcurrentHashMap.newKeySet();

    /**
     * A pouch with vanilla bundle behavior.
     *
     * @param properties the item properties (pouches stack to 1)
     */
    public PouchItem(Properties properties) {
        super(properties);
    }

    /**
     * The pouch kind this stack belongs to, resolved from its registry id
     * so the one shared class backs every pouch.
     *
     * @param pouch the pouch stack
     * @return the kind, empty for a pouch id the table does not claim
     */
    public static Optional<PouchKind> kindOf(ItemStack pouch) {
        return PouchKind.of(itemId(pouch));
    }

    /**
     * Whether the stack may enter the pouch: the category filter
     * (canon A1/A2) plus the nesting ban (canon: no pouch or collapsed
     * backpack inside any pouch).
     *
     * @param pouch the pouch stack
     * @param incoming the candidate stack
     * @return true when the stack passes every gate
     */
    public static boolean canInsert(ItemStack pouch, ItemStack incoming) {
        Optional<PouchKind> kind = knownKind(pouch);
        return kind.isPresent() && insertCategory(kind.get(), incoming).isPresent();
    }

    /**
     * How many of the incoming stack fit under this pouch's A101.1
     * capacity POOL - one number for the whole pouch (the lowest
     * per-category effective cap; every stamped category carries the
     * same realm+grade derivation, so the pool reads that single
     * derived value), the config ceiling when unstamped, and never
     * above it, because a lowered ceiling may sit below stock that
     * stays (canon: nothing is ever truncated or lost).
     *
     * @param pouch the pouch stack
     * @param incoming the candidate stack
     * @return the insertable count, 0 when refused or at the cap
     */
    public static int insertLimit(ItemStack pouch, ItemStack incoming) {
        Optional<PouchKind> kind = knownKind(pouch);
        if (kind.isEmpty()) {
            return 0;
        }
        if (insertCategory(kind.get(), incoming).isEmpty()) {
            return 0;
        }
        int cap = poolCap(pouch, kind.get());
        return PouchKind.remaining(cap, heldCount(pouch, kind.get()));
    }

    /**
     * A101.1's ONE capacity pool: the LOWEST per-category effective
     * cap the kind's stamps answer. Stamped rows derive the SAME
     * value for every category at a matched realm+grade, so the pool
     * reads that one derived number regardless of how many categories
     * the kind holds - same realm + grade means identical capacity
     * across every pouch (the per-category sum A101 retires). The
     * floor binds the WHOLE pouch: a partial stamp (one category
     * stamped low) caps every insert, exactly as pouch_caps_and_extract
     * pins it.
     *
     * @param pouch the pouch stack
     * @param kind the resolved kind (the caller already knows it)
     * @return the pouch-wide capacity pool
     */
    public static int poolCap(ItemStack pouch, PouchKind kind) {
        int pool = Integer.MAX_VALUE;
        for (PouchCategory category : kind.categories()) {
            pool = Math.min(pool, PouchKind.effectiveCap(
                    PouchTags.currentCapacity(pouch, category),
                    CultivationConfig.maxCapacity(category)));
        }
        return pool;
    }

    /**
     * The stored count of one category, computed from the bundle's own
     * contents - no maintained counter, so merges, splits and creative
     * drags can never desync the account (flag decision).
     *
     * @param pouch the pouch stack
     * @param category the capacity category
     * @return the stored item count
     */
    public static int storedCount(ItemStack pouch, PouchCategory category) {
        Optional<PouchKind> kind = kindOf(pouch);
        return kind.isPresent() ? storedCount(pouch, kind.get(), category) : 0;
    }

    /**
     * Cursor offers a stack to the pouch sitting in a slot: filter and
     * stamped cap first, then OUR insert runs - BundleItem's own path
     * hardcodes the inlined 64-weight ceiling (javap: {@code bipush 64}
     * inside {@code add}), which canon A71 retires for pouches only.
     * A refusal answers "handled, nothing happened" - the same silent
     * no-op a full vanilla bundle gives (canon A3.3 keeps the vanilla
     * feel); the empty-cursor extract stays vanilla.
     */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot,
                                            ClickAction action, Player player, SlotAccess access) {
        if (action == ClickAction.SECONDARY && stack.getCount() == 1 && !other.isEmpty()) {
            if (!slot.allowModification(player)) {
                return false;
            }
            int allowed = insertLimit(stack, other);
            if (allowed <= 0) {
                return true;
            }
            ItemStack portion = other.getCount() > allowed ? other.split(allowed) : other;
            int inserted = pouchAdd(stack, portion);
            if (inserted > 0) {
                playPouchInsertSound(player);
                portion.shrink(inserted);
            } else if (portion != other) {
                other.grow(portion.getCount());
            }
            return true;
        }
        return super.overrideOtherStackedOnMe(stack, other, slot, action, player, access);
    }

    /**
     * The pouch rides the cursor into a slot: same gates and OUR insert
     * (A71 - no inline 64 ceiling), the vanilla extract for an empty
     * slot, and a hand-back path so a partial insert can never lose an
     * item (canon: nothing is ever lost).
     */
    @Override
    public boolean overrideStackedOnOther(ItemStack stack, Slot slot, ClickAction action,
                                          Player player) {
        if (action == ClickAction.SECONDARY && stack.getCount() == 1) {
            ItemStack incoming = slot.getItem();
            if (!incoming.isEmpty()) {
                if (!incoming.getItem().canFitInsideContainerItems()) {
                    return true;
                }
                int allowed = insertLimit(stack, incoming);
                if (allowed <= 0) {
                    return true;
                }
                int want = Math.min(incoming.getCount(), allowed);
                ItemStack taken = slot.safeTake(want, want, player);
                int inserted = pouchAdd(stack, taken);
                if (inserted > 0) {
                    playPouchInsertSound(player);
                }
                if (inserted < taken.getCount()) {
                    handBack(slot, taken, inserted);
                }
                return true;
            }
        }
        return super.overrideStackedOnOther(stack, slot, action, player);
    }

    private static int storedCount(ItemStack pouch, PouchKind kind, PouchCategory category) {
        CompoundTag tag = pouch.getTag();
        if (tag == null || !tag.contains(PouchTags.CONTENTS)) {
            return 0;
        }
        ListTag contents = tag.getList(PouchTags.CONTENTS, Tag.TAG_COMPOUND);
        int stored = 0;
        for (int i = 0; i < contents.size(); i++) {
            ItemStack entry = ItemStack.of(contents.getCompound(i));
            if (categoryOf(kind, entry).filter(found -> found == category).isPresent()) {
                stored += entry.getCount();
            }
        }
        return stored;
    }

    private static Optional<PouchCategory> insertCategory(PouchKind kind, ItemStack incoming) {
        if (incoming.getItem() instanceof PouchItem) {
            return Optional.empty();
        }
        return categoryOf(kind, incoming);
    }

    private static Optional<PouchCategory> categoryOf(PouchKind kind, ItemStack stack) {
        String id = itemId(stack);
        if (PouchKind.isNestedStorage(id)) {
            return Optional.empty();
        }
        Optional<PouchCategory> byId = kind.categoryOf(id);
        if (byId.isPresent()) {
            return byId;
        }
        if (kind == PouchKind.MATERIALS) {
            // Tag reads happen here, inside the insert hook - the only
            // moment a datapack's tags are loaded (canon A20.1).
            if (stack.is(SPIRIT_HERBS_TAG)) {
                return Optional.of(PouchCategory.HERB);
            }
            if (stack.is(RARITY_MATERIALS_TAG)) {
                return Optional.of(PouchCategory.RARITY_MATERIAL);
            }
        }
        return Optional.empty();
    }

    private static Optional<PouchKind> knownKind(ItemStack pouch) {
        String id = itemId(pouch);
        Optional<PouchKind> kind = PouchKind.of(id);
        if (kind.isEmpty() && UNKNOWN_KIND_WARNED.add(id)) {
            DragonMineZCultivation.LOGGER.warn(
                    "Pouch item {} has no PouchKind entry - refusing every insert", id);
        }
        return kind;
    }

    private static String itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    /**
     * Realm-driven rarity (canon A16), shared with the stamped item base:
     * pouches cannot extend it - BundleItem owns the vanilla bundle
     * behavior (canon A3.3) - so the read helper is reused instead.
     *
     * @param stack the stack being named
     * @return the stack's rarity
     */
    @Override
    public Rarity getRarity(ItemStack stack) {
        return StampedItem.rarityOf(stack);
    }

    /**
     * The pouch capacity line plus the stamped realm, grade and
     * infusion-path lines (canons A24, A60.3, A82): the vanilla
     * fullness line hardcodes the 64-weight bundle total, so pouches
     * REPLACE it with their own capacity - items held over the
     * effective cap, which is the stamped realm/grade floor (A46.2)
     * summed over the held categories, or the config ceiling when
     * unstamped (A39). Unstamped/unknown-kind stacks keep the vanilla
     * line. The infusion line names the path A37 maps the stack's
     * {@code infusion_type} onto (ki = ki path, demonic = body path),
     * and the realm/grade line rides that SAME ladder - A89: a pouch
     * is ki-track or body-track only, never spiritual.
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
        replaceFullnessLine(stack, tooltip);
        StampedItem.appendRealmGrade(stack, PouchTags.infusionPath(stack),
                tooltip);
        StampedItem.appendInfusionPath(stack, tooltip);
    }

    /**
     * A101.5: the durability bar fills against the pouch's A101.1
     * pool (held/pool - the same numbers the capacity line reports),
     * not vanilla's inlined 64-weight (javap: {@code bipush 64}
     * inside {@code BundleItem.getBarWidth}, the A71 story - the
     * constant is a compile-time inline, so the METHOD is the only
     * seam). The shape mirrors vanilla's fill formula with the pool
     * as the denominator; kindless pouches keep the vanilla bar,
     * mirroring A60.3's kindless text. FLAGGED: the bar COLOR stays
     * {@code BundleItem}'s constant - it encodes no 64.
     *
     * @param stack the pouch stack
     * @return the bar width in the 0-13 pixel scale
     */
    @Override
    public int getBarWidth(ItemStack stack) {
        Optional<PouchKind> kind = kindOf(stack);
        if (kind.isEmpty()) {
            return super.getBarWidth(stack);
        }
        int pool = poolCap(stack, kind.get());
        if (pool <= 0) {
            return super.getBarWidth(stack);
        }
        return Math.min(1 + 12 * heldCount(stack, kind.get()) / pool, 13);
    }

    /**
     * A101.7: the tooltip's slot grid locks its EMPTY cells once the
     * component's weight reaches 64 (javap: {@code ClientBundleTooltip
     * .renderImage} blits {@code BLOCKED_SLOT} for cells past the
     * items when {@code weight >= 64} - the vanilla-64 leak the owner
     * sees as "the next slot looks locked at 64 held"). The grid
     * sizing reads the item list, never the weight, so feeding a
     * POOL-scaled weight ({@code held * 64 / pool}, exactly 64 at
     * full) retargets the lock without touching the cell layout;
     * kindless pouches keep the vanilla component.
     *
     * @param stack the pouch stack
     * @return the cell-grid tooltip component with pool-scaled weight
     */
    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        Optional<PouchKind> kind = kindOf(stack);
        if (kind.isEmpty()) {
            return super.getTooltipImage(stack);
        }
        int pool = poolCap(stack, kind.get());
        if (pool <= 0) {
            return super.getTooltipImage(stack);
        }
        int scaled = Math.min(heldCount(stack, kind.get()) * 64 / pool, 64);
        NonNullList<ItemStack> items = NonNullList.create();
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(PouchTags.CONTENTS)) {
            ListTag contents = tag.getList(PouchTags.CONTENTS, Tag.TAG_COMPOUND);
            for (int i = 0; i < contents.size(); i++) {
                items.add(ItemStack.of(contents.getCompound(i)));
            }
        }
        return Optional.of(new BundleTooltip(items, scaled));
    }

    /**
     * The pouch's held item count - the sum the capacity line and
     * both display surfaces (A101.5 bar, A101.7 slots) share.
     *
     * @param pouch the pouch stack
     * @param kind the resolved kind (the caller already knows it)
     * @return the total items stored across the kind's categories
     */
    private static int heldCount(ItemStack pouch, PouchKind kind) {
        int held = 0;
        for (PouchCategory category : kind.categories()) {
            held += storedCount(pouch, kind, category);
        }
        return held;
    }

    /**
     * A60.3: swap the vanilla {@code Fullness: n/64} line for the
     * pouch's own capacity (items/effective-cap). A kindless pouch
     * keeps vanilla - there is no cap table to report.
     *
     * @param pouch the pouch stack
     * @param tooltip the tooltip being built
     */
    private static void replaceFullnessLine(ItemStack pouch,
                                            List<Component> tooltip) {
        Optional<PouchKind> kind = kindOf(pouch);
        if (kind.isEmpty()) {
            return;
        }
        int held = heldCount(pouch, kind.get());
        // A101.1: ONE pool number, not the per-category sum - the
        // same value every pouch kind reports at this realm+grade.
        int cap = poolCap(pouch, kind.get());
        Component capacity = Component.translatable(PACK_CAPACITY_KEY, held, cap)
                .withStyle(ChatFormatting.GRAY);
        for (int i = 0; i < tooltip.size(); i++) {
            Component component = tooltip.get(i);
            if (component.getContents() instanceof TranslatableContents contents
                    && VANILLA_FULLNESS_KEY.equals(contents.getKey())) {
                tooltip.set(i, capacity);
                return;
            }
        }
        tooltip.add(capacity);
    }

    /**
     * A71: our own bundle writer - a faithful copy of {@code BundleItem.
     * add}'s NBT merge/append WITHOUT its inline 64-weight ceiling
     * (javap: {@code MAX_WEIGHT} is public but inlined as {@code bipush
     * 64} at add's offset 60; no override seam exists, and a mixin
     * would hit every bundle in the game). The caller already clamped
     * the count to this pouch's per-category cap ({@link #insertLimit}),
     * which is the only bound our pouches keep; vanilla bundles keep
     * their 64 because only PouchItem calls this.
     *
     * @param pouch the pouch stack
     * @param incoming the already-clamped stack to store
     * @return how many items were stored (all of them, or 0)
     */
    private static int pouchAdd(ItemStack pouch, ItemStack incoming) {
        if (incoming.isEmpty() || !incoming.getItem().canFitInsideContainerItems()) {
            return 0;
        }
        CompoundTag tag = pouch.getOrCreateTag();
        if (!tag.contains(PouchTags.CONTENTS)) {
            tag.put(PouchTags.CONTENTS, new ListTag());
        }
        ListTag list = tag.getList(PouchTags.CONTENTS, Tag.TAG_COMPOUND);
        int added = incoming.getCount();
        Optional<CompoundTag> match = matchingEntry(incoming, list);
        if (match.isPresent()) {
            CompoundTag entry = match.get();
            ItemStack stored = ItemStack.of(entry);
            stored.grow(added);
            stored.save(entry);
            list.remove(entry);
            list.add(0, entry);
        } else {
            CompoundTag entry = new CompoundTag();
            incoming.copyWithCount(added).save(entry);
            list.add(0, entry);
        }
        return added;
    }

    /**
     * BundleItem's merge rule copied verbatim: a bundle never merges
     * into a bundle, and only an identical item+tags entry matches.
     *
     * @param incoming the candidate stack
     * @param list the pouch's stored entries
     * @return the matching entry tag, empty when none matches
     */
    private static Optional<CompoundTag> matchingEntry(ItemStack incoming, ListTag list) {
        if (incoming.is(Items.BUNDLE)) {
            return Optional.empty();
        }
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            if (ItemStack.isSameItemSameTags(ItemStack.of(entry), incoming)) {
                return Optional.of(entry);
            }
        }
        return Optional.empty();
    }

    /**
     * BundleItem's private insert sound, copied: the helper is private
     * to BundleItem, so the same event and pitch play from here.
     *
     * @param player the clicking player
     */
    private static void playPouchInsertSound(Player player) {
        player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F,
                0.8F + player.level().getRandom().nextFloat() * 0.4F);
    }

    /**
     * A defensive hand-back: if a partial insert ever stored less than
     * was taken from the slot, the remainder returns to the slot.
     *
     * @param slot the slot the stack came from
     * @param taken the stack taken from the slot
     * @param inserted how much of it the pouch stored
     */
    private static void handBack(Slot slot, ItemStack taken, int inserted) {
        int back = taken.getCount() - inserted;
        if (back <= 0) {
            return;
        }
        ItemStack rest = slot.getItem();
        if (rest.isEmpty()) {
            taken.setCount(back);
            slot.set(taken);
        } else {
            rest.grow(back);
        }
    }
}
//?}
