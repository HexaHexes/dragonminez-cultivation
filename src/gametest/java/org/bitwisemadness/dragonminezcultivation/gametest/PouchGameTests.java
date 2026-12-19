//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.bitwisemadness.dragonminezcultivation.pills.PillItem;
import org.bitwisemadness.dragonminezcultivation.pills.SenzuPillItem;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadderManager;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.registry.Items;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritRoll;
import org.bitwisemadness.dragonminezcultivation.client.color.AlchemyTintHelper;
import org.bitwisemadness.dragonminezcultivation.client.color.BeastCoreTintHelper;
import org.bitwisemadness.dragonminezcultivation.client.color.RealmTints;
import org.bitwisemadness.dragonminezcultivation.item.PouchCategory;
import org.bitwisemadness.dragonminezcultivation.item.PouchItem;
import org.bitwisemadness.dragonminezcultivation.item.PouchKind;
import org.bitwisemadness.dragonminezcultivation.item.StampedItem;
import org.bitwisemadness.dragonminezcultivation.item.TabMatrix;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritStamps;
import org.bitwisemadness.dragonminezcultivation.storage.PouchTags;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.BundleTooltip;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.SimpleContainer;
import java.lang.reflect.Field;
import net.minecraftforge.common.ForgeConfigSpec;
import java.util.Map;
import net.minecraftforge.fml.ModList;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSources;

