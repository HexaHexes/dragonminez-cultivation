//? if forge {
package org.bitwisemadness.dragonminezcultivation.realm;

import com.dragonminez.common.stats.StatsData;
import java.util.Locale;
import net.minecraft.world.entity.player.Player;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.util.BonusValueFormat;

/**
 * Realm/grade as a stat multiplier (owner ruling: the realm/grade
 * multipliers are injected into DMZ's {@code getTotalMultiplier} like
 * forms, everything else goes through BonusStats): the factor is
 * {@code 1 + [realm.multiplierPerGrade] x grades earned}, where a
 * grade earned is one completed layer - the sum of the layers in the
 * tiers below the holder's tier plus the floor of the progress
 * inside the current tier (owner stepping ruling: a grade's live
 * progress does not count; see {@link GradeSteps}).
 *
 * <p>Derived state only: it reads the ladder (one map read) and the
 * capability, so it needs no storage and survives death and relog.
 * The factor steps (owner ruling: "increase only with each grade and
 * realm and not with a grade's progress"): only completed grades
 * count - see {@link GradeSteps} - so live progress inside a grade
 * never moves it, completing a grade does, and a breakthrough
 * banks the finished realm's grades without a further jump.</p>
 *
 * <p>The related sets are the owner's ruling - PHYSICAL covers STR,
 * SKP, STM, DEF and VIT (plus speed, which DMZ reads outside
 * {@code getTotalMultiplier} and therefore needs its own seam),
 * ENERGY covers PWR and ENE, and SPIRITUAL is attribute-less. The
 * aspect map answers the stats-page rows, whose aspects name the
 * track that feeds them: RES rides PHYSICAL because its payouts land
 * in DEF and STM, and the purity aspects ride their focus track so
 * the KPR/BPR rows state their realm factor (owner default - both
 * are cost divisors, their value itself never scales with realms).</p>
 *
 * <p><b>Canon A72 - the spirit path boosts all 8 stats.</b> The
 * SPIRITUAL ladder gets its own factor, stepping by
 * {@code multiplierPerGrade x realm.spiritualScale} per spiritual
 * grade earned (the owner's "smaller scale" - half the physical/
 * energy step at the 0.5 default), and that factor multiplies
 * <b>every</b> stat key DMZ asks about on top of the stat's own track
 * factor ({@link #totalFactorForStat}), plus both purity divisors at
 * their cost funnels ({@code CultivationAttributes.effectiveDivisor}).
 * The stat rows' own realm line keeps reading {@link #factorForStat}
 * (own track only), so a "Body Realm" line never absorbs the spirit
 * factor. Speed keeps its physical-only seam (not one of the ruled
 * 8 - flagged).</p>
 */
public final class RealmGradeMultiplier {

    private RealmGradeMultiplier() {
    }

    /**
     * The track DMZ's stat key belongs to, per the owner's related
     * sets (the keys arrive uppercased from DMZ; the comparison is
     * case-insensitive so a stray lowercase read still resolves).
     *
     * @param statKey the queried {@code getTotalMultiplier} key
     * @return the owning track, or null when no realm scales it
     */
    public static Track trackForStat(String statKey) {
        if (statKey == null) {
            return null;
        }
        if ("STR".equalsIgnoreCase(statKey)
                || "SKP".equalsIgnoreCase(statKey)
                || "STM".equalsIgnoreCase(statKey)
                || "DEF".equalsIgnoreCase(statKey)
                || "VIT".equalsIgnoreCase(statKey)) {
            return Track.PHYSICAL;
        }
        if ("PWR".equalsIgnoreCase(statKey)
                || "ENE".equalsIgnoreCase(statKey)) {
            return Track.ENERGY;
        }
        return null;
    }

