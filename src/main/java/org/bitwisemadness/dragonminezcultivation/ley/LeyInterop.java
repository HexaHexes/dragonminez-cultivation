//? if forge {
package org.bitwisemadness.dragonminezcultivation.ley;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.LoaderAccess;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import zone.moddev.mc.skysleylines.api.LeyLinesApi;
import zone.moddev.mc.skysleylines.api.LeySample;
import zone.moddev.mc.skysleylines.api.MagicAmount;
import zone.moddev.mc.skysleylines.api.Paradigm;
import zone.moddev.mc.skysleylines.api.PowerRequest;
import zone.moddev.mc.skysleylines.api.PowerResult;

/**
 * THE integration seam to Sky's Ley Lines (the ley spec's family rule:
 * every reference to {@code zone.moddev.mc.skysleylines} lives in this one
 * class, and every caller goes through an entry point that answers neutral
 * values when the mod, the feature or the dimension says no - so
 * cultivation runs unchanged with the mod absent).
 *
 * <p>Two independent site values, both read from the local field and both
 * zero off-line: <b>purity</b> (the gathered share of the field - a rate
 * that scales improvement and all three regens) and <b>quantity</b> (the
 * reachable nexus's remaining pool - what a draw may debit). The field
 * read is TTL-cached per player for {@code ley.rescanTicks}, the same
 * scan discipline as {@code FengShuiSite}, and is dropped on logout.
 * The presence layer (the ley addendum) drifts the two values the terms
 * derive from toward the equilibrium their inhabitants define: the drift
 * folds in once per side - the purity read by {@link #rate} and the
 * amount sized in the draw's reserve - and both sit exactly at the ley
 * base whenever no source is present.</p>
 *
 * <p>The draw moves the mod's own pool through its supported path: our
 * currency is registered in the paradigm catalogue during common setup,
 * then each draw converts raw to units ({@code convertAt}, which leaves
 * the account's total charge untouched) and the cycle's settlement
 * spends them ({@code spendAt}, the only step that lowers it) or returns
 * them to raw ({@code returnToRawAt}) with the payout's fate - so a
 * refused payout keeps no pool energy. The pool refills on the mod's own
 * {@code rechargeTicks} schedule and we never write it ourselves.</p>
 */
public final class LeyInterop {

    /** Sky's Ley Lines' mod id (the optional dependency). */
    public static final String LEY_MOD_ID = "skysleylines";

    /**
     * The currency this mod draws in ({@code dragonminez_cultivation:
     * cultivation}) - one paradigm, one currency, no player-facing use.
     */
    private static final ResourceLocation CURRENCY = new ResourceLocation(
            DragonMineZCultivation.MOD_ID, "cultivation");

    /** Our paradigm's id (globally unique, per the API contract). */
    private static final ResourceLocation PARADIGM_ID = new ResourceLocation(
            DragonMineZCultivation.MOD_ID, "ley");

    /**
     * Currency units per raw nexus energy: 1000 keeps every draw whole
     * (a fractional raw amount converts to exactly {@code raw x 1000}
     * units, so a spend can never be refused as non-integral).
     */
    private static final long UNITS_PER_RAW = 1000L;

    /** One recovery funding window: a game second, the knob's unit. */
    private static final long REGEN_WINDOW_TICKS = 20L;

    /** Which of DMZ's three per-second regens is asking for funding. */
    public enum Regen {
        /** {@code StatsData.getHealthRegenPerSecond()}. */
        HEALTH,
        /** {@code StatsData.getStaminaRegenPerSecond()}. */
        STAMINA,
        /** {@code StatsData.getEnergyRegenPerSecond(boolean)}. */
        ENERGY
    }

    /**
     * One cached field reading: the purity and raw field the terms derive
     * from, the presence-drifted amount the draw is sized by (the field
     * itself while no source has moved it), the reachable pool's remaining
     * total, the level it was taken in and the tick it expires on.
     */
    private record Reading(ServerLevel level, double purity, double field,
                           double amount, double pool, long expiresAt) {
    }

