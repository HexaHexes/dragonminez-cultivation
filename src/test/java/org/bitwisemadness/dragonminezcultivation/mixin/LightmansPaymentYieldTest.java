package org.bitwisemadness.dragonminezcultivation.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Unit suite for the issue #67 yield decision: which payment mixins
 * withhold themselves while dragonminez_lightmans ships, and the fact
 * that nothing else - especially the UPGRADE refusal - ever yields.
 * Pure JVM (class names and booleans only, no mixin runtime); the
 * lightmans-present probe is proven by the combined-mod boot gate
 * (tools/combined-mod-boot-gate.ps1), which stages the real jar.
 */
class LightmansPaymentYieldTest {

    private static final String SKILL_PACKET =
            "org.bitwisemadness.dragonminezcultivation.mixin."
                    + "purchase.SkillPurchaseMixin";
    private static final String TECHNIQUE_PACKET =
            "org.bitwisemadness.dragonminezcultivation.mixin."
                    + "creation.CreateTechniqueCreationMixin";
    private static final String MASTER_SHOP_DISPLAY =
            "org.bitwisemadness.dragonminezcultivation.mixin."
                    + "client.MastersSkillsMaterialCostMixin";
    private static final String UPGRADE_REFUSAL =
            "org.bitwisemadness.dragonminezcultivation.mixin."
                    + "purchase.SkillUpgradeRefusalMixin";
    private static final String UNRELATED =
            "org.bitwisemadness.dragonminezcultivation.mixin."
                    + "purchase.StatTpBanMixin";

    @Test
    void lightmansAbsentEveryMixinApplies() {
        assertTrue(LightmansPaymentYield.applies(false, SKILL_PACKET),
                "cultivation-only packs keep their material pricing");
        assertTrue(LightmansPaymentYield.applies(false, TECHNIQUE_PACKET),
                "cultivation-only packs keep their creation pricing");
        assertTrue(LightmansPaymentYield.applies(false, MASTER_SHOP_DISPLAY),
                "cultivation-only packs keep the material cost display");
        assertTrue(LightmansPaymentYield.applies(false, UPGRADE_REFUSAL),
                "the refusal applies with lightmans absent");
        assertTrue(LightmansPaymentYield.applies(false, UNRELATED),
                "mixins outside the yield set are never touched");
    }

    @Test
    void lightmansPresentOnlyTheDualOwnedPaymentMixinsYield() {
        assertFalse(LightmansPaymentYield.applies(true, SKILL_PACKET),
                "the skill packet is lightmans' while it ships (#67)");
        assertFalse(LightmansPaymentYield.applies(true, TECHNIQUE_PACKET),
                "the technique packet is lightmans' while it ships");
        assertFalse(LightmansPaymentYield.applies(true, MASTER_SHOP_DISPLAY),
                "the master shop's purchase read is lightmans' too");
        assertTrue(LightmansPaymentYield.applies(true, UPGRADE_REFUSAL),
                "the WP4-B2 flow gate prices nothing and must keep "
                        + "applying in every pack");
        assertTrue(LightmansPaymentYield.applies(true, UNRELATED),
                "unrelated mixins keep applying next to lightmans");
    }

    @Test
    void yieldedSetIsExactlyTheDualOwnedPaymentMixins() {
        assertEquals(Set.of(SKILL_PACKET, TECHNIQUE_PACKET, MASTER_SHOP_DISPLAY),
                LightmansPaymentYield.YIELDED,
                "every yielded mixin must dual-own a redirect site with "
                        + "lightmans - and only those may yield (#67)");
    }

    @Test
    void probeReportsAbsentWithoutTheLightmansJar() {
        assertFalse(LightmansPaymentYield.lightmansPresent(
                        LightmansPaymentYieldTest.class.getClassLoader()),
                "the unit classpath never stages lightmans; the "
                        + "present-side probe is the boot gate's job");
        assertEquals("org.bitwisemadness.dragonminezlightmans."
                        + "DragonMineZLightmans",
                LightmansPaymentYield.LIGHTMANS_MAIN,
                "the probe must read lightmans' @Mod entry class");
    }
}
