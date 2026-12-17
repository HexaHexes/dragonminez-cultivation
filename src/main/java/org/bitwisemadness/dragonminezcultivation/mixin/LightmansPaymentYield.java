package org.bitwisemadness.dragonminezcultivation.mixin;

import java.util.Set;

/**
 * The issue #67 decision: which cultivation mixins yield the DMZ
 * purchase packets to dragonminez_lightmans while it ships.
 *
 * <p>Both mods redirect the same call sites in the same target methods
 * at the shared priority 1000 ({@code UpdateSkillC2S.lambda$handle$0},
 * {@code CreateTechniqueC2S.lambda$handle$0} and the master shop's
 * {@code initPurchaseButton}), and mixin lets only one owner per site:
 * the config that applies first wins and the other mod's
 * {@code @Redirect} is skipped, failing its {@code require = 1} with an
 * {@code InjectionError} that aborts the boot (cultivation#67). The
 * owner ruling gives the payment to lightmans when both mods ship, so
 * the mixins below apply only while lightmans is absent.</p>
 *
 * <p>This class holds the probe and the decision with no mixin or
 * Minecraft imports so the unit suite can grade them on a plain JVM;
 * {@code LightmansPaymentYieldPlugin} wires it into
 * {@code dragonminez_cultivation.mixins.json} (the {@code SBPMixinPlugin}
 * class-presence pattern from dmz-cult-backpack - mixin configs prepare
 * before {@code ModList} is guaranteed, so class presence is the actual
 * load-safety condition).</p>
 */
public final class LightmansPaymentYield {

    /** The lightmans entry class probed at config load. */
    static final String LIGHTMANS_MAIN =
            "org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans";

    /**
     * The dual-owned payment mixins. Every entry redirects
     * {@code getTrainingPointsExact}/{@code removeTrainingPoints} (or
     * the master shop's read of the same site) in a packet lightmans'
     * {@code ZeniSkillPaymentMixin}/{@code CreateTechniquePaymentMixin}/
     * {@code MastersSkillsZeniAffordMixin} also owns; the flow gate
     * ({@code SkillUpgradeRefusalMixin}) is NOT here - it prices
     * nothing, conflicts with nothing, and keeps the usage-driven
     * ladder (WP4-B2) enforced in every pack.
     */
    static final Set<String> YIELDED = Set.of(
            "org.bitwisemadness.dragonminezcultivation.mixin."
                    + "purchase.SkillPurchaseMixin",
            "org.bitwisemadness.dragonminezcultivation.mixin."
                    + "creation.CreateTechniqueCreationMixin",
            "org.bitwisemadness.dragonminezcultivation.mixin."
                    + "client.MastersSkillsMaterialCostMixin");

    private LightmansPaymentYield() {
    }

    /**
     * Class-presence probe for lightmans ({@code initialize=false} keeps
     * it inert - no {@code <clinit>} runs), fixed once at config load.
     *
     * @param loader the loader to probe on (the plugin's own)
     * @return true when the lightmans entry class is on the classpath
     */
    static boolean lightmansPresent(ClassLoader loader) {
        try {
            Class.forName(LIGHTMANS_MAIN, false, loader);
            return true;
        } catch (ClassNotFoundException | LinkageError ex) {
            return false;
        }
    }

    /**
     * The {@code shouldApplyMixin} decision.
     *
     * @param lightmansPresent the probe result
     * @param mixinClassName the mixin being prepared
     * @return true when the mixin applies in this pack
     */
    static boolean applies(boolean lightmansPresent, String mixinClassName) {
        return !lightmansPresent || !YIELDED.contains(mixinClassName);
    }
}
