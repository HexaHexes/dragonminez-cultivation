//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import java.util.ArrayList;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BundleItem;
import net.minecraftforge.common.util.FakePlayer;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.bitwisemadness.dragonminezcultivation.pills.SenzuPillItem;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.bitwisemadness.dragonminezcultivation.alchemy.AlchemyFamily;
import org.bitwisemadness.dragonminezcultivation.alchemy.AlchemyManager;
import org.bitwisemadness.dragonminezcultivation.focus.AspectCatalog;
import org.bitwisemadness.dragonminezcultivation.focus.FocusOptions;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.LoaderAccess;
import org.bitwisemadness.dragonminezcultivation.item.PouchKind;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.bitwisemadness.dragonminezcultivation.block.AlchemyBlastFurnaceBlockEntity;
import org.bitwisemadness.dragonminezcultivation.block.AlchemyFurnaceBlockEntity;
import org.bitwisemadness.dragonminezcultivation.block.AlchemyMachine;
import org.bitwisemadness.dragonminezcultivation.block.AlchemySmokerBlockEntity;
import net.minecraft.world.level.block.Block;
import org.bitwisemadness.dragonminezcultivation.registry.BlockEntities;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.EntityBlock;
import org.bitwisemadness.dragonminezcultivation.registry.Items;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.core.NonNullList;
import java.util.Optional;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import org.bitwisemadness.dragonminezcultivation.recipe.RefineRecipe;
import org.bitwisemadness.dragonminezcultivation.recipe.RefiningRecipe;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSources;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritStamps;
import net.minecraft.world.inventory.TransientCraftingContainer;

