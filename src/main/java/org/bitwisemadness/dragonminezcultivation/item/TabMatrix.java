//? if forge {
package org.bitwisemadness.dragonminezcultivation.item;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.pills.PillItem;
import org.bitwisemadness.dragonminezcultivation.pills.SenzuPillItem;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadder;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadderManager;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadderTables;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritRoll;
import org.bitwisemadness.dragonminezcultivation.storage.PouchTags;

/**
 * The creative-tab variant matrices (canons A11, A12, A54, A55): every
 * mapped item expands across the unified ladder - 12 realms x ALL nine
 * grades (A55 supersedes A22's floor/ceiling kept-grade filter) -
 * stamped the way the owner ruled: pills and oils at purity 1.0,
 * pouches in both infusion currencies, spirit carriers at top
 * presentation. The herb half serves the Spirit Herbs tab (A55): our
 * spirit items plus every crop the modpack ships as grab-only stamped
 * rows (A54.3), with the seed species' rows left PLAIN (A54.4).
 *
 * <p>The realm axis reads the loaded realm ladder first (server truth)
 * and falls back to the shipped ladder tables - the datagen source of
 * {@code realms/*.json} - so a client that never loads server datapacks
 * still gets the full matrix. Rows are built fresh per tab build, so a
 * datapack reload is picked up without a restart.</p>
 */
public final class TabMatrix {

    /** The unified grade band (canon A23/A23.1): every family stamps 1-9. */
    public static final int GRADE_MIN = 1;
    public static final int GRADE_MAX = 9;
    /** The top bloodline class matrix rows carry (issue #2's class list). */
    public static final String TOP_BLOODLINE_CLASS = "divine";

    /** SpiritRoll's placeholder derivations: density tops at divine, amount scales per grade. */
    private static final float TOP_ENERGY_DENSITY = 1.0F;
    private static final float ENERGY_PER_GRADE = 100.0F;
    private static final float MAX_PURITY = 1.0F;
    private static final String SPIRIT_PATH_PREFIX = "spirit_";
    private static final String BEAST_CORE_PATH = "beast_core";

    private TabMatrix() {
    }

    /**
     * Appends one pill's or oil's rows (canon A11): its ladder x the
     * full grade band (A55), each stamped with rank, realm and
     * purity 1.0.
     *
     * @param item the pill or oil
     * @param track the ladder its {@code pill_realm} reads; null = unmapped, plain stack only
     * @param output the tab sink
     */
    public static void appendPill(Item item, Track track, CreativeModeTab.Output output) {
        // An unmapped pill/oil keeps its plain stack only (M3a maps the rest).
        if (track != null) {
            alchemyRows(item, track).forEach(output::accept);
        }
    }

    /**
     * Appends one beast core's or spirit herb's rows (canon A12's
     * materials half): the energy ladder x the full grade band (A55)
     * with issue #2's stamps at top presentation.
     *
     * @param item the beast core or spirit herb
     * @param species the source plant for herb items, null when the item carries none
     * @param output the tab sink
     */
    public static void appendMaterial(Item item, String species, CreativeModeTab.Output output) {
        materialRows(item, species).forEach(output::accept);
    }

    /**
     * Appends one pouch's rows (canon A12): the Spirit ladder x the
     * full grade band (A55) in both infusion currencies; every
     * category the pouch holds stamps its realm+grade-derived cap
     * (canon A46.2) so the tab shows progression, not the config
     * fallback.
     *
     * @param item the pouch
     * @param output the tab sink
     */
    public static void appendPouch(Item item, CreativeModeTab.Output output) {
        pouchRows(item).forEach(output::accept);
    }

    /**
     * Every pill's rows, fresh (canons A11 + A41 + A53 + A55): the ONE
     * meditation pill item expands across all three path ladders -
     * realm x the full grade band - each stamped with rank, realm,
     * purity 1.0 and BOTH axis keys: {@code pill_path} (texture,
     * tint, name, effects) and {@code pill_type} = meditation
     * (semantic family data, A53.1 - outside the model chain). The
     * senzu pill follows with ITS axis (A41.1 follow-up): three
     * {@code senzu_type} variants, each on the path ladder its type
     * mirrors, carrying {@code pill_type} = senzu and never
     * {@code pill_path} (the tint maps the type onto the path axis).
     *
     * @return the pill matrix
     */
    public static List<ItemStack> pills() {
        List<ItemStack> rows = new ArrayList<>();
        for (Item item : ourItems(path -> "pill".equals(path))) {
            for (Track path : Track.values()) {
                List<ItemStack> pathRows = alchemyRows(item, path);
                for (ItemStack row : pathRows) {
                    CompoundTag tag = row.getOrCreateTag();
                    tag.putString(PillItem.TAG_PILL_PATH,
                            PillItem.pathId(path));
                    tag.putString(PillItem.TAG_PILL_TYPE,
                            PillItem.TYPE_MEDITATION);
                }
                rows.addAll(pathRows);
            }
        }
        for (Item item : ourItems(path -> "pill_senzu".equals(path))) {
            rows.addAll(senzuRows(item));
        }
        return rows;
    }

