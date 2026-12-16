package org.bitwisemadness.dragonminezcultivation.alchemy;

import java.util.Set;

/**
 * The alchemy families spiritual cultivation no longer gates (owner
 * ruling: "Spiritual cultivation should stop gating Potions, Charms
 * and Equipment Upgrades ... those meditation focuses should
 * disappear").
 *
 * <p>The set is the ruling's three named families - potions, charms
 * and improvements ("Equipment Upgrades" reads as the Apotheosis
 * forge-rune ladder, not {@code growing}) - so the picker drops their
 * research options, the payout skips a stale research id (log and
 * skip, never the wrong track), and the menu shows their ladder
 * ungated. {@code pills} and {@code growing} keep their spirit
 * ceiling. Ids absent from this set keep the gated behaviour, so a
 * pack's own family stays gated until the owner rules otherwise.</p>
 */
public final class DeGatedFamilies {

    /** The ruling-named family ids. */
    private static final Set<String> IDS =
            Set.of("potions", "charms", "improvements");

    private DeGatedFamilies() {
    }

    /**
     * @param familyId the alchemy family id
     * @return true when the ruling removed that family's spirit gate
     */
    public static boolean contains(String familyId) {
        return familyId != null && IDS.contains(familyId);
    }
}
