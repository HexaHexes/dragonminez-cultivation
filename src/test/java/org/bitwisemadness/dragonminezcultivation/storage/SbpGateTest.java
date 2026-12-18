package org.bitwisemadness.dragonminezcultivation.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * A82's SBP gate as pure predicate logic (the {@code PouchKind.registers}
 * shape): the backpack line opens only for Sophisticated Backpacks, and
 * the id every seam probes is pinned so a typo can never silently open
 * or close registration. The production wiring passes
 * {@code LoaderAccess::isLoaded}; the negative registration behaviour
 * (zero backpack content without SBP) needs a real pack without the mod
 * and stays flagged as untestable here.
 */
class SbpGateTest {

    @Test
    void theGateOpensOnlyForSophisticatedBackpacks() {
        assertTrue(SbpGate.sbpPresent(SbpGate.SBP_NAMESPACE::equals),
                "SBP itself must open the gate");
        assertFalse(SbpGate.sbpPresent(modId -> false),
                "a pack without SBP must register no backpack content");
        assertFalse(SbpGate.sbpPresent("apotheosis"::equals),
                "a different mod must not open the gate");
        assertEquals("sophisticatedbackpacks", SbpGate.SBP_NAMESPACE,
                "the probed mod id must stay Sophisticated Backpacks");
    }
}
