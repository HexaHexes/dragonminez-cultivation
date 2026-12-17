package org.bitwisemadness.dragonminezcultivation.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * The pouch table (canons A1, A2, A3.1, A9.1, A64, line 26): which
 * pouch holds which category, the stamped/config cap arithmetic, the
 * nesting ban, and the Apotheosis registration predicate - pure id
 * logic, so the whole table runs without a game runtime.
 */
class PouchKindTest {

    private static final String BEAN = "dragonminez:senzu_bean";
    private static final String PILL = "dragonminez_cultivation:pill";
    private static final String OIL = "dragonminez_cultivation:oil_ki";
    private static final String HERB = "dragonminez_cultivation:spirit_zenkai_lotus";
    private static final String CORE = "dragonminez_cultivation:beast_core";
    private static final String GEM = "apotheosis:gem";
    private static final String RARITY = "apotheosis:mythic_material";
    // A64: the A62/A63 families - matched by id string, absent until
    // those branches land (which is exactly what these pins tolerate).
    private static final String ESSENCE = "dragonminez_cultivation:liquid_essence";
    private static final String ORE = "dragonminez_cultivation:spirit_ore";
    private static final String INGOT = "dragonminez_cultivation:spirit_ingot";

    @Test
    void pillBagHoldsBeansPillsAndOils() {
        assertEquals(Optional.of(PouchCategory.BEAN),
                PouchKind.PILL.categoryOf(BEAN));
        assertEquals(Optional.of(PouchCategory.PILL),
                PouchKind.PILL.categoryOf(PILL));
        assertEquals(Optional.of(PouchCategory.PILL),
                PouchKind.PILL.categoryOf(OIL), "A64: oils join the pill bag");
        assertTrue(PouchKind.PILL.categoryOf(HERB).isEmpty(), "herbs are not pills");
        assertTrue(PouchKind.PILL.categoryOf(CORE).isEmpty(), "cores are not pills");
        assertTrue(PouchKind.PILL.categoryOf(GEM).isEmpty(), "gems are not pills");
    }

    @Test
    void materialsPouchHoldsHerbsCoresAndSpiritFamilies() {
        assertEquals(Optional.of(PouchCategory.CORE),
                PouchKind.MATERIALS.categoryOf(CORE));
        assertEquals(Optional.of(PouchCategory.LIQUID_ESSENCE),
                PouchKind.MATERIALS.categoryOf(ESSENCE),
                "A64: liquid essence joins the materials pouch");
        assertEquals(Optional.of(PouchCategory.SPIRIT_ORE),
                PouchKind.MATERIALS.categoryOf(ORE),
                "A64: spirit ore joins the materials pouch");
        assertEquals(Optional.of(PouchCategory.SPIRIT_INGOT),
                PouchKind.MATERIALS.categoryOf(INGOT),
                "A64: spirit ingots join the materials pouch");
        assertTrue(PouchKind.MATERIALS.categoryOf(PILL).isEmpty(), "pills are not materials");
        assertTrue(PouchKind.MATERIALS.categoryOf(OIL).isEmpty(), "oils are not materials");
        assertTrue(PouchKind.MATERIALS.categoryOf(GEM).isEmpty(), "gems have their own pouch");
        assertTrue(PouchKind.MATERIALS.categoryOf(RARITY).isEmpty(),
                "A64: rarity materials moved to the gem pouch");
        // A20.1: herb membership moved to #dragonminez_cultivation:spirit_herbs,
        // so the pure table stops claiming herb ids - the gametest proves the tag.
        assertTrue(PouchKind.MATERIALS.categoryOf(HERB).isEmpty(),
                "herb ids resolve through the datapack tag now");
        assertTrue(PouchKind.MATERIALS.categoryOf(
                "dragonminez_cultivation:spirit_new_crop").isEmpty(),
                "even a new species id waits for the tag, not the table");
        // The tab's species derivation keeps its prefix seam for display.
        assertEquals(Optional.of("zenkai_lotus"),
                PouchKind.spiritSpecies("dragonminez_cultivation:spirit_zenkai_lotus"));
    }

