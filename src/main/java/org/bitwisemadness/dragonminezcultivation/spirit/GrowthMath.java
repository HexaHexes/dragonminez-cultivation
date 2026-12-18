package org.bitwisemadness.dragonminezcultivation.spirit;

import java.util.List;

/**
 * The growth arithmetic behind issue #2's live cultivation: the per-realm
 * time threshold a beast ages against (A97.3 renamed the axis grade ->
 * realm - realm mirrored grade, so every number below is unchanged),
 * the tick-by-tick advance that promotes
 * it when its within-realm progress fills, the predator payout, the stat
 * share growth buys and the core richness a long life carries. Pure
 * numbers with no Minecraft classes, so the unit suite pins every curve.
 */
public final class GrowthMath {

    /** Ticks one Minecraft day - the unit the richness age term counts. */
    public static final double TICKS_PER_DAY = 24000.0D;

    /** The concentration axis ceiling: density reads 0..1 like purity. */
    public static final double DENSITY_CEILING = 1.0D;

    private GrowthMath() {
    }

    /**
     * The ticks one realm step costs at the given realm: the base the
     * config ships, multiplied once per realm already held, so the high
     * realms take longer than the low ones (A97.3: the retired grade
     * walk's numbers, renamed - exact pacing parity).
     *
     * @param baseTicks the configured cost of the first step
     * @param scale the per-realm multiplier (1.0 = every step costs the base)
     * @param realm the realm being climbed out of
     * @return the ticks that step costs
     */
    public static double realmUpTicks(double baseTicks, double scale, int realm) {
        int steps = Math.max(SpiritRoll.MIN_REALM, realm);
        return Math.max(1.0D, baseTicks)
                * Math.pow(Math.max(1.0D, scale), steps - 1);
    }

    /**
     * One advance result: where the beast stands afterwards and how many
     * realms the input bought.
     *
     * @param realm the realm reached
     * @param progress the leftover within-realm progress (0 until the next fill)
     * @param ups the realm steps bought
     */
    public record Advance(int realm, float progress, int ups) {
    }

    /**
     * Accrues {@code ticks} of passive growth at the rate the current
     * realm's threshold sets, promoting on every fill and re-rating the
     * rate for whatever realm it lands on. Growth stops at the realm
     * cap (A97.3: 9 - the retired grade band's ceiling, so the walk is
     * numerically identical to the old grade walk).
     *
     * @param realm the realm the beast holds
     * @param progress its within-realm progress
     * @param ticks the ticks to accrue
     * @param baseTicks the configured first-step cost
     * @param scale the configured per-realm multiplier
     * @return the realm, leftover progress and steps bought
     */
    public static Advance advance(int realm, float progress, int ticks,
                                  double baseTicks, double scale) {
        int current = Math.max(SpiritRoll.MIN_REALM, realm);
        double points = Math.max(0.0D, progress);
        int ups = 0;
        for (int i = 0; i < ticks && current < SpiritRoll.MAX_REALM; i++) {
            points += 1.0D / realmUpTicks(baseTicks, scale, current);
            if (points >= 1.0D) {
                points -= 1.0D;
                current++;
                ups++;
            }
        }
        return new Advance(current, (float) points, ups);
    }

    /**
     * Banks a lump of growth (a predator's payout) and promotes on every
     * fill it buys, never past the realm cap (A97.3: 9).
     *
     * @param realm the realm the beast holds
     * @param progress its within-realm progress
     * @param gained the progress points added in one lump
     * @return the realm, leftover progress and steps bought
     */
    public static Advance consume(int realm, float progress, double gained) {
        int current = Math.max(SpiritRoll.MIN_REALM, realm);
        double points = Math.max(0.0D, progress) + Math.max(0.0D, gained);
        int ups = 0;
        while (points >= 1.0D && current < SpiritRoll.MAX_REALM) {
            points -= 1.0D;
            current++;
            ups++;
        }
        return new Advance(current, (float) points, ups);
    }

