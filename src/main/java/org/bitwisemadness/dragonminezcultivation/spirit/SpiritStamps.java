//? if forge {
package org.bitwisemadness.dragonminezcultivation.spirit;

import net.minecraft.nbt.CompoundTag;

/**
 * The stamp keys every spirit carrier shares - beast cores, spirit
 * herbs and the promoted mob's own persistent data (issue #2) - plus the
 * species key only the herb and core items carry.
 *
 * <p>A97/A97.3 (full grade removal): herbs, cores, ores, ingots and
 * essence are REALM-only carriers now. The {@link #GRADE} key is
 * retired from every stamp this class writes - absent, never 0 - and
 * no reader below consults old grade NBT (canon A41.2's stance); the
 * constant survives only so tests can assert the key's ABSENCE.</p>
 */
public final class SpiritStamps {

    /**
     * RETIRED (A97): the grade stamp is absent from spirit-carrier NBT,
     * never 0. Kept as the key's name so tests can pin its absence.
     */
    public static final String GRADE = "grade";
    /** The rarity class: mortal, spirit, demon, holy or divine. */
    public static final String BLOODLINE_CLASS = "bloodline_class";
    /** The energy-ladder stage the grade mirrors. */
    public static final String REALM_STAGE = "realm_stage";
    /** Total stored energy (placeholder derivation). */
    public static final String ENERGY_AMOUNT = "energy_amount";
    /** Energy concentration (placeholder derivation). */
    public static final String ENERGY_DENSITY = "energy_density";
    /** The DMZ plant a spirit herb came from. */
    public static final String SOURCE_SPECIES = "source_species";

    private SpiritStamps() {
    }

    /**
     * @param roll the resolved roll
     * @return a tag carrying exactly the shared stamps - realm, class
     *     and the energy pair, with NO grade key (A97: grade removed
     *     from the five families, absent rather than 0)
     */
    public static CompoundTag stamps(SpiritRoll.Roll roll) {
        CompoundTag tag = new CompoundTag();
        tag.putString(BLOODLINE_CLASS, roll.bloodlineClass());
        tag.putInt(REALM_STAGE, roll.realmStage());
        tag.putFloat(ENERGY_AMOUNT, roll.energyAmount());
        tag.putFloat(ENERGY_DENSITY, roll.energyDensity());
        return tag;
    }

    /**
     * @param roll the resolved roll
     * @param sourceSpecies the DMZ plant id the spirit variant came from
     * @return the shared stamps plus the source species key
     */
    public static CompoundTag withSpecies(SpiritRoll.Roll roll, String sourceSpecies) {
        CompoundTag tag = stamps(roll);
        tag.putString(SOURCE_SPECIES, sourceSpecies);
        return tag;
    }
}
//?}
