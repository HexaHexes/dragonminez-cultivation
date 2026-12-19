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
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSources;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritRoll;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritStamps;
import org.bitwisemadness.dragonminezcultivation.storage.PouchTags;

/**
 * The creative-tab variant matrices (canons A11, A12, A54, A55): every
 * mapped item expands across the unified ladder - 12 realms x ALL nine
 * grades (A55 supersedes A22's floor/ceiling kept-grade filter) -
 * stamped the way the owner ruled: pills and oils at purity 1.0,
 * pouches in both infusion currencies, spirit carriers at top
 * presentation. The herb half serves the Spirit Herbs tab (A55): the
 * SpiritSpecies set only - the seed species' rows left PLAIN (A54.4);
 * A61 reversed the pack-crop expansion (canon A54.3 retired).
 *
 * <p>A97/A97.3 (full grade removal): herbs, beast cores, liquid
 * essence, spirit ores and spirit ingots are REALM-only matrices now -
 * one row per realm (the core keeps its five bloodline cells, the herb
 * and essence their species cells) with NO grade stamp, absent rather
 * than 0, and their energy amount reads 100 x realm clamped at the
 * ladder's top (A97.3). Pills, oils and pouches keep the full grade
 * band: their rows and comparators are untouched. A103.1: the five
 * families' realm axis stops at the mortal band - the tab emits
 * realms 1..9, never the divine tail.</p>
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
    private static final String ESSENCE_PATH = "liquid_essence";
    private static final String ORE_PATH = "spirit_ore";
    private static final String INGOT_PATH = "spirit_ingot";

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
     * materials half): the energy ladder with issue #2's stamps at top
     * presentation - realm only now (A97 retired the grade dimension).
     *
     * @param item the beast core or spirit herb
     * @param species the source plant for herb items, null when the item carries none
     * @param output the tab sink
     */
    public static void appendMaterial(Item item, String species, CreativeModeTab.Output output) {
        materialRows(item, species).forEach(output::accept);
    }

    /**
     * Appends one pouch's rows (canon A12): the ki/body ladders
     * (A89) x the full grade band (A55) in both infusion currencies;
     * every category the pouch holds stamps its realm+grade-derived cap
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
     * Every beast core's rows, fresh (canons A12 + A97): the energy
     * ladder - realm only, no grade stamp - and the bloodline axis,
     * five class variants per realm, so the tab shows all five art
     * variants through the model predicate.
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
     * Every spirit herb's rows, fresh (canons A12 + A54.4 + A97): the
     * energy ladder with issue #2's stamps - realm only, no grade -
     * except the seed species, whose row stays PLAIN: one row, no
     * realm, no grade (canon A54.4).
     *
     * @return the spirit herb matrix
     */
    public static List<ItemStack> herbs() {
        List<ItemStack> rows = new ArrayList<>();
        for (Item item : ourItems(TabMatrix::isSpiritHerbPath)) {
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
     * @param path the registry path (namespace already filtered)
     * @return whether the path is a spirit HERB - the {@code spirit_}
     *     prefix historically stood in for the species table, which
     *     A63 broke: {@code spirit_ore}/{@code spirit_ingot} share the
     *     prefix but are no species' herb, so the species table now
     *     answers for the herb families
     */
    private static boolean isSpiritHerbPath(String path) {
        return path.startsWith(SPIRIT_PATH_PREFIX)
                && SpiritSpecies.byId(
                        path.substring(SPIRIT_PATH_PREFIX.length())).isPresent();
    }

    /**
     * Every Liquid Essence row, fresh (canons A62 + A63 + A97.3): the
     * eight textured crops (A62.1's senzu exclusion lives in
     * {@link SpiritSpecies#ESSENCE_CROPS}) x the energy ladder -
     * realm only, the grade dimension retired with the rest of the
     * five families - stamped with the canon-named keys - realm and
     * the species that picks the art - plus the shared energy pair.
     * No bloodline class: A25 would prefix the output's name from it
     * and essence names stay generic (A62 flag).
     *
     * @return the Liquid Essence matrix
     */
    public static List<ItemStack> essence() {
        List<ItemStack> rows = new ArrayList<>();
        for (Item item : ourItems(ESSENCE_PATH::equals)) {
            for (SpiritSpecies.Entry species : SpiritSpecies.ESSENCE_CROPS) {
                rows.addAll(refinedRows(item, SpiritStamps.SOURCE_SPECIES,
                        species.id()));
            }
        }
        return rows;
    }

    /**
     * Every spirit ore row, fresh (canons A63 + A76 + A97): the RAW
     * materials this environment carries x the energy ladder - realm
     * only, no grade - the {@code source} stamp picking the raw item's
     * art through the model predicate (untinted, A76). An absent
     * optional mod's sources never appear.
     *
     * @return the spirit ore matrix
     */
    public static List<ItemStack> spiritOres() {
        return refinedFamily(ORE_PATH);
    }

    /**
     * Every spirit ingot row, fresh (canons A63 + A76 + A97): the same
     * realm-only ladder as the ores, the {@code source} stamp picking
     * the ingot art - and staying identical across the ore -&gt; ingot
     * refine, which copies it verbatim (untinted, A76).
     *
     * @return the spirit ingot matrix
     */
    public static List<ItemStack> spiritIngots() {
        return refinedFamily(INGOT_PATH);
    }

    /**
     * @param path the single registry path of the family
     * @return that family's rows over every available source
     */
    private static List<ItemStack> refinedFamily(String path) {
        List<ItemStack> rows = new ArrayList<>();
        for (Item item : ourItems(path::equals)) {
            for (SpiritSources.Entry source : SpiritSources.available()) {
                rows.addAll(refinedRows(item, SpiritSources.STAMP, source.id()));
            }
        }
        return rows;
    }

    /**
     * One source's ladder as refined rows: realm only (A97 - the grade
     * dimension is retired from essence, ores and ingots) and mortal
     * band only (A103.1 - realms 1..9, the divine tail never
     * stamped).
     *
     * @param item the family item
     * @param sourceKey the art-selecting stamp key
     * @param source the stamp value
     * @return the realm rows for that source
     */
    private static List<ItemStack> refinedRows(Item item, String sourceKey,
                                               String source) {
        List<ItemStack> rows = new ArrayList<>();
        int realms = Math.min(realmCount(Track.ENERGY), SpiritRoll.MAX_REALM);
        for (int realm = 1; realm <= realms; realm++) {
            rows.add(refinedRow(item, realm, sourceKey, source));
        }
        return rows;
    }

    /**
     * One refined-family row: the canon stamps at top-of-band
     * presentation, minus the bloodline class (A25 would rename the
     * stack from it - A62 keeps essence names generic, and the ore /
     * ingot families never carried a class at all) and minus the grade
     * (A97: absent, never 0).
     *
     * @param item the family item
     * @param realm the stamped realm
     * @param sourceKey the art-selecting stamp key
     * @param source the stamp value
     * @return the stamped row
     */
    private static ItemStack refinedRow(Item item, int realm,
                                        String sourceKey, String source) {
        ItemStack stack = new ItemStack(item);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt(PouchTags.REALM_STAGE, realm);
        tag.putFloat(PouchTags.ENERGY_DENSITY, TOP_ENERGY_DENSITY);
        tag.putFloat(PouchTags.ENERGY_AMOUNT, energyAmount(realm));
        tag.putString(sourceKey, source);
        return stack;
    }

    /**
     * The placeholder energy stamp on the realm-only ladder (A97.3):
     * {@code 100 x realm}, clamped at the ladder's top amount so a
     * divine-band realm still reads at most the ceiling.
     *
     * @param realm the stamped 1-based realm
     * @return the energy amount the row carries
     */
    private static float energyAmount(int realm) {
        return Math.min(ENERGY_PER_GRADE * realm,
                SpiritRoll.MAX_ENERGY_AMOUNT);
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
     * Every pouch's rows, fresh (canon A12): the ki/body ladders
     * (A89) x the full grade band (A55) in both infusion currencies.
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
        // A103.1: the five families live in the mortal band only -
        // realms 1..9, the divine tail never stamped.
        int realms = Math.min(realmCount(Track.ENERGY), SpiritRoll.MAX_REALM);
        for (int realm = 1; realm <= realms; realm++) {
            if (species == null) {
                // The beast core carries the bloodline axis: five class
                // variants per realm, for the model predicate (A97:
                // the grade dimension is retired - realm only).
                for (String bloodline : SpiritRoll.BLOODLINE_CLASSES) {
                    rows.add(materialRow(item, realm, bloodline, null));
                }
            } else {
                rows.add(materialRow(item, realm,
                        TOP_BLOODLINE_CLASS, species));
            }
        }
        return rows;
    }

    private static ItemStack materialRow(Item item, int realm,
                                         String bloodline, String species) {
        ItemStack stack = new ItemStack(item);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(PouchTags.BLOODLINE_CLASS, bloodline);
        tag.putInt(PouchTags.REALM_STAGE, realm);
        tag.putFloat(PouchTags.ENERGY_DENSITY, TOP_ENERGY_DENSITY);
        tag.putFloat(PouchTags.ENERGY_AMOUNT, energyAmount(realm));
        if (species != null) {
            tag.putString(PouchTags.SOURCE_SPECIES, species);
        }
        return stack;
    }

    private static List<ItemStack> pouchRows(Item item) {
        List<ItemStack> rows = new ArrayList<>();
        // A89: pouch rows display on the ki/body ladders only - the
        // spread covers the shorter of the two so no row lands past
        // its own display ladder (both ship 12 realms today).
        int realms = Math.min(realmCount(Track.ENERGY),
                realmCount(Track.PHYSICAL));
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
            // A89: this row's cap normalises on its own display
            // ladder - ki infusion reads energy, demonic reads body.
            int realms = realmCount(PouchTags.pathOf(infusion));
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
     * both infusion currencies x the ki/body ladders (A89) x the
     * full grade band - carrying exactly the keys the pouch tint reads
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

    /** A60.1: cores sort by bloodline (canon class order), then realm (A97: no grade). */
    public static final Comparator<ItemStack> CORES_ORDER =
            Comparator.comparingInt((ItemStack row) -> bloodlineIndex(row))
                    .thenComparingInt(row -> intTag(row, PouchTags.REALM_STAGE));

    /**
     * A101 (supersedes A60.1's shape): pills sort by TYPE first -
     * meditation before senzu ({@code pill_type}) - then the path
     * axis (the meditation pill's {@code pill_path}, the senzu pill's
     * type-mirrored path - the same axis ClientColorEvents tints on),
     * then realm, grade, with the registry id as the deterministic
     * tiebreak (the meditation cell and the senzu cell share keys;
     * id order keeps "pill" first).
     */
    public static final Comparator<ItemStack> PILL_ORDER =
            Comparator.comparingInt((ItemStack row) -> pillTypeOrdinal(row))
                    .thenComparingInt(row -> pillPathOrdinal(row))
                    .thenComparingInt(row -> intTag(row, PouchTags.PILL_REALM))
                    .thenComparingInt(row -> intTag(row, PouchTags.SPIRIT_RANK))
                    .thenComparing(row -> itemId(row));

    /** A60.1: oils sort by their infusion path (demonic = physical first), realm, grade. */
    public static final Comparator<ItemStack> OILS_ORDER =
            Comparator.comparingInt((ItemStack row) -> oilPathOrdinal(row))
                    .thenComparingInt(row -> intTag(row, PouchTags.PILL_REALM))
                    .thenComparingInt(row -> intTag(row, PouchTags.SPIRIT_RANK));

    /**
     * A101 (supersedes A60.1): herbs sort by SPECIES first (the
     * primary category), then realm, then the registry id as the
     * deterministic tiebreak (deterministic across locales, unlike
     * display names) - the plain seed rows (no keys) land first.
     * A97 dropped the grade stage.
     */
    public static final Comparator<ItemStack> HERBS_ORDER =
            Comparator.comparing((ItemStack row) ->
                            stringTag(row, PouchTags.SOURCE_SPECIES))
                    .thenComparingInt(
                            row -> intTag(row, PouchTags.REALM_STAGE))
                    .thenComparing(row -> itemId(row));

    /**
     * A101 (supersedes A60.1/A63): essence sorts by SPECIES first
     * (the primary category), then realm - every row is one item, so
     * species+realm is the cell's identity. A97/A97.3 collapsed the
     * grade stage with the rest of the grade dimension.
     */
    public static final Comparator<ItemStack> ESSENCE_ORDER =
            Comparator.comparing((ItemStack row) ->
                            stringTag(row, SpiritStamps.SOURCE_SPECIES))
                    .thenComparingInt(
                            row -> intTag(row, PouchTags.REALM_STAGE));

    /** A101 (was A60.1/A63 realm-first): spirit ores sort the source id first, then realm (A97: no grade). */
    public static final Comparator<ItemStack> ORES_ORDER =
            refinedOrder(SpiritSources.STAMP);

    /** A101 (was A60.1/A63 realm-first): spirit ingots sort the source id first, then realm (A97: no grade). */
    public static final Comparator<ItemStack> INGOTS_ORDER =
            refinedOrder(SpiritSources.STAMP);

    /**
     * A101 (supersedes A60.1/A63): the refined families sort by the
     * art-selecting SOURCE first (the primary category - string order,
     * not display names, so it holds across locales), then realm.
     * A97 dropped the grade stage between them.
     *
     * @param sourceKey the art-selecting stamp key
     * @return the comparator
     */
    private static Comparator<ItemStack> refinedOrder(String sourceKey) {
        return Comparator.comparing(
                        (ItemStack row) -> stringTag(row, sourceKey))
                .thenComparingInt(
                        row -> intTag(row, PouchTags.REALM_STAGE));
    }

    private static String stringTag(ItemStack row, String key) {
        CompoundTag tag = row.getTag();
        return tag == null ? "" : tag.getString(key);
    }

    /**
     * A101.8 (supersedes A101's "already conforms"): pouches (and
     * the backpack spread) sort by infusion (demonic first), then
     * the pouch TYPE - gem, material, pill (the owner's listed
     * order, FLAGGED; unknown kinds last) - then realm, grade, with
     * the registry id as the deterministic tiebreak - three items
     * share every cell, and the registry's own iteration order is
     * not guaranteed.
     */
    public static final Comparator<ItemStack> POUCHES_ORDER =
            Comparator.comparingInt((ItemStack row) -> infusionPathOrdinal(row))
                    .thenComparingInt(row -> pouchTypeOrdinal(row))
                    .thenComparingInt(row -> intTag(row, PouchTags.POUCH_REALM))
                    .thenComparingInt(row -> intTag(row, PouchTags.POUCH_GRADE))
                    .thenComparing(row -> itemId(row));

    /** A101.8's type axis: gem (0), material (1), pill (2); unknown kinds last. */
    private static int pouchTypeOrdinal(ItemStack row) {
        PouchKind kind = PouchKind.of(itemId(row)).orElse(null);
        if (kind == null) {
            return 3;
        }
        return switch (kind) {
            case GEM -> 0;
            case MATERIALS -> 1;
            case PILL -> 2;
        };
    }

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

    /** A101's type axis: meditation (0) before senzu (1); plain rows read 0. */
    private static int pillTypeOrdinal(ItemStack row) {
        CompoundTag tag = row.getTag();
        return tag != null && PillItem.TYPE_SENZU.equals(
                tag.getString(PillItem.TAG_PILL_TYPE)) ? 1 : 0;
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
