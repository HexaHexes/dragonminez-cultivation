package org.bitwisemadness.dragonminezcultivation.spirit;

import java.util.List;
import java.util.Random;

/**
 * The one grade / bloodline-class roll every omitted command argument
 * falls back to. The derived fields are placeholders (issue #2): the
 * realm stage mirrors the axis value the roll was given - A97.3
 * renamed that axis grade -> realm for the spirit carriers, so the
 * mirror keeps every number identical to what the grade walk produced
 * - energy amount grows linearly with the realm (100 x realm, clamped
 * at the ladder's top, A97.3) and density follows the class index -
 * the real formulas land with the growth milestone.
 */
public final class SpiritRoll {

    /** Bloodline classes from the plain-animal baseline up (issue #2). */
    public static final List<String> BLOODLINE_CLASSES =
            List.of("mortal", "spirit", "demon", "holy", "divine");

    /** Lowest grade a roll may hand out (the high grades are earned). */
    public static final int MIN_GRADE = 1;

    /** Highest grade a roll may hand out: grade N mirrors stage N. */
    public static final int MAX_GRADE = 9;

    /**
     * Lowest realm a spirit-carrier roll may stamp (1-based; A97.3's
     * grade -> realm rename keeps the floor where the grade floor was).
     */
    public static final int MIN_REALM = 1;

    /**
     * Highest realm a carrier ROLL stamps (A97.3: the beast cap is 9 -
     * the retired grade band's ceiling, which is what makes the aging
     * walk numerically identical). FLAG: ley accrual still climbs to
     * the material ladder's 12; this bound covers the roll fallback and
     * the spirit commands' realm argument (range unchanged from the
     * old grade band).
     */
    public static final int MAX_REALM = 9;

    /** Energy stored per realm on the placeholder ladder (issue #2). */
    public static final float AMOUNT_PER_GRADE = 100.0F;

    /** The placeholder ladder's top amount: a realm-9 carrier's energy (realms 10+ clamp here, A97.3). */
    public static final float MAX_ENERGY_AMOUNT = AMOUNT_PER_GRADE * MAX_REALM;

    private static final Random RANDOM = new Random();

    private SpiritRoll() {
    }

    /**
     * Fills in whatever the caller left out: an omitted realm rolls
     * 1-9 uniformly, an omitted class rolls one of the five uniformly
     * (uniform weights are a placeholder for the issue #2 config
     * weights).
     *
     * @param realm the given realm (the roll's axis value; A97.3
     *     renamed this argument grade -> realm, numbers unchanged)
     * @param bloodlineClass the given class, or null to roll one
     * @return the resolved roll
     */
    public static Roll roll(Integer realm, String bloodlineClass) {
        return roll(realm, bloodlineClass, RANDOM);
    }

    /**
     * The injectable form of {@link #roll(Integer, String)}.
     *
     * @param realm the given realm, or null to roll one
     * @param bloodlineClass the given class, or null to roll one
     * @param random the source of the rolled values
     * @return the resolved roll
     */
    public static Roll roll(Integer realm, String bloodlineClass, Random random) {
        int resolvedRealm = realm == null ? rollRealm(random) : realm;
        String resolvedClass = bloodlineClass == null
                ? BLOODLINE_CLASSES.get(random.nextInt(BLOODLINE_CLASSES.size()))
                : bloodlineClass;
        return derive(resolvedRealm, resolvedClass);
    }

    /**
     * @param bloodlineClass the candidate class name
     * @return whether it names one of the five bloodline classes
     */
    public static boolean isBloodlineClass(String bloodlineClass) {
        return BLOODLINE_CLASSES.contains(bloodlineClass);
    }

    /**
     * @param grade the candidate grade
     * @return whether it sits inside the rollable 1-9 band
     */
    public static boolean isGrade(int grade) {
        return grade >= MIN_GRADE && grade <= MAX_GRADE;
    }

    /**
     * @param realm the candidate realm
     * @return whether it sits inside the carrier roll band 1-9 (A97.3's
     *     cap; the ley walk itself runs to the ladder's 12)
     */
    public static boolean isCarrierRealm(int realm) {
        return realm >= MIN_REALM && realm <= MAX_REALM;
    }

    private static int rollRealm(Random random) {
        return MIN_REALM + random.nextInt(MAX_REALM - MIN_REALM + 1);
    }

    private static Roll derive(int realmStage, String bloodlineClass) {
        return new Roll(realmStage, bloodlineClass, realmStage,
                amountFor(realmStage),
                0.2F * (BLOODLINE_CLASSES.indexOf(bloodlineClass) + 1));
    }

    /**
     * The placeholder energy stamp (A97.3): {@code 100 x realm},
     * clamped at the ladder's top so a divine-band realm still reads
     * at most {@link #MAX_ENERGY_AMOUNT} (the presence layer's own
     * clamp keeps this bounded on its side too).
     *
     * @param realmStage the energy-ladder realm, 1-based
     * @return the stored energy amount
     */
    private static float amountFor(int realmStage) {
        return Math.min(AMOUNT_PER_GRADE * Math.max(MIN_REALM, realmStage),
                MAX_ENERGY_AMOUNT);
    }

    /**
     * Re-derives a carrier's roll at a NEW realm and grade (canon A54.2's
     * ley accrual): the same placeholder energy derivations as the
     * initial roll, except the realm no longer mirrors the grade - a
     * stepping herb carries its own realm axis from here on. A97: the
     * energy amount reads the REALM (clamped at the ladder's top), so
     * the grade half is kept only as the Roll's mirror field.
     *
     * @param realmStage the energy-ladder realm the step landed on, 1-based
     * @param grade the grade the step's decode resolves, 1-9 (mirror field only)
     * @param bloodlineClass the class the carrier already carries
     * @return the re-derived roll
     */
    public static Roll deriveAt(int realmStage, int grade, String bloodlineClass) {
        return new Roll(grade, bloodlineClass, realmStage,
                amountFor(realmStage),
                0.2F * (BLOODLINE_CLASSES.indexOf(bloodlineClass) + 1));
    }

    /**
     * One resolved roll: the shared stamps every spirit carrier carries.
     *
     * @param grade the mirrored axis value (1-9; A97.3: realm renamed
     *     into this axis for carriers, so grade == realmStage on every
     *     roll built here - the field survives as the mirror)
     * @param bloodlineClass the class name
     * @param realmStage the energy-ladder stage the axis mirrors
     * @param energyAmount the stored energy (placeholder formula)
     * @param energyDensity the concentration (placeholder formula)
     */
    public record Roll(int grade, String bloodlineClass, int realmStage,
                       float energyAmount, float energyDensity) {
    }
}