    /**
     * The growth value the stat pass scales by: a fresh realm-1 starts
     * at zero, every realm held and every within-realm point adds.
     *
     * @param realm the beast's realm
     * @param progress its within-realm progress (0..1)
     * @return the growth value
     */
    public static double growth(int realm, float progress) {
        return Math.max(0, realm - SpiritRoll.MIN_REALM)
                + Math.max(0.0D, progress);
    }

    /**
     * The attribute share growth buys, as a MULTIPLY_BASE amount: 0.1
     * per growth point reads +10 percent per point on every stat.
     *
     * @param perGrowth the configured stat gain per growth point
     * @param growth the growth value
     * @return the modifier amount
     */
    public static double statMultiplier(double perGrowth, double growth) {
        return Math.max(0.0D, perGrowth) * Math.max(0.0D, growth);
    }

    /**
     * One kill's payout: the configured base scaled by how the victim's
     * battle power compares to the killer's - far-weaker prey bottoms
     * out at the floor and stronger prey pays up to the ratio ceiling,
     * so a top-grade beast cannot farm a field of pigs.
     *
     * @param base the configured payout per kill
     * @param victimPower the victim's DMZ battle power
     * @param killerPower the killer's DMZ battle power
     * @param weakFloor the share a worthless victim still pays (0..1)
     * @param maxRatio the highest victim-power share that counts
     * @return the progress points the kill banks
     */
    public static double predatorGain(double base, double victimPower,
                                      double killerPower, double weakFloor,
                                      double maxRatio) {
        if (!(base > 0.0D)) {
            return 0.0D;
        }
        double ratio = Math.max(0.0D, victimPower)
                / Math.max(1.0D, killerPower);
        double scaled = Math.min(Math.max(1.0D, maxRatio),
                Math.max(0.0D, Math.max(weakFloor, ratio)));
        return base * scaled;
    }

    /**
     * How much richer a life makes a core: 1.0 for a fresh beast, one
     * step per configured day of age and per full within-realm point,
     * capped so the oldest beast stays a bounded multiple of a fresh one.
     *
     * @param ageTicks the age the beast carries
     * @param progress its within-realm progress
     * @param perDay the richness added per in-game day
     * @param perProgress the richness added per full progress point
     * @param cap the ceiling on the multiplier
     * @return the richness multiplier, at least 1.0
     */
    public static double richness(double ageTicks, double progress,
                                  double perDay, double perProgress,
                                  double cap) {
        double value = 1.0D
                + Math.max(0.0D, ageTicks) / TICKS_PER_DAY * Math.max(0.0D, perDay)
                + Math.max(0.0D, progress) * Math.max(0.0D, perProgress);
        return Math.min(Math.max(1.0D, cap), value);
    }

    /**
     * The density at a richness: the stamped base multiplied and clamped
     * into the concentration axis' 0..1 range.
     *
     * @param baseDensity the stamped base density
     * @param richness the richness multiplier
     * @return the density the core carries
     */
    public static double coreDensity(double baseDensity, double richness) {
        return Math.min(DENSITY_CEILING,
                Math.max(0.0D, baseDensity * Math.max(1.0D, richness)));
    }

    /**
     * The death-roll chance one bloodline class carries, read from the
     * configured per-class rows (mortal first, divine last).
     *
     * @param chances the configured rows, in class order
     * @param classIndex the dying beast's class index
     * @return that class' chance clamped to 0..1 (missing rows read 0)
     */
    public static double dropChance(List<Double> chances, int classIndex) {
        if (chances == null || classIndex < 0 || classIndex >= chances.size()) {
            return 0.0D;
        }
        Double chance = chances.get(classIndex);
        if (chance == null) {
            return 0.0D;
        }
        return Math.min(1.0D, Math.max(0.0D, chance));
    }
}
