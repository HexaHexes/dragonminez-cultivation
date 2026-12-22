//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.attribute.CultivationAttributes;
import org.bitwisemadness.dragonminezcultivation.attribute.PurityPurchase;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.focus.AspectCatalog;
import org.bitwisemadness.dragonminezcultivation.focus.FocusWriters;
import org.bitwisemadness.dragonminezcultivation.growth.StatGrowthTrickle;
import org.bitwisemadness.dragonminezcultivation.meditation.MeditationYield;
import org.bitwisemadness.dragonminezcultivation.network.BreakthroughC2S;
import org.bitwisemadness.dragonminezcultivation.realm.CultivationXpCurve;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.tribulation.Tribulation;
import org.bitwisemadness.dragonminezcultivation.util.MultiplierStat;
import org.bitwisemadness.dragonminezcultivation.weather.StormWeather;

/**
 * Canon A79 (+ A79.1/A79.2 + A77.4 + A88/A88.1): the per-grade
 * per-realm experience curve wired into the advancement flow - the
 * five {@code xpCurve} knobs at their owner-set defaults (base 100,
 * realm 2.2, grade step 0.16, divine 4.0, purity 0), progress as
 * RAW XP whose grade boundaries and breakthrough gate derive from
 * the curve on every read, the divine band's jump, the purity
 * discount priced at accrual, the knobs reshaping grade-up and
 * realm-up costs, and the stat-growth trickle (1 stat point = 1
 * meridian, growth.statTrickleRatio). The pure formula - including
 * the A79.2 twelve-cell owner table - is pinned by the unit suite
 * ({@code CultivationXpCurveTest}); this test grades the seam:
 * meridians in, XP and breakthroughs out.
 *
 * <p>ONE body on purpose: GameTest bodies in this suite overlap, so
 * a test that reads the shipped defaults while a sibling holds a
 * knob (or saves the config file under it) fails on timing, not on
 * behaviour. Every knob read therefore happens here, before the one
 * mutation window, and each window's {@code finally} restores its
 * knobs (sets retry through config-file locks).</p>
 *
 * <p>Keep the {@code expectedTests} count in
 * {@code build.forge.gradle} in sync with the total number of
 * {@code @GameTest} methods in this package, or the harness fails.
 * </p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class XpCurveGameTests {

    private XpCurveGameTests() {
    }

    /**
     * The whole A79/A77.4/A88 flow, in dependency order: config
     * knobs read at their owner defaults, the stat-growth trickle at
     * its 1:1 default, the shipped ladder metered meridian-by-
     * meridian through the live seam (100 / ... / 328 in realm 1,
     * the 1,753-XP realm total, the 220-XP realm-2 step), the divine
     * band's 4x jump, the purity path mapping, and the trickle ratio
     * switched off. The only config WRITE here is A88.1's off-state
     * pin: knob mutations storm the shared server config and poison
     * sibling tests' config-off restores (flagged for the fleet).
     */
    @GameTest(template = "empty")
    public static void xp_curve_meters_the_ladder(GameTestHelper helper) {
        assertShippedDefaults(helper);
        statGrowthTricklesOneToOne(helper);
        meterDefaultRealm(helper);
        meterDivineBand(helper);
        purityPathMapping(helper);
        statTrickleSwitchesOff(helper);
        helper.succeed();
    }

    /**
     * Canon A102.2's missing trigger + A106.3's attempt
     * preconditions, pinned end to end: the Cultivation screen's
     * Breakthrough button sends {@code BreakthroughC2S} and its server
     * seam drives the data layer's whole chain (fill ->
     * canBreakthrough -> sky preconditions -> tryBreakthrough). A
     * brimmed realm under an open sky advances exactly one tier
     * through the packet's production entry point; a roof over the
     * feet column refuses the same attempt without moving anything
     * (A106.3); a fresh realm refuses the action and a refused action
     * moves nothing. The divine-band gate itself is pinned by
     * DivinityGameTests - this pins the ACTION the owner's report said
     * never existed ("no way to breakthrough").
     *
     * @param helper the running test
     */
    @GameTest(template = "empty")
    public static void breakthrough_action_advances_a_brimmed_realm(
            GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = data(player);
        GameTestUtil.fillTrack(data, Track.ENERGY);
        if (!data.canBreakthrough(Track.ENERGY)) {
            throw new IllegalStateException("a filled energy realm must read"
                    + " as ready to break through");
        }

        // A106.3, refusal leg: this suite's structure sits at y=-59
        // with no sky above, so the ambient column already refuses -
        // a pure read of vanilla's light check, no queued updates.
        if (BreakthroughC2S.attemptAllowed(helper.getLevel(),
                player.blockPosition())) {
            throw new IllegalStateException("the low spawn must fail the"
                    + " A106.3 sky check (pos " + player.blockPosition()
                    + ") - the test area gained a sky; re-pin the"
                    + " refusal spot");
        }
        if (BreakthroughC2S.attemptBreakthrough(player, Track.ENERGY)) {
            throw new IllegalStateException("the attempt must refuse"
                    + " without open sky (A106.3)");
        }
        if (data.tier(Track.ENERGY) != 0) {
            throw new IllegalStateException("a refused attempt must not move"
                    + " the tier, got " + data.tier(Track.ENERGY));
        }

        // Success leg: probe upward for a spot the light engine
        // already calls open (ambient reads only), then run the same
        // attempt there.
        BlockPos base = player.blockPosition();
        BlockPos open = null;
        for (int dy = 8; dy <= 240 && open == null; dy += 8) {
            BlockPos candidate = base.above(dy);
            if (BreakthroughC2S.attemptAllowed(helper.getLevel(),
                    candidate)) {
                open = candidate;
            }
        }
        if (open == null) {
            throw new IllegalStateException("no open-sky spot within 240"
                    + " blocks above " + base + " - the A106.3 success"
                    + " leg needs a sky-lit test area");
        }
        player.setPos(open.getX() + 0.5D, open.getY(),
                open.getZ() + 0.5D);
        if (!BreakthroughC2S.attemptBreakthrough(player, Track.ENERGY)) {
            throw new IllegalStateException("the breakthrough action must"
                    + " advance a brimmed realm in the open (A102.2)");
        }
        if (data.tier(Track.ENERGY) != 1) {
            throw new IllegalStateException("the action must advance exactly"
                    + " one tier, got " + data.tier(Track.ENERGY));
        }
        if (data.canBreakthrough(Track.ENERGY)) {
            throw new IllegalStateException("a fresh realm must not read as"
                    + " ready");
        }
        if (BreakthroughC2S.attemptBreakthrough(player, Track.ENERGY)) {
            throw new IllegalStateException("the action must refuse a realm"
                    + " below its threshold");
        }
        if (data.tier(Track.ENERGY) != 1) {
            throw new IllegalStateException("a refused action must not move"
                    + " the tier, got " + data.tier(Track.ENERGY));
        }
        helper.succeed();
    }

    /**
     * Canon A106 + A106.1 + A106.2 + A106.4 pinned through the
     * production lifecycle: {@code begin} books the target-realm strike
     * count and rolls the thunderstorm; the storm's rain and thunder
     * start (level reads - the vanilla levels ramp from the flags, so
     * the start pins {@code > 0} and the settle legs await the exact
     * flags); dying mid-window fails to grade 1 of the CURRENT realm
     * (A106.2: raw-XP progress 0, the A79 grade-1 floor, realm
     * preserved) and restores the weather; the survival path restores
     * the weather and runs the breakthrough seam to a tier advance.
     * Each window closes before the strike cadence could resolve on
     * its own; strikes deliver no bolt entity (the self-contained
     * shape) - the strike's look rides the zone broadcast.
     *
     * @param helper the running test
     */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void tribulation_storm_and_penalty_lifecycle(
            GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = data(player);
        ServerLevel level = helper.getLevel();
        // The shared seam snapshots the RAW LevelData flags (the ramped
        // readers lag a flip by ~100 ticks) - read the expectation the
        // same way, else a decaying ramp disagrees with the seam.
        boolean wasRaining = level.getLevelData().isRaining();
        boolean wasThundering = level.getLevelData().isThundering();

        // A106.1 count (target-realm reading) + A106 damage scaling.
        if (Tribulation.strikesFor(2) != 2 || Tribulation.strikesFor(12) != 12
                || Tribulation.strikesFor(0) != 1) {
            throw new IllegalStateException("the strike count must be the"
                    + " target realm (A106.1 reading (a)), got "
                    + Tribulation.strikesFor(2) + "/"
                    + Tribulation.strikesFor(0));
        }
        if (!(Tribulation.strikeDamage(9, 9)
                        > Tribulation.strikeDamage(9, 1))
                || !(Tribulation.strikeDamage(9, 1)
                        > Tribulation.strikeDamage(1, 1))) {
            throw new IllegalStateException("strike damage must scale with"
                    + " the tribulant's realm AND grade (A106)");
        }

        // A106.3: the suite's spawn sits under cover - probe upward
        // for an open-sky spot (ambient reads only) before beginning.
        BlockPos base = player.blockPosition();
        BlockPos open = null;
        for (int dy = 8; dy <= 240 && open == null; dy += 8) {
            BlockPos candidate = base.above(dy);
            if (BreakthroughC2S.attemptAllowed(level, candidate)) {
                open = candidate;
            }
        }
        if (open == null) {
            throw new IllegalStateException("no open-sky spot within 240"
                    + " blocks above " + base + " - the A106 begin needs"
                    + " a sky-lit test area");
        }
        player.setPos(open.getX() + 0.5D, open.getY(),
                open.getZ() + 0.5D);

        // Availability: in the open but below the threshold, nothing
        // begins (the gate, not the sky, refuses here).
        if (Tribulation.begin(player, Track.ENERGY)) {
            throw new IllegalStateException("a realm below its threshold"
                    + " must not start a tribulation");
        }
        GameTestUtil.fillTrack(data, Track.ENERGY);
        if (!data.canBreakthrough(Track.ENERGY)) {
            throw new IllegalStateException("a filled realm must read ready");
        }
        // The storm seam's hold bookkeeping is the concurrently running
        // storm pin's too - the restore pins below read the seam fresh
        // in their own callback instead of trusting a count from here.
        if (!Tribulation.begin(player, Track.ENERGY)) {
            throw new IllegalStateException("a brimmed realm in the open"
                    + " must start its tribulation (A106)");
        }
        if (Tribulation.begin(player, Track.ENERGY)) {
            throw new IllegalStateException("one tribulation per player"
                    + " at a time");
        }

        helper.runAfterDelay(20L, () -> {
            // A106.4 leg 1: the storm's rain and thunder began.
            if (!(level.getRainLevel(1.0F) > 0.0F)
                    || !(level.getThunderLevel(1.0F) > 0.0F)) {
                throw new IllegalStateException("begin must roll a"
                        + " thunderstorm (A106.4), rain="
                        + level.getRainLevel(1.0F) + " thunder="
                        + level.getThunderLevel(1.0F));
            }
            // A106.2: dying mid-window fails - grade 1 of the CURRENT
            // realm, realm preserved, weather restored.
            Tribulation.onLivingDeath(new LivingDeathEvent(player,
                    level.damageSources().lightningBolt()));
            if (Tribulation.isActive(player)) {
                throw new IllegalStateException("the death must end the"
                        + " tribulation");
            }
            if (data.tier(Track.ENERGY) != 0) {
                throw new IllegalStateException("the fail must keep the"
                        + " realm, got tier " + data.tier(Track.ENERGY));
            }
            if (data.completedGrades(Track.ENERGY) != 0
                    || data.xpIntoGrade(Track.ENERGY) != 0.0D
                    || data.layerProgress(Track.ENERGY) != 0.0D) {
                throw new IllegalStateException("the fail must drop to grade"
                        + " 1 of the current realm (A79: progress 0), got "
                        + data.layerProgress(Track.ENERGY));
            }
            // The restore write is synchronous: with the seam emptied
            // the flags read back at the snapshot immediately (a
            // concurrent hold legally suppresses it - its own pin).
            if (StormWeather.holds(level) == 0
                    && (level.getLevelData().isRaining() != wasRaining
                            || level.getLevelData().isThundering()
                                    != wasThundering)) {
                throw new IllegalStateException("the fail must restore the"
                        + " pre-attempt weather (A106.4), rain="
                        + level.getLevelData().isRaining() + " thunder="
                        + level.getLevelData().isThundering());
            }

            // Survival leg: refill, begin, resolve through the
            // tribulation's own seam (weather + advance + line) - one
            // atomic body, so the same relative pins apply.
            GameTestUtil.fillTrack(data, Track.ENERGY);
            int holdsBeforeSurvival = StormWeather.holds(level);
            if (!Tribulation.begin(player, Track.ENERGY)) {
                throw new IllegalStateException("the second attempt"
                        + " must begin too");
            }
            if (!Tribulation.resolve(player, Track.ENERGY)) {
                throw new IllegalStateException("survival must run the"
                        + " breakthrough seam (A106)");
            }
            if (data.tier(Track.ENERGY) != 1) {
                throw new IllegalStateException("the tribulation must"
                        + " advance exactly one tier, got "
                        + data.tier(Track.ENERGY));
            }
            if (Tribulation.isActive(player)) {
                throw new IllegalStateException("a resolved tribulation"
                        + " must leave the table");
            }
            if (StormWeather.holds(level) != holdsBeforeSurvival) {
                throw new IllegalStateException("the survived attempt must"
                        + " release its storm hold, holds="
                        + StormWeather.holds(level) + " over "
                        + holdsBeforeSurvival);
            }
            if (holdsBeforeSurvival == 0
                    && (level.getLevelData().isRaining() != wasRaining
                            || level.getLevelData().isThundering()
                                    != wasThundering)) {
                throw new IllegalStateException("the survival must restore"
                        + " the pre-attempt weather (A106.4), rain="
                        + level.getLevelData().isRaining() + " thunder="
                        + level.getLevelData().isThundering());
            }
            helper.succeed();
        });
    }

    /**
     * Canon A111 pinned on the production seams: the lock engages at
     * {@code begin} ({@link Tribulation#movementLocked} - the seam
     * the {@code ServerMoveGateMixin} consults for every client move
     * packet) and the packet split it rides is the vanilla one
     * ({@code ServerboundMovePlayerPacket#hasPosition()} - a
     * position packet is the movement the gate refuses, a rotation
     * packet is the look-around that flows). The two exemptions hold
     * while the lock is up: the ki-charge seam still lands its state
     * write and its energy spend (the {@code UpdateStatC2S}
     * CHARGE_KI funnel - {@code Status.setChargingKi} +
     * {@code Resources.removeEnergy}), and the transform seam still
     * applies ({@code SelectFormC2S}'s write - {@code Character.
     * setSelectedFormGroup/setSelectedForm}). The survival end
     * releases the lock and the storm hold; the pose itself is
     * client-render state riding DMZ's animation channel (static +
     * runClient proof).
     *
     * @param helper the running test
     */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void tribulation_lock_exemptions_and_unlock(
            GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = data(player);
        ServerLevel level = helper.getLevel();
        boolean wasRaining = level.getLevelData().isRaining();
        boolean wasThundering = level.getLevelData().isThundering();
        GameTestUtil.fillTrack(data, Track.ENERGY);
        player.setPos(openSkySpot(helper, player));
        int holdsBefore = StormWeather.holds(level);

        if (!Tribulation.begin(player, Track.ENERGY)) {
            throw new IllegalStateException("a brimmed realm in the open"
                    + " must start its tribulation");
        }
        if (!Tribulation.movementLocked(player)) {
            throw new IllegalStateException("the movement lock must"
                    + " engage at begin (A111)");
        }

        // The packet split the gate rides: position packets carry the
        // movement (refused while locked), rotation-only packets are
        // the look-around that stays free.
        if (!new ServerboundMovePlayerPacket.Pos(0.5D, -59.0D, 0.5D,
                true).hasPosition()) {
            throw new IllegalStateException("a Pos move packet must read"
                    + " as position-bearing - the gate's refused half");
        }
        if (new ServerboundMovePlayerPacket.Rot(0.0F, 0.0F, true)
                .hasPosition()) {
            throw new IllegalStateException("a Rot move packet must read"
                    + " as rotation-only - the gate's free half (A111:"
                    + " looking around is not movement)");
        }

        // Exemption 1: the ki-charge funnel still lands while locked -
        // the state write the CHARGE_KI packet drives and the energy
        // spend the charge path rides.
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "StatsData missing"));
        stats.getResources().setCurrentEnergy(100.0F);
        // The mock's own max clamps the set (Resources caps at the
        // character's energy stat) - the ruling is that the spend
        // still MOVES the value while locked, not what the clamp does.
        float energyBefore = stats.getResources().getCurrentEnergy();
        stats.getStatus().setChargingKi(true);
        if (!stats.getStatus().isChargingKi()) {
            throw new IllegalStateException("the ki-charge state write"
                    + " must land while the lock is up (A111)");
        }
        stats.getResources().removeEnergy(1.0F);
        if (stats.getResources().getCurrentEnergy() >= energyBefore) {
            throw new IllegalStateException("the ki-charge energy spend"
                    + " must still move while the lock is up (A111), got "
                    + stats.getResources().getCurrentEnergy() + " over "
                    + energyBefore);
        }
        stats.getStatus().setChargingKi(false);

        // Exemption 2: the transform seam still applies while locked -
        // the write SelectFormC2S drives (group + form, both non-empty
        // per the packet's own isEmpty checks).
        stats.getCharacter().setSelectedFormGroup("base");
        stats.getCharacter().setSelectedForm("tribulation_pin");
        if (!"tribulation_pin".equals(stats.getCharacter()
                .getSelectedForm())
                || !"base".equals(stats.getCharacter()
                        .getSelectedFormGroup())) {
            throw new IllegalStateException("the transform write must"
                    + " apply while the lock is up (A111)");
        }
        stats.getCharacter().setSelectedForm("");
        stats.getCharacter().setSelectedFormGroup("");

        // The survival end releases the lock.
        if (!Tribulation.resolve(player, Track.ENERGY)) {
            throw new IllegalStateException("survival must run the"
                    + " breakthrough seam");
        }
        if (Tribulation.movementLocked(player)) {
            throw new IllegalStateException("the survival resolve must"
                    + " release the movement lock (A111)");
        }
        if (Tribulation.isActive(player)) {
            throw new IllegalStateException("a resolved tribulation"
                    + " must leave the table");
        }
        if (StormWeather.holds(level) != holdsBefore) {
            throw new IllegalStateException("the survived attempt must"
                    + " release its storm hold, holds="
                    + StormWeather.holds(level) + " over " + holdsBefore);
        }
        if (holdsBefore == 0
                && (level.getLevelData().isRaining() != wasRaining
                        || level.getLevelData().isThundering()
                                != wasThundering)) {
            throw new IllegalStateException("the survival must restore"
                    + " the pre-attempt weather (A106.4), rain="
                    + level.getLevelData().isRaining() + " thunder="
                    + level.getLevelData().isThundering());
        }
        helper.succeed();
    }

    /**
     * Canon A111's fail end: dying mid-tribulation releases the
     * movement lock exactly like the survival resolve does (the
     * A106.2 penalty itself is pinned by
     * {@code tribulation_storm_and_penalty_lifecycle}).
     *
     * @param helper the running test
     */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void tribulation_fail_releases_the_lock(
            GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = data(player);
        ServerLevel level = helper.getLevel();
        boolean wasRaining = level.getLevelData().isRaining();
        boolean wasThundering = level.getLevelData().isThundering();
        GameTestUtil.fillTrack(data, Track.ENERGY);
        player.setPos(openSkySpot(helper, player));
        int holdsBefore = StormWeather.holds(level);

        if (!Tribulation.begin(player, Track.ENERGY)) {
            throw new IllegalStateException("a brimmed realm in the open"
                    + " must start its tribulation");
        }
        if (!Tribulation.movementLocked(player)) {
            throw new IllegalStateException("the movement lock must"
                    + " engage at begin (A111)");
        }
        Tribulation.onLivingDeath(new LivingDeathEvent(player,
                level.damageSources().lightningBolt()));
        if (Tribulation.movementLocked(player)) {
            throw new IllegalStateException("the fail must release the"
                    + " movement lock (A111 end on every path)");
        }
        if (Tribulation.isActive(player)) {
            throw new IllegalStateException("the death must end the"
                    + " tribulation");
        }
        if (StormWeather.holds(level) != holdsBefore) {
            throw new IllegalStateException("the failed attempt must"
                    + " release its storm hold, holds="
                    + StormWeather.holds(level) + " over " + holdsBefore);
        }
        if (holdsBefore == 0
                && (level.getLevelData().isRaining() != wasRaining
                        || level.getLevelData().isThundering()
                                != wasThundering)) {
            throw new IllegalStateException("the fail must restore the"
                    + " pre-attempt weather (A106.4), rain="
                    + level.getLevelData().isRaining() + " thunder="
                    + level.getLevelData().isThundering());
        }
        helper.succeed();
    }

    /**
     * Canon A106.4's owner-recheck delta pinned on BOTH drop paths:
     * the tick loop's holder-gone branch (the mock never joins the
     * player list, so the first due strike drops the attempt) and the
     * logout event - which under A111 DROPS the attempt outright (the
     * A115 resume seam's flagged flip; the bar and the lock die with
     * it). Each drop releases the movement lock (A111) AND the storm
     * hold, so the weather restores when the last hold lets go - the
     * record no longer dies with the attempt.
     *
     * @param helper the running test
     */
    @GameTest(template = "empty", timeoutTicks = 1600)
    public static void tribulation_drop_restores_weather(
            GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = data(player);
        ServerLevel level = helper.getLevel();
        GameTestUtil.fillTrack(data, Track.ENERGY);
        player.setPos(openSkySpot(helper, player));

        // Drop leg 1 - the tick loop: the mock holder is absent from
        // the player list, so the first due strike (60 ticks in)
        // takes the holder-gone branch.
        if (!Tribulation.begin(player, Track.ENERGY)) {
            throw new IllegalStateException("a brimmed realm in the open"
                    + " must start its tribulation");
        }
        if (!Tribulation.movementLocked(player)) {
            throw new IllegalStateException("the movement lock must"
                    + " engage at begin (A111)");
        }
        helper.runAfterDelay(70L, () -> {
            if (Tribulation.isActive(player)) {
                throw new IllegalStateException("the holder-gone drop"
                        + " must end the tribulation");
            }
            if (Tribulation.movementLocked(player)) {
                throw new IllegalStateException("the drop must release"
                        + " the movement lock (A111)");
            }
            // Drop leg 2 - the logout event: the immediate path (the
            // tick loop is the belt for a missed event, never the
            // only one).
            GameTestUtil.fillTrack(data, Track.ENERGY);
            if (!Tribulation.begin(player, Track.ENERGY)) {
                throw new IllegalStateException(
                        "the second attempt must begin too");
            }
            if (!Tribulation.movementLocked(player)) {
                throw new IllegalStateException(
                        "the movement lock must engage again");
            }
            int holdsAtLogout = StormWeather.holds(level);
            Tribulation.onPlayerLoggedOut(
                    new PlayerEvent.PlayerLoggedOutEvent(player));
            if (Tribulation.isActive(player)) {
                throw new IllegalStateException("the logout drop must"
                        + " end the tribulation (A111's flip of the"
                        + " flagged resume seam)");
            }
            if (Tribulation.movementLocked(player)) {
                throw new IllegalStateException("the logout drop must"
                        + " release the lock");
            }
            // Same-callback read (statement-adjacent): a cross-callback
            // count would race the concurrent storm pins. The flag-level
            // restore is the seam's contract (A106/A108 suites pin it).
            if (StormWeather.holds(level) != holdsAtLogout - 1) {
                throw new IllegalStateException("the logout drop must"
                        + " release the attempt's storm hold, holds="
                        + StormWeather.holds(level) + " over "
                        + holdsAtLogout);
            }
            helper.succeed();
        });
    }

    /**
     * The owner's timeout ruling: an attempt cannot outlive its own
     * schedule - the tick loop expires it once the deadline passes,
     * releasing the lock, the bar and the storm hold WITHOUT the
     * A106.2 penalty (a timeout is not a death: the tier and the
     * grade progress are untouched). The pin drives the production
     * seam with a zero-length deadline ({@link Tribulation#begin(
     * Player, Track, int)} - the same overload production calls with
     * the flagged default), so the very next loop pass expires the
     * attempt BEFORE its first strike is ever due (60 ticks) - the
     * timeout, not the holder-gone drop, is the only seam that could
     * have ended it.
     *
     * @param helper the running test
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void tribulation_attempt_times_out(
            GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = data(player);
        ServerLevel level = helper.getLevel();
        boolean wasRaining = level.getLevelData().isRaining();
        boolean wasThundering = level.getLevelData().isThundering();
        GameTestUtil.fillTrack(data, Track.ENERGY);
        player.setPos(openSkySpot(helper, player));
        int tierBefore = data.tier(Track.ENERGY);

        if (!Tribulation.begin(player, Track.ENERGY, 0)) {
            throw new IllegalStateException("a brimmed realm in the open"
                    + " must start its tribulation");
        }
        if (!Tribulation.isActive(player)
                || !Tribulation.movementLocked(player)) {
            throw new IllegalStateException("the timed attempt must be"
                    + " live and locked before its deadline");
        }
        helper.runAfterDelay(20L, () -> {
            if (Tribulation.isActive(player)) {
                throw new IllegalStateException("the attempt must time"
                        + " out before its first strike is due (A111"
                        + " owner ruling: tribulations need a timeout)");
            }
            if (Tribulation.movementLocked(player)) {
                throw new IllegalStateException("the timeout must"
                        + " release the movement lock");
            }
            if (data.tier(Track.ENERGY) != tierBefore) {
                throw new IllegalStateException("the timeout is not the"
                        + " A106.2 fail - the realm must be untouched, "
                        + "got tier " + data.tier(Track.ENERGY) + " over "
                        + tierBefore);
            }
            if (StormWeather.holds(level) == 0
                    && (level.getLevelData().isRaining() != wasRaining
                            || level.getLevelData().isThundering()
                                    != wasThundering)) {
                throw new IllegalStateException("the timeout must"
                        + " release the storm hold (restore at the last"
                        + " hold), rain=" + level.getLevelData()
                                .isRaining() + " thunder="
                        + level.getLevelData().isThundering());
            }
            helper.succeed();
        });
    }

    /**
     * The strike's self-contained shape (owner rulings: no fire ticks,
     * no lightning-rod mechanics) pinned on {@code strikeOnce}: NO
     * {@code LightningBolt} entity ever enters the level (the old bolt
     * was the fire/rod/conversion mechanism - and the discriminator:
     * the entity DID enter the level even with a mock holder), the
     * tribulant takes the scaled damage DIRECTLY (the old damage box
     * never reached a mock - it is not in the entity list), and no
     * fire blocks appear at the strike.
     *
     * @param helper the running test
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void tribulation_strike_is_self_contained(
            GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = data(player);
        ServerLevel level = helper.getLevel();
        GameTestUtil.fillTrack(data, Track.ENERGY);
        player.setPos(openSkySpot(helper, player));
        float healthBefore = player.getHealth();

        if (!Tribulation.begin(player, Track.ENERGY)) {
            throw new IllegalStateException("a brimmed realm in the open"
                    + " must start its tribulation");
        }
        Tribulation.strikeOnce(player);

        if (!level.getEntities(EntityType.LIGHTNING_BOLT,
                entity -> true).isEmpty()) {
            throw new IllegalStateException("strikeOnce must spawn NO"
                    + " bolt entity (owner rulings: the entity is the"
                    + " fire/rod/conversion mechanism), got "
                    + level.getEntities(EntityType.LIGHTNING_BOLT,
                            entity -> true).size());
        }
        // The scaled damage is the tribulant's OWN realm/grade read -
        // fillTrack parks the mock at the ladder's top grade (9), so
        // the strike lands at 3x base (5.0 * (1 + 0.25 * 8)).
        float expectedDamage = Tribulation.strikeDamage(
                data.tier(Track.ENERGY) + 1,
                data.gradeIndex(Track.ENERGY) + 1);
        if (Math.abs((healthBefore - player.getHealth()) - expectedDamage)
                > 1.0E-3F) {
            throw new IllegalStateException("the strike must hand the"
                    + " tribulant the scaled damage itself (the old box"
                    + " never reached a mock), got "
                    + (healthBefore - player.getHealth()) + " over "
                    + expectedDamage);
        }
        for (BlockPos pos : BlockPos.betweenClosed(
                player.blockPosition().below(2).offset(-2, -2, -2),
                player.blockPosition().above(4).offset(2, 2, 2))) {
            if (level.getBlockState(pos).is(Blocks.FIRE)
                    || level.getBlockState(pos).is(Blocks.SOUL_FIRE)) {
                throw new IllegalStateException("the strike must place"
                        + " no fire blocks, found one at " + pos);
            }
        }
        if (!Tribulation.movementLocked(player)) {
            throw new IllegalStateException("one strike of two must"
                    + " keep the lock up");
        }
        helper.succeed();
    }

    /**
     * Probes upward for a spot the light engine already calls open
     * (ambient reads only) - the shared A106.3 precondition helper
     * for the A111 pin legs. The returned spot is CENTERED on the
     * block (x + 0.5, z + 0.5), ready for {@code player.setPos}.
     *
     * @param helper the running test
     * @param player the player whose column is probed
     * @return a centered open-sky position above the player
     */
    private static Vec3 openSkySpot(GameTestHelper helper,
                                    Player player) {
        BlockPos base = player.blockPosition();
        BlockPos open = null;
        for (int dy = 8; dy <= 240 && open == null; dy += 8) {
            BlockPos candidate = base.above(dy);
            if (BreakthroughC2S.attemptAllowed(helper.getLevel(),
                    candidate)) {
                open = candidate;
            }
        }
        if (open == null) {
            throw new IllegalStateException("no open-sky spot within 240"
                    + " blocks above " + base + " - the A106.3 attempt"
                    + " legs need a sky-lit test area");
        }
        return new Vec3(open.getX() + 0.5D, open.getY(),
                open.getZ() + 0.5D);
    }

    /**
     * Config knobs read (canon A79/A79.1/A79.2/A79.4.6/A88.1): the
     * four curve parameters at the owner's defaults (100 / 2.2 /
     * 0.16 / 4.0), the shared purity discount (0.0000429 - the same
     * knob the cost funnels divide by), the realm-1 total their sum
     * pins (1,753), the accrual rate, and the stat-trickle ratio at
     * its 1:1 default.
     *
     * @param helper the running test
     */
    private static void assertShippedDefaults(GameTestHelper helper) {
        if (Math.abs(CultivationConfig.xpBaseXp() - 100.0D) > 1.0E-12D) {
            throw new IllegalStateException("xpCurve.baseXp must default to the"
                    + " owner's 100 (A79.1), got " + CultivationConfig.xpBaseXp());
        }
        if (Math.abs(CultivationConfig.xpRealmMultiplier() - 2.2D) > 1.0E-12D) {
            throw new IllegalStateException("xpCurve.realmMultiplier must default"
                    + " to the owner's 2.2 (A79.1), got "
                    + CultivationConfig.xpRealmMultiplier());
        }
        if (Math.abs(CultivationConfig.xpGradeStep() - 0.16D) > 1.0E-12D) {
            throw new IllegalStateException("xpCurve.gradeStep must default to"
                    + " the table-derived 0.16 (A79.2), got "
                    + CultivationConfig.xpGradeStep());
        }
        if (Math.abs(CultivationConfig.xpDivineJump() - 4.0D) > 1.0E-12D) {
            throw new IllegalStateException("xpCurve.divineJump must default to"
                    + " the owner's 4.0 (A79.1), got "
                    + CultivationConfig.xpDivineJump());
        }
        if (Math.abs(CultivationConfig.purityDiscountScale() - 0.0000429D)
                > 1.0E-12D) {
            throw new IllegalStateException("purity.discountScale must default to"
                    + " the owner's 0.0000429 - the shared 30%-at-10000"
                    + " discount (A79.4.6), got "
                    + CultivationConfig.purityDiscountScale());
        }
        if (Math.abs(CultivationConfig.progressRateMultiplier() - 1.0D)
                > 1.0E-12D) {
            throw new IllegalStateException("realm.progressRateMultiplier must"
                    + " read 1.0 for the seam's point math, got "
                    + CultivationConfig.progressRateMultiplier());
        }
        if (Math.abs(CultivationConfig.statTrickleRatio() - 1.0D) > 1.0E-12D) {
            throw new IllegalStateException("growth.statTrickleRatio must default"
                    + " to the owner's 1:1 (A88.1), got "
                    + CultivationConfig.statTrickleRatio());
        }
        Player player = helper.makeMockPlayer();
        CultivationData data = data(player);
        double total = data.realmXpTotal(Track.ENERGY);
        if (Math.abs(total - 1753.0D) > 1.0E-9D) {
            throw new IllegalStateException("the shipped curve must price realm 1"
                    + " at 1,753 meridians, got " + total);
        }
        if (data.gradeXpTarget(Track.ENERGY) != 100.0D
                || data.completedGrades(Track.ENERGY) != 0) {
            throw new IllegalStateException("a fresh path must stand at grade 1"
                    + " with the 100-XP target, got target "
                    + data.gradeXpTarget(Track.ENERGY) + " completed "
                    + data.completedGrades(Track.ENERGY));
        }
    }

    /**
     * Canon A88/A88.1: stat dynamic growth trickles 1:1 into the
     * related path's realm - focus yields, AP purchases and the
     * breakthrough grant each pay their growth points, only the
     * mapped path moves, and the spiritual path (which owns no stat
     * aspects) never receives.
     *
     * @param helper the running test
     */
    private static void statGrowthTricklesOneToOne(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = data(player);

        // A focus yield: the growth, not the raw yield, is what
        // trickles - the realm seam would have paid the yield itself.
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("aspect:str"), 10.0D)) {
            throw new IllegalStateException("the str aspect must take its payout");
        }
        double strGrowth = data.focusGain("str");
        if (!(strGrowth > 0.0D)) {
            throw new IllegalStateException("the str payout must ledger growth");
        }
        GameTestUtil.expectNear(data.layerProgress(Track.PHYSICAL),
                GameTestUtil.accrual(player, strGrowth),
                "one str point must pay one meridian into PHYSICAL, times"
                        + " the A107 figure");
        GameTestUtil.expectNear(data.layerProgress(Track.ENERGY), 0.0D,
                "an energy realm must not move on a physical stat");
        GameTestUtil.expectNear(data.layerProgress(Track.SPIRITUAL), 0.0D,
                "the spiritual path owns no stats (flagged) and must not move");

        // The purity rows' growth converts to its anchor-point
        // vocabulary before trickling onto the energy path. The yield
        // stays small so the trickle lands inside the realm's ceiling.
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("aspect:" + AspectCatalog.KI_PURITY),
                0.01D)) {
            throw new IllegalStateException("the ki Purity aspect must pay");
        }
        double kiPoints = StatGrowthTrickle.growthPoints(
                AspectCatalog.KI_PURITY, data.focusGain(AspectCatalog.KI_PURITY));
        GameTestUtil.expectNear(data.layerProgress(Track.ENERGY),
                GameTestUtil.accrual(player, kiPoints),
                "ki Purity points must trickle 1:1 into ENERGY, times the"
                        + " A107 figure");
        GameTestUtil.expectNear(data.layerProgress(Track.PHYSICAL),
                GameTestUtil.accrual(player, strGrowth),
                "physical progress must not move on energy growth, times"
                        + " the A107 figure");

        // Canon A88.2: AP purchases are EXCLUDED from the trickle -
        // the stat grows, the meridians do not.
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
        double divisorBefore = CultivationAttributes.purityValue(
                player, AspectCatalog.KI_PURITY);
        stats.getResources().addPendingAttributePoints(3);
        if (PurityPurchase.buy(player, AspectCatalog.KI_PURITY, 3) != 3) {
            throw new IllegalStateException("the AP purchase must spend three"
                    + " points on ki Purity");
        }
        if (CultivationAttributes.purityValue(player,
                AspectCatalog.KI_PURITY) <= divisorBefore) {
            throw new IllegalStateException("the purchase must grow the stat");
        }
        GameTestUtil.expectNear(data.layerProgress(Track.ENERGY),
                GameTestUtil.accrual(player, kiPoints),
                "an AP purchase must trickle 0 meridians (A88.2), so the"
                        + " energy path stays at its A107 figure");

        // The grant fires through the same pay seam: the ladder
        // resets first, so the fresh realm opens with exactly the
        // grant's growth (0 == 0 when the gain knob is off).
        GameTestUtil.fillTrack(data, Track.PHYSICAL);
        if (!data.tryBreakthrough(player, Track.PHYSICAL)) {
            throw new IllegalStateException("a filled physical realm must"
                    + " break through");
        }
        GameTestUtil.expectNear(data.layerProgress(Track.PHYSICAL),
                GameTestUtil.accrual(player, StatGrowthTrickle.growthPoints(
                        AspectCatalog.BLOOD_PURITY,
                        data.focusGain(AspectCatalog.BLOOD_PURITY))),
                "the breakthrough grant must open the new realm with its"
                        + " growth points, times the A107 figure");
    }

    /**
     * The shipped defaults meter grade-up and realm-up exactly as the
     * curve states (canon A77.4): grade 1 costs the base 100 (the
     * owner's r0 g0 cell), the realm's last grade costs its 328 (r0
     * g8), the realm brims at their 1,753-XP sum and the
     * breakthrough consumes it; realm 2's first grade then carries
     * the 2.2 realm step (220).
     *
     * @param helper the running test
     */
    private static void meterDefaultRealm(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = data(player);

        pay(player, data, Track.ENERGY, 99.0D);
        GameTestUtil.expectNear(data.layerProgress(Track.ENERGY), 99.0D,
                "99 of grade 1's 100 meridians");
        if (data.gradeIndex(Track.ENERGY) != 0
                || data.xpIntoGrade(Track.ENERGY) != 99.0D
                || data.gradeXpTarget(Track.ENERGY) != 100.0D) {
            throw new IllegalStateException("99 XP must read grade 1 at 99 of"
                    + " 100, got grade " + data.gradeIndex(Track.ENERGY)
                    + " into " + data.xpIntoGrade(Track.ENERGY)
                    + " target " + data.gradeXpTarget(Track.ENERGY));
        }
        pay(player, data, Track.ENERGY, 1.0D);
        if (data.completedGrades(Track.ENERGY) != 1
                || data.xpIntoGrade(Track.ENERGY) != 0.0D
                || data.gradeXpTarget(Track.ENERGY) != 116.0D) {
            throw new IllegalStateException("the 100th meridian must complete"
                    + " grade 1 (A79.2 cell r0 g0) and open grade 2 at 116,"
                    + " got completed " + data.completedGrades(Track.ENERGY)
                    + " into " + data.xpIntoGrade(Track.ENERGY)
                    + " target " + data.gradeXpTarget(Track.ENERGY));
        }

        // Grades 2-8 at the shipped step: the pure curve is the
        // contract the seam pays, realm total 1,753 meridians.
        long middle = 0L;
        for (int grade = 1; grade < CultivationXpCurve.GRADES_PER_REALM - 1;
                grade++) {
            middle += shipped(0, grade);
        }
        pay(player, data, Track.ENERGY, middle);
        if (data.completedGrades(Track.ENERGY) != 8
                || data.gradeXpTarget(Track.ENERGY) != 328.0D) {
            throw new IllegalStateException("grades 2-8 must cost their curve"
                    + " sum (" + middle + ") and open grade 9 at the owner's"
                    + " 328 (A79.2 cell r0 g8), got completed "
                    + data.completedGrades(Track.ENERGY) + " target "
                    + data.gradeXpTarget(Track.ENERGY));
        }
        pay(player, data, Track.ENERGY, 328.0D);
        GameTestUtil.expectNear(data.layerProgress(Track.ENERGY), 1753.0D,
                "grade 9 must complete at exactly 328 meridians");
        if (!data.canBreakthrough(Track.ENERGY)) {
            throw new IllegalStateException("the realm must brim at its curve"
                    + " total (1,753 meridians)");
        }
        if (FocusWriters.pay(player, data,
                MeditationYield.parseFocus("realm:energy"), 100.0D)
                || data.layerProgress(Track.ENERGY) != 1753.0D) {
            throw new IllegalStateException("a brimming realm must take no more"
                    + " meridians (the breakthrough gate holds the ceiling)");
        }
        if (!data.tryBreakthrough(null, Track.ENERGY)
                || data.tier(Track.ENERGY) != 1
                || data.layerProgress(Track.ENERGY) != 0.0D) {
            throw new IllegalStateException("the realm-up must consume the"
                    + " realm's curve cost and reset the ladder");
        }

        // Realm 2's first grade carries the owner's 2.2 realm step.
        // The breakthrough passed no holder, so the A69 grant (and
        // its A88 trickle) stays out of this ladder-mechanics meter.
        pay(player, data, Track.ENERGY, 219.0D);
        if (data.completedGrades(Track.ENERGY) != 0
                || data.xpIntoGrade(Track.ENERGY) != 219.0D
                || data.gradeXpTarget(Track.ENERGY) != 220.0D) {
            throw new IllegalStateException("219 of realm 2 grade 1's 220"
                    + " meridians, got completed "
                    + data.completedGrades(Track.ENERGY) + " into "
                    + data.xpIntoGrade(Track.ENERGY) + " target "
                    + data.gradeXpTarget(Track.ENERGY));
        }
        pay(player, data, Track.ENERGY, 1.0D);
        if (data.completedGrades(Track.ENERGY) != 1
                || data.xpIntoGrade(Track.ENERGY) != 0.0D) {
            throw new IllegalStateException("the 220th meridian must complete"
                    + " realm 2 grade 1, got completed "
                    + data.completedGrades(Track.ENERGY) + " into "
                    + data.xpIntoGrade(Track.ENERGY));
        }
    }

    /**
     * The divine jump at the shipped defaults (canon A79/A79.1): the
     * mortal cap costs 54,876 per grade with the jump ignored, the
     * divine band costs 482,908 - the jump applied ON TOP of the
     * kept realm exponent (A79.2's formula ruling) - and the band's
     * first grade completes exactly at that number.
     *
     * @param helper the running test
     */
    private static void meterDivineBand(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = data(player);
        climbTo(player, data, 8);

        long mortal = CultivationXpCurve.xpForGrade(8, 0, 100.0D,
                2.2D, 0.16D, 4.0D);
        long mortalNoJump = CultivationXpCurve.xpForGrade(8, 0, 100.0D,
                2.2D, 0.16D, 1.0D);
        if (mortal != 54876L || mortalNoJump != mortal) {
            throw new IllegalStateException("the mortal cap must cost the"
                    + " owner's 54,876 with or without divineJump, got "
                    + mortal + " / " + mortalNoJump);
        }
        pay(player, data, Track.ENERGY, mortal);
        if (data.completedGrades(Track.ENERGY) != 1
                || data.xpIntoGrade(Track.ENERGY) != 0.0D) {
            throw new IllegalStateException("the last mortal realm must complete"
                    + " its first grade at 54,876 meridians, got completed "
                    + data.completedGrades(Track.ENERGY) + " into "
                    + data.xpIntoGrade(Track.ENERGY));
        }
        openDivineBand(player, data);

        long divine = shipped(9, 0);
        long divineNoJump = CultivationXpCurve.xpForGrade(9, 0, 100.0D,
                2.2D, 0.16D, 1.0D);
        if (divine != 482908L || divineNoJump != 120727L) {
            throw new IllegalStateException("the divine band must cost the"
                    + " owner's 482,908 with the jump and 120,727 without"
                    + " it (realm exponent kept), got " + divine + " / "
                    + divineNoJump);
        }
        pay(player, data, Track.ENERGY, 100000.0D);
        if (data.xpIntoGrade(Track.ENERGY) != 100000.0D
                || data.gradeXpTarget(Track.ENERGY) != 482908.0D) {
            throw new IllegalStateException("the divine grade must read 100,000"
                    + " of 482,908, got " + data.xpIntoGrade(Track.ENERGY)
                    + " of " + data.gradeXpTarget(Track.ENERGY));
        }
        // The exact remainder: one grade's cost completes it (A77.4).
        pay(player, data, Track.ENERGY, 482908.0D - 100000.0D);
        if (data.completedGrades(Track.ENERGY) != 1
                || data.xpIntoGrade(Track.ENERGY) != 0.0D) {
            throw new IllegalStateException("the divine grade must complete at"
                    + " exactly 482,908 meridians, got completed "
                    + data.completedGrades(Track.ENERGY) + " into "
                    + data.xpIntoGrade(Track.ENERGY));
        }
    }

    /**
     * The purity path mapping (canons A79/A88): ki Purity points
     * read on the energy path, blood Purity on the physical path,
     * the purity-less spiritual path reads 0, and a purity delta
     * converts to the row's anchor-point vocabulary while a main
     * stat passes through in its own units - the stat both the A79
     * discount and the A88 trickle consume. NO config is written
     * here: knob mutations storm the shared server config and
     * poison sibling tests' config-off restores (flagged for the
     * fleet; the discount's math is pinned by the unit suite).
     *
     * @param helper the running test
     */
    private static void purityPathMapping(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();

        // 1.9 divisor = 1000 stat points at the default anchor.
        player.getAttribute(CultivationAttributes.KI_PURITY.get())
                .setBaseValue(1.9D);
        GameTestUtil.expectNear(
                CultivationAttributes.xpPurityPoints(player, Track.ENERGY),
                1000.0D, "ki Purity stat points");
        GameTestUtil.expectNear(
                CultivationAttributes.xpPurityPoints(player, Track.PHYSICAL),
                0.0D, "blood Purity is untouched on this player");
        if (CultivationAttributes.xpPurityPoints(
                player, Track.SPIRITUAL) != 0.0D) {
            throw new IllegalStateException("the spiritual path has no purity"
                    + " stat, so its discount stat must read 0");
        }

        double delta = 0.09D;
        GameTestUtil.expectNear(StatGrowthTrickle.growthPoints(
                        AspectCatalog.KI_PURITY, delta),
                delta * 10000.0D / 9.0D,
                "a purity delta must convert to anchor points");
        GameTestUtil.expectNear(
                StatGrowthTrickle.growthPoints("str", delta), delta,
                "a main-stat delta must pass through in stat units");

        // The shared discount is LIVE (canon A79.4.6): the full stat
        // value - 10000 points - divides accrual and cost by 1.429
        // (the owner's 30% discount), so 100 points bank 142.9.
        player.getAttribute(CultivationAttributes.KI_PURITY.get())
                .setBaseValue(10.0D);
        GameTestUtil.expectNear(
                CultivationAttributes.xpPurityPoints(player, Track.ENERGY),
                10000.0D, "the full stat value must read 10000 points");
        GameTestUtil.expectNear(
                CultivationAttributes.effectiveDivisor(player,
                        AspectCatalog.KI_PURITY),
                1.429D, "the cost divisor at full value must be 1.429");
        CultivationData data = data(player);
        pay(player, data, Track.ENERGY, 100.0D);
        GameTestUtil.expectNear(data.layerProgress(Track.ENERGY), 142.9D,
                "100 points at the full-stat divisor must bank 142.9");
    }

    /**
     * The trickle ratio's off state (canon A88.1): at 0 the growth
     * still lands on the stat, but no meridians move - the knob is
     * the channel's gate.
     *
     * @param helper the running test
     */
    private static void statTrickleSwitchesOff(GameTestHelper helper) {
        GameTestUtil.setDoubleKnob("STAT_TRICKLE_RATIO", 0.0D);
        try {
            Player player = helper.makeMockPlayer();
            CultivationData data = data(player);
            if (!FocusWriters.pay(player, data,
                    MeditationYield.parseFocus("aspect:str"), 10.0D)) {
                throw new IllegalStateException("the str aspect must take its"
                        + " payout even with the trickle off");
            }
            if (data.focusGain("str") <= 0.0D) {
                throw new IllegalStateException("the stat must still grow with"
                        + " the trickle off");
            }
            GameTestUtil.expectNear(data.layerProgress(Track.PHYSICAL), 0.0D,
                    "growth.statTrickleRatio 0 must stop the meridian trickle");
        } finally {
            GameTestUtil.setDoubleKnob("STAT_TRICKLE_RATIO", 1.0D);
        }
    }

    /**
     * @param player the mock cultivator
     * @return the holder's cultivation state
     */
    private static CultivationData data(Player player) {
        return player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(
                        () -> new IllegalStateException("CultivationData missing"));
    }

    /**
     * @param realmIndex the zero-based realm
     * @param gradeIndex the zero-based grade
     * @return the cost at the shipped defaults
     */
    private static long shipped(int realmIndex, int gradeIndex) {
        return CultivationXpCurve.xpForGrade(realmIndex, gradeIndex,
                CultivationConfig.xpBaseXp(), CultivationConfig.xpRealmMultiplier(),
                CultivationConfig.xpGradeStep(), CultivationConfig.xpDivineJump());
    }

    /**
     * Climbs the energy ladder through the layer seam to a mortal
     * tier, each breakthrough resetting the ladder the way the game
     * does; the holder lands ON the target tier with a fresh ladder.
     *
     * @param player the climbing holder
     * @param data the holder's cultivation state
     * @param targetTier the zero-based tier to stand on
     */
    private static void climbTo(Player player, CultivationData data,
                                int targetTier) {
        while (data.tier(Track.ENERGY) < targetTier) {
            GameTestUtil.fillTrack(data, Track.ENERGY);
            if (!data.tryBreakthrough(null, Track.ENERGY)) {
                throw new IllegalStateException("climb blocked at tier "
                        + data.tier(Track.ENERGY));
            }
        }
    }

    /**
     * Fills the mortal cap, unlocks a divine form (canon A93: that
     * unlock IS the divinity) and takes the gate into the divine
     * band - the game's own opening sequence.
     *
     * @param player the climbing holder (must stand on tier 8)
     * @param data the holder's cultivation state
     */
    private static void openDivineBand(Player player, CultivationData data) {
        GameTestUtil.fillTrack(data, Track.ENERGY);
        GameTestUtil.unlockGodForm(player);
        if (!data.tryBreakthrough(null, Track.ENERGY)
                || data.tier(Track.ENERGY) != 9) {
            throw new IllegalStateException("divinity must open the band");
        }
    }

    /**
     * Pays meridians through the live seam - the realm focus write
     * the meditation payout uses - on one track, and fails loudly if
     * the write's paid flag disagrees with the ladder it moved.
     *
     * @param player the paying holder (carries the purity stat)
     * @param data the holder's cultivation state
     * @param track the path being paid
     * @param points the meridians to pay
     */
    private static void pay(Player player, CultivationData data, Track track,
                            double points) {
        double before = data.layerProgress(track);
        // Canon A107: the seam composes the figure, and these pins
        // price the CURVE (exact grade boundaries) - hand it the raw
        // that banks exactly `points`, so every literal stays literal.
        boolean paid = FocusWriters.pay(player, data,
                MeditationYield.parseFocus("realm:" + track.id()),
                points / MultiplierStat.of(player));
        double moved = data.layerProgress(track) - before;
        if (paid != (moved > 0.0D)) {
            throw new IllegalStateException("the realm focus paid flag (" + paid
                    + ") must match the ladder it moved (" + moved + ")");
        }
        if (!paid) {
            throw new IllegalStateException("the realm focus must pay " + points
                    + " meridians on " + track.id());
        }
    }
}
//?}
