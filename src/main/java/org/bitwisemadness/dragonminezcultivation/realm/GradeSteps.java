package org.bitwisemadness.dragonminezcultivation.realm;

/**
 * The stepped grade math behind the realm multiplier (owner ruling:
 * "Realm cultivation stat multiplier should increase only with each
 * grade and realm and not with a grade's progress").
 *
 * <p>A grade is one layer of the holder's tier (realm), a realm is
 * one tier of the ladder. The earned count is every layer of the
 * tiers below plus the <em>completed</em> layers of the current tier
 * - the {@code floor} of the live progress - so progress inside a
 * grade never moves the factor; completing a grade steps it up by
 * one. Crossing a realm keeps every step the finished realm granted
 * (its last grade supplied the final step, the breakthrough itself
 * is neutral), while the same progress in a higher realm sits above
 * the same progress in a lower one. No Minecraft types, so the unit
 * suite grades these functions directly.</p>
 */
public final class GradeSteps {

    private GradeSteps() {
    }

    /**
     * @param layersBelow the layers of every tier below the holder's tier
     * @param progress the live progress inside the current tier (in layers)
     * @return the completed grade count - whole numbers only, never
     *     less than {@code layersBelow}
     */
    public static double earned(double layersBelow, double progress) {
        return layersBelow + Math.floor(progress);
    }

    /**
     * @param earned the completed grade count from {@link #earned(double, double)}
     * @param perGrade the configured multiplier step per earned grade
     * @return {@code 1 + perGrade x earned}, a flat 1.0 without a
     *     step or with the knob at zero
     */
    public static double factor(double earned, double perGrade) {
        if (perGrade == 0.0D || earned <= 0.0D) {
            return 1.0D;
        }
        return 1.0D + perGrade * earned;
    }
}