    /**
     * The track an aspect feeds - the stats-page rows' side of the
     * same mapping (their aspects name their track, see the class
     * doc for RES). The purity aspects ride their focus track so the
     * KPR and BPR rows can state their realm factor (owner default:
     * ki Purity -> ENERGY, blood Purity -> PHYSICAL, matching the
     * focus picker's track lists).
     *
     * @param aspectId the aspect id
     * @return the owning track, or null when no realm scales it
     */
    public static Track trackForAspect(String aspectId) {
        if (aspectId == null) {
            return null;
        }
        return switch (aspectId) {
            case "str", "skp", "res", "vit", "blood_purity" -> Track.PHYSICAL;
            case "pwr", "ene", "ki_purity" -> Track.ENERGY;
            default -> null;
        };
    }

    /**
     * The Bonus entry name for the realm factor (owner ruling: the
     * entry reads {@code <Path> Realm:} - Body/Ki/Spirit from the
     * #38 path rename). The stock {@code BonusNameFormatter} is just
     * an underscore replace, so {@code Body_Realm} renders as
     * {@code Body Realm} with no lang key - the Sacred Water route.
     * The shared {@code AspectCatalog.BONUS_NAME} stays with the
     * aspect-fed flat entries; the realm entry no longer uses it.
     *
     * @param statKey the queried {@code getTotalMultiplier} key
     * @return the entry name, or null when no realm scales the key
     */
    public static String bonusName(String statKey) {
        return bonusName(trackForStat(statKey));
    }

    /**
     * The entry name for one track - the single home of the
     * Body/Ki/Spirit spelling both the Bonus entries and the
     * standalone realm line use (canon A65's one shared builder).
     *
     * @param track the track the factor rides
     * @return the raw entry name ({@code Body_Realm} ...), or null
     *     without a track
     */
    public static String bonusName(Track track) {
        if (track == null) {
            return null;
        }
        return switch (track) {
            case PHYSICAL -> "Body_Realm";
            case ENERGY -> "Ki_Realm";
            case SPIRITUAL -> "Spirit_Realm";
        };
    }

    /**
     * The standard realm-factor line (canon A65): byte-for-byte the
     * text the Bonus section's display-only entry renders -
     * {@code Body Realm: x1.015} - the raw name with the stock
     * underscore replace, {@code ": x"}, and the value through
     * {@link BonusValueFormat} (whole factors keep DMZ's whole-number
     * look, fractions print the synced precision, three decimals by
     * default, so a 0.005-grade step survives). Every row's
     * cultivation line on both panels routes through this one
     * builder; the entry mixins and the line emitters share the
     * wording by construction.
     *
     * @param track the track the factor rides (null = none)
     * @param factor the live realm factor
     * @return the line's text, or null when no realm scales it
     */
    public static String realmLine(Track track, double factor) {
        String name = bonusName(track);
        if (name == null || factor == 1.0D) {
            return null;
        }
        return name.replace('_', ' ') + ": x"
                + BonusValueFormat.flat(Locale.ROOT, factor);
    }

    /**
     * Grades earned on one track: every grade of the tiers below the
     * holder's tier, plus the <em>completed</em> grades of the
     * current realm (owner stepping ruling - live progress inside a
     * grade never moves the factor; under canon A77.4 the completed
     * count is derived from the curve thresholds the raw-XP progress
     * has crossed, see {@link CultivationData#completedGrades} and
     * {@link GradeSteps#earned}).
     *
     * @param track the cultivation track
     * @param data the holder's cultivation state
     * @return the completed grade count (0 without a loaded ladder)
     */
    public static double gradesEarned(Track track, CultivationData data) {
        if (track == null || data == null) {
            return 0.0D;
        }
        RealmLadder ladder = RealmLadderManager.INSTANCE.ladder(track)
                .orElse(null);
        if (ladder == null) {
            return 0.0D;
        }
        int tier = Math.min(Math.max(data.tier(track), 0),
                ladder.tiers().size());
        double below = 0.0D;
        for (int i = 0; i < tier; i++) {
            below += ladder.tier(i).layers();
        }
        return GradeSteps.earned(below, data.completedGrades(track));
    }

