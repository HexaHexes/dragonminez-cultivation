package org.bitwisemadness.dragonminezcultivation.spirit;

import java.util.List;
import java.util.Random;

/**
 * The one grade / bloodline-class roll every omitted command argument falls
 * back to. The derived fields are placeholders (issue #2): the realm stage
 * mirrors the grade, energy amount grows linearly with it and density follows
 * the class index - the real formulas land with the growth milestone.
 */
public final class SpiritRoll {

    /** Bloodline classes from the plain-animal baseline up (issue #2). */
    public static final List<String> BLOODLINE_CLASSES =
            List.of("mortal", "spirit", "demon", "holy", "divine");

    /** Lowest grade a roll may hand out (the high grades are earned). */
    public static final int MIN_GRADE = 1;

    /** Highest grade a roll may hand out: grade N mirrors stage N. */
    public static final int MAX_GRADE = 9;

    /** Energy stored per grade on the placeholder ladder (issue #2). */
    public static final float AMOUNT_PER_GRADE = 100.0F;

    /** The placeholder ladder's top amount: a grade-9 carrier's energy. */
    public static final float MAX_ENERGY_AMOUNT = AMOUNT_PER_GRADE * MAX_GRADE;

    private static final Random RANDOM = new Random();

    private SpiritRoll() {
    }

    /**
     * Fills in whatever the caller left out: an omitted grade rolls 1-9
     * uniformly, an omitted class rolls one of the five uniformly (uniform
     * weights are a placeholder for the issue #2 config weights).
     *
     * @param grade the given grade, or null to roll one
     * @param bloodlineClass the given class, or null to roll one
     * @return the resolved roll
     */
    public static Roll roll(Integer grade, String bloodlineClass) {
        return roll(grade, bloodlineClass, RANDOM);
    }

    /**
     * The injectable form of {@link #roll(Integer, String)}.
     *
     * @param grade the given grade, or null to roll one
     * @param bloodlineClass the given class, or null to roll one
     * @param random the source of the rolled values
     * @return the resolved roll
     */
    public static Roll roll(Integer grade, String bloodlineClass, Random random) {
        int resolvedGrade = grade == null ? rollGrade(random) : grade;
        String resolvedClass = bloodlineClass == null
                ? BLOODLINE_CLASSES.get(random.nextInt(BLOODLINE_CLASSES.size()))
                : bloodlineClass;
        return derive(resolvedGrade, resolvedClass);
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

    private static int rollGrade(Random random) {
        return MIN_GRADE + random.nextInt(MAX_GRADE - MIN_GRADE + 1);
    }

    private static Roll derive(int grade, String bloodlineClass) {
        return new Roll(grade, bloodlineClass, grade,
                AMOUNT_PER_GRADE * grade,
                0.2F * (BLOODLINE_CLASSES.indexOf(bloodlineClass) + 1));
    }

    /**
     * Re-derives a carrier's roll at a NEW realm and grade (canon A54.2's
     * ley accrual): the same placeholder energy derivations as the
     * initial roll, except the realm no longer mirrors the grade - a
     * stepping herb carries its own realm axis from here on.
     *
     * @param realmStage the energy-ladder realm the step landed on, 1-based
     * @param grade the grade the step landed on, 1-9
     * @param bloodlineClass the class the carrier already carries
     * @return the re-derived roll
     */
    public static Roll deriveAt(int realmStage, int grade, String bloodlineClass) {
        return new Roll(grade, bloodlineClass, realmStage,
                AMOUNT_PER_GRADE * grade,
                0.2F * (BLOODLINE_CLASSES.indexOf(bloodlineClass) + 1));
    }

    /**
     * One resolved roll: the five stamps every spirit carrier shares.
     *
     * @param grade the beast grade, 1-9
     * @param bloodlineClass the class name
     * @param realmStage the energy-ladder stage the grade mirrors
     * @param energyAmount the stored energy (placeholder formula)
     * @param energyDensity the concentration (placeholder formula)
     */
    public record Roll(int grade, String bloodlineClass, int realmStage,
                       float energyAmount, float energyDensity) {
    }
}