    /**
     * One reserved draw awaiting its settlement: the level and spot it
     * reserved at, the reading it was sized against, the whole units it
     * now holds as currency and the sitter those units belong to.
     */
    private record Draw(ServerLevel level, BlockPos pos, Reading site,
                        long units, UUID actor) {
    }

    /**
     * Per-player recovery funding: the next attempt tick and the tick the
     * last successful draw covers, per regen (server thread only).
     */
    private static final class RegenFund {
        private final long[] attemptAt = new long[Regen.values().length];
        private final long[] fundedUntil = new long[Regen.values().length];
    }

    /** The reading an unreadable position answers (never cached). */
    private static final Reading NEUTRAL =
            new Reading(null, 0.0D, 0.0D, 0.0D, 0.0D, Long.MIN_VALUE);

    /** Per-player field cache (server thread only, like the cycle). */
    private static final Map<UUID, Reading> CACHE = new HashMap<>();

    /** Per-player recovery funding windows (server thread only). */
    private static final Map<UUID, RegenFund> FUNDS = new HashMap<>();

    /** The cycle's unsettled draw (null when nothing was drawn). */
    private static Draw PENDING;

    private LeyInterop() {
    }

    // --- registration -------------------------------------------------

    /**
     * Common setup (mod bus): registers our currency while the paradigm
     * catalogue is still open, but only when Sky's Ley Lines is actually
     * installed - without the mod no API class is ever resolved.
     *
     * @param event the common setup event (its work queue runs before the
     *     catalogue freezes at load complete)
     */
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        if (!LoaderAccess.isLoaded(LEY_MOD_ID)) {
            return;
        }
        event.enqueueWork(LeyInterop::registerCurrency);
    }

    /**
     * Opens our paradigm with its single currency at a fixed
     * units-per-raw rate. The supplier is read once per server start by
     * the mod (never inside a transaction), so the rate can be a constant.
     */
    public static void registerCurrency() {
        try {
            LeyLinesApi.paradigms().register(new Paradigm<>(PARADIGM_ID,
                    null, List.of(new Paradigm.Currency(CURRENCY,
                            () -> MagicAmount.of(UNITS_PER_RAW)))));
        } catch (IllegalStateException catalogueClosed) {
            // Mod load order put the mod's freeze ahead of our task: the
            // currency stays unknown and every draw fails neutral instead
            // of breaking the boot.
            DragonMineZCultivation.LOGGER.warn(
                    "Sky's Ley Lines froze its paradigm catalogue before"
                            + " cultivation could register {}; ley draws"
                            + " will read neutral this session",
                    CURRENCY);
        }
    }

    // --- site terms ---------------------------------------------------

    /**
     * The improvement-rate term: {@code 1 + ley.purityScale x purity}.
     * Neutral (1.0) whenever the feature is off, the mod is absent or the
     * sitter's spot gathers nothing from a nexus.
     *
     * @param player the meditating player
     * @return the ley rate multiplier (1.0 when neutral)
     */
    public static double rate(Player player) {
        if (!ready(player)) {
            return 1.0D;
        }
        return LeyMath.rate(reading(player).purity(),
                CultivationConfig.leyPurityScale());
    }

    /**
     * The quantity term: sizes this cycle's share of the reachable nexus
     * pool and reserves it in our currency ({@code convertAt}), returning
     * the progress it bought ({@code drawn x ley.conversion}). The reserve
     * never lowers the pool's total charge - only the settlement's spend
     * can - so a refused payout keeps no pool energy. Empty pool, off-line
     * spot, disabled feature or a refused transaction all answer 0 - the
     * yield then falls back to the feng-shui chain and never drops below
     * today's numbers.
     *
     * @param player the meditating player (server thread, one cycle)
     * @return the additive progress this draw reserved for (0 when nothing
     *     could be drawn)
     */
    public static double draw(Player player) {
        releaseOrphaned();
        if (!ready(player) || !(player.level() instanceof ServerLevel level)) {
            return 0.0D;
        }
        Reading site = reading(player);
        Draw reservation = reserve(player, level, player.blockPosition(),
                site, CultivationConfig.leyDrawAmount());
        PENDING = reservation;
        if (reservation == null) {
            return 0.0D;
        }
        return LeyMath.progress(
                (double) reservation.units() / (double) UNITS_PER_RAW,
                CultivationConfig.leyConversion());
    }

    /**
     * Settles the cycle's draw with the payout's fate: a landed payout
     * spends the reservation (the one step that lowers the pool's total
     * charge), every other outcome returns it to raw - so a refused payout
     * keeps no pool energy. The reservation is consumed here, so a repeat
     * settle finds nothing to spend and nothing to return.
     *
     * @param paid whether the composed yield actually landed
     */
    public static void settleDraw(boolean paid) {
        Draw draw = PENDING;
        PENDING = null;
        // NONE only when nothing was drawn: the neutral paths never
        // reserve, so they owe the pool no settlement either.
        LeyMath.Settlement settlement = LeyMath.settlement(draw != null, paid);
        if (settlement == LeyMath.Settlement.NONE) {
            return;
        }
        try {
            boolean spent = settlement == LeyMath.Settlement.SPEND
                    && spend(draw);
            if (!spent) {
                release(draw);
            }
        } catch (RuntimeException failure) {
            DragonMineZCultivation.LOGGER.warn(
                    "The ley draw could not settle; the pool keeps its"
                            + " reservation", failure);
        }
    }

    /**
     * The recovery term: {@code 1 + ley.purityScale x purity} while a draw
     * is funded for this second, 1.0 otherwise. Each regen (health,
     * stamina, ki) funds at most once per game second by drawing
     * {@code ley.regenDrawPerSecond x field} from the pool - a neutral
     * spot, an empty pool or the mod being absent never pays for a boost,
     * so the stock regen runs untouched.
     *
     * @param player the regenerating player
     * @param regen which regen is asking (funding is per regen)
     * @return the recovery multiplier (1.0 when unfunded or neutral)
     */
    public static double recoveryFactor(Player player, Regen regen) {
        if (!ready(player) || !(player.level() instanceof ServerLevel level)) {
            return 1.0D;
        }
        Reading site = reading(player);
        double factor = LeyMath.rate(site.purity(),
                CultivationConfig.leyPurityScale());
        if (factor == 1.0D) {
            // Nothing to boost and nothing worth drawing for.
            return 1.0D;
        }
        long now = level.getGameTime();
        RegenFund fund = FUNDS.computeIfAbsent(player.getUUID(),
                key -> new RegenFund());
        int slot = regen.ordinal();
        if (now >= fund.attemptAt[slot]) {
            fund.attemptAt[slot] = now + REGEN_WINDOW_TICKS;
            double taken = debit(player, level, site,
                    CultivationConfig.leyRegenDrawPerSecond());
            fund.fundedUntil[slot] = taken > 0.0D
                    ? now + REGEN_WINDOW_TICKS : now;
        }
        return now < fund.fundedUntil[slot] ? factor : 1.0D;
    }

    /**
     * The sitter's raw local field strength (0 off-line) - the reading the
     * terms derive from, exposed so tests can state the position's ley
     * status directly.
     *
     * @param player the player to read under
     * @return the natural field strength at their feet (0 when neutral)
     */
    public static double fieldAt(Player player) {
        if (!ready(player)) {
            return 0.0D;
        }
        return reading(player).field();
    }

    /**
     * Drops a leaver's cached reading, funding windows and presence
     * state - fresh on their return, and never a stale reading from
     * another world.
     *
     * @param event the logout
     */
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        CACHE.remove(id);
        FUNDS.remove(id);
        PresenceLayer.forget(id);
    }

    // --- internals ----------------------------------------------------

    /**
     * The feature and mod gate every entry point shares: without the mod
     * no {@code zone.moddev...} class is ever touched, and with the feature
     * off the terms stay exactly neutral.
     *
     * @param player the player under test (may be null)
     * @return whether the ley layer may read the field for this player
     */
    private static boolean ready(Player player) {
        return player != null && CultivationConfig.leyEnabled()
                && LoaderAccess.isLoaded(LEY_MOD_ID);
    }

    /**
     * The fresher of the cached reading and a new scan, at most one scan
     * per {@code ley.rescanTicks} per player (and never across levels).
     *
     * @param player the sitter
     * @return their current field reading
     */
    private static Reading reading(Player player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return NEUTRAL;
        }
        long now = level.getGameTime();
        UUID id = player.getUUID();
        Reading cached = CACHE.get(id);
        if (cached != null && cached.level() == level
                && cached.expiresAt() > now) {
            return cached;
        }
        Reading fresh = sample(level, player, now);
        CACHE.put(id, fresh);
        return fresh;
    }

    /**
     * One field read: the local purity and raw strength from the sampler,
     * plus the reachable nexus's remaining pool from a quote (empty
     * outside a usable nexus, so an off-line spot quotes exactly 0). The
     * presence layer drifts the base values once here - the single fold
     * for both sides, before the terms read them.
     *
     * @param level the sitter's level (server thread)
     * @param player the sitter
     * @param now the current game time (stamps the TTL)
     * @return the fresh reading
     */
    private static Reading sample(ServerLevel level, Player player, long now) {
        BlockPos pos = player.blockPosition();
        LeyLinesApi.Context context = LeyLinesApi.forLevel(level);
        LeySample sample = context.field().sample(
                pos.getX(), pos.getY(), pos.getZ());
        double field = sample.naturalStrength();
        double pool = context.power().quoteAt(
                pos.getX(), pos.getY(), pos.getZ())
                .map(snapshot -> snapshot.account().total().doubleValue())
                .orElse(0.0D);
        double purity = LeyMath.purity(field, sample.nexusStrength());
        PresenceEquilibrium.Area area = PresenceLayer.read(player, level, pos,
                new PresenceEquilibrium.Area(field, purity), now);
        return new Reading(level, area.purity(), field, area.amount(), pool,
                now + CultivationConfig.leyRescanTicks());
    }

    /**
     * The reserve half of a draw: converts this spot's share of raw into
     * our currency - the operation that leaves the account's total charge
     * untouched, so only the spend after a landed payout ever lowers it.
     * The amount is clamped to the site's presence-drifted supply (the
     * raw field while nothing has moved it) and the pool first, and a
     * refused transaction moves nothing. This sizing runs exactly once
     * for every draw, meditation cycle and regen debit alike.
     *
     * @param player the sitter (names the transaction's actor)
     * @param level the sitter's level (server thread)
     * @param pos the spot the reservation is taken at
     * @param site the current reading
     * @param requested the configured raw amount for this draw
     * @return the reservation (null when nothing moved)
     */
    private static Draw reserve(Player player, ServerLevel level,
                                BlockPos pos, Reading site, double requested) {
        double drawn = LeyMath.draw(requested, site.amount(), site.pool());
        long units = (long) Math.floor(drawn * UNITS_PER_RAW);
        if (units <= 0L) {
            return null;
        }
        LeyLinesApi.Context context = LeyLinesApi.forLevel(level);
        PowerResult converted = context.power().convertAt(pos.getX(),
                pos.getY(), pos.getZ(), CURRENCY,
                MagicAmount.fraction(units, UNITS_PER_RAW),
                consumer(player.getUUID()));
        return converted.succeeded()
                ? new Draw(level, pos, site, units, player.getUUID()) : null;
    }

    /**
     * Spends a reservation's units - the one step that lowers the pool's
     * total charge - and keeps the cached pool honest with the take.
     *
     * @param draw the reservation to spend
     * @return whether the spend committed
     */
    private static boolean spend(Draw draw) {
        LeyLinesApi.Context context = LeyLinesApi.forLevel(draw.level());
        PowerResult spent = context.power().spendAt(draw.pos().getX(),
                draw.pos().getY(), draw.pos().getZ(), CURRENCY, draw.units(),
                consumer(draw.actor()));
        if (!spent.succeeded()) {
            return false;
        }
        shrink(draw.actor(), draw.site(),
                (double) draw.units() / (double) UNITS_PER_RAW);
        return true;
    }

    /**
     * Returns a reservation's units to raw - the exact inverse of the
     * reserve, same currency, spot and actor. A refusal leaves the units
     * in currency form: the pool's total charge is intact either way,
     * because only a spend ever lowers it.
     *
     * @param draw the reservation to return
     */
    private static void release(Draw draw) {
        LeyLinesApi.Context context = LeyLinesApi.forLevel(draw.level());
        PowerResult released = context.power().returnToRawAt(
                draw.pos().getX(), draw.pos().getY(), draw.pos().getZ(),
                CURRENCY, draw.units(), consumer(draw.actor()));
        if (!released.succeeded()) {
            DragonMineZCultivation.LOGGER.warn(
                    "Sky's Ley Lines refused to return {} units of {} at"
                            + " ({}, {}, {}): {}", draw.units(), CURRENCY,
                    draw.pos().getX(), draw.pos().getY(), draw.pos().getZ(),
                    released.status());
        }
    }

    /**
     * Returns a reservation that outlived its cycle: the settlement is
     * the statement right after the payout decision, so a survivor means
     * the payout never landed and the pool is owed its units back.
     */
    private static void releaseOrphaned() {
        Draw orphan = PENDING;
        if (orphan == null) {
            return;
        }
        PENDING = null;
        release(orphan);
    }

    /**
     * One whole debit for the recovery draws: reserve and spend inside
     * the same call, answering the raw energy that moved - a refused
     * spend gives its reservation back instead of leaving units behind.
     *
     * @param player the sitter (names the transaction's actor)
     * @param level the sitter's level (server thread)
     * @param site the current reading
     * @param requested the configured raw amount for this draw
     * @return the raw energy actually taken (0 when nothing moved)
     */
    private static double debit(Player player, ServerLevel level,
                                Reading site, double requested) {
        Draw draw = reserve(player, level, player.blockPosition(), site,
                requested);
        if (draw == null) {
            return 0.0D;
        }
        if (spend(draw)) {
            return (double) draw.units() / (double) UNITS_PER_RAW;
        }
        release(draw);
        return 0.0D;
    }

    /**
     * The consumer every transaction of ours is booked under: our single
     * currency, attributed to the sitter the draw belongs to.
     *
     * @param actor the player the transaction belongs to
     * @return the ledger's consumer record
     */
    private static PowerRequest.Consumer consumer(UUID actor) {
        return new PowerRequest.Consumer(CURRENCY, Optional.of(actor));
    }

    /**
     * Keeps the cached pool honest between rescans, so one window never
     * offers the same energy twice (the ledger would refuse the second
     * draw anyway; this just fails faster).
     *
     * @param id the sitter whose cache to adjust
     * @param site the reading the debit came from
     * @param taken the raw energy just debited
     */
    private static void shrink(UUID id, Reading site, double taken) {
        CACHE.computeIfPresent(id, (key, cached) ->
                cached == site ? new Reading(cached.level(), cached.purity(),
                        cached.field(), cached.amount(),
                        Math.max(0.0D, cached.pool() - taken),
                        cached.expiresAt()) : cached);
    }
}
//?}
