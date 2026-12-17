package org.bitwisemadness.dragonminezcultivation.item;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;

/**
 * Which pouch holds which item category (canons A1, A2, A9.1) as pure id
 * and key logic - no Minecraft classes, so the unit suite exercises the
 * whole table without a game runtime.
 *
 * <p>Membership is a small code table kept union-merge tolerant: the
 * herb category is no longer enumerated here at all - it resolves
 * through the datapack tag {@code #dragonminez_cultivation:spirit_herbs}
 * at insert time (canon A20.1, checked on the stack in
 * {@link PouchItem}), so packs extend the herb set without a code
 * change. The id tables cover the beans, pills, beast core, rarity
 * materials and gems. Senzu-plant herb ids arrive with M3a.</p>
 */
public enum PouchKind {
    /** Pill Bag: graded DMZ senzu beans plus our alchemy pills (canon A1). */
    PILL(List.of(PouchCategory.BEAN, PouchCategory.PILL), null),
    /** Materials Pouch: spirit herbs, beast cores, Apotheosis rarity materials (canon A2). */
    MATERIALS(List.of(PouchCategory.HERB, PouchCategory.CORE,
            PouchCategory.RARITY_MATERIAL), null),
    /** Gem pouch: Apotheosis gems only; registers only while Apotheosis is present (A9.1). */
    GEM(List.of(PouchCategory.GEM), "apotheosis");

    /** DMZ senzu beans (Regular, Health, Ki, Stamina) - the Pill Bag's bean half. */
    private static final Set<String> SENZU_BEANS = Set.of(
            "dragonminez:senzu_bean",
            "dragonminez:senzu_bean_red",
            "dragonminez:senzu_bean_blue",
            "dragonminez:senzu_bean_yellow");

    /** Apotheosis rarity materials by id; the {@code apotheosis:rarity_materials} tag is the live source. */
    private static final Set<String> RARITY_MATERIALS = Set.of(
            "apotheosis:common_material",
            "apotheosis:uncommon_material",
            "apotheosis:rare_material",
            "apotheosis:epic_material",
            "apotheosis:mythic_material",
            "apotheosis:ancient_material");

    /** The collapsed Sophisticated Backpacks basic backpack - never nestable (M4a verifies the id). */
    private static final Set<String> NESTED_STORAGE = Set.of("sophisticatedbackpacks:backpack");

    private static final String OUR_NAMESPACE = DragonMineZCultivation.MOD_ID;
    private static final String OUR_PREFIX = OUR_NAMESPACE + ":";
    private static final String SPIRIT_HERB_PREFIX = OUR_NAMESPACE + ":spirit_";
    private static final String PILL_PREFIX = OUR_NAMESPACE + ":pill_";
    private static final String BEAST_CORE = OUR_NAMESPACE + ":beast_core";
    private static final String GEM_ID = "apotheosis:gem";

    private final List<PouchCategory> categories;
    private final String requiredMod;

    PouchKind(List<PouchCategory> categories, String requiredMod) {
        this.categories = categories;
        this.requiredMod = requiredMod;
    }

    /**
     * @return the categories this pouch holds, in canon order
     */
    public List<PouchCategory> categories() {
        return categories;
    }

    /**
     * @return the mod this pouch cannot exist without, empty when it always registers
     */
    public Optional<String> requiredMod() {
        return Optional.ofNullable(requiredMod);
    }

    /**
     * Whether this kind's pouch item registers in the environment (canon
     * A9.1: the gem pouch exists only when Apotheosis is loaded).
     *
     * @param kind the pouch kind
     * @param modLoaded the environment's mod-present check
     * @return true when the item should join the registry
     */
    public static boolean registers(PouchKind kind, Predicate<String> modLoaded) {
        Optional<String> required = kind.requiredMod();
        return required.isEmpty() || modLoaded.test(required.get());
    }

    /**
     * Resolves a pouch item by its full id (the registry id
     * {@code PouchItem} reads itself). Only ids under our own namespace
     * resolve: a foreign {@code pouch_pill} is not one of ours.
     *
     * @param itemId the full item id ({@code namespace:path})
     * @return the pouch kind, empty for anything that is not one of ours
     */
    public static Optional<PouchKind> of(String itemId) {
        if (!itemId.startsWith(OUR_PREFIX)) {
            return Optional.empty();
        }
        String path = itemId.substring(itemId.indexOf(':') + 1);
        return switch (path) {
            case "pouch_pill" -> Optional.of(PILL);
            case "pouch_materials" -> Optional.of(MATERIALS);
            case "pouch_gem" -> Optional.of(GEM);
            default -> Optional.empty();
        };
    }

    /**
     * The category an item fills inside this pouch.
     *
     * @param itemId the full item id
     * @return the category, empty when this pouch rejects the item
     */
    public Optional<PouchCategory> categoryOf(String itemId) {
        return switch (this) {
            case PILL -> pillCategory(itemId);
            case MATERIALS -> materialsCategory(itemId);
            case GEM -> GEM_ID.equals(itemId) ? Optional.of(PouchCategory.GEM)
                    : Optional.empty();
        };
    }

