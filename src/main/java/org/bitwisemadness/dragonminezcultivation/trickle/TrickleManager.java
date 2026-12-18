//? if forge {
package org.bitwisemadness.dragonminezcultivation.trickle;

import com.dragonminez.common.network.StatsDeltaSync;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.realm.DragonMineZNamespace;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.slf4j.Logger;

/**
 * Holds the loaded world-trickle rows (one row per activity source) and
 * pays them out.
 *
 * <p>The datapack reload path mirrors {@code AlchemyManager}
 * (decision 9): a source file that parses but is unusable is **logged
 * and skipped**, never crashes the server, and a source whose file
 * fails keeps its previously loaded row - while a source whose file
 * disappears stops paying, so packs silence an activity by deleting
 * its file. Only files in this mod's namespace are read. (A file that
 * is not valid JSON at all never reaches the reload map - vanilla logs
 * that one - so the source goes quiet until the pack fixes it.)</p>
 *
 * <p>A payout is {@code rate x units x trickle.rateMultiplier} grade
 * points, paid onto every track the row lists;
 * {@code CultivationData.addProgressPoints} pays them as raw XP
 * (meridians, canon A77.4) - applying the realm
 * {@code progressRateMultiplier} and clamping at the realm's curve
 * total.</p>
 */
public final class TrickleManager {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Source ids are datapack path segments: lowercase, digits, underscore. */
    private static final Pattern SOURCE_ID =
            Pattern.compile("[a-z0-9_]+");

    /** The runtime instance the reload listener feeds. */
    public static final TrickleManager INSTANCE = new TrickleManager();

    private final Map<String, TrickleRow> rows = new LinkedHashMap<>();
    private final Map<String, MinigameRow> minigames = new LinkedHashMap<>();

    /**
     * Banked fractions per player and stat: DMZ's stats are integers,
     * so a sub-1 payout waits here until whole points accumulate
     * (server thread only, dropped on logout).
     */
    private final Map<UUID, Map<String, Double>> minigameBank =
            new HashMap<>();

    /**
     * The {@code finish()} run awaiting its grant - the handshake
     * between the two training mixins (set at the session's HEAD,
     * dropped when {@code finish} returns, read by the grant's HEAD).
     * Server thread only.
     *
     * @param session the session being finished (type unseen here)
     * @param player the run's player
     */
    public record Pending(Object session, ServerPlayer player) {
    }

    private Pending pendingFinish;

