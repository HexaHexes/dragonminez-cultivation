//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.storage;

import java.util.List;
import java.util.Set;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * The A9 gate for {@code dragonminez_cultivation.sbp.mixins.json}: the
 * SBP-targeted mixins apply only when Sophisticated Backpacks is on the
 * classpath. Without the mod the mixin classes are never loaded, so
 * cultivation runs clean - no missing-class crash, no dead mixin failing
 * to apply - and the same holds for packs that ship Sophisticated Core
 * (or Sophisticated Storage) without the backpacks.
 *
 * <p>The presence check probes SBP's entry class itself rather than
 * {@code ModList}: mixin configs prepare before ModList is guaranteed to
 * be built, and class presence is the actual load-safety condition for
 * these mixins. {@code initialize=false} keeps the probe inert (no
 * {@code <clinit>} runs), and the result is fixed once at config load.
 * Runtime touchpoints (the colour sync) still use the house
 * {@code ModList.get().isLoaded} guard.</p>
 */
public final class SBPMixinPlugin implements IMixinConfigPlugin {

    private static final String SBP_MAIN =
            "net.p3pp3rf1y.sophisticatedbackpacks.SophisticatedBackpacks";

    /** States the gate decision once, so runs can be grepped for it. */
    private static final String DECISION =
            "Spatial backpack mixins {} (Sophisticated Backpacks {})";

    private boolean present;

    @Override
    public void onLoad(String configPackage) {
        present = probe();
        DragonMineZCultivation.LOGGER.info(DECISION,
                present ? "enabled" : "standby",
                present ? "present" : "absent");
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName,
                                    String mixinClassName) {
        return present;
    }

    @Override
    public void acceptTargets(Set<String> myTargets,
                              Set<String> otherTargets) {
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

    private static boolean probe() {
        try {
            Class.forName(SBP_MAIN, false,
                    SBPMixinPlugin.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError ex) {
            return false;
        }
    }
}
//?}