    /**
     * The realm factor for one track: 1.0 with no grades, no ladder
     * or the knob at zero, otherwise {@link GradeSteps#factor} over
     * the completed grades (stepped - see the class doc).
     *
     * @param track the cultivation track
     * @param data the holder's cultivation state
     * @return the multiplier to fold into DMZ's result
     */
    public static double factor(Track track, CultivationData data) {
        double perGrade = CultivationConfig.realmMultiplierPerGrade();
        if (perGrade == 0.0D || track == null || data == null) {
            return 1.0D;
        }
        return GradeSteps.factor(gradesEarned(track, data), perGrade);
    }

    /**
     * The realm factor behind a {@code getTotalMultiplier} key - the
     * read the realm mixin scales, null-safe down to 1.0.
     *
     * @param statKey the queried stat key
     * @param stats the reader's stats (carries the player)
     * @return the multiplier for that key (1.0 when none applies)
     */
    public static double factorForStat(String statKey, StatsData stats) {
        Track track = trackForStat(statKey);
        return track == null ? 1.0D : factor(track, stats);
    }

    /**
     * Canon A72: the multiplier DMZ's {@code getTotalMultiplier}
     * injection folds in - the stat's own track factor times the
     * spiritual factor - resolved through ONE capability read so the
     * per-stat hot path stays a single lookup. Every key DMZ asks
     * about receives the spirit factor, keys outside the track map
     * included (the ruling's "all 8 stats" reaches RES through this
     * side even though no track claims it).
     *
     * @param statKey the queried {@code getTotalMultiplier} key
     * @param stats the reader's stats (carries the player)
     * @return own-track factor x spiritual factor (1.0 x 1.0 when
     *     neither ladder has earned a grade or either knob is zero)
     */
    public static double totalFactorForStat(String statKey, StatsData stats) {
        CultivationData data = dataOf(stats);
        Track track = trackForStat(statKey);
        double own = track == null ? 1.0D : factor(track, data);
        return own * spiritualFactor(data);
    }

    /**
     * Canon A72: the SPIRITUAL ladder's factor - the same stepped
     * shape as the other paths, stepping by
     * {@code multiplierPerGrade x realm.spiritualScale} per spiritual
     * grade earned. A zero scale (config-off) answers exactly 1.0, so
     * pre-A72 behaviour is byte-identical.
     *
     * @param data the holder's cultivation state (null reads 1.0)
     * @return the spiritual factor (never below 1.0)
     */
    public static double spiritualFactor(CultivationData data) {
        double scale = CultivationConfig.realmSpiritualScale();
        if (scale == 0.0D || data == null) {
            return 1.0D;
        }
        double grades = gradesEarned(Track.SPIRITUAL, data);
        if (grades <= 0.0D) {
            return 1.0D;
        }
        return GradeSteps.factor(grades,
                CultivationConfig.realmMultiplierPerGrade() * scale);
    }

    /**
     * The spiritual factor on a player (the purity funnels' read).
     *
     * @param player the holder (null reads 1.0)
     * @return the spiritual factor
     */
    public static double spiritualFactor(Player player) {
        if (player == null) {
            return 1.0D;
        }
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
        return spiritualFactor(data);
    }

    /**
     * The physical realm factor behind {@code getSpeed()}: DMZ reads
     * speed outside {@code getTotalMultiplier} (the SPEED form
     * multiplier only), so speed needs this own seam to grow with the
     * body realm at all.
     *
     * @param stats the reader's stats (carries the player)
     * @return the multiplier to fold into DMZ's speed result
     */
    public static double factorForSpeed(StatsData stats) {
        return factor(Track.PHYSICAL, stats);
    }

    /**
     * @param track the cultivation track
     * @param stats the holder's stats (carries the player)
     * @return that track's factor, 1.0 without a usable holder
     */
    private static double factor(Track track, StatsData stats) {
        return factor(track, dataOf(stats));
    }

    /**
     * One capability resolve behind every per-stat read (the A72 hot
     * path folds the track and spirit factors through this single
     * lookup).
     *
     * @param stats the holder's stats (carries the player)
     * @return the holder's cultivation state, or null without one
     */
    private static CultivationData dataOf(StatsData stats) {
        Player player = stats == null ? null : stats.getPlayer();
        if (player == null) {
            return null;
        }
        return player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
    }
}
//?}
