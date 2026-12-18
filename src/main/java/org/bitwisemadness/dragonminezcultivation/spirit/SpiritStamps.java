//? if forge {
package org.bitwisemadness.dragonminezcultivation.spirit;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/**
 * The five stamp keys every spirit carrier shares - beast cores, spirit
 * herbs and the promoted mob's own persistent data (issue #2) - plus the
 * species key only the herb and core items carry.
 */
public final class SpiritStamps {

    /** The beast grade, 1-9. */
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
     * @return a tag carrying exactly the five shared stamps
     */
    public static CompoundTag stamps(SpiritRoll.Roll roll) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(GRADE, roll.grade());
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

    /**
     * The A62 refinement transfer: copy the input's canon A67 stamps -
     * realm stage, grade and source species - onto the machine's output
     * stack, exactly the three keys canon A62 names ("keeping their
     * realm and grade" plus the species). Unstamped inputs pass the
     * output through untouched, so an unstamped herb refines unstamped.
     * The assembled result is a fresh stack (Recipe#assemble), so the
     * mutation is safe; the stamping mixin calls this inside the furnace
     * block entity's burn and canBurn paths.
     *
     * @param input the machine's input stack (slot 0)
     * @param output the recipe's assembled output stack
     * @return the same output stack, carrying the input's stamps
     */
    public static ItemStack transferRefined(ItemStack input, ItemStack output) {
        CompoundTag in = input.getTag();
        if (in == null || !in.contains(REALM_STAGE)
                && !in.contains(GRADE) && !in.contains(SOURCE_SPECIES)) {
            return output;
        }
        CompoundTag out = output.getOrCreateTag();
        if (in.contains(REALM_STAGE)) {
            out.putInt(REALM_STAGE, in.getInt(REALM_STAGE));
        }
        if (in.contains(GRADE)) {
            out.putInt(GRADE, in.getInt(GRADE));
        }
        if (in.contains(SOURCE_SPECIES)) {
            out.putString(SOURCE_SPECIES, in.getString(SOURCE_SPECIES));
        }
        return output;
    }
}
//?}