/**
 * Pouches, creative-tab matrices and item tints: filters,
 * nesting, caps, tab order and the realm/grade tint layers.
 *
 * <p>Keep the {@code expectedTests} count in
 * {@code build.forge.gradle} in sync with the total number of
 * {@code @GameTest} methods in this package, or the harness fails.
 * </p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PouchGameTests {

    private PouchGameTests() {
    }

    /**
     * M1 pouch insert gates (canons A1, A2, line 26, A20.1, A64): a
     * carried pouch takes a matching stack, swallows a wrong-category
     * stack and a nested pouch without moving anything, both click
     * directions are covered, the herb filter proves the datapack tag
     * end-to-end, and the oils take the pill bag only (A64).
     */
    @GameTest(template = "empty")
    public static void pouch_filters_and_nesting(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        ItemStack pouch = new ItemStack(Items.POUCH_PILL.get());

        Slot slot = slotWith(new ItemStack(Items.PILL.get(), 16));
        boolean handled = pouch.overrideStackedOnOther(slot,
                ClickAction.SECONDARY, player);
        if (!handled || !slot.getItem().isEmpty() || storedCount(pouch) != 16) {
            throw new IllegalStateException("a matching pill stack must insert whole,"
                    + " handled=" + handled + " slot=" + slot.getItem()
                    + " stored=" + storedCount(pouch));
        }

        Slot herbs = slotWith(new ItemStack(Items.BEAST_CORE.get(), 4));
        pouch.overrideStackedOnOther(herbs, ClickAction.SECONDARY, player);
        if (herbs.getItem().getCount() != 4 || storedCount(pouch) != 16) {
            throw new IllegalStateException("a core must never enter the pill bag,"
                    + " slot=" + herbs.getItem() + " stored=" + storedCount(pouch));
        }

        Slot nested = slotWith(new ItemStack(Items.POUCH_MATERIALS.get()));
        pouch.overrideStackedOnOther(nested, ClickAction.SECONDARY, player);
        if (!(nested.getItem().getItem() instanceof PouchItem)
                || storedCount(pouch) != 16) {
            throw new IllegalStateException("a pouch must never nest in a pouch,"
                    + " slot=" + nested.getItem() + " stored=" + storedCount(pouch));
        }

        ItemStack slotPouch = new ItemStack(Items.POUCH_PILL.get());
        Slot carrier = slotWith(slotPouch);
        ItemStack carried = new ItemStack(Items.PILL.get(), 8);
        slotPouch.overrideOtherStackedOnMe(carried, carrier,
                ClickAction.SECONDARY, player, SlotAccess.NULL);
        if (!carried.isEmpty() || storedCount(slotPouch) != 8) {
            throw new IllegalStateException("a carried pill must insert into the slot pouch,"
                    + " carried=" + carried + " stored=" + storedCount(slotPouch));
        }

        // A20.1: the herb filter reads #dragonminez_cultivation:spirit_herbs -
        // a tagged herb inserts end-to-end only when the datapack tag loaded.
        ItemStack materials = new ItemStack(Items.POUCH_MATERIALS.get());
        Slot herbSlot = slotWith(new ItemStack(
                Items.spiritItem("zenkai_lotus").orElseThrow(), 8));
        materials.overrideStackedOnOther(herbSlot, ClickAction.SECONDARY, player);
        if (!herbSlot.getItem().isEmpty() || storedCount(materials) != 8) {
            throw new IllegalStateException("a tagged spirit herb must insert into the"
                    + " materials pouch, slot=" + herbSlot.getItem()
                    + " stored=" + storedCount(materials));
        }

        // ... and the tag did not loosen the rest of the filter.
        Slot wrong = slotWith(new ItemStack(Items.PILL.get(), 4));
        materials.overrideStackedOnOther(wrong, ClickAction.SECONDARY, player);
        if (wrong.getItem().getCount() != 4 || storedCount(materials) != 8) {
            throw new IllegalStateException("a pill must never enter the materials pouch,"
                    + " slot=" + wrong.getItem() + " stored=" + storedCount(materials));
        }

        // A64: oils route into the pill bag (they matched nothing before
        // this ruling) and stay out of the materials pouch.
        Slot oils = slotWith(new ItemStack(Items.OIL_KI.get(), 4));
        pouch.overrideStackedOnOther(oils, ClickAction.SECONDARY, player);
        if (!oils.getItem().isEmpty() || storedCount(pouch) != 20) {
            throw new IllegalStateException("an oil must insert into the pill bag"
                    + " (A64), slot=" + oils.getItem()
                    + " stored=" + storedCount(pouch));
        }
        Slot oilWrong = slotWith(new ItemStack(Items.OIL_DEMONIC.get(), 4));
        materials.overrideStackedOnOther(oilWrong, ClickAction.SECONDARY, player);
        if (oilWrong.getItem().getCount() != 4 || storedCount(materials) != 8) {
            throw new IllegalStateException("an oil must never enter the materials"
                    + " pouch (A64), slot=" + oilWrong.getItem()
                    + " stored=" + storedCount(materials));
        }
        helper.succeed();
    }

    /**
     * M1 stamped and config caps (canons A3.1, A60.3, A71) plus the
     * untouched vanilla extract: the stamped current cap binds first,
     * an unstamped pouch reads the shared config ceiling, a full
     * category swallows the click, an empty slot pulls the stored entry
     * back out whole (A3.3), the tooltip reports the pouch's own
     * capacity (A60.3), and the shared ceiling reaches past 64 while
     * vanilla's bundle weight total stops binding (A71).
     */
    @GameTest(template = "empty")
    public static void pouch_caps_and_extract(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();

        ItemStack stamped = new ItemStack(Items.POUCH_PILL.get());
        stamped.getOrCreateTag().putInt(PouchTags.currentKey(PouchCategory.PILL), 4);
        Slot slot = slotWith(new ItemStack(Items.PILL.get(), 16));
        stamped.overrideStackedOnOther(slot, ClickAction.SECONDARY, player);
        if (storedCount(stamped) != 4 || slot.getItem().getCount() != 12) {
            throw new IllegalStateException("the stamped cap must bind before the stack,"
                    + " stored=" + storedCount(stamped) + " slot=" + slot.getItem());
        }
        // A101.5 + A101.7: held 4 of pool 4 = full bar + locked
        // slots; vanilla's 64 would show a 1px sliver and an open
        // grid (javap: bipush 64 in both display paths).
        if (stamped.getItem().getBarWidth(stamped) != 13) {
            throw new IllegalStateException("held 4 of pool 4 must fill the bar"
                    + " (A101.5), got " + stamped.getItem().getBarWidth(stamped));
        }
        if (!(stamped.getTooltipImage().orElse(null) instanceof BundleTooltip stampedTip)
                || stampedTip.getWeight() != 64) {
            throw new IllegalStateException("held 4 of pool 4 must lock the tooltip"
                    + " slots at weight 64 (A101.7), got "
                    + stamped.getTooltipImage().orElse(null));
        }
        stamped.overrideStackedOnOther(slot, ClickAction.SECONDARY, player);
        if (slot.getItem().getCount() != 12 || storedCount(stamped) != 4) {
            throw new IllegalStateException("a full category must swallow the click,"
                    + " slot=" + slot.getItem() + " stored=" + storedCount(stamped));
        }

        ItemStack plain = new ItemStack(Items.POUCH_PILL.get());
        int ceiling = CultivationConfig.maxCapacity(PouchCategory.PILL);
        Slot stack = slotWith(new ItemStack(Items.PILL.get(), 64));
        plain.overrideStackedOnOther(stack, ClickAction.SECONDARY, player);
        // A71: one offered stack can never exceed its own size; the
        // ceiling itself is pinned by the beyond-64 block below.
        int expected = Math.min(64, ceiling);
        if (storedCount(plain) != expected || stack.getItem().getCount() != 64 - expected) {
            throw new IllegalStateException("an offered stack must insert whole up to"
                    + " its size under the config ceiling " + ceiling + ", stored="
                    + storedCount(plain) + " slot=" + stack.getItem());
        }

        Slot empty = slotWith(ItemStack.EMPTY);
        plain.overrideStackedOnOther(empty, ClickAction.SECONDARY, player);
        // Vanilla removeOne hands back the whole selected entry, untouched (A3.3).
        if (empty.getItem().getCount() != expected || storedCount(plain) != 0) {
            throw new IllegalStateException("the vanilla extract must move the whole"
                    + " stored entry, slot=" + empty.getItem()
                    + " stored=" + storedCount(plain));
        }

        // A60.3: the tooltip reports the pouch's own capacity - the
        // stamped realm/grade floor (A46.2), the config ceiling when
        // unstamped (A39) - never the vanilla hardcoded 64 line.
        ItemStack tabLow = null;
        for (ItemStack row : TabMatrix.pouches()) {
            if (row.getItem() == Items.POUCH_PILL.get()) {
                tabLow = row;
                break;
            }
        }
        if (tabLow == null) {
            throw new IllegalStateException("the matrix must carry a pill pouch row");
        }
        // A89: the row's derived cap normalises on the display ladder
        // its own infusion stamp points at (ki = energy, demonic = body).
        int realms = RealmLadderManager.INSTANCE
                .requireLadder(PouchTags.infusionPath(tabLow)).tiers().size();
        // A101.1: the tooltip reports the ONE pool - the single
        // derived value, not the per-category sum.
        int floorCap = PouchKind.derivedCapacity(
                CultivationConfig.maxCapacity(PouchCategory.BEAN), 1, 1, realms);
        List<Component> display = new ArrayList<>();
        tabLow.getItem().appendHoverText(tabLow, helper.getLevel(), display,
                TooltipFlag.NORMAL);
        if (hasTranslatable(display, "item.minecraft.bundle.fullness")
                || !hasTranslatableArg(display,
                        "gui.dragonminez_cultivation.tooltip.pouchCapacity", "0")
                || !hasTranslatableArg(display,
                        "gui.dragonminez_cultivation.tooltip.pouchCapacity",
                        String.valueOf(floorCap))) {
            throw new IllegalStateException("a stamped pouch must report its derived"
                    + " floor " + floorCap + " without the vanilla 64 line, got "
                    + display);
        }
        display.clear();
        plain.getItem().appendHoverText(plain, helper.getLevel(), display,
                TooltipFlag.NORMAL);
        // A101.1: an unstamped pouch's pool is the ONE config ceiling.
        int configCap = CultivationConfig.maxCapacity(PouchCategory.PILL);
        if (hasTranslatable(display, "item.minecraft.bundle.fullness")
                || !hasTranslatableArg(display,
                        "gui.dragonminez_cultivation.tooltip.pouchCapacity",
                        String.valueOf(configCap))) {
            throw new IllegalStateException("an unstamped pouch must report the config"
                    + " ceiling " + configCap + ", got " + display);
        }

        // A71: ONE shared ceiling for every category of the three
        // pouches, and it must reach past 64.
        int shared = CultivationConfig.maxCapacity(PouchCategory.PILL);
        if (shared <= 64) {
            throw new IllegalStateException("the shared pouch ceiling must exceed 64"
                    + " (canon A71), got " + shared);
        }
        for (PouchCategory category : PouchCategory.values()) {
            if (CultivationConfig.maxCapacity(category) != shared) {
                throw new IllegalStateException("every pouch category must share the"
                        + " one A71 ceiling " + shared + ", but " + category
                        + " reads " + CultivationConfig.maxCapacity(category));
            }
        }

        // Beyond64: two clicks carry a pill pouch past vanilla's 64-
        // weight bundle total - the bypass the ruling exists for.
        ItemStack beyond = new ItemStack(Items.POUCH_PILL.get());
        Slot firstBatch = slotWith(new ItemStack(Items.PILL.get(), 64));
        beyond.overrideStackedOnOther(firstBatch, ClickAction.SECONDARY, player);
        Slot secondBatch = slotWith(new ItemStack(Items.PILL.get(), 10));
        beyond.overrideStackedOnOther(secondBatch, ClickAction.SECONDARY, player);
        int held = Math.min(74, shared);
        if (held <= 64 || storedCount(beyond) != held
                || !secondBatch.getItem().isEmpty()) {
            throw new IllegalStateException("a pouch must accept more than 64 items"
                    + " (A71), stored=" + storedCount(beyond)
                    + " slot=" + secondBatch.getItem());
        }
        display.clear();
        beyond.getItem().appendHoverText(beyond, helper.getLevel(), display,
                TooltipFlag.NORMAL);
        if (!hasTranslatableArg(display,
                "gui.dragonminez_cultivation.tooltip.pouchCapacity",
                String.valueOf(held))) {
            throw new IllegalStateException("the capacity line must report the past-64"
                    + " hold " + held + ", got " + display);
        }
        // A101.5: at held 74 of the shared pool the bar tracks the
        // pool (2px), never vanilla's 64 (which would read FULL at
        // 74 - javap: 1 + 12 * weight / 64, min 13).
        int vanillaWidth = Math.min(1 + 12 * held / 64, 13);
        int poolWidth = Math.min(1 + 12 * held / shared, 13);
        if (beyond.getItem().getBarWidth(beyond) != poolWidth
                || poolWidth == vanillaWidth) {
            throw new IllegalStateException("the bar must read held/pool (" + poolWidth
                    + "), never vanilla's 64 answer (" + vanillaWidth + "), got "
                    + beyond.getItem().getBarWidth(beyond));
        }
        // A101.7: the tooltip weight is pool-scaled - below 64 while
        // the pool has room, so the next slot reads OPEN (vanilla's
        // raw 74 would lock it).
        if (!(beyond.getTooltipImage().orElse(null) instanceof BundleTooltip wideTip)
                || wideTip.getWeight() != held * 64 / shared
                || wideTip.getWeight() >= 64) {
            throw new IllegalStateException("the tooltip weight must be the pool-scaled"
                    + " " + (held * 64 / shared) + " (A101.7), got "
                    + beyond.getTooltipImage().orElse(null));
        }

        // The knob itself stores past-64 values (A71's range): Forge
        // exposes no public range getter, so pin the behaviour - write
        // a non-default past-64 value through the spec and read it back.
        try {
            Field knobField = CultivationConfig.class
                    .getDeclaredField("MAX_POUCH_CAPACITY");
            knobField.setAccessible(true);
            ForgeConfigSpec.IntValue knob =
                    (ForgeConfigSpec.IntValue) knobField.get(null);
            int wasKnob = knob.get();
            try {
                // A79.5: knob writes go through the sticky helper - the
                // FileWatcher race can silently drop a plain set().
                GameTestUtil.setKnobSticky(knob, 512);
                if (knob.get() != 512) {
                    throw new IllegalStateException("the shared knob must store past-64"
                            + " values (A71 range), got " + knob.get());
                }
            } finally {
                GameTestUtil.setKnobSticky(knob, wasKnob);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("the shared pouch knob must be reflectable",
                    e);
        }
        helper.succeed();
    }

    /**
     * The tab matrices (canons A11, A12, A46, A47, A50, A54, A55 +
     * A97): every family x the unified ladder's 12 realms - the pill,
     * oil and pouch families also x the FULL grade band (A55), the
     * five A97 families (cores, herbs, essence, ores, ingots) realm
     * ONLY with no grade key - each row stamped
     * with that family's vocabulary at maximum purity/class plus (for
     * the graded families) the realm+grade-derived capacity (A46.2),
     * and the stamped rows
     * carrying their A50.3 line in its segment
     * colours (A47), with herb names class-free (A50.4a). Seeds stay
     * plain (A54.4), the herb matrix holds the SpiritSpecies set only
     * (A61 reversed the pack-crop expansion), and the five category
     * tabs each show only their own family and chain in the A55 order.
     */
    @GameTest(template = "empty")
    public static void tab_matrices_shape(GameTestHelper helper) {
        int physical = RealmLadderManager.INSTANCE.requireLadder(Track.PHYSICAL)
                .tiers().size();
        int energy = RealmLadderManager.INSTANCE.requireLadder(Track.ENERGY)
                .tiers().size();
        int spiritual = RealmLadderManager.INSTANCE.requireLadder(Track.SPIRITUAL)
                .tiers().size();
        // A103.1: the five families live in the mortal band - their
        // matrices emit realms 1..9, never the divine tail.
        int mortal = Math.min(energy, SpiritRoll.MAX_REALM);
        // A55: one ladder everywhere (12 realms) and, for the pill/oil/
        // pouch families, the FULL grade band - the five A97 families
        // (cores, herbs, essence, ores, ingots) are realm-only now.
        int grades = TabMatrix.GRADE_MAX - TabMatrix.GRADE_MIN + 1;

        // A41/A53 + the senzu follow-up: meditation spans all three
        // paths and the senzu pill its three type-mirrored ladders -
        // both axes x the full grade band (A55).
        List<ItemStack> pills = TabMatrix.pills();
        int expectedPills = 2 * (physical + energy + spiritual) * grades;
        // oil_ki -> energy, oil_demonic -> physical (A37.1).
        List<ItemStack> oils = TabMatrix.oils();
        int expectedOils = (energy + physical) * grades;
        // A55 + A97: cores and herbs split into their own matrices; the
        // core keeps the bloodline axis - five classes per REALM cell
        // (the grade dimension is gone: absent, never 0).
        List<ItemStack> cores = TabMatrix.cores();
        int expectedCores = SpiritRoll.BLOODLINE_CLASSES.size() * mortal;
        // A54.4: the seed species leave the product - one plain
        // row each, carrying neither realm nor grade.
        int seedCount = (int) SpiritSpecies.ALL.stream()
                .filter(SpiritSpecies.Entry::seed).count();
        List<ItemStack> herbs = TabMatrix.herbs();
        int expectedHerbs = (SpiritSpecies.ALL.size() - seedCount) * mortal
                + seedCount;
        int pouchCount = ourItemCount("pouch_");
        List<ItemStack> pouches = TabMatrix.pouches();
        // A89: pouch rows span the ki/body ladders' shared range.
        int expectedPouches = pouchCount * Math.min(physical, energy)
                * grades * 2;
        // A62 + A97.3 + A103.1: eight textured crops x mortal realm
        // (grade dropped, divine tail out); A63: the spirit materials
        // run the same ladder over this environment's sources.
        List<ItemStack> essence = TabMatrix.essence();
        int expectedEssence = SpiritSpecies.ESSENCE_CROPS.size() * mortal;
        int sourceCount = SpiritSources.available().size();
        List<ItemStack> ores = TabMatrix.spiritOres();
        int expectedOres = sourceCount * mortal;
        List<ItemStack> ingots = TabMatrix.spiritIngots();
        int expectedIngots = sourceCount * mortal;

        if (pills.size() != expectedPills || oils.size() != expectedOils
                || cores.size() != expectedCores || herbs.size() != expectedHerbs
                || pouches.size() != expectedPouches
                || essence.size() != expectedEssence
                || ores.size() != expectedOres
                || ingots.size() != expectedIngots) {
            throw new IllegalStateException("matrix sizes must be " + expectedPills + "/"
                    + expectedOils + "/" + expectedCores + "/" + expectedHerbs + "/"
                    + expectedPouches + "/" + expectedEssence + "/" + expectedOres
                    + "/" + expectedIngots + ", got " + pills.size() + "/" + oils.size()
                    + "/" + cores.size() + "/" + herbs.size() + "/" + pouches.size()
                    + "/" + essence.size() + "/" + ores.size() + "/" + ingots.size());
        }
        if (sourceCount < 1) {
            throw new IllegalStateException("vanilla sources must always be"
                    + " available, got " + sourceCount);
        }

        // A55: the full grade band is really present - one cell of the
        // pill matrix carries every grade exactly once.
        boolean[] seenGrade = new boolean[TabMatrix.GRADE_MAX + 1];
        int distinctGrades = 0;
        for (ItemStack row : pills) {
            CompoundTag rowTag = row.getTag();
            if (rowTag != null
                    && "body".equals(rowTag.getString(PillItem.TAG_PILL_PATH))
                    && rowTag.getInt(PouchTags.PILL_REALM) == 1) {
                int cellGrade = rowTag.getInt(AlchemyTintHelper.TAG_SPIRIT_RANK);
                if (cellGrade >= TabMatrix.GRADE_MIN
                        && cellGrade <= TabMatrix.GRADE_MAX
                        && !seenGrade[cellGrade]) {
                    seenGrade[cellGrade] = true;
                    distinctGrades++;
                }
            }
        }
        if (distinctGrades != grades) {
            throw new IllegalStateException("one pill cell must carry all " + grades
                    + " grades exactly once, got " + distinctGrades);
        }

        CompoundTag pillTag = pills.get(0).getTag();
        int pillGrade = pillTag == null ? -1
                : pillTag.getInt(AlchemyTintHelper.TAG_SPIRIT_RANK);
        if (pillTag == null || pillTag.getFloat(AlchemyTintHelper.TAG_PURITY) != 1.0F
                || pillGrade < TabMatrix.GRADE_MIN || pillGrade > TabMatrix.GRADE_MAX
                || pillTag.getInt(PouchTags.PILL_REALM) < 1) {
            throw new IllegalStateException("pill rows must stamp an in-band grade,"
                    + " purity 1.0 and the realm tier, got " + pillTag);
        }
        // A41/A53: meditation rows carry BOTH keys; senzu rows carry
        // THEIR axis instead - senzu_type + pill_type=senzu, never
        // pill_path (the tint maps the type onto the path axis).
        for (ItemStack row : pills) {
            CompoundTag tag = row.getTag();
            if (row.getItem() == Items.PILL_SENZU.get()) {
                if (tag == null || SenzuPillItem.typeOf(row) == null
                        || !PillItem.TYPE_SENZU.equals(
                                tag.getString(PillItem.TAG_PILL_TYPE))
                        || !tag.getString(PillItem.TAG_PILL_PATH).isEmpty()) {
                    throw new IllegalStateException("senzu matrix rows must stamp"
                            + " senzu_type + pill_type=senzu and no pill_path, got "
                            + tag);
                }
            } else if (tag == null
                    || tag.getString(PillItem.TAG_PILL_PATH).isEmpty()
                    || !PillItem.TYPE_MEDITATION.equals(
                            tag.getString(PillItem.TAG_PILL_TYPE))) {
                throw new IllegalStateException("meditation pill rows must"
                        + " stamp pill_path and pill_type=meditation, got "
                        + tag);
            }
        }
        CompoundTag oilTag = oils.get(0).getTag();
        if (oilTag == null || oilTag.getFloat(AlchemyTintHelper.TAG_PURITY) != 1.0F
                || oilTag.getInt(PouchTags.PILL_REALM) < 1) {
            throw new IllegalStateException("oil rows must stamp purity 1.0 and the"
                    + " realm tier, got " + oilTag);
        }

        CompoundTag materialTag = null;
        for (ItemStack row : herbs) {
            CompoundTag tag = row.getTag();
            if (tag != null && tag.contains(SpiritStamps.SOURCE_SPECIES)) {
                materialTag = tag;
                break;
            }
        }
        int materialRealm = materialTag == null ? -1
                : materialTag.getInt(SpiritStamps.REALM_STAGE);
        if (materialTag == null || materialRealm < 1
                || materialRealm > mortal
                || materialTag.contains(SpiritStamps.GRADE)
                || !TabMatrix.TOP_BLOODLINE_CLASS.equals(
                        materialTag.getString(SpiritStamps.BLOODLINE_CLASS))
                || materialTag.getFloat(SpiritStamps.ENERGY_DENSITY) != 1.0F
                || Math.abs(materialTag.getFloat(SpiritStamps.ENERGY_AMOUNT)
                        - Math.min(100.0F * materialRealm,
                                SpiritRoll.MAX_ENERGY_AMOUNT)) > 1.0E-6F) {
            throw new IllegalStateException("material rows must carry issue #2's"
                    + " stamps at top-of-band REALM values with NO grade key"
                    + " (A97), got " + materialTag);
        }

        CompoundTag coreTag = cores.isEmpty() ? null : cores.get(0).getTag();
        String bloodline = coreTag == null ? ""
                : coreTag.getString(SpiritStamps.BLOODLINE_CLASS);
        if (coreTag == null || !SpiritRoll.BLOODLINE_CLASSES.contains(bloodline)
                || coreTag.contains(SpiritStamps.GRADE)
                || coreTag.getInt(SpiritStamps.REALM_STAGE) < 1
                || coreTag.getInt(SpiritStamps.REALM_STAGE) > mortal) {
            throw new IllegalStateException("beast core rows must carry a"
                    + " bloodline x realm stamp and no grade (A97), got "
                    + coreTag);
        }

        for (ItemStack row : pouches) {
            CompoundTag tag = row.getTag();
            int pouchGrade = tag == null ? -1 : tag.getInt(AlchemyTintHelper.TAG_POUCH_GRADE);
            String infusion = tag == null ? "" : tag.getString(AlchemyTintHelper.TAG_INFUSION_TYPE);
            if (pouchGrade < TabMatrix.GRADE_MIN || pouchGrade > TabMatrix.GRADE_MAX
                    || !("KI".equals(infusion) || AlchemyTintHelper.INFUSION_DEMONIC.equals(infusion))
                    || tag.getInt(PouchTags.POUCH_REALM) < 1) {
                throw new IllegalStateException("pouch rows must stamp grade, infusion and"
                        + " the realm tier, got " + tag);
            }
            // A46.2: each held category stamps the realm+grade-derived
            // cap (bounded by config) - never the flat config fallback;
            // unstamped pouches keep reading config (caps_and_extract).
            ResourceLocation rowId = BuiltInRegistries.ITEM.getKey(row.getItem());
            PouchKind kind = PouchKind.of(rowId.toString()).orElseThrow(
                    () -> new IllegalStateException("pouch row without a kind: " + rowId));
            for (PouchCategory category : kind.categories()) {
                int configMax = CultivationConfig.maxCapacity(category);
                // A89: the replica normalises on this row's own ladder.
                int rowRealms = RealmLadderManager.INSTANCE
                        .requireLadder(PouchTags.infusionPath(row)).tiers().size();
                int derived = PouchKind.derivedCapacity(configMax,
                        tag.getInt(PouchTags.POUCH_REALM), pouchGrade, rowRealms);
                if (derived > configMax
                        || tag.getInt(PouchTags.maxKey(category)) != derived
                        || tag.getInt(PouchTags.currentKey(category)) != derived) {
                    throw new IllegalStateException("pouch rows must stamp the derived cap "
                            + derived + " for " + category + ", got max="
                            + tag.getInt(PouchTags.maxKey(category)) + " current="
                            + tag.getInt(PouchTags.currentKey(category)));
                }
            }
        }

        // A54.4: seed rows are PLAIN - one row per seed, neither realm
        // nor grade stamped, no realm/grade lines, COMMON rarity (A16).
        List<String> seedPaths = SpiritSpecies.ALL.stream()
                .filter(SpiritSpecies.Entry::seed)
                .map(entry -> SpiritSpecies.spiritPath(entry.id()))
                .toList();
        int plainRows = 0;
        for (ItemStack row : herbs) {
            if (row.hasTag()) {
                continue;
            }
            plainRows++;
            String path = BuiltInRegistries.ITEM.getKey(row.getItem()).getPath();
            if (!seedPaths.contains(path)) {
                throw new IllegalStateException("only seed rows may be plain"
                        + " (A54.4), got a blank " + path);
            }
            List<Component> seedLines = new ArrayList<>();
            row.getItem().appendHoverText(row, helper.getLevel(), seedLines,
                    TooltipFlag.NORMAL);
            if (hasTranslatable(seedLines,
                    "gui.dragonminez_cultivation.tooltip.stampedRealm")
                    || hasTranslatable(seedLines,
                    "gui.dragonminez_cultivation.tooltip.stampedGrade")) {
                throw new IllegalStateException("a plain seed row must show no"
                        + " realm/grade lines, got " + seedLines);
            }
            if (row.getItem().getRarity(row) != Rarity.COMMON) {
                throw new IllegalStateException("an unstamped seed must read"
                        + " COMMON rarity (A16), got " + row.getItem().getRarity(row));
            }
        }
        if (plainRows != seedCount) {
            throw new IllegalStateException("the matrix must carry exactly " + seedCount
                    + " plain seed rows, got " + plainRows);
        }

        // A55: five category tabs, each showing only its own family.
        CreativeModeTab.ItemDisplayParameters params =
                new CreativeModeTab.ItemDisplayParameters(
                        FeatureFlags.DEFAULT_FLAGS, true,
                        helper.getLevel().registryAccess());

        CreativeModeTab coresTab = Items.BEAST_CORES_TAB.get();
        coresTab.buildContents(params);
        for (ItemStack shown : coresTab.getDisplayItems()) {
            String path = BuiltInRegistries.ITEM.getKey(shown.getItem()).getPath();
            if (!"beast_core".equals(path) || shown.getTag() == null
                    || !shown.getTag().contains(SpiritStamps.REALM_STAGE)) {
                throw new IllegalStateException("the Beast Cores tab must show only"
                        + " stamped cores, found " + path + " " + shown);
            }
        }

        CreativeModeTab herbsTab = Items.SPIRIT_HERBS_TAB.get();
        herbsTab.buildContents(params);
        for (ItemStack shown : herbsTab.getDisplayItems()) {
            String path = BuiltInRegistries.ITEM.getKey(shown.getItem()).getPath();
            boolean seed = seedPaths.contains(path);
            // A61: SpiritSpecies set only; A67 machines ride as PLAIN
            // rows (tab-home FLAGGED; id tiebreak puts them before the
            // seeds), so the stamp pin below skips them.
            boolean machine = path.startsWith("alchemy_");
            if (!(seed || machine || path.startsWith("spirit_"))) {
                throw new IllegalStateException("the Spirit Herbs tab must show only"
                        + " DMZ spirit items and A67 machines, found " + path);
            }
            if (machine) {
                continue;
            }
            if (seed ? shown.hasTag()
                    : (shown.getTag() == null
                            || !shown.getTag().contains(SpiritStamps.REALM_STAGE))) {
                throw new IllegalStateException("herb rows must be stamped and seed"
                        + " rows plain (A54.4), found " + path + " " + shown.getTag());
            }
        }

        CreativeModeTab pillsTab = Items.PILLS_TAB.get();
        pillsTab.buildContents(params);
        boolean blankPill = false;
        boolean blankSenzu = false;
        for (ItemStack shown : pillsTab.getDisplayItems()) {
            String path = BuiltInRegistries.ITEM.getKey(shown.getItem()).getPath();
            if (!"pill".equals(path) && !path.startsWith("pill_")) {
                throw new IllegalStateException("the Pills tab must show only pill"
                        + " items (A55 split the oils off), found " + path);
            }
            if (!shown.hasTag()) {
                blankPill |= "pill".equals(path);
                blankSenzu |= "pill_senzu".equals(path);
            }
        }
        if (blankPill || blankSenzu) {
            throw new IllegalStateException("blank pill rows must not appear (A101.3"
                    + " revokes A24's asymmetry), blankPill=" + blankPill
                    + " blankSenzu=" + blankSenzu);
        }

        CreativeModeTab oilsTab = Items.OILS_TAB.get();
        oilsTab.buildContents(params);
        for (ItemStack shown : oilsTab.getDisplayItems()) {
            String path = BuiltInRegistries.ITEM.getKey(shown.getItem()).getPath();
            if (!path.startsWith("oil_") || shown.getTag() == null
                    || !shown.getTag().contains(AlchemyTintHelper.TAG_PILL_REALM)) {
                throw new IllegalStateException("the Oils tab must show only stamped"
                        + " oil rows (A24), found " + path + " " + shown);
            }
        }

        CreativeModeTab essenceTab = Items.LIQUID_ESSENCE_TAB.get();
        essenceTab.buildContents(params);
        List<String> cropIds = SpiritSpecies.ESSENCE_CROPS.stream()
                .map(SpiritSpecies.Entry::id).toList();
        for (ItemStack shown : essenceTab.getDisplayItems()) {
            String path = BuiltInRegistries.ITEM.getKey(shown.getItem()).getPath();
            CompoundTag tag = shown.getTag();
            if (!"liquid_essence".equals(path) || tag == null
                    || !tag.contains(SpiritStamps.REALM_STAGE)
                    || tag.contains(SpiritStamps.GRADE)
                    || !tag.contains(SpiritStamps.SOURCE_SPECIES)) {
                throw new IllegalStateException("the Liquid Essence tab must show"
                        + " only stamped essence rows with no grade key (A97),"
                        + " found " + path + " " + tag);
            }
            if (!cropIds.contains(tag.getString(SpiritStamps.SOURCE_SPECIES))) {
                throw new IllegalStateException("an essence row must carry one of"
                        + " the eight textured crops (A62.1: never senzu), got "
                        + tag.getString(SpiritStamps.SOURCE_SPECIES));
            }
            // A62: generic name, no bloodline class riding along (A25
            // would prefix the stack from it).
            if (tag.contains(SpiritStamps.BLOODLINE_CLASS)
                    || !"Liquid Essence".equals(shown.getHoverName().getString())) {
                throw new IllegalStateException("essence rows must stay"
                        + " class-free and named Liquid Essence, got tag "
                        + tag + " name " + shown.getHoverName().getString());
            }
        }

        List<String> availableSources = SpiritSources.available().stream()
                .map(SpiritSources.Entry::id).toList();
        List<String> sortedSources = availableSources.stream().sorted().toList();
        CreativeModeTab oresTab = Items.SPIRIT_ORES_TAB.get();
        oresTab.buildContents(params);
        for (ItemStack shown : oresTab.getDisplayItems()) {
            String path = BuiltInRegistries.ITEM.getKey(shown.getItem()).getPath();
            CompoundTag tag = shown.getTag();
            if (!"spirit_ore".equals(path) || tag == null
                    || !tag.contains(SpiritStamps.REALM_STAGE)
                    || !availableSources.contains(
                            tag.getString(SpiritSources.STAMP))) {
                throw new IllegalStateException("the Spirit Ores tab must show"
                        + " only stamped rows over AVAILABLE sources (A63:"
                        + " an absent optional mod has no rows), found " + path
                        + " " + tag);
            }
            if (tag.contains(SpiritStamps.BLOODLINE_CLASS)) {
                throw new IllegalStateException("spirit ore rows must not carry"
                        + " a bloodline class, got " + tag);
            }
        }

        CreativeModeTab ingotsTab = Items.SPIRIT_INGOTS_TAB.get();
        ingotsTab.buildContents(params);
        for (ItemStack shown : ingotsTab.getDisplayItems()) {
            String path = BuiltInRegistries.ITEM.getKey(shown.getItem()).getPath();
            CompoundTag tag = shown.getTag();
            if (!"spirit_ingot".equals(path) || tag == null
                    || !tag.contains(SpiritStamps.REALM_STAGE)
                    || !availableSources.contains(
                            tag.getString(SpiritSources.STAMP))) {
                throw new IllegalStateException("the Spirit Ingots tab must show"
                        + " only stamped rows over available sources, found "
                        + path + " " + tag);
            }
            if (tag.contains(SpiritStamps.BLOODLINE_CLASS)) {
                throw new IllegalStateException("spirit ingot rows must not carry"
                        + " a bloodline class, got " + tag);
            }
        }
        // A76: every ore/ingot row names its counterpart VERBATIM
        // (including IE's "Raw Bauxite"/"Aluminium Ingot" spellings);
        // the NBT stamps are the only stack distinction.
        Map<String, String> oreNames = Map.of(
                "iron", "Raw Iron", "gold", "Raw Gold",
                "copper", "Raw Copper", "lead", "Raw Lead",
                "silver", "Raw Silver", "uranium", "Raw Uranium",
                "aluminum", "Raw Bauxite", "nickel", "Raw Nickel");
        Map<String, String> ingotNames = Map.of(
                "iron", "Iron Ingot", "gold", "Gold Ingot",
                "copper", "Copper Ingot", "lead", "Lead Ingot",
                "silver", "Silver Ingot", "uranium", "Uranium Ingot",
                "aluminum", "Aluminium Ingot", "nickel", "Nickel Ingot");
        requireCounterpartNames(oresTab.getDisplayItems(), oreNames,
                availableSources, "Spirit Ores");
        requireCounterpartNames(ingotsTab.getDisplayItems(), ingotNames,
                availableSources, "Spirit Ingots");

        // The IE gate: without Immersive Engineering its sources are
        // simply absent from both ladders (canon A63, the Apotheosis
        // gem-pouch pattern).
        if (ModList.get().isLoaded("immersiveengineering")
                != availableSources.stream().anyMatch(id -> id.startsWith("ie_"))) {
            throw new IllegalStateException("IE sources must appear iff"
                    + " Immersive Engineering is loaded, sources="
                    + availableSources);
        }

        CreativeModeTab pouchesTab = Items.POUCHES_TAB.get();
        pouchesTab.buildContents(params);
        boolean pouchShown = false;
        int backpackRows = 0;
        for (ItemStack shown : pouchesTab.getDisplayItems()) {
            String path = BuiltInRegistries.ITEM.getKey(shown.getItem()).getPath();
            boolean backpack = "spatial_backpack".equals(path);
            if (!path.startsWith("pouch_") && !backpack) {
                throw new IllegalStateException("the Pouches tab must show only"
                        + " pouches and the backpack (A55), found " + path);
            }
            pouchShown |= path.startsWith("pouch_");
            if (backpack) {
                backpackRows++;
                // A60.2: the spread carries the pouch tint keys; max_storage
                // stays M4b's stamp (the wrapper keeps SBP sizing until then).
                if (shown.getTag() == null
                        || !shown.getTag().contains(AlchemyTintHelper.TAG_POUCH_REALM)
                        || !shown.getTag().contains(AlchemyTintHelper.TAG_POUCH_GRADE)
                        || shown.getTag().getString(
                                AlchemyTintHelper.TAG_INFUSION_TYPE).isEmpty()) {
                    throw new IllegalStateException("backpack rows must carry the"
                            + " pouch tint keys (A60.2), got " + shown.getTag());
                }
            } else if (shown.getTag() == null
                    || !shown.getTag().contains(AlchemyTintHelper.TAG_POUCH_GRADE)) {
                throw new IllegalStateException("pouch rows must all be stamped (A24),"
                        + " found a blank " + path);
            }
        }
        if (!pouchShown) {
            throw new IllegalStateException("the Pouches tab must still show the pouches");
        }
        if ((backpackRows > 0) != Items.SPATIAL_BACKPACK.isPresent()) {
            throw new IllegalStateException("the spatial backpack rows must show iff"
                    + " Sophisticated Backpacks is loaded, rows=" + backpackRows);
        }
        if (Items.SPATIAL_BACKPACK.isPresent()) {
            // A60.2: the full spread (both infusions x ladder x grades)
            // and the renamed display name. A89: the ki/body range.
            int spread = Math.min(physical, energy);
            if (backpackRows != 2 * spread * grades) {
                throw new IllegalStateException("the backpack spread must be 2 x "
                        + spread + " x " + grades + " rows, got " + backpackRows);
            }
            for (ItemStack shown : pouchesTab.getDisplayItems()) {
                if (!"spatial_backpack".equals(
                        BuiltInRegistries.ITEM.getKey(shown.getItem()).getPath())) {
                    continue;
                }
                if (!"Spatial Backpack".equals(shown.getHoverName().getString())) {
                    throw new IllegalStateException("the backpack must be named"
                            + " Spatial Backpack (A60.2), got "
                            + shown.getHoverName().getString());
                }
                break;
            }
        }

        // A60.1: every tab's rows follow the family sort - the walk
        // pins every step, the ends pin the extremes.
        requireTabOrder(coresTab.getDisplayItems(), TabMatrix.CORES_ORDER,
                "Beast Cores");
        requireTabOrder(herbsTab.getDisplayItems(), TabMatrix.HERBS_ORDER,
                "Spirit Herbs");
        requireTabOrder(pillsTab.getDisplayItems(), TabMatrix.PILL_ORDER, "Pills");
        requireTabOrder(oilsTab.getDisplayItems(), TabMatrix.OILS_ORDER, "Oils");
        requireTabOrder(essenceTab.getDisplayItems(), TabMatrix.ESSENCE_ORDER,
                "Liquid Essence");
        requireTabOrder(oresTab.getDisplayItems(), TabMatrix.ORES_ORDER,
                "Spirit Ores");
        requireTabOrder(ingotsTab.getDisplayItems(), TabMatrix.INGOTS_ORDER,
                "Spirit Ingots");
        requireTabOrder(pouchesTab.getDisplayItems(), TabMatrix.POUCHES_ORDER,
                "Pouches");

        // A101: the pill matrix groups TYPE first - every meditation
        // cell precedes every senzu cell (then path, realm, grade).
        boolean seenSenzu = false;
        for (ItemStack row : pillsTab.getDisplayItems()) {
            CompoundTag tag = row.getTag();
            if (tag == null || !tag.contains(PillItem.TAG_PILL_TYPE)) {
                continue;
            }
            boolean senzu = PillItem.TYPE_SENZU.equals(
                    tag.getString(PillItem.TAG_PILL_TYPE));
            if (senzu) {
                seenSenzu = true;
            } else if (seenSenzu) {
                throw new IllegalStateException("A101: a meditation cell must not"
                        + " follow a senzu cell, got " + describe(row));
            }
        }

        // A101.1: same realm + grade => ONE identical pool for every
        // pouch kind (pill vs materials here; the gem pouch registers
        // only with Apotheosis, absent in this environment).
        ItemStack parityPill = rowAt(pouches, Items.POUCH_PILL.get(),
                PouchTags.POUCH_REALM, 5, PouchTags.POUCH_GRADE, 3);
        ItemStack parityMaterials = rowAt(pouches, Items.POUCH_MATERIALS.get(),
                PouchTags.POUCH_REALM, 5, PouchTags.POUCH_GRADE, 3);
        int parityRealms = RealmLadderManager.INSTANCE
                .requireLadder(PouchTags.infusionPath(parityPill)).tiers().size();
        String expectedPool = String.valueOf(PouchKind.derivedCapacity(
                CultivationConfig.maxCapacity(PouchCategory.PILL), 5, 3,
                parityRealms));
        for (ItemStack parityRow : new ItemStack[] {parityPill, parityMaterials}) {
            List<Component> parityLines = new ArrayList<>();
            parityRow.getItem().appendHoverText(parityRow, helper.getLevel(),
                    parityLines, TooltipFlag.NORMAL);
            if (!hasTranslatableArg(parityLines,
                    "gui.dragonminez_cultivation.tooltip.pouchCapacity",
                    expectedPool)) {
                throw new IllegalStateException("A101.1: a matched realm+grade"
                        + " pouch must report the one pool " + expectedPool
                        + ", got " + parityLines);
            }
        }

        // A63 + A97.3: the new tabs open on realm1 (species/source
        // tiebreak) and close on the ladder's top REALM cell - no grade
        // key on any of them.
        ItemStack firstEssence = firstStamped(essenceTab.getDisplayItems());
        CompoundTag essenceFirstTag = firstEssence == null ? null : firstEssence.getTag();
        if (essenceFirstTag == null || firstEssence.getItem() != Items.LIQUID_ESSENCE.get()
                || essenceFirstTag.getInt(SpiritStamps.REALM_STAGE) != 1
                || essenceFirstTag.contains(SpiritStamps.GRADE)
                || !"aura_lily".equals(
                        essenceFirstTag.getString(SpiritStamps.SOURCE_SPECIES))) {
            throw new IllegalStateException("the Liquid Essence tab must open with"
                    + " the aura_lily realm1 row (no grade, A97), got "
                    + essenceFirstTag);
        }
        ItemStack lastEssence = lastStamped(essenceTab.getDisplayItems());
        CompoundTag essenceLastTag = lastEssence == null ? null : lastEssence.getTag();
        if (essenceLastTag == null
                || essenceLastTag.getInt(SpiritStamps.REALM_STAGE) != mortal
                || essenceLastTag.contains(SpiritStamps.GRADE)
                || !"zenkai_lotus".equals(
                        essenceLastTag.getString(SpiritStamps.SOURCE_SPECIES))) {
            throw new IllegalStateException("the Liquid Essence tab must close with"
                    + " the zenkai_lotus realm" + mortal
                    + " cell (no grade, A97), got " + essenceLastTag);
        }
        requireTabOpenClose(oresTab.getDisplayItems(),
                sortedSources.get(0), sortedSources.get(sortedSources.size() - 1),
                mortal, "Spirit Ores");
        requireTabOpenClose(ingotsTab.getDisplayItems(),
                sortedSources.get(0), sortedSources.get(sortedSources.size() - 1),
                mortal, "Spirit Ingots");

        ItemStack firstCore = firstStamped(coresTab.getDisplayItems());
        CompoundTag coreFirstTag = firstCore == null ? null : firstCore.getTag();
        if (coreFirstTag == null
                || !"mortal".equals(
                        coreFirstTag.getString(SpiritStamps.BLOODLINE_CLASS))
                || coreFirstTag.getInt(SpiritStamps.REALM_STAGE) != 1
                || coreFirstTag.contains(SpiritStamps.GRADE)) {
            throw new IllegalStateException("the Beast Cores tab must open with"
                    + " mortal/realm1 and no grade (A97), got " + coreFirstTag);
        }
        ItemStack lastCore = lastStamped(coresTab.getDisplayItems());
        CompoundTag coreLastTag = lastCore == null ? null : lastCore.getTag();
        if (coreLastTag == null
                || !"divine".equals(
                        coreLastTag.getString(SpiritStamps.BLOODLINE_CLASS))
                || coreLastTag.getInt(SpiritStamps.REALM_STAGE) != mortal
                || coreLastTag.contains(SpiritStamps.GRADE)) {
            throw new IllegalStateException("the Beast Cores tab must close with"
                    + " divine/realm" + mortal + " and no grade (A97), got "
                    + coreLastTag);
        }

        ItemStack firstPill = firstStamped(pillsTab.getDisplayItems());
        CompoundTag pillFirstTag = firstPill == null ? null : firstPill.getTag();
        if (pillFirstTag == null || firstPill.getItem() != Items.PILL.get()
                || !"body".equals(pillFirstTag.getString(PillItem.TAG_PILL_PATH))
                || pillFirstTag.getInt(PouchTags.PILL_REALM) != 1
                || pillFirstTag.getInt(PouchTags.SPIRIT_RANK) != 1) {
            throw new IllegalStateException("the Pills tab must open with the"
                    + " meditation body realm1 grade1 row, got " + pillFirstTag);
        }
        ItemStack lastPill = lastStamped(pillsTab.getDisplayItems());
        CompoundTag pillLastTag = lastPill == null ? null : lastPill.getTag();
        if (pillLastTag == null || lastPill.getItem() != Items.PILL_SENZU.get()
                || !"stamina".equals(
                        pillLastTag.getString(SenzuPillItem.TAG_SENZU_TYPE))
                || pillLastTag.getInt(PouchTags.PILL_REALM) != spiritual
                || pillLastTag.getInt(PouchTags.SPIRIT_RANK) != TabMatrix.GRADE_MAX) {
            throw new IllegalStateException("the Pills tab must close with the senzu"
                    + " stamina top cell, got " + pillLastTag);
        }

        ItemStack firstOil = firstStamped(oilsTab.getDisplayItems());
        CompoundTag oilFirstTag = firstOil == null ? null : firstOil.getTag();
        if (oilFirstTag == null || firstOil.getItem() != Items.OIL_DEMONIC.get()
                || oilFirstTag.getInt(PouchTags.PILL_REALM) != 1
                || oilFirstTag.getInt(PouchTags.SPIRIT_RANK) != 1) {
            throw new IllegalStateException("the Oils tab must open with the demonic"
                    + " realm1 grade1 row (physical path first), got " + oilFirstTag);
        }
        ItemStack lastOil = lastStamped(oilsTab.getDisplayItems());
        CompoundTag oilLastTag = lastOil == null ? null : lastOil.getTag();
        if (oilLastTag == null || lastOil.getItem() != Items.OIL_KI.get()
                || oilLastTag.getInt(PouchTags.PILL_REALM) != energy
                || oilLastTag.getInt(PouchTags.SPIRIT_RANK) != TabMatrix.GRADE_MAX) {
            throw new IllegalStateException("the Oils tab must close with the ki"
                    + " top cell, got " + oilLastTag);
        }

        // A67: machines are plain rows and the id tiebreak sorts
        // alchemy_* before spirit_* - the tab opens with the machines,
        // then the blue seed; the pin walks that prefix untagged.
        List<ItemStack> herbDisplay =
                new ArrayList<>(herbsTab.getDisplayItems());
        String[] herbOpenWith = {"alchemy_blast_furnace", "alchemy_furnace",
                "alchemy_smoker", "spirit_senzu_bean_seeds_blue"};
        for (int i = 0; i < herbOpenWith.length; i++) {
            if (i >= herbDisplay.size()) {
                throw new IllegalStateException("the Spirit Herbs tab must"
                        + " open with " + herbOpenWith.length + " plain rows,"
                        + " got " + herbDisplay.size());
            }
            ItemStack row = herbDisplay.get(i);
            String rowPath = BuiltInRegistries.ITEM.getKey(row.getItem()).getPath();
            if (!herbOpenWith[i].equals(rowPath) || row.hasTag()) {
                throw new IllegalStateException("the Spirit Herbs tab must open with the"
                        + " plain " + herbOpenWith[i] + " row, got " + row);
            }
        }
        ItemStack lastHerb = lastStamped(herbsTab.getDisplayItems());
        CompoundTag herbLastTag = lastHerb == null ? null : lastHerb.getTag();
        if (herbLastTag == null
                || herbLastTag.getInt(SpiritStamps.REALM_STAGE) != mortal
                || herbLastTag.contains(SpiritStamps.GRADE)) {
            throw new IllegalStateException("the Spirit Herbs tab must close with the"
                    + " realm" + mortal + " cell and no grade (A97), got "
                    + herbLastTag);
        }
        if (lastHerb == null || !DragonMineZCultivation.MOD_ID.equals(
                BuiltInRegistries.ITEM.getKey(lastHerb.getItem()).getNamespace())) {
            throw new IllegalStateException("the Spirit Herbs tab must close on a DMZ"
                    + " spirit item (A61 - no foreign crop may sort last), got "
                    + lastHerb);
        }

        ItemStack firstPouch = firstStamped(pouchesTab.getDisplayItems());
        CompoundTag pouchFirstTag = firstPouch == null ? null : firstPouch.getTag();
        if (pouchFirstTag == null || firstPouch.getItem() != Items.POUCH_MATERIALS.get()
                || !PouchTags.INFUSION_DEMONIC.equals(
                        pouchFirstTag.getString(AlchemyTintHelper.TAG_INFUSION_TYPE))
                || pouchFirstTag.getInt(PouchTags.POUCH_REALM) != 1
                || pouchFirstTag.getInt(PouchTags.POUCH_GRADE) != 1) {
            throw new IllegalStateException("the Pouches tab must open with the"
                    + " pouch_materials demonic realm1 grade1 row (type axis: gem"
                    + " first but absent here, then material),"
                    + " got " + pouchFirstTag);
        }
        ItemStack lastPouch = lastStamped(pouchesTab.getDisplayItems());
        CompoundTag pouchLastTag = lastPouch == null ? null : lastPouch.getTag();
        if (pouchLastTag == null
                || !PouchTags.INFUSION_KI.equals(
                        pouchLastTag.getString(AlchemyTintHelper.TAG_INFUSION_TYPE))
                || pouchLastTag.getInt(PouchTags.POUCH_REALM)
                        != Math.min(physical, energy)
                || pouchLastTag.getInt(PouchTags.POUCH_GRADE) != TabMatrix.GRADE_MAX) {
            throw new IllegalStateException("the Pouches tab must close with the ki"
                    + " top cell, got " + pouchLastTag);
        }
        if (Items.SPATIAL_BACKPACK.isPresent()
                && !"spatial_backpack".equals(
                        BuiltInRegistries.ITEM.getKey(lastPouch.getItem()).getPath())) {
            throw new IllegalStateException("with SBP loaded the Pouches tab must"
                    + " close on the backpack's ki top cell, got " + lastPouch);
        }

        // A24/A47/A50.3 + A97: the realm-only families (cores, herbs,
        // essence, ores, ingots) show the realm segment alone; the
        // graded families keep the combined realm + grade line (A83).
        Item herb = Items.spiritItem(SpiritSpecies.ALL.get(0).id()).orElseThrow();
        requireRealmLine(rowAtRealm(cores, Items.BEAST_CORE.get(),
                SpiritStamps.REALM_STAGE, 1),
                helper, Track.ENERGY, "beast core rows");
        requireRealmLine(rowAtRealm(herbs, herb,
                SpiritStamps.REALM_STAGE, 1),
                helper, Track.ENERGY, "spirit herb rows");
        int bodyGradeColor = requireRealmGradeLines(pillRow(pills, "body", 1, 1),
                helper, Track.PHYSICAL, "body pill rows");
        int kiGradeColor = requireRealmGradeLines(pillRow(pills, "ki", 1, 1),
                helper, Track.ENERGY, "ki pill rows");
        int spiritGradeColor = requireRealmGradeLines(pillRow(pills, "spirit", 1, 1),
                helper, Track.SPIRITUAL, "spirit pill rows");
        // A83: the SAME stamped grade wears a DIFFERENT colour per
        // path - the tooltip's grade segment reads the path's own
        // ladder, never one shared ramp.
        if (bodyGradeColor == kiGradeColor || kiGradeColor == spiritGradeColor
                || bodyGradeColor == spiritGradeColor) {
            throw new IllegalStateException("A83: grade 1 must colour each path"
                    + " differently, got physical "
                    + Integer.toHexString(bodyGradeColor) + ", energy "
                    + Integer.toHexString(kiGradeColor) + ", spiritual "
                    + Integer.toHexString(spiritGradeColor));
        }
        // The first senzu row is the health type - its type-mirrored
        // ladder is the physical one (ClientColorEvents.senzuPath).
        requireRealmGradeLines(rowAt(pills, Items.PILL_SENZU.get(),
                PouchTags.PILL_REALM, 1, PouchTags.SPIRIT_RANK, 1),
                helper, Track.PHYSICAL, "senzu pill rows");
        requireRealmGradeLines(rowAt(oils, Items.OIL_KI.get(),
                PouchTags.PILL_REALM, 1, PouchTags.SPIRIT_RANK, 1),
                helper, Track.ENERGY, "ki oil rows");
        requireRealmGradeLines(rowAt(oils, Items.OIL_DEMONIC.get(),
                PouchTags.PILL_REALM, 1, PouchTags.SPIRIT_RANK, 1),
                helper, Track.PHYSICAL, "demonic oil rows");
        // A89: a pouch row's ladder follows its own infusion stamp
        // (ki = energy, demonic = body) - never the spiritual one.
        ItemStack pillPouch = rowAt(pouches, Items.POUCH_PILL.get(),
                PouchTags.POUCH_REALM, 1, PouchTags.POUCH_GRADE, 1);
        requireRealmGradeLines(pillPouch, helper,
                PouchTags.infusionPath(pillPouch), "pill pouch rows");
        ItemStack materialsPouch = rowAt(pouches, Items.POUCH_MATERIALS.get(),
                PouchTags.POUCH_REALM, 1, PouchTags.POUCH_GRADE, 1);
        requireRealmGradeLines(materialsPouch, helper,
                PouchTags.infusionPath(materialsPouch), "materials pouch rows");
        // A62/A63 + A97: the refined trio carries the realm-only line
        // on the ki ladder (A36: essence, ores and ingots are
        // energy-path materials like herbs and cores).
        requireRealmLine(rowAtRealm(essence, Items.LIQUID_ESSENCE.get(),
                SpiritStamps.REALM_STAGE, 1),
                helper, Track.ENERGY, "liquid essence rows");
        requireRealmLine(rowAtRealm(ores, Items.SPIRIT_ORE.get(),
                SpiritStamps.REALM_STAGE, 1),
                helper, Track.ENERGY, "spirit ore rows");
        requireRealmLine(rowAtRealm(ingots, Items.SPIRIT_INGOT.get(),
                SpiritStamps.REALM_STAGE, 1),
                helper, Track.ENERGY, "spirit ingot rows");
        String herbName = rowAtRealm(herbs, herb, SpiritStamps.REALM_STAGE, 1)
                .getHoverName().getString();
        for (String prefix : new String[]{"Mortal ", "Spirit ", "Demon ",
                "Holy ", "Divine "}) {
            if (herbName.startsWith(prefix)) {
                throw new IllegalStateException("herb names must drop the bloodline"
                        + " class (A50.4a), got " + herbName);
            }
        }
        List<Component> lines = new ArrayList<>();
        ItemStack blankPillStack = new ItemStack(Items.PILL.get());
        blankPillStack.getItem().appendHoverText(blankPillStack, helper.getLevel(),
                lines, TooltipFlag.NORMAL);
        if (hasTranslatable(lines, "gui.dragonminez_cultivation.tooltip.stampedRealm")) {
            throw new IllegalStateException("a blank pill must not show the realm line");
        }

        // A55 + A63: eight tabs - A63's families sit after Oils
        // (the brief's stated default), Pouches stays the storage tail.
        ResourceLocation beastCoresId = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "beast_cores");
        ResourceLocation spiritHerbsId = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "spirit_herbs");
        ResourceLocation pillsId = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "pills");
        ResourceLocation oilsId = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "oils");
        ResourceLocation essenceId = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "liquid_essence");
        ResourceLocation oresId = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "spirit_ores");
        ResourceLocation ingotsId = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "spirit_ingots");
        if (!Items.BEAST_CORES_TAB.get().tabsBefore.isEmpty()
                || !Items.SPIRIT_HERBS_TAB.get().tabsBefore.contains(beastCoresId)
                || !Items.PILLS_TAB.get().tabsBefore.contains(spiritHerbsId)
                || !Items.OILS_TAB.get().tabsBefore.contains(pillsId)
                || !Items.LIQUID_ESSENCE_TAB.get().tabsBefore.contains(oilsId)
                || !Items.SPIRIT_ORES_TAB.get().tabsBefore.contains(essenceId)
                || !Items.SPIRIT_INGOTS_TAB.get().tabsBefore.contains(oresId)
                || !Items.POUCHES_TAB.get().tabsBefore.contains(ingotsId)) {
            throw new IllegalStateException("the tabs must chain Beast Cores | Spirit"
                    + " Herbs | Pills | Oils | Liquid Essence | Spirit Ores |"
                    + " Spirit Ingots | Pouches, got cores="
                    + Items.BEAST_CORES_TAB.get().tabsBefore + " herbs="
                    + Items.SPIRIT_HERBS_TAB.get().tabsBefore + " pills="
                    + Items.PILLS_TAB.get().tabsBefore + " oils="
                    + Items.OILS_TAB.get().tabsBefore + " essence="
                    + Items.LIQUID_ESSENCE_TAB.get().tabsBefore + " ores="
                    + Items.SPIRIT_ORES_TAB.get().tabsBefore + " ingots="
                    + Items.SPIRIT_INGOTS_TAB.get().tabsBefore + " pouches="
                    + Items.POUCHES_TAB.get().tabsBefore);
        }
        helper.succeed();
    }

    /**
     * A48/A50 + A97.2: layer0 is realm-driven for every family and
     * layer1 is grade-driven (A50.1) for the families that KEEP a
     * grade - real matrix rows at the ladder's floor vs top realm
     * must tint differently on layer0, the three paths never share a
     * colour at one realm, the grade intensity still rides on layer0,
     * and layer1 follows the grade alone (never the realm). The A97
     * families (core, herb, essence) carry the extra grade-9 PIN
     * proof: at any realm they render exactly the grade-9 look.
     */
    @GameTest(template = "empty")
    public static void tint_realm_drives_layer0(GameTestHelper helper) {
        int realms = RealmLadderManager.INSTANCE.requireLadder(Track.SPIRITUAL)
                .tiers().size();
        // A103.1: the five families' rows stop at the mortal band, so
        // their probes read realm 9 as the top - the divine tail has
        // no rows to tint.
        int mortal = Math.min(realms, SpiritRoll.MAX_REALM);
        List<ItemStack> pills = TabMatrix.pills();
        List<ItemStack> oils = TabMatrix.oils();
        List<ItemStack> cores = TabMatrix.cores();
        List<ItemStack> herbs = TabMatrix.herbs();
        List<ItemStack> pouches = TabMatrix.pouches();
        List<ItemStack> essence = TabMatrix.essence();

        // A36: each pill colours by its own path's realm ladder.
        requireRealmDrivesTint(pillColor(pills, Items.PILL.get(), Track.PHYSICAL,
                0, 1, 1), pillColor(pills, Items.PILL.get(), Track.PHYSICAL,
                0, realms, 1), "body pill");
        requireRealmDrivesTint(pillColor(pills, Items.PILL.get(), Track.ENERGY,
                0, 1, 1), pillColor(pills, Items.PILL.get(), Track.ENERGY,
                0, realms, 1), "ki pill");
        requireRealmDrivesTint(pillColor(pills, Items.PILL.get(), Track.SPIRITUAL,
                0, 1, 1), pillColor(pills, Items.PILL.get(), Track.SPIRITUAL,
                0, realms, 1), "spirit pill");

        // Oils follow their infusion path (A37.1: demonic = physical).
        requireRealmDrivesTint(oilColor(oils, Items.OIL_KI.get(), false, 0, 1, 1),
                oilColor(oils, Items.OIL_KI.get(), false, 0, realms, 1), "ki oil");
        requireRealmDrivesTint(oilColor(oils, Items.OIL_DEMONIC.get(), true, 0, 1, 1),
                oilColor(oils, Items.OIL_DEMONIC.get(), true, 0, realms, 1),
                "demonic oil");

        // Cores and herbs ride the ki ladder (A36) - realm drives
        // layer0 with the grade pinned at 9 (A97.2).
        requireRealmDrivesTint(materialColor(cores, Items.BEAST_CORE.get(), 0,
                1), materialColor(cores, Items.BEAST_CORE.get(), 0,
                mortal), "beast core");
        Item herb = Items.spiritItem(SpiritSpecies.ALL.get(0).id()).orElseThrow();
        requireRealmDrivesTint(materialColor(herbs, herb, 0, 1),
                materialColor(herbs, herb, 0, mortal), "spirit herb");

        // Pouches colour by infusion (A37: ki = energy, demonic = physical).
        requireRealmDrivesTint(pouchColor(pouches, Items.POUCH_PILL.get(), 0, 1, 1),
                pouchColor(pouches, Items.POUCH_PILL.get(), 0, realms, 1),
                "pill pouch");
        requireRealmDrivesTint(pouchColor(pouches, Items.POUCH_MATERIALS.get(), 0,
                1, 1), pouchColor(pouches, Items.POUCH_MATERIALS.get(), 0,
                realms, 1), "materials pouch");

        // A62/A63 + A76: essence rides the ki ladder on layer0 (the
        // shared RealmTints bucket) with the grade pinned at 9 (A97.3);
        // ore/ingot register no colour handler at all (A76).
        requireRealmDrivesTint(spiritColor(essence, Items.LIQUID_ESSENCE.get(), 0,
                1), spiritColor(essence, Items.LIQUID_ESSENCE.get(), 0, mortal),
                "liquid essence");

        // The three paths never share a colour at the same realm (A36).
        int physical = pillColor(pills, Items.PILL.get(), Track.PHYSICAL,
                0, 5, 9);
        int energy = pillColor(pills, Items.PILL.get(), Track.ENERGY, 0, 5, 9);
        int spiritual = pillColor(pills, Items.PILL.get(), Track.SPIRITUAL,
                0, 5, 9);
        if (physical == energy || energy == spiritual || physical == spiritual) {
            throw new IllegalStateException("the three paths must tint apart at one realm,"
                    + " got " + Integer.toHexString(physical) + "/"
                    + Integer.toHexString(energy) + "/" + Integer.toHexString(spiritual));
        }

        // The path's grade treatment still rides on top of the realm
        // colour (A35's floor, now owned per path by A83) for the
        // families that KEEP a grade.
        requireGradeDrivesTint(pillColor(pills, Items.PILL.get(), Track.ENERGY,
                0, 5, 1), pillColor(pills, Items.PILL.get(), Track.ENERGY,
                0, 5, 9), "ki pill layer0");
        requireGradeDrivesTint(pouchColor(pouches, Items.POUCH_PILL.get(), 0, 5, 1),
                pouchColor(pouches, Items.POUCH_PILL.get(), 0, 5, 9),
                "pill pouch layer0");

        // A97.2's GRADE-9 PIN - the live proof: at ANY realm the core,
        // herb and essence render exactly the grade-9 look (layer0 the
        // realm colour under the grade-9 treatment, layer1 the swatch).
        int gradeNine = RealmTints.GRADE_MAX;
        for (int realm : new int[] {1, 5, mortal}) {
            if (materialColor(cores, Items.BEAST_CORE.get(), 0, realm)
                    != RealmTints.getRealmColor(Track.ENERGY, realm, gradeNine)) {
                throw new IllegalStateException("core layer0 at realm " + realm
                        + " must wear the grade-9 treatment (A97.2), got "
                        + Integer.toHexString(materialColor(cores,
                                Items.BEAST_CORE.get(), 0, realm)));
            }
            if (materialColor(cores, Items.BEAST_CORE.get(), 1, realm)
                    != RealmTints.getGradeColor(Track.ENERGY, gradeNine)) {
                throw new IllegalStateException("core layer1 at realm " + realm
                        + " must be the grade-9 swatch (A97.2), got "
                        + Integer.toHexString(materialColor(cores,
                                Items.BEAST_CORE.get(), 1, realm)));
            }
            if (materialColor(herbs, herb, 0, realm)
                    != RealmTints.getRealmColor(Track.ENERGY, realm, gradeNine)) {
                throw new IllegalStateException("herb layer0 at realm " + realm
                        + " must wear the grade-9 treatment (A97.2), got "
                        + Integer.toHexString(materialColor(herbs, herb, 0,
                                realm)));
            }
            if (spiritColor(essence, Items.LIQUID_ESSENCE.get(), 0, realm)
                    != RealmTints.getRealmColor(Track.ENERGY, realm, gradeNine)) {
                throw new IllegalStateException("essence layer0 at realm " + realm
                        + " must wear the grade-9 treatment (A97.3), got "
                        + Integer.toHexString(spiritColor(essence,
                                Items.LIQUID_ESSENCE.get(), 0, realm)));
            }
            if (spiritColor(essence, Items.LIQUID_ESSENCE.get(), 1, realm)
                    != RealmTints.getGradeColor(Track.ENERGY, gradeNine)) {
                throw new IllegalStateException("essence layer1 at realm " + realm
                        + " must be the grade-9 swatch (A97.3), got "
                        + Integer.toHexString(spiritColor(essence,
                                Items.LIQUID_ESSENCE.get(), 1, realm)));
            }
        }

        // A50.1: layer1 wears the grade for pills, oils, pouches (the
        // families that keep it).
        requireGradeDrivesTint(pillColor(pills, Items.PILL.get(), Track.ENERGY,
                1, 5, 1), pillColor(pills, Items.PILL.get(), Track.ENERGY,
                1, 5, 9), "ki pill layer1");
        requireGradeDrivesTint(oilColor(oils, Items.OIL_KI.get(), false, 1, 5, 1),
                oilColor(oils, Items.OIL_KI.get(), false, 1, 5, 9), "ki oil layer1");
        requireGradeDrivesTint(pouchColor(pouches, Items.POUCH_PILL.get(), 1, 5, 1),
                pouchColor(pouches, Items.POUCH_PILL.get(), 1, 5, 9),
                "pill pouch layer1");

        // A50.1: layer1 ignores the realm - the grade alone drives it
        // (and for the pinned families the grade-9 constant proves it).
        if (pillColor(pills, Items.PILL.get(), Track.ENERGY, 1, 1, 1)
                != pillColor(pills, Items.PILL.get(), Track.ENERGY, 1, realms, 1)) {
            throw new IllegalStateException("layer1 must follow the grade only, not the"
                    + " realm (A50.1)");
        }
        helper.succeed();
    }

    /**
     * A82: the infusion-path line rides every pouch and the spatial
     * backpack - A37's map (demonic = body path, ki/unstamped = ki
     * path, mirroring the tint default) surfaced as one translatable
     * line whose name segment wears the path colour (aqua for ki,
     * red for body; FLAGGED wording with the owner).
     */
    @GameTest(template = "empty")
    public static void infusion_path_tooltip_lines(GameTestHelper helper) {
        String lineKey = "gui.dragonminez_cultivation.tooltip.infusionPath";
        String kiKey = "gui.dragonminez_cultivation.tooltip.infusion.ki";
        String bodyKey = "gui.dragonminez_cultivation.tooltip.infusion.body";

        // A demonic pouch reads the body path, name in red.
        ItemStack demonic = new ItemStack(Items.POUCH_PILL.get());
        demonic.getOrCreateTag().putString(PouchTags.INFUSION_TYPE,
                PouchTags.INFUSION_DEMONIC);
        demonic.getOrCreateTag().putInt(PouchTags.POUCH_REALM, 1);
        assertInfusionLine(helper, demonic, lineKey, bodyKey, 0xFF5555);

        // A ki pouch reads the ki path, name in aqua.
        ItemStack ki = new ItemStack(Items.POUCH_PILL.get());
        ki.getOrCreateTag().putString(PouchTags.INFUSION_TYPE,
                PouchTags.INFUSION_KI);
        ki.getOrCreateTag().putInt(PouchTags.POUCH_REALM, 1);
        assertInfusionLine(helper, ki, lineKey, kiKey, 0x55FFFF);

        // A89: the realm line rides the row's own display ladder -
        // demonic reads the body ladder, ki reads the ki ladder,
        // never the spiritual one (PouchItem's old pass).
        assertRealmLineTrack(helper, demonic, Track.PHYSICAL);
        assertRealmLineTrack(helper, ki, Track.ENERGY);

        // An unstamped pouch tints ki (AlchemyTintHelper's default),
        // so the line must read ki too - one rule, one answer.
        assertInfusionLine(helper, new ItemStack(Items.POUCH_PILL.get()),
                lineKey, kiKey, 0x55FFFF);

        // The spatial backpack (registered only with SBP loaded) wears
        // the same line; a blank stack reads ki as it tints.
        Item backpack = Items.SPATIAL_BACKPACK.orElseThrow(
                () -> new IllegalStateException(
                        "the spatial backpack must register with SBP loaded"))
                .get();
        assertInfusionLine(helper, new ItemStack(backpack),
                lineKey, kiKey, 0x55FFFF);

        // A82.1: oils wear the line - their item identity IS the
        // infusion (no NBT needed), demonic reads body, ki reads ki.
        assertInfusionLine(helper, new ItemStack(Items.OIL_DEMONIC.get()),
                lineKey, bodyKey, 0xFF5555);
        assertInfusionLine(helper, new ItemStack(Items.OIL_KI.get()),
                lineKey, kiKey, 0x55FFFF);

        // A101.4: a STAMPED backpack wears the realm (grade) line on
        // its infusion ladder (A23.1's stamps) - the line A82 skipped
        // because the backpack is a plain Item, not a StampedItem.
        ItemStack stampedBackpack = rowAt(TabMatrix.spatialBackpackRows(),
                backpack, PouchTags.POUCH_REALM, 4, PouchTags.POUCH_GRADE, 5);
        List<Component> backpackLines = new ArrayList<>();
        stampedBackpack.getItem().appendHoverText(stampedBackpack,
                helper.getLevel(), backpackLines, TooltipFlag.NORMAL);
        Component backpackRealm = findTranslatable(backpackLines,
                "gui.dragonminez_cultivation.tooltip.stampedRealm");
        Component backpackGrade = findTranslatable(backpackLines,
                "gui.dragonminez_cultivation.tooltip.stampedGrade");
        if (backpackRealm == null || backpackGrade == null) {
            throw new IllegalStateException("A101.4: a stamped backpack must show"
                    + " its realm (grade) line, got " + backpackLines);
        }
        if (segmentColor(backpackRealm) != RealmTints.getRealmColor(
                PouchTags.infusionPath(stampedBackpack), 4)) {
            throw new IllegalStateException("A101.4: the backpack's realm segment"
                    + " must wear its infusion ladder's realm-4 colour, got "
                    + backpackRealm);
        }

        // A82.1: pills and beast cores never show it - even fully
        // stamped, their realm/grade lines carry no infusion line.
        ItemStack meditationPill = new ItemStack(Items.PILL.get());
        meditationPill.getOrCreateTag().putString(PillItem.TAG_PILL_PATH,
                PillItem.PATH_KI);
        meditationPill.getOrCreateTag().putInt(PouchTags.PILL_REALM, 1);
        meditationPill.getOrCreateTag().putInt(PouchTags.SPIRIT_RANK, 1);
        assertNoInfusionLine(helper, meditationPill, "a stamped ki pill");
        ItemStack senzu = new ItemStack(Items.PILL_SENZU.get());
        senzu.getOrCreateTag().putString(SenzuPillItem.TAG_SENZU_TYPE,
                SenzuPillItem.TYPE_KI);
        senzu.getOrCreateTag().putInt(PouchTags.PILL_REALM, 1);
        senzu.getOrCreateTag().putInt(PouchTags.SPIRIT_RANK, 1);
        assertNoInfusionLine(helper, senzu, "a stamped senzu pill");
        ItemStack core = new ItemStack(Items.BEAST_CORE.get());
        core.getOrCreateTag().putInt(SpiritStamps.REALM_STAGE, 1);
        assertNoInfusionLine(helper, core, "a stamped beast core");
        helper.succeed();
    }

    /**
     * A82.1's negative pin: the tooltip must carry NO infusion line
     * for this stack (pills and beast cores are out of scope).
     *
     * @param helper the test helper (supplies the level)
     * @param stack the stack that must not show the line
     * @param who the family name for the failure message
     */
    private static void assertNoInfusionLine(GameTestHelper helper,
            ItemStack stack, String who) {
        List<Component> lines = new ArrayList<>();
        stack.getItem().appendHoverText(stack, helper.getLevel(), lines,
                TooltipFlag.NORMAL);
        if (findTranslatable(lines,
                "gui.dragonminez_cultivation.tooltip.infusionPath") != null) {
            throw new IllegalStateException(who
                    + " must show no infusion line (A82.1), got " + lines);
        }
    }

    /**
     * @param helper the test helper (supplies the level)
     * @param stack the stack whose tooltip must carry the line
     * @param lineKey the infusion line's translation key
     * @param nameKey the path name key the line's argument must carry
     * @param nameColor the path colour the name segment must wear
     */
    private static void assertInfusionLine(GameTestHelper helper,
            ItemStack stack, String lineKey, String nameKey, int nameColor) {
        List<Component> lines = new ArrayList<>();
        stack.getItem().appendHoverText(stack, helper.getLevel(), lines,
                TooltipFlag.NORMAL);
        Component line = findTranslatable(lines, lineKey);
        if (line == null) {
            throw new IllegalStateException(
                    "the tooltip must carry the infusion line, got " + lines);
        }
        if (!(line.getContents() instanceof TranslatableContents contents)
                || contents.getArgs().length != 1
                || !(contents.getArgs()[0] instanceof Component name)
                || !(name.getContents() instanceof TranslatableContents nameContents)
                || !nameKey.equals(nameContents.getKey())) {
            throw new IllegalStateException(
                    "the infusion line must name " + nameKey + ", got " + line);
        }
        int color = segmentColor(name);
        if (color != nameColor) {
            throw new IllegalStateException("the path name must wear "
                    + Integer.toHexString(nameColor) + ", got "
                    + Integer.toHexString(color));
        }
    }

    /**
     * A89: the stamped-realm line's colour and name must come from
     * the expected track's ladder - the pouch track rule (ki infusion
     * = energy ladder, demonic = body ladder, never spiritual) made
     * observable at the rendered line.
     *
     * @param helper the test helper (supplies the level)
     * @param stack the realm-stamped stack
     * @param expected the track whose ladder must show
     */
    private static void assertRealmLineTrack(GameTestHelper helper,
            ItemStack stack, Track expected) {
        List<Component> lines = new ArrayList<>();
        stack.getItem().appendHoverText(stack, helper.getLevel(), lines,
                TooltipFlag.NORMAL);
        Component line = findTranslatable(lines,
                "gui.dragonminez_cultivation.tooltip.stampedRealm");
        if (line == null) {
            throw new IllegalStateException(
                    "a realm-stamped pouch must show its realm line");
        }
        int color = segmentColor(line);
        int want = RealmTints.getRealmColor(expected, 1);
        if (color != want) {
            throw new IllegalStateException("the realm line must wear "
                    + expected + "'s realm-1 colour "
                    + Integer.toHexString(want) + ", got "
                    + Integer.toHexString(color));
        }
        if (!(line.getContents() instanceof TranslatableContents contents)
                || contents.getArgs().length != 1
                || !(contents.getArgs()[0] instanceof String name)) {
            throw new IllegalStateException(
                    "the realm line must carry the ladder name, got " + line);
        }
        String wantName = RealmLadderManager.INSTANCE.ladder(expected)
                .map(ladder -> ladder.tiers().get(0).name()).orElse(null);
        if (wantName == null || !wantName.equals(name)) {
            throw new IllegalStateException("the realm line must read "
                    + expected + "'s first tier (" + wantName + "), got "
                    + name);
        }
    }

    private static Slot slotWith(ItemStack stack) {
        return new Slot(new SimpleContainer(stack), 0, 0, 0);
    }

    /** A62/A63 + A97: a refined-family row's tint through the shared helper. */
    private static int spiritColor(List<ItemStack> rows, Item item, int tintIndex,
            int realm) {
        return AlchemyTintHelper.getSpiritTint(rowAtRealm(rows, item,
                SpiritStamps.REALM_STAGE, realm), tintIndex);
    }

    /**
     * @param lines the tooltip lines being asserted on
     * @param key the translation key to look for
     * @return whether any line carries that key (composed lines walk their siblings)
     */
    private static boolean hasTranslatable(List<Component> lines, String key) {
        return findTranslatable(lines, key) != null;
    }

    /**
     * @param lines the tooltip lines being asserted on
     * @param key the translation key to look for
     * @return the segment component carrying that key, null when absent
     */
    private static Component findTranslatable(List<Component> lines, String key) {
        for (Component line : lines) {
            Component found = findTranslatable(line, key);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static Component findTranslatable(Component root, String key) {
        if (root.getContents() instanceof TranslatableContents contents
                && key.equals(contents.getKey())) {
            return root;
        }
        for (Component sibling : root.getSiblings()) {
            Component found = findTranslatable(sibling, key);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    /**
     * @param segment one styled tooltip segment
     * @return its explicit RGB colour, -1 when the segment carries none
     */
    private static int segmentColor(Component segment) {
        TextColor color = segment.getStyle().getColor();
        return color == null ? -1 : color.getValue();
    }

    /**
     * A24/A47/A50.3 + A83: a stamped row must show the ONE combined
     * line - the realm segment coloured by its realm colour, the grade
     * segment by THAT PATH's grade colour.
     *
     * @param row the stamped stack
     * @param helper the test helper (supplies the level)
     * @param track the ladder the family stamps its realm on
     * @param who the family name for the failure message
     * @return the grade segment's colour, so callers can pin that two
     *         paths never share one grade ramp
     */
    private static int requireRealmGradeLines(ItemStack row, GameTestHelper helper,
            Track track, String who) {
        List<Component> lines = new ArrayList<>();
        row.getItem().appendHoverText(row, helper.getLevel(), lines, TooltipFlag.NORMAL);
        String realmKey = "gui.dragonminez_cultivation.tooltip.stampedRealm";
        String gradeKey = "gui.dragonminez_cultivation.tooltip.stampedGrade";
        Component realmSeg = findTranslatable(lines, realmKey);
        Component gradeSeg = findTranslatable(lines, gradeKey);
        if (realmSeg == null || gradeSeg == null) {
            throw new IllegalStateException(who + " must show the combined realm/grade"
                    + " line, got " + lines);
        }
        int realm = StampedItem.realmOf(row);
        int grade = StampedItem.gradeOf(row);
        if (segmentColor(realmSeg) != RealmTints.getRealmColor(track, realm)
                || segmentColor(gradeSeg) != RealmTints.getGradeColor(track, grade)) {
            throw new IllegalStateException(who + " segments must be coloured by their"
                    + " realm/grade values on that path (A83), got " + lines);
        }
        return segmentColor(gradeSeg);
    }

    /**
     * A97: a realm-only family's tooltip - the realm segment coloured
     * by its realm colour, and NO grade segment anywhere (the grade
     * key is absent, never 0, so no {@code stampedGrade} line may
     * render).
     *
     * @param row the stamped realm-only stack
     * @param helper the test helper (supplies the level)
     * @param track the ladder the family stamps its realm on
     * @param who the family name for the failure message
     */
    private static void requireRealmLine(ItemStack row, GameTestHelper helper,
            Track track, String who) {
        List<Component> lines = new ArrayList<>();
        row.getItem().appendHoverText(row, helper.getLevel(), lines, TooltipFlag.NORMAL);
        Component realmSeg = findTranslatable(lines,
                "gui.dragonminez_cultivation.tooltip.stampedRealm");
        if (realmSeg == null) {
            throw new IllegalStateException(who + " must show the realm line, got "
                    + lines);
        }
        if (findTranslatable(lines,
                "gui.dragonminez_cultivation.tooltip.stampedGrade") != null) {
            throw new IllegalStateException(who + " must show NO grade segment"
                    + " (A97: grade removed), got " + lines);
        }
        int realm = StampedItem.realmOf(row);
        if (segmentColor(realmSeg) != RealmTints.getRealmColor(track, realm)) {
            throw new IllegalStateException(who + " realm segment must wear the"
                    + " realm colour, got " + lines);
        }
    }

    /**
     * @param rows the matrix rows
     * @param item the family item
     * @param realmKey the realm stamp key the family carries
     * @param realm the stamped realm to find
     * @param gradeKey the grade stamp key the family carries
     * @param grade the stamped grade to find
     * @return the first row matching every stamp
     */
    private static ItemStack rowAt(List<ItemStack> rows, Item item, String realmKey,
            int realm, String gradeKey, int grade) {
        for (ItemStack row : rows) {
            CompoundTag tag = row.getTag();
            if (row.getItem() == item && tag != null && tag.getInt(realmKey) == realm
                    && tag.getInt(gradeKey) == grade) {
                return row;
            }
        }
        throw new IllegalStateException("no " + item + " row at realm " + realm
                + " grade " + grade);
    }

    /**
     * The realm-only row lookup for the A97 families (herbs, cores,
     * essence, ores, ingots): they carry no grade key at all, so the
     * grade axis of {@link #rowAt} would never match.
     *
     * @param rows the matrix rows
     * @param item the family item
     * @param realmKey the realm stamp key the family carries
     * @param realm the stamped realm to find
     * @return the first row matching the realm stamp, grade-less
     */
    private static ItemStack rowAtRealm(List<ItemStack> rows, Item item,
            String realmKey, int realm) {
        for (ItemStack row : rows) {
            CompoundTag tag = row.getTag();
            if (row.getItem() == item && tag != null
                    && tag.getInt(realmKey) == realm
                    && !tag.contains(SpiritStamps.GRADE)) {
                return row;
            }
        }
        throw new IllegalStateException("no grade-less " + item + " row at realm "
                + realm);
    }

    /** The single pill item's matrix row for a path stamp (canon A41/A53). */
    private static ItemStack pillRow(List<ItemStack> rows, String path,
            int realm, int grade) {
        for (ItemStack row : rows) {
            CompoundTag tag = row.getTag();
            if (row.getItem() == Items.PILL.get() && tag != null
                    && path.equals(tag.getString(PillItem.TAG_PILL_PATH))
                    && tag.getInt(PouchTags.PILL_REALM) == realm
                    && tag.getInt(PouchTags.SPIRIT_RANK) == grade) {
                return row;
            }
        }
        throw new IllegalStateException("no pill row for path " + path
                + " realm " + realm + " grade " + grade);
    }

    /**
     * A48: layer0 must change when only the realm changes.
     *
     * @param lowRealm the tint at the ladder's floor realm
     * @param highRealm the tint at the ladder's top realm
     * @param who the family name for the failure message
     */
    private static void requireRealmDrivesTint(int lowRealm, int highRealm, String who) {
        if (lowRealm == highRealm) {
            throw new IllegalStateException(who + " layer0 must change with the realm,"
                    + " both " + Integer.toHexString(lowRealm));
        }
    }

    /**
     * A35/A48 + A83: the path's grade treatment must still ride on top
     * of the realm colour.
     *
     * @param floorGrade the tint at grade 1
     * @param ceilingGrade the tint at grade 9
     * @param who the family name for the failure message
     */
    private static void requireGradeDrivesTint(int floorGrade, int ceilingGrade,
                                               String who) {
        if (floorGrade == ceilingGrade) {
            throw new IllegalStateException(who + " layer0 must still ride the grade"
                    + " treatment, both " + Integer.toHexString(floorGrade));
        }
    }

    /** A48/A50: a pill row's tint on its own path's ladder (A36). */
    private static int pillColor(List<ItemStack> rows, Item item, Track path,
            int tintIndex, int realm, int grade) {
        return AlchemyTintHelper.getPillTint(rowAt(rows, item, PouchTags.PILL_REALM,
                realm, PouchTags.SPIRIT_RANK, grade), tintIndex, path);
    }

    /** A48/A50: an oil row's tint on its infusion path (A37.1: demonic = physical). */
    private static int oilColor(List<ItemStack> rows, Item item, boolean demonic,
            int tintIndex, int realm, int grade) {
        return AlchemyTintHelper.getOilTint(rowAt(rows, item, PouchTags.PILL_REALM,
                realm, PouchTags.SPIRIT_RANK, grade), tintIndex, demonic);
    }

    /** A48/A50 + A97: a carrier row's tint - the core through its model, the herb shared (realm only, grade pinned 9). */
    private static int materialColor(List<ItemStack> rows, Item item, int tintIndex,
            int realm) {
        ItemStack row = rowAtRealm(rows, item, SpiritStamps.REALM_STAGE, realm);
        return item == Items.BEAST_CORE.get()
                ? BeastCoreTintHelper.getTint(row, tintIndex)
                : AlchemyTintHelper.getHerbTint(row, tintIndex);
    }

    /** A48/A50: a pouch row's tint on its infusion path (A37). */
    private static int pouchColor(List<ItemStack> rows, Item item, int tintIndex,
            int realm, int grade) {
        return AlchemyTintHelper.getPouchTint(rowAt(rows, item, PouchTags.POUCH_REALM,
                realm, PouchTags.POUCH_GRADE, grade), tintIndex);
    }

    /**
     * @param lines the tooltip lines being asserted on
     * @param key the translation key to look for
     * @param arg the rendered argument a line must carry
     * @return whether a line with that key carries the argument
     */
    private static boolean hasTranslatableArg(List<Component> lines, String key,
                                              String arg) {
        Component found = findTranslatable(lines, key);
        if (found == null
                || !(found.getContents() instanceof TranslatableContents contents)) {
            return false;
        }
        for (Object value : contents.getArgs()) {
            if (String.valueOf(value).equals(arg)) {
                return true;
            }
        }
        return false;
    }

    /**
     * @param display the tab's display items in order
     * @return the first row that carries a stamp, null when none does
     */
    private static ItemStack firstStamped(Collection<ItemStack> display) {
        for (ItemStack row : display) {
            if (row.hasTag()) {
                return row;
            }
        }
        return null;
    }

    /**
     * @param display the tab's display items in order
     * @return the last row that carries a stamp, null when none does
     */
    private static ItemStack lastStamped(Collection<ItemStack> display) {
        ItemStack last = null;
        for (ItemStack row : display) {
            if (row.hasTag()) {
                last = row;
            }
        }
        return last;
    }

    /**
     * A60.1: the tab's rows follow the family's sort keys - every step
     * along the display stays non-decreasing (plain rows carry no keys
     * and sort first; List.sort is stable, so equal keys keep
     * insertion order).
     *
     * @param display the tab's display items in order
     * @param order the comparator the tab sorts with
     * @param who the tab name for the failure message
     */
    private static void requireTabOrder(Collection<ItemStack> display,
            Comparator<ItemStack> order, String who) {
        ItemStack previous = null;
        for (ItemStack row : display) {
            if (previous != null && order.compare(previous, row) > 0) {
                throw new IllegalStateException("the " + who + " tab must follow the"
                        + " A60.1 sort, but " + describe(previous) + " precedes "
                        + describe(row));
            }
            previous = row;
        }
    }

    /**
     * A63 + A97: a source-keyed tab's open/close cells - realm1 on
     * the alphabetically first source, the ladder's top cell on the
     * last (the source string is the family's deterministic tiebreak),
     * with NO grade key anywhere.
     *
     * @param display the tab's display items in order
     * @param firstSource the source that must open the tab
     * @param lastSource the source that must close it
     * @param topRealm the ladder's top realm
     * @param who the tab name for the failure message
     */
    private static void requireTabOpenClose(Collection<ItemStack> display,
            String firstSource, String lastSource, int topRealm, String who) {
        ItemStack first = firstStamped(display);
        CompoundTag firstTag = first == null ? null : first.getTag();
        if (firstTag == null || firstTag.getInt(SpiritStamps.REALM_STAGE) != 1
                || firstTag.contains(SpiritStamps.GRADE)
                || !firstSource.equals(firstTag.getString(SpiritSources.STAMP))) {
            throw new IllegalStateException("the " + who + " tab must open with the "
                    + firstSource + " realm1 row (no grade, A97), got " + firstTag);
        }
        ItemStack last = lastStamped(display);
        CompoundTag lastTag = last == null ? null : last.getTag();
        if (lastTag == null || lastTag.getInt(SpiritStamps.REALM_STAGE) != topRealm
                || lastTag.contains(SpiritStamps.GRADE)
                || !lastSource.equals(lastTag.getString(SpiritSources.STAMP))) {
            throw new IllegalStateException("the " + who + " tab must close with the "
                    + lastSource + " realm" + topRealm + " cell (no grade, A97),"
                    + " got " + lastTag);
        }
    }

    /**
     * A76: a source-keyed tab's rows must each carry their
     * counterpart's exact string, and every available source must
     * appear (an absent optional mod contributes no rows and no
     * expectations).
     *
     * @param display the tab's display items in order
     * @param expected the source id to its verbatim counterpart name
     * @param available the sources this environment carries
     * @param who the tab name for the failure message
     */
    private static void requireCounterpartNames(Collection<ItemStack> display,
            Map<String, String> expected, Collection<String> available,
            String who) {
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (ItemStack row : display) {
            CompoundTag tag = row.getTag();
            if (tag == null) {
                continue;
            }
            String source = tag.getString(SpiritSources.STAMP);
            String want = expected.get(source);
            if (want == null) {
                throw new IllegalStateException(who + " row names an unknown"
                        + " source '" + source + "'");
            }
            if (!want.equals(row.getHoverName().getString())) {
                throw new IllegalStateException(who + " rows must carry the"
                        + " counterpart's verbatim name (A76): source " + source
                        + " must read '" + want + "', got '"
                        + row.getHoverName().getString() + "'");
            }
            seen.add(source);
        }
        if (!seen.equals(new java.util.HashSet<>(available))) {
            throw new IllegalStateException(who + " must show every available"
                    + " source exactly, got " + seen + " vs " + available);
        }
    }

    private static String describe(ItemStack row) {
        CompoundTag tag = row.getTag();
        return BuiltInRegistries.ITEM.getKey(row.getItem())
                + (tag == null ? " plain" : " " + tag);
    }

    private static int storedCount(ItemStack pouch) {
        TooltipComponent view = pouch.getTooltipImage().orElse(null);
        if (!(view instanceof BundleTooltip tooltip)) {
            return -1;
        }
        int stored = 0;
        for (ItemStack entry : tooltip.getItems()) {
            stored += entry.getCount();
        }
        return stored;
    }

    private static int ourItemCount(String pathPrefix) {
        int count = 0;
        for (ResourceLocation id : ForgeRegistries.ITEMS.getKeys()) {
            if (id.getNamespace().equals(DragonMineZCultivation.MOD_ID)
                    && id.getPath().startsWith(pathPrefix)) {
                count++;
            }
        }
        return count;
    }
}
//?}
