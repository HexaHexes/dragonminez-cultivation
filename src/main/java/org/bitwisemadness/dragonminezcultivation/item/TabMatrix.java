//? if forge {
package org.bitwisemadness.dragonminezcultivation.item;

import java.util.ArrayList;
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
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadder;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadderManager;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadderTables;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritRoll;
import org.bitwisemadness.dragonminezcultivation.storage.PouchTags;

/**
 * The creative-tab variant matrices (canons A11, A12, A22, A23): every
 * mapped item expands across the unified ladder - 12 realms x grades
 * 1-9, of which the creative tab keeps only each realm's floor and
 * ceiling grade (A22) - stamped the way the owner ruled: pills and oils
 * at purity 1.0, pouches in both infusion currencies, spirit carriers
 * across their grade band at top presentation.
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
    /** A22: the creative matrices keep only each realm's floor and ceiling grade. */
    public static final List<Integer> KEPT_GRADES = List.of(GRADE_MIN, GRADE_MAX);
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
     * unified band's kept grades, each stamped with rank, realm and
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
     * materials half): the energy ladder x the 1-9 grade band with issue
     * #2's stamps at top presentation.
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
     * unified band's kept grades in both infusion currencies; every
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
     * Every pill's rows, fresh (canons A11 + A41 + A53): the ONE pill
     * item expands across all three path ladders - realm x the unified
     * band's kept grades - each stamped with rank, realm, purity 1.0
     * and BOTH axis keys: {@code pill_path} (texture, tint, name,
     * effects) and {@code pill_type} = meditation (semantic family
     * data, A53.1 - outside the model chain).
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
     * Every beast core's and spirit herb's rows, fresh (canon A12): the
     * energy ladder x the unified band's kept grades - and the beast
     * core additionally across every bloodline class, so the creative
     * tab shows all five art variants through the model predicate.
     *
     * @return the material matrix
     */
    public static List<ItemStack> materials() {
        List<ItemStack> rows = new ArrayList<>();
        for (Item item : ourItems(path -> path.equals(BEAST_CORE_PATH)
                || path.startsWith(SPIRIT_PATH_PREFIX))) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
            if (id != null) {
                rows.addAll(materialRows(item, speciesOf(id.getPath())));
            }
        }
        return rows;
    }

    /**
     * Every pouch's rows, fresh (canon A12): the Spirit ladder x the
     * unified band's kept grades in both infusion currencies.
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
            for (int grade : KEPT_GRADES) {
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
            for (int grade : KEPT_GRADES) {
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
            for (int grade : KEPT_GRADES) {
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