    /**
     * Applies one reload pass: successful rows move to the next table,
     * broken files fall back to their last good row, absent files drop.
     * {@code minigame_*} files carry the training-minigame payload
     * (a stat, not tracks) and land in their own table.
     *
     * @param jsons all {@code trickle/<source>.json} elements by id
     */
    public void apply(Map<ResourceLocation, JsonElement> jsons) {
        Map<String, TrickleRow> next = new LinkedHashMap<>();
        Map<String, MinigameRow> nextGames = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : jsons.entrySet()) {
            ResourceLocation id = entry.getKey();
            if (!DragonMineZNamespace.isOurs(id)) {
                continue;
            }
            String source = id.getPath();
            if (!SOURCE_ID.matcher(source).matches()) {
                LOGGER.warn("Ignoring trickle source with unusable id: {}", id);
                continue;
            }
            if (source.startsWith(MinigameRow.PREFIX)) {
                applyMinigame(nextGames, source, id, entry.getValue());
                continue;
            }
            DataResult<TrickleRow> result =
                    TrickleRow.CODEC.parse(JsonOps.INSTANCE, entry.getValue());
            Optional<TrickleRow> row = result.result();
            if (row.isEmpty()) {
                keepOrSkip(next, source, id, result.error()
                        .map(error -> error.message())
                        .orElse("unparseable JSON"), rows.get(source));
                continue;
            }
            String problem = problem(row.get(), source);
            if (problem != null) {
                keepOrSkip(next, source, id, problem, rows.get(source));
                continue;
            }
            next.put(source, row.get());
        }
        rows.clear();
        rows.putAll(next);
        minigames.clear();
        minigames.putAll(nextGames);
        if (rows.isEmpty() && minigames.isEmpty()) {
            LOGGER.error("No trickle rows loaded - world activity pays no"
                    + " cultivation until a valid trickle/ datapack loads");
        }
    }

    /**
     * One training-minigame file: parse, validate, keep its last good
     * row when it fails (the same rule as the activity rows).
     *
     * @param next the minigame table being built
     * @param source the row id ({@code minigame_control}, ...)
     * @param id the file's resource id
     * @param json the file's content
     */
    private void applyMinigame(Map<String, MinigameRow> next, String source,
                               ResourceLocation id, JsonElement json) {
        DataResult<MinigameRow> result =
                MinigameRow.CODEC.parse(JsonOps.INSTANCE, json);
        Optional<MinigameRow> row = result.result();
        if (row.isEmpty()) {
            keepOrSkip(next, source, id, result.error()
                    .map(error -> error.message())
                    .orElse("unparseable JSON"), minigames.get(source));
            return;
        }
        String problem = problem(row.get(), source);
        if (problem != null) {
            keepOrSkip(next, source, id, problem, minigames.get(source));
            return;
        }
        next.put(source, row.get());
    }

    /**
     * @param next the table being built
     * @param source the source id
     * @param id the failing file's resource id
     * @param problem why the file was rejected
     * @param previous that source's last good row, or null
     */
    private static <T> void keepOrSkip(Map<String, T> next, String source,
                                       ResourceLocation id, String problem,
                                       T previous) {
        if (previous == null) {
            LOGGER.error("Skipping trickle source {}: {}", id, problem);
            return;
        }
        LOGGER.error("Trickle source {} is broken ({}); keeping its last"
                + " good row", id, problem);
        next.put(source, previous);
    }

    /**
     * @param row the parsed row
     * @param source the source id its file name carries
     * @return why the row is unusable, or null when it is sound
     */
    private static String problem(TrickleRow row, String source) {
        if (!source.equals(row.source())) {
            return "its id " + row.source() + " does not match its file name";
        }
        if (row.tracks().isEmpty()) {
            return "the row lists no tracks";
        }
        if (!Double.isFinite(row.rate()) || row.rate() < 0.0D) {
            return "rate must be a finite, non-negative number";
        }
        return null;
    }

    /**
     * @param row the parsed minigame row
     * @param source the row id its file name carries
     * @return why the row is unusable, or null when it is sound (the
     *     stat itself is resolved by the codec)
     */
    private static String problem(MinigameRow row, String source) {
        if (!source.equals(row.source())) {
            return "its id " + row.source() + " does not match its file name";
        }
        if (!Double.isFinite(row.rate()) || row.rate() < 0.0D) {
            return "rate must be a finite, non-negative number";
        }
        return null;
    }

    /**
     * @param source the source id ({@code combat}, ...)
     * @return the loaded row, empty when none has ever loaded
     */
    public Optional<TrickleRow> row(String source) {
        return Optional.ofNullable(rows.get(source));
    }

    /**
     * @param source the minigame row id ({@code minigame_control}, ...)
     * @return the loaded row, empty when none has ever loaded
     */
    public Optional<MinigameRow> minigame(String source) {
        return Optional.ofNullable(minigames.get(source));
    }

    /**
     * Pays one source's row for {@code units} of its activity: the
     * row's rate times the units times the trickle multiplier, in grade
     * points, onto every track the row lists. Silent when the feature
     * is off, the source has no row, or nothing landed.
     *
     * @param player the active player
     * @param source the source id
     * @param units the activity units this event carried
     */
    public void pay(Player player, String source, double units) {
        if (player == null || source == null || !(units > 0.0D)) {
            return;
        }
        if (!CultivationConfig.enabled() || !CultivationConfig.trickleEnabled()) {
            return;
        }
        TrickleRow row = rows.get(source);
        if (row == null) {
            return;
        }
        double points = row.rate() * units
                * CultivationConfig.trickleRateMultiplier();
        if (!(points > 0.0D)) {
            return;
        }
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
        if (data == null) {
            return;
        }
        for (Track track : row.tracks()) {
            data.addProgressPoints(player, track, points);
        }
    }

    /**
     * Pays one training minigame's row: {@code rate x units x
     * trickle.rateMultiplier} stat points into the row's DMZ stat.
     * DMZ's stats are integers, so fractions bank per player and stat
     * until whole points accumulate; the write runs through DMZ's own
     * cap guard ({@code getMaxAllowedIncreaseForStat}) and marks the
     * stat delta dirty so DMZ's periodic sync reaches the client.
     * Silent when the feature is off or the source has no row.
     *
     * @param player the player who finished the run
     * @param source the minigame row id ({@code minigame_control}, ...)
     * @param units the reward units this run carried (DMZ's post-boost
     *     training points, so difficulty and performance scale it)
     */
    public void payMinigame(Player player, String source, double units) {
        if (player == null || source == null || !(units > 0.0D)) {
            return;
        }
        if (!CultivationConfig.enabled() || !CultivationConfig.trickleEnabled()) {
            return;
        }
        MinigameRow row = minigames.get(source);
        if (row == null) {
            return;
        }
        double points = row.rate() * units
                * CultivationConfig.trickleRateMultiplier();
        if (!(points > 0.0D)) {
            return;
        }
        StatsData data = player.getCapability(StatsCapability.INSTANCE)
                .resolve().orElse(null);
        if (data == null) {
            return;
        }
        Map<String, Double> bank = minigameBank.computeIfAbsent(
                player.getUUID(), id -> new HashMap<>());
        double total = bank.merge(row.stat(), points, Double::sum);
        int whole = (int) Math.floor(total);
        if (whole <= 0) {
            return;
        }
        int allowed = data.getMaxAllowedIncreaseForStat(
                row.stat().toUpperCase(Locale.ROOT), whole);
        if (allowed <= 0) {
            return;
        }
        bank.put(row.stat(), total - allowed);
        data.getStats().addStat(row.stat(), allowed);
        if (player instanceof ServerPlayer serverPlayer) {
            StatsDeltaSync.markDirty(serverPlayer);
        }
    }

    /**
     * Drops a leaver's banked fractions - partial stat points never
     * outlive the player who earned them.
     *
     * @param playerId the leaving player's id
     */
    public void forget(UUID playerId) {
        minigameBank.remove(playerId);
    }

    /**
     * Records the run whose grant is about to run - set at
     * {@code finish}'s HEAD so the grant's HEAD knows a finished run
     * is being paid (mixin handshake, server thread only).
     *
     * @param session the session being finished (type unseen here)
     * @param player the run's player
     */
    public void beginFinish(Object session, ServerPlayer player) {
        pendingFinish = new Pending(session, player);
    }

    /**
     * Drops the pending run when {@code finish} returns, so an
     * unrelated later grant never pays a finished run.
     */
    public void endFinish() {
        pendingFinish = null;
    }

    /**
     * @return the run awaiting its grant, or null when none is
     */
    public Pending pendingFinish() {
        return pendingFinish;
    }

    /** Drops all loaded rows and banks (tests only). */
    public void clear() {
        rows.clear();
        minigames.clear();
        minigameBank.clear();
    }
}
//?}
