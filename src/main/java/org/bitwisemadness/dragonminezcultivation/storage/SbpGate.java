package org.bitwisemadness.dragonminezcultivation.storage;

import java.util.function.Predicate;

/**
 * The A82 SBP registration gate: Sophisticated Backpacks (SBP) is the
 * one mod the spatial backpack line depends on, and every seam that
 * can register or expose backpack content asks THIS question through
 * an injected probe - the house {@code PouchKind.registers} shape, so
 * the gate's logic runs headless while the real wiring passes
 * {@code LoaderAccess::isLoaded}.
 *
 * <p>The mixin side does not come through here: the SBP mixin config
 * is gated by its own {@code SBPMixinPlugin} (class-presence probe,
 * mixin configs prepare before {@code ModList} exists).</p>
 */
public final class SbpGate {

    /** Sophisticated Backpacks' mod id (SBP). */
    public static final String SBP_NAMESPACE = "sophisticatedbackpacks";

    private SbpGate() {
    }

    /**
     * Whether the backpack line may register its content - the one
     * predicate every non-mixin seam funnels through (A82): the item
     * registration, the config section and any future seam pass
     * {@code LoaderAccess::isLoaded} in production and a fake probe
     * in tests.
     *
     * @param modLoaded the mod-presence probe (loader seam)
     * @return true when SBP is present and backpack content may exist
     */
    public static boolean sbpPresent(Predicate<String> modLoaded) {
        return modLoaded.test(SBP_NAMESPACE);
    }
}