/**
 * Alchemy: family and item registry contracts plus the senzu
 * recipe removals.
 *
 * <p>Keep the {@code expectedTests} count in
 * {@code build.forge.gradle} in sync with the total number of
 * {@code @GameTest} methods in this package, or the harness fails.
 * </p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AlchemyGameTests {

    private AlchemyGameTests() {
    }

    /**
     * The alchemy pane's data backbone (cultivation#1's M4 design, the
     * pane directive): five families load from the datapack in pane
     * order with five-tier ladders, the research state round-trips
     * through NBT, and the focus picker validates against the loaded
     * families - minus the ruling's de-gated research picks (potions,
     * charms, improvements), which leave the picker while the families
     * themselves stay.
     */
    @GameTest(template = "empty")
    public static void alchemy_families_load(GameTestHelper helper) {
        List<AlchemyFamily> families = AlchemyManager.INSTANCE.families();
        String[] expected = {"pills", "improvements", "potions", "charms",
                "growing"};
        if (families.size() != expected.length) {
            throw new IllegalStateException("five alchemy families must load, got "
                    + families.size());
        }
        for (int i = 0; i < expected.length; i++) {
            AlchemyFamily family = families.get(i);
            if (!expected[i].equals(family.id())) {
                throw new IllegalStateException("family order must follow the"
                        + " datapack order, got " + family.id() + " at " + i);
            }
            if (family.tiers().size() != 5) {
                throw new IllegalStateException("family " + family.id()
                        + " must carry five research tiers, got "
                        + family.tiers().size());
            }
        }
        CultivationData data = new CultivationData();
        data.setResearch("pills", 3);
        CultivationData restored = new CultivationData();
        restored.load(data.save());
        if (restored.researchTier("pills") != 3
                || restored.researchTier("charms") != 0) {
            throw new IllegalStateException("research must round-trip through NBT"
                    + " (pills=" + restored.researchTier("pills") + " charms="
                    + restored.researchTier("charms") + ")");
        }
        if (!FocusOptions.known("research:pills")
                || !FocusOptions.known("research:growing")
                || !FocusOptions.known("realm:spiritual")
                || !FocusOptions.known("aspect:" + AspectCatalog.KI_PURITY)
                || FocusOptions.known("research:not_a_family")
                || FocusOptions.known("research:potions")
                || FocusOptions.known("research:charms")
                || FocusOptions.known("research:improvements")) {
            throw new IllegalStateException("the focus picker must validate against"
                    + " the loaded families and the plan's option lists, minus the"
                    + " ruling's de-gated research picks");
        }
        // The picker's shape (owner rulings): no groups, no
        // everything, the held item under spirit alone, and the realm
        // option named for what it does.
        List<FocusOptions.Option> physical =
                FocusOptions.optionsFor(Track.PHYSICAL);
        for (FocusOptions.Option option : physical) {
            if (option.id().startsWith("group:")
                    || option.id().startsWith("general:")
                    || option.id().equals("infusion")) {
                throw new IllegalStateException("the physical picker must offer"
                        + " neither groups, everything nor the held item, got "
                        + option.id());
            }
        }
        if (!"gui.dragonminez_cultivation.focus.realm_breakthrough"
                .equals(physical.get(0).labelKey())) {
            throw new IllegalStateException("the realm option must read Realm"
                    + " Breakthrough, got " + physical.get(0).labelKey());
        }
        List<FocusOptions.Option> spiritual =
                FocusOptions.optionsFor(Track.SPIRITUAL);
        boolean heldItem = spiritual.stream()
                .anyMatch(option -> option.id().equals("infusion"));
        if (!heldItem) {
            throw new IllegalStateException("the held item must live under the"
                    + " spiritual menu alone");
        }
        // The ruling: potions, charms and improvements leave the
        // spiritual picker; pills and growing keep their research
        // options, and the families themselves all still load.
        List<String> spiritualIds = spiritual.stream()
                .map(FocusOptions.Option::id).toList();
        if (!spiritualIds.contains("research:pills")
                || !spiritualIds.contains("research:growing")
                || spiritualIds.contains("research:potions")
                || spiritualIds.contains("research:charms")
                || spiritualIds.contains("research:improvements")) {
            throw new IllegalStateException("the spiritual picker must offer only"
                    + " the gated families' research options, got " + spiritualIds);
        }
        // A saved de-gated research id still labels as its family
        // (the family exists), never a missing translation key.
        Component staleResearch = FocusOptions.labelFor("research:potions");
        if (!(staleResearch.getContents() instanceof TranslatableContents potions)
                || !"gui.dragonminez_cultivation.alchemy.potions"
                        .equals(potions.getKey())) {
            throw new IllegalStateException("a saved de-gated research id must"
                    + " fall back to its family label, got " + staleResearch);
        }
        // The sit popup states the focus the way the picker names it.
        Component realmLabel = FocusOptions.labelFor("realm:physical");
        if (!(realmLabel.getContents() instanceof TranslatableContents realm)
                || !"gui.dragonminez_cultivation.focus.realm_breakthrough"
                        .equals(realm.getKey())) {
            throw new IllegalStateException("the popup must name the realm"
                    + " focus Realm Breakthrough, got " + realmLabel);
        }
        Component aspectLabel = FocusOptions.labelFor("aspect:str");
        if (!(aspectLabel.getContents() instanceof TranslatableContents aspect)
                || !"gui.dragonminez_cultivation.focus.aspect.str"
                        .equals(aspect.getKey())) {
            throw new IllegalStateException("the popup must name an aspect"
                    + " focus by its stat name, not a raw id, got "
                    + aspectLabel);
        }
        if (!"not_a_group".equals(
                FocusOptions.labelFor("group:not_a_group").getString())) {
            throw new IllegalStateException("a stale focus id must fall back"
                    + " to plain text, never a translation key");
        }
        helper.succeed();
    }

    /**
     * The alchemy slice's registry contract (canon A41/A41.1): the
     * seven items resolve under our namespace at their pinned stack
     * sizes (64 pills/oils, 1 bundle pouch), the three legacy pill ids
     * are gone from the registry, pouches are BundleItem subclasses
     * (canon A3.3) - with the gem pouch present only while Apotheosis
     * is loaded (A9.1) - and the Cultivation creative tab is
     * registered.
     */
    @GameTest(template = "empty")
    public static void alchemy_items_register(GameTestHelper helper) {
        for (String id : new String[] {
                "pill", "pill_senzu", "oil_ki", "oil_demonic"}) {
            Item item = ForgeRegistries.ITEMS.getValue(
                    new ResourceLocation(DragonMineZCultivation.MOD_ID, id));
            if (item == null || item == net.minecraft.world.item.Items.AIR
                    || item.getMaxStackSize() != 64) {
                throw new IllegalStateException(id
                        + " must register as a 64-stack, got " + item);
            }
        }
        // A62/A63: the refined trio registers as spirit materials
        // (16-stack like every other spirit material, issue #2 - FLAG
        // in the report: 64 was the alternative).
        for (String id : new String[] {
                "liquid_essence", "spirit_ore", "spirit_ingot"}) {
            Item item = ForgeRegistries.ITEMS.getValue(
                    new ResourceLocation(DragonMineZCultivation.MOD_ID, id));
            if (item == null || item == net.minecraft.world.item.Items.AIR
                    || item.getMaxStackSize() != 16) {
                throw new IllegalStateException(id
                        + " must register as a 16-stack, got " + item);
            }
        }
        boolean gemRegisters = PouchKind.registers(PouchKind.GEM, LoaderAccess::isLoaded);
        // A41's clean registry swap: the three per-path ids vanish.
        for (String id : new String[] {
                "pill_body", "pill_ki", "pill_spirit"}) {
            Item item = ForgeRegistries.ITEMS.getValue(
                    new ResourceLocation(DragonMineZCultivation.MOD_ID, id));
            if (item != null && item != net.minecraft.world.item.Items.AIR) {
                throw new IllegalStateException(id
                        + " must no longer register (canon A41), got " + item);
            }
        }
        // A41.1: the senzu pill names itself from its senzu_type stamp.
        Item senzu = ForgeRegistries.ITEMS.getValue(
                new ResourceLocation(DragonMineZCultivation.MOD_ID,
                        "pill_senzu"));
        if (senzu == null || senzu == net.minecraft.world.item.Items.AIR) {
            throw new IllegalStateException(
                    "pill_senzu must register as a 64-stack, got none");
        }
        ItemStack stampedSenzu = new ItemStack(senzu);
        stampedSenzu.getOrCreateTag().putString(
                SenzuPillItem.TAG_SENZU_TYPE, SenzuPillItem.TYPE_HEALTH);
        if (!"Senzu Pill (§cHealth§r)".equals(stampedSenzu.getHoverName().getString())) {
            throw new IllegalStateException("a health-stamped senzu pill must"
                    + " name itself, got " + stampedSenzu.getHoverName().getString());
        }
        if (!"Senzu Pill".equals(new ItemStack(senzu).getHoverName().getString())) {
            throw new IllegalStateException("an unstamped senzu pill must keep"
                    + " the plain name");
        }
        // A49: the senzu pill lists no effect yet - its restore lands
        // with the pill branch (M6).
        List<Component> senzuLines = new ArrayList<>();
        stampedSenzu.getItem().appendHoverText(stampedSenzu,
                helper.getLevel(), senzuLines, TooltipFlag.NORMAL);
        if (!senzuLines.isEmpty()) {
            throw new IllegalStateException("the senzu pill lists no effect"
                    + " until M6, got " + senzuLines);
        }
        for (String id : new String[] {
                "pouch_pill", "pouch_materials", "pouch_gem"}) {
            ResourceLocation key = new ResourceLocation(
                    DragonMineZCultivation.MOD_ID, id);
            // ITEMS is a defaulted registry: getValue answers air for a
            // missing id, so presence must be asked with containsKey.
            boolean present = ForgeRegistries.ITEMS.containsKey(key);
            if ("pouch_gem".equals(id) && !gemRegisters) {
                if (present) {
                    throw new IllegalStateException(
                            "the gem pouch must not register without Apotheosis (A9.1)");
                }
                continue;
            }
            Item item = present ? ForgeRegistries.ITEMS.getValue(key) : null;
            if (item == null || !(item instanceof BundleItem)
                    || item.getMaxStackSize() != 1) {
                throw new IllegalStateException(id
                        + " must register as a 1-stack BundleItem, got " + item);
            }
        }
        for (String tab : new String[]{"beast_cores", "spirit_herbs", "pills",
                "oils", "pouches", "liquid_essence", "spirit_ores",
                "spirit_ingots"}) {
            if (!BuiltInRegistries.CREATIVE_MODE_TAB.containsKey(
                    new ResourceLocation(DragonMineZCultivation.MOD_ID, tab))) {
                throw new IllegalStateException(
                        "the " + tab + " creative tab must be registered (A55)");
            }
        }
        helper.succeed();
    }

    /**
     * One 1x1 crafting grid holding exactly the given stack - the
     * shape the refine match requires (one occupied slot, canon A62).
     *
     * @param stack the single input
     * @return the grid
     */
    private static TransientCraftingContainer gridOf(ItemStack stack) {
        // A real menu keeps every constructor parameter non-null
        // (SpotBugs' NP rules); the grid itself never moves slots.
        AbstractContainerMenu menu = new AbstractContainerMenu(
                MenuType.CRAFTING, 0) {
            @Override
            public ItemStack quickMoveStack(Player player, int index) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return true;
            }
        };
        return new TransientCraftingContainer(menu, 1, 1,
                NonNullList.of(ItemStack.EMPTY, stack));
    }

    /**
     * @param manager the level's recipe manager
     * @param path the recipe path under our namespace
     * @return that recipe, cast to the refine type
     */
    private static RefineRecipe refineRecipe(RecipeManager manager, String path) {
        Optional<? extends Recipe<?>> recipe = manager.byKey(
                new ResourceLocation(DragonMineZCultivation.MOD_ID, path));
        if (recipe.isEmpty() || !(recipe.get() instanceof RefineRecipe)) {
            throw new IllegalStateException("the " + path + " refine recipe must"
                    + " ship as our serializer, got " + recipe);
        }
        return (RefineRecipe) recipe.get();
    }

    /**
     * A62 + A62.1: THE refining seam - the datapack rows exist and are
     * typed as ours, they answer the crafting-table recipe type, a
     * stamped herb refines 1:1 into essence keeping realm, grade and
     * species (and every other canon stamp but the bloodline class,
     * which would rename the output), the display name stays generic,
     * a senzu bean or a senzu spirit crop NEVER matches, a wrong input
     * matches nothing, and spirit ore refines to spirit ingot keeping
     * its stamps and its {@code source}.
     */
    @GameTest(template = "empty")
    public static void liquid_essence_refine_keeps_stamps(GameTestHelper helper) {
        RecipeManager manager = helper.getLevel().getServer().getRecipeManager();

        // The nine shipped rows (8 crops + the ore/ingot pair) exist,
        // carry our serializer, and answer RecipeType.CRAFTING - the
        // mechanism that puts them in front of a crafting table.
        List<String> shipped = new ArrayList<>();
        for (SpiritSpecies.Entry crop : SpiritSpecies.ESSENCE_CROPS) {
            shipped.add("liquid_essence_" + crop.id());
        }
        shipped.add("spirit_ingot_from_spirit_ore");
        for (String path : shipped) {
            RefineRecipe recipe = refineRecipe(manager, path);
            if (recipe.getType() != RecipeType.CRAFTING) {
                throw new IllegalStateException(path + " must be craftable in a"
                        + " crafting table (RecipeType.CRAFTING), got "
                        + recipe.getType());
            }
            // JEI blind-casts the CRAFTING list to CraftingRecipe; a
            // plain Recipe crashed the pack client (crash-2026-12-18).
            // Read via getClass so SpotBugs cannot prove it statically.
            boolean craftingRecipe = false;
            for (Class<?> iface : recipe.getClass().getInterfaces()) {
                if (iface == CraftingRecipe.class) {
                    craftingRecipe = true;
                }
            }
            if (!craftingRecipe) {
                throw new IllegalStateException(path + " must implement"
                        + " CraftingRecipe for JEI's cast, got "
                        + recipe.getClass().getName());
            }
        }
        if (shipped.size() != SpiritSpecies.ESSENCE_CROPS.size() + 1
                || SpiritSpecies.ESSENCE_CROPS.size() != 8) {
            throw new IllegalStateException("A62/A62.1: exactly eight crop rows"
                    + " plus the ingot row must ship, got " + shipped.size());
        }

        // 1) herb -> essence keeps the canon stamps (A62) minus the
        // grade (A97: a LEGACY grade-stamped input refines to a
        // grade-less output - absent, never 0).
        Item herb = Items.spiritItem("zenkai_lotus").orElseThrow();
        ItemStack input = new ItemStack(herb);
        CompoundTag stamps = input.getOrCreateTag();
        stamps.putInt(SpiritStamps.REALM_STAGE, 5);
        stamps.putInt(SpiritStamps.GRADE, 7);
        stamps.putString(SpiritStamps.SOURCE_SPECIES, "zenkai_lotus");
        stamps.putString(SpiritStamps.BLOODLINE_CLASS, "divine");
        stamps.putFloat(SpiritStamps.ENERGY_AMOUNT, 700.0F);
        stamps.putFloat(SpiritStamps.ENERGY_DENSITY, 1.0F);
        TransientCraftingContainer grid = gridOf(input);
        RefineRecipe essenceRecipe = refineRecipe(manager,
                "liquid_essence_zenkai_lotus");
        if (!essenceRecipe.matches(grid, helper.getLevel())) {
            throw new IllegalStateException("a stamped zenkai lotus must refine");
        }
        ItemStack essence = essenceRecipe.assemble(grid,
                helper.getLevel().registryAccess());
        CompoundTag outTag = essence.getTag();
        if (essence.getItem() != Items.LIQUID_ESSENCE.get() || outTag == null
                || outTag.getInt(SpiritStamps.REALM_STAGE) != 5
                || outTag.contains(SpiritStamps.GRADE)
                || !"zenkai_lotus".equals(
                        outTag.getString(SpiritStamps.SOURCE_SPECIES))
                || Math.abs(outTag.getFloat(SpiritStamps.ENERGY_AMOUNT)
                        - 700.0F) > 1.0E-6F
                || outTag.contains(SpiritStamps.BLOODLINE_CLASS)) {
            throw new IllegalStateException("refining must transfer realm,"
                    + " species and energy but never the bloodline class or"
                    + " the retired grade key (A97), got " + outTag);
        }
        if (!"Liquid Essence".equals(essence.getHoverName().getString())) {
            throw new IllegalStateException("an essence must keep the generic"
                    + " name (A62 flag), got "
                    + essence.getHoverName().getString());
        }

        // 2) A62.1: senzu beans never refine - neither the DMZ bean
        // nor our senzu spirit crop matches ANY shipped row.
        List<ItemStack> senzuInputs = new ArrayList<>();
        ResourceLocation dmzBean = new ResourceLocation("dragonminez",
                "senzu_bean_blue");
        if (ForgeRegistries.ITEMS.containsKey(dmzBean)) {
            Item bean = ForgeRegistries.ITEMS.getValue(dmzBean);
            if (bean != null) {
                senzuInputs.add(new ItemStack(bean));
            }
        }
        senzuInputs.add(new ItemStack(
                Items.spiritItem("senzu_blue").orElseThrow()));
        for (ItemStack senzu : senzuInputs) {
            TransientCraftingContainer senzuGrid = gridOf(senzu);
            for (String path : shipped) {
                if (refineRecipe(manager, path).matches(senzuGrid,
                        helper.getLevel())) {
                    throw new IllegalStateException("senzu input must never"
                            + " refine (A62.1), matched " + path + " for "
                            + senzu);
                }
            }
        }

        // 3) A wrong input matches no refine row at all (the crafting
        // table's no-op) - and no shipped row claims it either.
        TransientCraftingContainer wrong = gridOf(
                new ItemStack(net.minecraft.world.item.Items.COBBLESTONE));
        for (String path : shipped) {
            if (refineRecipe(manager, path).matches(wrong, helper.getLevel())) {
                throw new IllegalStateException("cobblestone must never refine,"
                        + " matched " + path);
            }
        }

        // 4) spirit ore -> spirit ingot keeps the stamps and the source
        // (A63: the same mechanism, the metal art follows the source);
        // the legacy grade stamp on the input never crosses (A97).
        ItemStack ore = new ItemStack(Items.SPIRIT_ORE.get());
        CompoundTag oreStamps = ore.getOrCreateTag();
        oreStamps.putInt(SpiritStamps.REALM_STAGE, 3);
        oreStamps.putInt(SpiritStamps.GRADE, 9);
        oreStamps.putString(SpiritSources.STAMP, "iron");
        oreStamps.putFloat(SpiritStamps.ENERGY_AMOUNT, 900.0F);
        TransientCraftingContainer oreGrid = gridOf(ore);
        RefineRecipe ingotRecipe =
                refineRecipe(manager, "spirit_ingot_from_spirit_ore");
        if (!ingotRecipe.matches(oreGrid, helper.getLevel())) {
            throw new IllegalStateException("a stamped spirit ore must refine");
        }
        ItemStack ingot = ingotRecipe.assemble(oreGrid,
                helper.getLevel().registryAccess());
        CompoundTag ingotTag = ingot.getTag();
        if (ingot.getItem() != Items.SPIRIT_INGOT.get() || ingotTag == null
                || ingotTag.getInt(SpiritStamps.REALM_STAGE) != 3
                || ingotTag.contains(SpiritStamps.GRADE)
                || !"iron".equals(ingotTag.getString(SpiritSources.STAMP))
                || ingotTag.contains(SpiritStamps.BLOODLINE_CLASS)) {
            throw new IllegalStateException("ore refining must keep realm and"
                    + " source and drop the retired grade key (A97), got "
                    + ingotTag);
        }
        // A76: the refined ingot names its counterpart verbatim.
        if (!"Iron Ingot".equals(ingot.getHoverName().getString())) {
            throw new IllegalStateException("a refined ingot must name its"
                    + " counterpart verbatim (A76), got "
                    + ingot.getHoverName().getString());
        }
        helper.succeed();
    }

    /**
     * M3a recipe removals (canon A4.3 + A3.2, A42/A42.1): the senzu bag
     * and bean recipe ids are absent from the loaded RecipeManager
     * because our {@code forge:false} override shadows DMZ's file -
     * while DMZ's data is demonstrably present, proven by the kept seed
     * recipes and the bean-consuming hermit_fern recipe still loading
     * (selective removal, not a missing namespace).
     */
    @GameTest(template = "empty")
    public static void senzu_recipes_removed(GameTestHelper helper) {
        RecipeManager manager = helper.getLevel().getServer().getRecipeManager();
        String[] removed = {
            "senzu_bean_bag",
            "senzu_bean_from_colors"
        };
        for (String id : removed) {
            if (manager.byKey(new ResourceLocation("dragonminez", id)).isPresent()) {
                throw new IllegalStateException("stock senzu recipe must be removed: " + id);
            }
        }
        // Canon A42.1: the seed recipes stay loaded.
        String[] kept = {
            "senzu_bean_seeds_blue",
            "senzu_bean_seeds_red",
            "senzu_bean_seeds_yellow"
        };
        for (String id : kept) {
            if (manager.byKey(new ResourceLocation("dragonminez", id)).isEmpty()) {
                throw new IllegalStateException("senzu seed recipe must stay loaded: " + id);
            }
        }
        if (manager.byKey(new ResourceLocation("dragonminez", "hermit_fern")).isEmpty()) {
            throw new IllegalStateException("DMZ's bean-consuming recipes must stay loaded"
                    + " (hermit_fern absent - is DMZ's datapack present at all?)");
        }
        helper.succeed();
    }

    // ===== Canon A67: the three alchemy refining machines =====

    /**
     * All three machines register, keep the furnace facing/lit state
     * (so the inherited placement, particles and lit blockstate work),
     * host their own block entity type behind the AlchemyMachine seam,
     * expose their A86.1 panel texture id and wire a server ticker -
     * the ticker is the seam vanilla's type check would otherwise
     * close.
     *
     * @param helper the game test helper
     */
    @GameTest(template = "empty")
    public static void alchemy_machines_registered(GameTestHelper helper) {
        BlockPos pos = new BlockPos(0, 0, 0);
        String[] paths = {"alchemy_furnace", "alchemy_blast_furnace",
                "alchemy_smoker"};
        // A86.1: the panel file is also the widget-derivation base in
        // the renderBg mixin, so the blast panel is alchemy_blast.png
        // while the block id keeps its A67 name (..._blast_furnace)
        String[] guis = {"alchemy_furnace", "alchemy_blast",
                "alchemy_smoker"};
        for (int i = 0; i < paths.length; i++) {
            String path = paths[i];
            Block block = alchemyBlock(path);
            helper.setBlock(pos, block);
            BlockState state = helper.getBlockState(pos);
            if (!state.hasProperty(AbstractFurnaceBlock.FACING)
                    || !state.hasProperty(AbstractFurnaceBlock.LIT)) {
                throw new IllegalStateException(path
                        + " lost the furnace facing/lit state properties");
            }
            BlockEntity entity = helper.getBlockEntity(pos);
            if (!(entity instanceof AlchemyMachine machine)) {
                throw new IllegalStateException(path
                        + " does not host an AlchemyMachine block entity");
            }
            if (entity.getType() != alchemyType(path)) {
                throw new IllegalStateException(path + " hosts block entity "
                        + entity.getType() + " instead of its own type");
            }
            String want = "textures/gui/container/" + guis[i] + ".png";
            if (!machine.guiTexture().getPath().equals(want)) {
                throw new IllegalStateException(path + " GUI panel is "
                        + machine.guiTexture() + ", want " + want);
            }
            if (((EntityBlock) block).getTicker(helper.getLevel(), state,
                    alchemyType(path)) == null) {
                throw new IllegalStateException(path + " has no server ticker");
            }
        }
        helper.succeed();
    }

    /**
     * The furnace input gate (A67/A62/A62.1): every non-senzu spirit
     * herb passes and everything else - the three senzu crops, their
     * seed mirrors, fuel, oils and our own non-herb items - is refused,
     * both through the machine seam and through the canPlaceItem path
     * the GUI slot and hoppers read.
     *
     * @param helper the game test helper
     */
    @GameTest(template = "empty")
    public static void alchemy_furnace_gates_input(GameTestHelper helper) {
        BlockPos pos = new BlockPos(0, 0, 0);
        helper.setBlock(pos, alchemyBlock("alchemy_furnace"));
        AlchemyFurnaceBlockEntity furnace =
                (AlchemyFurnaceBlockEntity) helper.getBlockEntity(pos);
        for (SpiritSpecies.Entry entry : SpiritSpecies.ALL) {
            boolean herb = !entry.id().startsWith("senzu");
            expectRefines(furnace, spiritStack(entry.id()), herb,
                    "furnace input " + entry.id());
        }
        expectRefines(furnace,
                new ItemStack(net.minecraft.world.item.Items.COAL),
                false, "furnace fuel as input");
        expectRefines(furnace, new ItemStack(Items.OIL_KI.get()),
                false, "furnace oil as input");
        expectRefines(furnace, new ItemStack(Items.BEAST_CORE.get()),
                false, "furnace beast core as input");
        ResourceLocation oreId = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "spirit_ore");
        Item spiritOre = ForgeRegistries.ITEMS.containsKey(oreId)
                ? ForgeRegistries.ITEMS.getValue(oreId) : null;
        if (spiritOre != null) {
            // Membership gate: the spirit materials share the prefix,
            // so the furnace must refuse them even once they exist.
            expectRefines(furnace, new ItemStack(spiritOre), false,
                    "furnace spirit ore");
        }
        helper.succeed();
    }

    /**
     * The blast furnace input gate (A67): herbs and fuel are refused;
     * the spirit ore is accepted exactly when the parallel branch's item
     * exists (FLAG dependency on feature/liquid-essence - absent here,
     * the meaningful assertion is that nothing else slips in).
     *
     * @param helper the game test helper
     */
    @GameTest(template = "empty")
    public static void alchemy_blast_furnace_gates_input(GameTestHelper helper) {
        BlockPos pos = new BlockPos(0, 0, 0);
        helper.setBlock(pos, alchemyBlock("alchemy_blast_furnace"));
        AlchemyBlastFurnaceBlockEntity blast =
                (AlchemyBlastFurnaceBlockEntity) helper.getBlockEntity(pos);
        expectRefines(blast, spiritStack("zenkai_lotus"), false, "blast herb");
        expectRefines(blast, spiritStack("senzu_blue"), false, "blast senzu");
        expectRefines(blast,
                new ItemStack(net.minecraft.world.item.Items.COAL),
                false, "blast fuel as input");
        ResourceLocation oreId = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "spirit_ore");
        Item spiritOre = ForgeRegistries.ITEMS.containsKey(oreId)
                ? ForgeRegistries.ITEMS.getValue(oreId) : null;
        if (spiritOre != null) {
            expectRefines(blast, new ItemStack(spiritOre), true,
                    "blast spirit ore");
        }
        helper.succeed();
    }

    /**
     * The smoker input gate (A67 FLAG: herb refining is the proposal -
     * the canon leaves the smoker's purpose open): herbs pass, senzu
     * crops and their seeds stay excluded, and the spirit ore never
     * enters (it belongs to the blast furnace even when the parallel
     * branch's item exists).
     *
     * @param helper the game test helper
     */
    @GameTest(template = "empty")
    public static void alchemy_smoker_gates_input(GameTestHelper helper) {
        BlockPos pos = new BlockPos(0, 0, 0);
        helper.setBlock(pos, alchemyBlock("alchemy_smoker"));
        AlchemySmokerBlockEntity smoker =
                (AlchemySmokerBlockEntity) helper.getBlockEntity(pos);
        expectRefines(smoker, spiritStack("zenkai_lotus"), true,
                "smoker herb (proposal)");
        expectRefines(smoker, spiritStack("senzu_blue"), false,
                "smoker senzu crop");
        expectRefines(smoker, spiritStack("senzu_bean_seeds_blue"), false,
                "smoker senzu seed");
        ResourceLocation oreId = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "spirit_ore");
        Item spiritOre = ForgeRegistries.ITEMS.containsKey(oreId)
                ? ForgeRegistries.ITEMS.getValue(oreId) : null;
        if (spiritOre != null) {
            expectRefines(smoker, new ItemStack(spiritOre), false,
                    "smoker spirit ore");
        }
        helper.succeed();
    }

    /**
     * The A62/A67 stamping proof: the test-only refining recipe
     * (gametest resources, so this branch needs no production recipe)
     * runs in the alchemy furnace and the output carries the input's
     * realm stage, grade and source species - RefiningRecipe.assemble
     * copies slot 0's stamps recipe-side (canon A98), so the burn path
     * needs no mixin at all. Since alpha.94 the production
     * herb-to-essence recipe (200t) competes for the same input in the
     * same furnace, so the wait covers BOTH cooking times and either
     * winner proves the stamp: whichever recipe the manager picks, its
     * own assemble stamps slot 0 onto its result.
     *
     * @param helper the game test helper
     */
    @GameTest(template = "empty", timeoutTicks = 280)
    public static void alchemy_furnace_stamps_output(GameTestHelper helper) {
        BlockPos pos = new BlockPos(0, 0, 0);
        helper.setBlock(pos, alchemyBlock("alchemy_furnace"));
        AlchemyFurnaceBlockEntity furnace =
                (AlchemyFurnaceBlockEntity) helper.getBlockEntity(pos);
        furnace.setItem(0, stampedHerb(5, 7));
        furnace.setItem(1,
                new ItemStack(net.minecraft.world.item.Items.COAL));
        helper.runAfterDelay(240L, () -> {
            ItemStack output = furnace.getItem(2);
            if (output.isEmpty()) {
                throw new IllegalStateException(
                        "neither competing recipe produced an output");
            }
            boolean bread = output.getItem()
                    == net.minecraft.world.item.Items.BREAD;
            boolean essence = output.getItem()
                    == org.bitwisemadness.dragonminezcultivation.registry
                            .Items.LIQUID_ESSENCE.get();
            if (!bread && !essence) {
                throw new IllegalStateException(
                        "expected the test recipe's bread or the"
                                + " essence refine output, got " + output);
            }
            CompoundTag tag = output.getTag();
            if (tag == null || !tag.contains(SpiritStamps.REALM_STAGE)
                    || tag.contains(SpiritStamps.GRADE)
                    || !tag.contains(SpiritStamps.SOURCE_SPECIES)) {
                throw new IllegalStateException(
                        "refined output lost its stamps or kept the retired"
                                + " grade key (A97): " + tag);
            }
            if (tag.getInt(SpiritStamps.REALM_STAGE) != 5
                    || !"zenkai_lotus".equals(
                            tag.getString(SpiritStamps.SOURCE_SPECIES))) {
                throw new IllegalStateException(
                        "refined output carries the wrong stamps: " + tag);
            }
            helper.succeed();
        });
    }

    /**
     * The A62/A67 merge guard: an already-stamped output in slot 2 with
     * a DIFFERENT realm than the incoming burn must block the burn
     * outright (the tag-strict canBurn comparison - the one redirect
     * canon A98 kept in the mixin), so the input is never consumed and
     * the stacks never merge - vanilla's item-only comparison would
     * grow the output to two mixed-stamp items, which is exactly what
     * this fails on.
     *
     * @param helper the game test helper
     */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void alchemy_furnace_never_merges_stamps(
            GameTestHelper helper) {
        BlockPos pos = new BlockPos(0, 0, 0);
        helper.setBlock(pos, alchemyBlock("alchemy_furnace"));
        AlchemyFurnaceBlockEntity furnace =
                (AlchemyFurnaceBlockEntity) helper.getBlockEntity(pos);
        ItemStack seeded = new ItemStack(
                net.minecraft.world.item.Items.BREAD);
        CompoundTag seedTag = new CompoundTag();
        seedTag.putInt(SpiritStamps.REALM_STAGE, 2);
        seeded.setTag(seedTag);
        furnace.setItem(2, seeded);
        furnace.setItem(0, stampedHerb(5, 7));
        furnace.setItem(1,
                new ItemStack(net.minecraft.world.item.Items.COAL));
        helper.runAfterDelay(60L, () -> {
            ItemStack input = furnace.getItem(0);
            ItemStack output = furnace.getItem(2);
            if (input.isEmpty()) {
                throw new IllegalStateException(
                        "the mismatched output must block the burn");
            }
            if (output.getCount() != 1) {
                throw new IllegalStateException(
                        "different-stamped results merged: " + output);
            }
            CompoundTag tag = output.getTag();
            if (tag == null
                    || tag.getInt(SpiritStamps.REALM_STAGE) != 2) {
                throw new IllegalStateException(
                        "the seeded output changed: " + tag);
            }
            helper.succeed();
        });
    }

    /**
     * Canon A99: our furnaces keep vanilla's accumulation (the
     * javap-cited recipesUsed counts) but pay extraction as SPIRITUAL
     * cultivation XP, never player XP. Two smelts of the production
     * herb row (furnace_aura_lily, experience 0.1) accrue; a
     * hopper-style container extraction pays nothing (vanilla's
     * trigger is FurnaceResultSlot, javap-cited); the player-take
     * seam pays 2 x 0.1 x progressRateMultiplier once, leaves the
     * player's XP untouched, and a second award is a no-op (popped).
     *
     * @param helper the game test helper
     */
    @GameTest(template = "empty", timeoutTicks = 500)
    public static void alchemy_furnace_pays_spiritual_not_player_xp(
            GameTestHelper helper) {
        BlockPos pos = new BlockPos(0, 0, 0);
        helper.setBlock(pos, alchemyBlock("alchemy_furnace"));
        AlchemyFurnaceBlockEntity furnace =
                (AlchemyFurnaceBlockEntity) helper.getBlockEntity(pos);
        ServerPlayer player = new FakePlayer(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "a99-xp-test"));
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve().orElseThrow(() ->
                        new IllegalStateException("CultivationData missing"));
        Item lily = ForgeRegistries.ITEMS.getValue(new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "spirit_aura_lily"));
        if (lily == null) {
            throw new IllegalStateException("missing spirit_aura_lily");
        }
        furnace.setItem(0, new ItemStack(lily, 2));
        furnace.setItem(1,
                new ItemStack(net.minecraft.world.item.Items.COAL));
        double before = data.layerProgress(Track.SPIRITUAL);
        int levelBefore = player.experienceLevel;
        float xpBefore = player.experienceProgress;

        helper.runAfterDelay(440L, () -> {
            ItemStack out = furnace.getItem(2);
            if (out.getCount() != 2) {
                throw new IllegalStateException(
                        "expected exactly two smelts, got " + out.getCount());
            }
            // Hopper path: container-level extraction pays nothing.
            furnace.removeItem(2, out.getCount());
            if (data.layerProgress(Track.SPIRITUAL) != before) {
                throw new IllegalStateException(
                        "hopper-style extraction must not pay spiritual XP");
            }
            // Player take: vanilla's own award seam, re-cast by A99.
            furnace.awardUsedRecipesAndPopExperience(player);
            // The recipe row stores experience as float (0.1f), so the
            // production sum is float-promoted math; A107's speedFactor
            // seam scales it once, through the single reader.
            double expected = GameTestUtil.accrual(player,
                    2 * 0.1F * CultivationConfig.progressRateMultiplier());
            double paid = data.layerProgress(Track.SPIRITUAL) - before;
            if (Math.abs(paid - expected) > 1.0e-6) {
                throw new IllegalStateException(
                        "expected spiritual XP " + expected + ", got "
                                + paid);
            }
            if (player.experienceLevel != levelBefore
                    || player.experienceProgress != xpBefore) {
                throw new IllegalStateException(
                        "our furnaces must never award player XP");
            }
            // One award per accumulation: the counts were popped.
            furnace.awardUsedRecipesAndPopExperience(player);
            if (Math.abs(data.layerProgress(Track.SPIRITUAL) - before
                    - expected) > 1.0e-6) {
                throw new IllegalStateException(
                        "second award must be a no-op");
            }
            helper.succeed();
        });
    }

    /**
     * @param path the block registry path
     * @return the registered alchemy block, never null (fails the test)
     */
    private static Block alchemyBlock(String path) {
        Block block = ForgeRegistries.BLOCKS.getValue(
                new ResourceLocation(DragonMineZCultivation.MOD_ID, path));
        if (block == null) {
            throw new IllegalStateException("missing alchemy block " + path);
        }
        return block;
    }

    /**
     * @param path the block registry path
     * @return that machine's registered block entity type
     */
    private static BlockEntityType<? extends BlockEntity> alchemyType(
            String path) {
        return switch (path) {
            case "alchemy_furnace" -> BlockEntities.ALCHEMY_FURNACE.get();
            case "alchemy_blast_furnace" ->
                    BlockEntities.ALCHEMY_BLAST_FURNACE.get();
            default -> BlockEntities.ALCHEMY_SMOKER.get();
        };
    }

    /**
     * @param speciesId the spirit species id
     * @return that species' spirit item stack (fails the test if the
     *     species has no registered item)
     */
    private static ItemStack spiritStack(String speciesId) {
        return new ItemStack(Items.spiritItem(speciesId)
                .orElseThrow(() -> new IllegalStateException(
                        "missing spirit item " + speciesId)));
    }

    /**
     * @param realmStage the realm stamp to carry
     * @param grade the LEGACY grade stamp to carry - inputs still read
     *     it here on purpose: the transfer paths must prove they drop
     *     it (A97: the output never carries it)
     * @return a zenkai lotus stack carrying exactly those stamps
     */
    private static ItemStack stampedHerb(int realmStage, int grade) {
        ItemStack stack = spiritStack("zenkai_lotus");
        CompoundTag tag = new CompoundTag();
        tag.putInt(SpiritStamps.REALM_STAGE, realmStage);
        tag.putInt(SpiritStamps.GRADE, grade);
        tag.putString(SpiritStamps.SOURCE_SPECIES, "zenkai_lotus");
        stack.setTag(tag);
        return stack;
    }

    /**
     * @param machine the alchemy machine block entity
     * @param stack the candidate input
     * @param expected the verdict both gates must return
     * @param what the assertion label for failures
     */
    private static void expectRefines(BlockEntity machine, ItemStack stack,
            boolean expected, String what) {
        boolean refines = ((AlchemyMachine) machine).refines(stack);
        boolean placeable =
                ((AbstractFurnaceBlockEntity) machine).canPlaceItem(0, stack);
        if (refines != expected || placeable != expected) {
            throw new IllegalStateException(what + ": refines=" + refines
                    + " canPlaceItem=" + placeable + " expected " + expected);
        }
    }

    /**
     * The A81 pivot pin: every machine row answers OUR recipe types (the
     * 8+8+1 datagen ladder plus the gametest-only row) - never a vanilla
     * cooking type - so vanilla furnaces can never refine our herbs and
     * JEI's vanilla categories can never claim our recipes.
     *
     * @param helper the game test helper
     */
    @GameTest(template = "empty")
    public static void alchemy_recipes_answer_our_types(
            GameTestHelper helper) {
        RecipeManager manager =
                helper.getLevel().getServer().getRecipeManager();
        int furnaceRows = manager.getAllRecipesFor(RefiningRecipe.TYPE)
                .size();
        int blastRows = manager.getAllRecipesFor(
                RefiningRecipe.TYPE_BLASTING).size();
        int smokeRows = manager.getAllRecipesFor(RefiningRecipe.TYPE_SMOKING)
                .size();
        if (furnaceRows != 9 || smokeRows != 8 || blastRows != 1) {
            throw new IllegalStateException("our types must carry 9/8/1"
                    + " rows (the 8+8+1 ladder plus the gametest-only"
                    + " row), got " + furnaceRows + "/" + smokeRows + "/"
                    + blastRows);
        }
        java.util.List<ResourceLocation> machineIds = manager
                .getRecipeIds()
                .filter(id -> DragonMineZCultivation.MOD_ID.equals(
                        id.getNamespace())
                        && id.getPath().startsWith("alchemy/"))
                .toList();
        if (machineIds.size() != 18) {
            throw new IllegalStateException("the machine ladder must be"
                    + " 18 recipe ids (17 datagen + 1 gametest), got "
                    + machineIds.size());
        }
        for (ResourceLocation id : machineIds) {
            Recipe<?> recipe = manager.byKey(id).orElseThrow(
                    () -> new IllegalStateException(
                            "machine row vanished: " + id));
            RecipeType<?> type = recipe.getType();
            if (type != RefiningRecipe.TYPE
                    && type != RefiningRecipe.TYPE_BLASTING
                    && type != RefiningRecipe.TYPE_SMOKING) {
                throw new IllegalStateException("machine row " + id
                        + " still answers a vanilla cooking type: " + type);
            }
        }
        helper.succeed();
    }
}
//?}