    @Test
    void gemPouchHoldsGemsAndRarityMaterials() {
        assertEquals(Optional.of(PouchCategory.GEM), PouchKind.GEM.categoryOf(GEM));
        assertEquals(Optional.of(PouchCategory.RARITY_MATERIAL),
                PouchKind.GEM.categoryOf(RARITY),
                "A64: rarity materials moved here from the materials pouch");
        assertTrue(PouchKind.GEM.categoryOf(HERB).isEmpty(), "herbs are not gems");
        assertTrue(PouchKind.GEM.categoryOf(CORE).isEmpty(), "cores are not gems");
        assertTrue(PouchKind.GEM.categoryOf(PILL).isEmpty(), "pills are not gems");
    }

    @Test
    void nestedStorageIsBannedFromEveryPouch() {
        assertTrue(PouchKind.isNestedStorage("dragonminez_cultivation:pouch_pill"));
        assertTrue(PouchKind.isNestedStorage("dragonminez_cultivation:pouch_materials"));
        assertTrue(PouchKind.isNestedStorage("dragonminez_cultivation:pouch_gem"));
        assertTrue(PouchKind.isNestedStorage("dragonminez_cultivation:pouch_future"));
        assertTrue(PouchKind.isNestedStorage("sophisticatedbackpacks:backpack"));
        assertFalse(PouchKind.isNestedStorage(HERB), "a herb is not storage");
        assertFalse(PouchKind.isNestedStorage("othermod:pouch_pill"),
                "a foreign id is not one of our pouches");
        assertTrue(PouchKind.PILL.categoryOf("dragonminez_cultivation:pouch_pill").isEmpty(),
                "a pouch must never pass the category filter either");
    }

    @Test
    void onlyOurNamespaceResolvesToAKind() {
        assertEquals(Optional.of(PouchKind.PILL),
                PouchKind.of("dragonminez_cultivation:pouch_pill"));
        assertEquals(Optional.of(PouchKind.MATERIALS),
                PouchKind.of("dragonminez_cultivation:pouch_materials"));
        assertEquals(Optional.of(PouchKind.GEM),
                PouchKind.of("dragonminez_cultivation:pouch_gem"));
        assertTrue(PouchKind.of("othermod:pouch_pill").isEmpty(), "foreign namespace");
        assertTrue(PouchKind.of("dragonminez_cultivation:pill").isEmpty(),
                "not a pouch id");
        assertTrue(PouchKind.of("").isEmpty(), "unregistered stack id");
    }

    @Test
    void stampedCapsClampToTheConfigCeiling() {
        assertEquals(16, PouchKind.effectiveCap(-1, 16), "unstamped reads the config");
        assertEquals(8, PouchKind.effectiveCap(8, 16), "stamped cap wins while lower");
        assertEquals(16, PouchKind.effectiveCap(32, 16),
                "a lowered config ceiling clamps existing stock, never loses it");
        assertEquals(11, PouchKind.remaining(16, 5));
        assertEquals(0, PouchKind.remaining(16, 20), "a full category fits nothing");
    }

    @Test
    void capacityKeysFollowTheCategoryName() {
        assertEquals("bean", PouchCategory.BEAN.key());
        assertEquals("rarity_material", PouchCategory.RARITY_MATERIAL.key());
        assertEquals("max_rarity_material_capacity",
                PouchCategory.RARITY_MATERIAL.maxKey());
        assertEquals("current_gem_capacity", PouchCategory.GEM.currentKey());
        assertEquals("max_liquid_essence_capacity",
                PouchCategory.LIQUID_ESSENCE.maxKey(), "A64: new family, new pair");
        assertEquals("current_spirit_ingot_capacity",
                PouchCategory.SPIRIT_INGOT.currentKey());
    }

    @Test
    void onlyTheGemPouchIsConditional() {
        assertTrue(PouchKind.registers(PouchKind.GEM, modId -> true),
                "with Apotheosis loaded the gem pouch registers");
        assertFalse(PouchKind.registers(PouchKind.GEM, modId -> false),
                "without Apotheosis the gem pouch must not register");
        assertTrue(PouchKind.registers(PouchKind.PILL, modId -> false),
                "the pill bag never depends on a mod");
        assertTrue(PouchKind.registers(PouchKind.MATERIALS, modId -> false),
                "the materials pouch is Apotheosis-independent (A9.1)");
        assertEquals(Optional.of("apotheosis"), PouchKind.GEM.requiredMod());
    }
}