    /**
     * Whether an item id is storage a pouch may never hold: any of our
     * own pouches (canon line 26 - a pouch never nests in a pouch) plus
     * the collapsed Sophisticated Backpacks basic backpack (the id is
     * verified with the M4a research).
     *
     * @param itemId the full item id
     * @return true when the id is banned from every pouch
     */
    public static boolean isNestedStorage(String itemId) {
        return NESTED_STORAGE.contains(itemId) || isPouchId(itemId);
    }

    /**
     * @param itemId the full item id
     * @return true when the id is one of our pouch items, by namespace
     *     and path prefix, so pouches registered later stay banned
     */
    public static boolean isPouchId(String itemId) {
        return itemId.startsWith(OUR_PREFIX + "pouch_");
    }

    /**
     * The species a spirit herb carries, mirroring the spirit-variant
     * slice's {@code SpiritSpecies.speciesOf}.
     *
     * @param itemId the full item id
     * @return the species ({@code spirit_zenkai_lotus} -> {@code zenkai_lotus}), empty when the item is no spirit herb
     */
    public static Optional<String> spiritSpecies(String itemId) {
        return itemId.startsWith(SPIRIT_HERB_PREFIX)
                ? Optional.of(itemId.substring(SPIRIT_HERB_PREFIX.length()))
                : Optional.empty();
    }

    /**
     * The cap an insert counts against: the stamped {@code current_*} when
     * the pouch carries one, the config ceiling otherwise - and never
     * above the config ceiling, because a lowered ceiling may sit below
     * existing stock (canon: nothing is ever truncated or lost).
     *
     * @param stampedCurrent the stamped current capacity, negative when unstamped
     * @param configCap the config ceiling for the category
     * @return the effective cap
     */
    public static int effectiveCap(int stampedCurrent, int configCap) {
        return stampedCurrent < 0 ? configCap : Math.min(stampedCurrent, configCap);
    }

    /**
     * @param cap the effective cap
     * @param stored the stored count
     * @return how many more items fit, floored at zero
     */
    public static int remaining(int cap, int stored) {
        return Math.max(0, cap - stored);
    }

    /**
     * The capacity a realm+grade stamp implies (canon A46.2): a linear
     * ramp over the joint progress from 1 at realm 1/grade 1 to the
     * config ceiling at the ladder's top - monotonic in both axes and
     * never above the config key, so the tab shows progression instead
     * of the flat config fallback.
     *
     * <p>FLAG (owner veto): the milestone spec carries no formula, so
     * this one is derived here; an unstamped pouch keeps reading the
     * config ceiling through {@link #effectiveCap}.</p>
     *
     * @param configMax the config ceiling for the category
     * @param realm the stamped 1-based realm stage
     * @param grade the stamped grade (1-9)
     * @param realms the ladder length the realm axis spans
     * @return the derived cap, clamped into [1, configMax] (configMax when it is 0 or 1)
     */
    /** The unified grade band (canon A23); mirrors forge-gated GRADE_MAX. */
    private static final int GRADE_MAX = 9;

    /** The band floor (canon A23); mirrors forge-gated GRADE_MIN. */
    private static final int GRADE_MIN = 1;

    public static int derivedCapacity(int configMax, int realm, int grade,
                                      int realms) {
        if (configMax <= 1) {
            return configMax;
        }
        int span = Math.max(1, (realms - 1) * GRADE_MAX
                + (GRADE_MAX - 1));
        int clampedGrade = Math.max(GRADE_MIN, grade);
        int progress = (Math.max(realm, 1) - 1) * GRADE_MAX
                + (clampedGrade - 1);
        return 1 + (configMax - 1) * Math.min(progress, span) / span;
    }

    private static Optional<PouchCategory> pillCategory(String itemId) {
        if (SENZU_BEANS.contains(itemId)) {
            return Optional.of(PouchCategory.BEAN);
        }
        // A41: the ONE pill item is the bare id; the senzu pill and
        // any future pill_* family join by prefix.
        return itemId.equals(OUR_PREFIX + "pill")
                || itemId.startsWith(PILL_PREFIX)
                ? Optional.of(PouchCategory.PILL)
                : Optional.empty();
    }

    private static Optional<PouchCategory> materialsCategory(String itemId) {
        if (BEAST_CORE.equals(itemId)) {
            return Optional.of(PouchCategory.CORE);
        }
        // Herbs resolve through #dragonminez_cultivation:spirit_herbs on
        // the stack (A20.1), not through this id table.
        return RARITY_MATERIALS.contains(itemId) ? Optional.of(PouchCategory.RARITY_MATERIAL)
                : Optional.empty();
    }
}
