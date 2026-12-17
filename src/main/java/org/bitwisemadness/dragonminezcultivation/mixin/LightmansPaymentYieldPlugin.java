//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin;

import java.util.List;
import java.util.Set;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * The issue #67 gate on {@code dragonminez_cultivation.mixins.json}:
 * while dragonminez_lightmans ships, its payment mixins own the DMZ
 * purchase packets exclusively, so this plugin withholds cultivation's
 * dual-owned payment mixins ({@link LightmansPaymentYield#YIELDED})
 * and everything else - including the UPGRADE refusal - applies as
 * before. Cultivation-only packs see no change at all.
 *
 * <p>The decision is logged once at config load
 * ({@code "Payment mixins yielded (dragonminez_lightmans present)"}),
 * so a boot documents its own precedence and the combined-mod gate can
 * grep for it. Same class-presence shape as dmz-cult-backpack's
 * {@code SBPMixinPlugin}: mixin configs prepare before {@code ModList}
 * is guaranteed, so the probe reads the classpath, not the mod list.</p>
 */
public final class LightmansPaymentYieldPlugin implements IMixinConfigPlugin {

    /** States the gate decision once, so runs can be grepped for it. */
    private static final String DECISION =
            "Payment mixins {} (dragonminez_lightmans {})";

    private boolean lightmansPresent;

    @Override
    public void onLoad(String configPackage) {
        lightmansPresent = LightmansPaymentYield.lightmansPresent(
                LightmansPaymentYieldPlugin.class.getClassLoader());
        DragonMineZCultivation.LOGGER.info(DECISION,
                lightmansPresent ? "yielded" : "applied",
                lightmansPresent ? "present" : "absent");
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName,
                                    String mixinClassName) {
        return LightmansPaymentYield.applies(lightmansPresent, mixinClassName);
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass,
                         String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass,
                          String mixinClassName, IMixinInfo mixinInfo) {
    }
}
//?}