    /**
     * The senzu pill's rows (canon A41.1 follow-up): three
     * {@code senzu_type} variants x their mirrored path ladder x the
     * full grade band. The type maps onto the path axis exactly as
     * {@code ClientColorEvents.senzuPath} reads it (health =
     * physical, ki = energy, stamina = spiritual), so each variant's
     * {@code pill_realm} rides the ladder its tint will index.
     *
     * @param item the senzu pill item
     * @return the senzu matrix
     */
    private static List<ItemStack> senzuRows(Item item) {
        List<ItemStack> rows = new ArrayList<>();
        String[] types = {SenzuPillItem.TYPE_HEALTH, SenzuPillItem.TYPE_KI,
                SenzuPillItem.TYPE_STAMINA};
        for (int ordinal = 0; ordinal < types.length; ordinal++) {
            List<ItemStack> typeRows = alchemyRows(item, Track.values()[ordinal]);
            for (ItemStack row : typeRows) {
                CompoundTag tag = row.getOrCreateTag();
                tag.putString(SenzuPillItem.TAG_SENZU_TYPE, types[ordinal]);
                tag.putString(PillItem.TAG_PILL_TYPE, PillItem.TYPE_SENZU);
            }
            rows.addAll(typeRows);
        }
        return rows;
    }

    /**
     * Every oil's rows, fresh (canon A11's oil half).
     *
     * @return the oil matrix
     */
    public static List<ItemStack> oils() {
        List<ItemStack> rows = new ArrayList<>();
        for (Item item : ourItems(path -> path.startsWith("oil_"))) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
            if (id != null) {
                rows.addAll(alchemyRows(item, alchemyTrack(id.getPath())));
            }
        }
        return rows;
    }

    /**
     * Every beast core's rows, fresh (canons A12 + A55): the energy
     * ladder x the full grade band - and the bloodline axis, five
     * class variants per cell, so the tab shows all five art variants
     * through the model predicate.
     *
     * @return the beast core matrix
     */
    public static List<ItemStack> cores() {
        List<ItemStack> rows = new ArrayList<>();
        for (Item item : ourItems(path -> path.equals(BEAST_CORE_PATH))) {
            rows.addAll(materialRows(item, null));
        }
        return rows;
    }

    /**
     * Every spirit herb's rows, fresh (canons A12 + A54.4 + A55): the
     * energy ladder x the full grade band with issue #2's stamps -
     * except the seed species, whose row stays PLAIN: one row, no
     * realm, no grade (canon A54.4).
     *
     * @return the spirit herb matrix
     */
    public static List<ItemStack> herbs() {
        List<ItemStack> rows = new ArrayList<>();
        for (Item item : ourItems(path -> path.startsWith(SPIRIT_PATH_PREFIX))) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
            if (id == null) {
                continue;
            }
            String species = speciesOf(id.getPath());
            rows.addAll(isSeedSpecies(species)
                    ? List.of(new ItemStack(item))
                    : materialRows(item, species));
        }
        return rows;
    }

    /**
     * @param species the species id off a {@code spirit_} path
     * @return whether the species is an item-only seed (A54.4)
     */
    private static boolean isSeedSpecies(String species) {
        return species != null && SpiritSpecies.byId(species)
                .map(SpiritSpecies.Entry::seed)
                .orElse(false);
    }

    /**
     * Every pouch's rows, fresh (canon A12): the Spirit ladder x the
     * full grade band (A55) in both infusion currencies.
     *
     * @return the pouch matrix
     */
    public static List<ItemStack> pouches() {
        List<ItemStack> rows = new ArrayList<>();
        for (Item item : ourItems(path -> path.startsWith("pouch_"))) {
            rows.addAll(pouchRows(item));
        }
        return rows;
    }

    /**
     * A54.3: every crop item the modpack ships, as herb-style stamped
     * rows - grab-only, since none of them has a spirit species (no
     * conversion, no {@code source_species} stamp). Ids absent from the
     * runtime - a pack mod not installed here - are skipped, so a tab
     * only shows what this pack can actually hand over. Fresh survey
     * (A51's crop audit, re-derived from the pack): vanilla five, DMZ's
     * eleven StatCropBlock harvests, FarmersDelight four, hemp from IE
     * AND nirvana, both CocktailsDelight grapes, Dungeons Delight's
     * rotbulb = 25 crops.
     */
    public static final List<String> PACK_CROPS = List.of(
            "minecraft:wheat", "minecraft:carrot", "minecraft:potato",
            "minecraft:beetroot", "minecraft:torchflower",
            "dragonminez:zenkai_lotus", "dragonminez:aura_lily",
            "dragonminez:hermit_fern", "dragonminez:kaioshin_fruit",
            "dragonminez:katchin_sprout", "dragonminez:meteor_flower",
            "dragonminez:namek_moss", "dragonminez:oozaru_root",
            "dragonminez:senzu_bean_blue", "dragonminez:senzu_bean_red",
            "dragonminez:senzu_bean_yellow",
            "farmersdelight:cabbage", "farmersdelight:onion",
            "farmersdelight:tomato", "farmersdelight:rice",
            "immersiveengineering:hemp", "nirvana:hemp",
            "brewincompatdelight:red_grapes",
            "brewincompatdelight:white_grapes",
            "dungeonsdelight:rotbulb");

    /**
     * The pack-crop rows whose items resolve in this runtime (A54.3),
     * for the Spirit Herbs tab's tail.
     *
     * @return every resolved pack crop's stamped rows
     */
    public static List<ItemStack> packCropRows() {
        List<ItemStack> rows = new ArrayList<>();
        for (String id : PACK_CROPS) {
            ResourceLocation key = new ResourceLocation(id);
            if (!ForgeRegistries.ITEMS.containsKey(key)) {
                continue;
            }
            Item item = ForgeRegistries.ITEMS.getValue(key);
            if (item != null) {
                rows.addAll(packCropRows(item));
            }
        }
        return rows;
    }

    /**
     * Appends the pack-crop rows to the tab sink (A54.3): the Spirit
     * Herbs tab's tail runs outside the namespace scan.
     *
     * @param output the tab sink
     */
    public static void appendPackCrops(CreativeModeTab.Output output) {
        packCropRows().forEach(output::accept);
    }

    /** Herb-shaped rows for one pack crop: full stamps, minus the species key. */
    private static List<ItemStack> packCropRows(Item item) {
        List<ItemStack> rows = new ArrayList<>();
        int realms = realmCount(Track.ENERGY);
        for (int realm = 1; realm <= realms; realm++) {
            for (int grade = GRADE_MIN; grade <= GRADE_MAX; grade++) {
                rows.add(materialRow(item, realm, grade, TOP_BLOODLINE_CLASS, null));
            }
        }
        return rows;
    }

    /**
     * The realm axis length for a track: the loaded ladder first, the
     * shipped ladder tables (the realms/*.json datagen source) when a
     * client never loads server datapacks.
     *
     * @param track the realm ladder
     * @return the tier count
     */
    static int realmCount(Track track) {
        Optional<RealmLadder> ladder = RealmLadderManager.INSTANCE.ladder(track);
        return ladder.isPresent() ? ladder.get().tiers().size()
                : RealmLadderTables.ladder(track).tiers().size();
    }

    /**
     * The realm's display name for the stamped-realm tooltip (canon A24):
     * the loaded ladder first, the shipped tables as the fallback.
     *
     * @param track the realm ladder
     * @param realm the 1-based realm stage
     * @return the tier's name, null when the realm is out of range
     */
    static String realmName(Track track, int realm) {
        Optional<RealmLadder> ladder = RealmLadderManager.INSTANCE.ladder(track);
        RealmLadder resolved = ladder.isPresent() ? ladder.get()
                : RealmLadderTables.ladder(track);
        if (realm < 1 || realm > resolved.tiers().size()) {
            return null;
        }
        return resolved.tiers().get(realm - 1).name();
    }

    private static List<ItemStack> alchemyRows(Item item, Track track) {
        List<ItemStack> rows = new ArrayList<>();
        if (track == null) {
            return rows;
        }
        int realms = realmCount(track);
        for (int realm = 1; realm <= realms; realm++) {
            for (int grade = GRADE_MIN; grade <= GRADE_MAX; grade++) {
                ItemStack stack = new ItemStack(item);
                CompoundTag tag = stack.getOrCreateTag();
                tag.putInt(PouchTags.SPIRIT_RANK, grade);
                tag.putInt(PouchTags.PILL_REALM, realm);
                tag.putFloat(PouchTags.PURITY, MAX_PURITY);
                rows.add(stack);
            }
        }
        return rows;
    }

    private static List<ItemStack> materialRows(Item item, String species) {
        List<ItemStack> rows = new ArrayList<>();
        int realms = realmCount(Track.ENERGY);
        for (int realm = 1; realm <= realms; realm++) {
            for (int grade = GRADE_MIN; grade <= GRADE_MAX; grade++) {
                if (species == null) {
                    // The beast core carries the bloodline axis: five class
                    // variants per realm x grade, for the model predicate.
                    for (String bloodline : SpiritRoll.BLOODLINE_CLASSES) {
                        rows.add(materialRow(item, realm, grade, bloodline, null));
                    }
                } else {
                    rows.add(materialRow(item, realm, grade,
                            TOP_BLOODLINE_CLASS, species));
                }
            }
        }
        return rows;
    }

    private static ItemStack materialRow(Item item, int realm, int grade,
                                         String bloodline, String species) {
        ItemStack stack = new ItemStack(item);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt(PouchTags.SPIRIT_GRADE, grade);
        tag.putString(PouchTags.BLOODLINE_CLASS, bloodline);
        tag.putInt(PouchTags.REALM_STAGE, realm);
        tag.putFloat(PouchTags.ENERGY_DENSITY, TOP_ENERGY_DENSITY);
        tag.putFloat(PouchTags.ENERGY_AMOUNT, ENERGY_PER_GRADE * grade);
        if (species != null) {
            tag.putString(PouchTags.SOURCE_SPECIES, species);
        }
        return stack;
    }

    private static List<ItemStack> pouchRows(Item item) {
        List<ItemStack> rows = new ArrayList<>();
        int realms = realmCount(Track.SPIRITUAL);
        for (int realm = 1; realm <= realms; realm++) {
            for (int grade = GRADE_MIN; grade <= GRADE_MAX; grade++) {
                rows.add(pouchRow(item, realm, grade, PouchTags.INFUSION_KI));
                rows.add(pouchRow(item, realm, grade, PouchTags.INFUSION_DEMONIC));
            }
        }
        return rows;
    }

    private static ItemStack pouchRow(Item item, int realm, int grade, String infusion) {
        ItemStack stack = new ItemStack(item);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt(PouchTags.POUCH_GRADE, grade);
        tag.putInt(PouchTags.POUCH_REALM, realm);
        tag.putString(PouchTags.INFUSION_TYPE, infusion);
        // A46.2: each held category stamps the cap its realm+grade
        // implies (bounded by the config key), so the tab displays the
        // derived value instead of falling back to the config ceiling.
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        if (id != null) {
            int realms = realmCount(Track.SPIRITUAL);
            PouchKind.of(id.toString()).ifPresent(kind -> {
                for (PouchCategory category : kind.categories()) {
                    int derived = PouchKind.derivedCapacity(
                            CultivationConfig.maxCapacity(category),
                            realm, grade, realms);
                    PouchTags.stampCapacity(stack, category, derived, derived);
                }
            });
        }
        return stack;
    }

    /**
     * The spatial backpack's rows (canon A60.2): the full spread -
     * both infusion currencies x the Spirit ladder x the full grade
     * band - carrying exactly the keys the pouch tint reads
     * ({@code pouch_realm}/{@code pouch_grade}/{@code infusion_type});
     * the A46.2 capacity stamp self-guards (no {@link PouchKind}, so
     * no {@code max_*} rides along - the wrapper keeps Sophisticated
     * Backpacks' own sizing until M4b stamps {@code max_storage}).
     * Empty when the backpack is not registered (SBP absent - the
     * SBP-conditional guard).
     *
     * @return the backpack matrix
     */
    public static List<ItemStack> spatialBackpackRows() {
        List<ItemStack> rows = new ArrayList<>();
        for (Item item : ourItems(path -> "spatial_backpack".equals(path))) {
            rows.addAll(pouchRows(item));
        }
        return rows;
    }

    /** A60.1: cores sort by bloodline (canon class order), realm, grade. */
    public static final Comparator<ItemStack> CORES_ORDER =
            Comparator.comparingInt((ItemStack row) -> bloodlineIndex(row))
                    .thenComparingInt(row -> intTag(row, PouchTags.REALM_STAGE))
                    .thenComparingInt(row -> intTag(row, PouchTags.SPIRIT_GRADE));

    /**
     * A60.1: pills sort by path - the meditation pill's
     * {@code pill_path}, the senzu pill's type-mirrored path (the same
     * axis ClientColorEvents tints on) - then realm, grade, with the
     * registry id as the deterministic tiebreak (the meditation cell
     * and the senzu cell share keys; id order keeps "pill" first).
     */
    public static final Comparator<ItemStack> PILL_ORDER =
            Comparator.comparingInt((ItemStack row) -> pillPathOrdinal(row))
                    .thenComparingInt(row -> intTag(row, PouchTags.PILL_REALM))
                    .thenComparingInt(row -> intTag(row, PouchTags.SPIRIT_RANK))
                    .thenComparing(row -> itemId(row));

    /** A60.1: oils sort by their infusion path (demonic = physical first), realm, grade. */
    public static final Comparator<ItemStack> OILS_ORDER =
            Comparator.comparingInt((ItemStack row) -> oilPathOrdinal(row))
                    .thenComparingInt(row -> intTag(row, PouchTags.PILL_REALM))
                    .thenComparingInt(row -> intTag(row, PouchTags.SPIRIT_RANK));

    /**
     * A60.1: herbs sort by realm, grade, then registry id as the
     * tiebreak (deterministic across locales, unlike display names) -
     * the plain seed rows (no keys) land first.
     */
    public static final Comparator<ItemStack> HERBS_ORDER =
            Comparator.comparingInt(
                            (ItemStack row) -> intTag(row, PouchTags.REALM_STAGE))
                    .thenComparingInt(row -> intTag(row, PouchTags.SPIRIT_GRADE))
                    .thenComparing(row -> itemId(row));

    /**
     * A60.1: pouches (and the backpack spread) sort by infusion path
     * (demonic first), realm, grade, with the registry id as the
     * deterministic tiebreak - three items share every cell, and the
     * registry's own iteration order is not guaranteed.
     */
    public static final Comparator<ItemStack> POUCHES_ORDER =
            Comparator.comparingInt((ItemStack row) -> infusionPathOrdinal(row))
                    .thenComparingInt(row -> intTag(row, PouchTags.POUCH_REALM))
                    .thenComparingInt(row -> intTag(row, PouchTags.POUCH_GRADE))
                    .thenComparing(row -> itemId(row));

    private static int intTag(ItemStack row, String key) {
        CompoundTag tag = row.getTag();
        return tag == null ? 0 : tag.getInt(key);
    }

    private static int bloodlineIndex(ItemStack row) {
        CompoundTag tag = row.getTag();
        String bloodline = tag == null ? "" : tag.getString(PouchTags.BLOODLINE_CLASS);
        int index = SpiritRoll.BLOODLINE_CLASSES.indexOf(bloodline);
        return index < 0 ? 0 : index;
    }

    private static int pillPathOrdinal(ItemStack row) {
        CompoundTag tag = row.getTag();
        if (tag != null && tag.contains(PillItem.TAG_PILL_PATH)) {
            return PillItem.pathOrdinal(row);
        }
        return SenzuPillItem.typeOrdinal(row);
    }

    private static int oilPathOrdinal(ItemStack row) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(row.getItem());
        Track path = id == null ? null : alchemyTrack(id.getPath());
        return path == null ? 0 : path.ordinal();
    }

    private static int infusionPathOrdinal(ItemStack row) {
        CompoundTag tag = row.getTag();
        String infusion = tag == null ? "" : tag.getString(PouchTags.INFUSION_TYPE);
        return PouchTags.INFUSION_DEMONIC.equals(infusion)
                ? Track.PHYSICAL.ordinal() : Track.ENERGY.ordinal();
    }

    private static String itemId(ItemStack row) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(row.getItem());
        return id == null ? "" : id.toString();
    }

    /** The oil ladders (A11/A37.1): oil_ki = energy, oil_demonic = physical. */
    private static Track alchemyTrack(String path) {
        return switch (path) {
            case "oil_ki" -> Track.ENERGY;
            case "oil_demonic" -> Track.PHYSICAL;
            // An unmapped pill/oil keeps its plain stack only (canon A41:
            // the single pill item stamps pill_path per matrix row above).
            default -> null;
        };
    }

    private static String speciesOf(String path) {
        return path.startsWith(SPIRIT_PATH_PREFIX)
                ? path.substring(SPIRIT_PATH_PREFIX.length())
                : null;
    }

    private static List<Item> ourItems(Predicate<String> pathFilter) {
        return ForgeRegistries.ITEMS.getEntries().stream()
                .filter(entry -> DragonMineZCultivation.MOD_ID.equals(
                        entry.getKey().location().getNamespace()))
                .filter(entry -> pathFilter.test(entry.getKey().location().getPath()))
                .map(entry -> entry.getValue())
                .toList();
    }
}
//?}
