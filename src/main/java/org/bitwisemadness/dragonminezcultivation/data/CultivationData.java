//? if forge {
package org.bitwisemadness.dragonminezcultivation.data;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.focus.AspectCatalog;
import org.bitwisemadness.dragonminezcultivation.growth.AttributeWrites;
import org.bitwisemadness.dragonminezcultivation.progression.EntryProgress;
import org.bitwisemadness.dragonminezcultivation.progression.ProgressionManager;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadder;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadderManager;
import org.bitwisemadness.dragonminezcultivation.realm.Tier;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * Per-player cultivation state: realm tier and fractional layer progress
 * per track, plus the focus stub the meditation system (M2) directs.
 *
 * <p>Attached as a capability (the DMZ StatsCapability pattern, our own
 * namespace). Progress math is config-driven (tunability rule): gains are
 * scaled by the rate multiplier, clamp at the current tier's layers, and
 * wait at the ceiling until a breakthrough advances the tier. A
 * breakthrough writes no attribute of its own any more (owner ruling:
 * realm/grade IS the reward - it multiplies DMZ's stats through
 * {@link org.bitwisemadness.dragonminezcultivation.realm.RealmGradeMultiplier}),
 * so the ladder advance is all it does.</p>
 */
public final class CultivationData {

    /** Capability token for this data. */
    public static final Capability<CultivationData> INSTANCE =
            CapabilityManager.get(new CapabilityToken<>() { });

    private static final String KEY_TIERS = "tiers";
    private static final String KEY_PROGRESS = "progress";
    private static final String KEY_FOCUS = "focus";
    private static final String KEY_DIVINITY = "divinity";
    private static final String KEY_SKILL_XP = "skillXp";
    private static final String KEY_RESEARCH = "research";
    private static final String KEY_RESEARCH_PROGRESS = "researchProgress";
    private static final String KEY_FOCUS_GAINS = "focusGains";
    private static final String KEY_PILL_PATH = "pillPath";
    private static final String KEY_PILL_MULTIPLIER = "pillMultiplier";
    private static final String KEY_PILL_EXPIRY = "pillExpiry";
    private static final String KEY_HERB_GRANTS = "herbGrants";
    private static final String KEY_HERB_GRANT_TOTAL = "herbGrantTotal";

    private static final int TRACKS = Track.values().length;

    private final int[] tiers = new int[TRACKS];
    private final double[] progress = new double[TRACKS];
    private String focus = "realm";
    private boolean divinity;
    private boolean dirty;
    private final Map<String, Double> skillXp = new HashMap<>();
    private final Map<String, Integer> research = new HashMap<>();
    private final Map<String, Double> researchProgress = new HashMap<>();
    private final Map<String, Double> focusGains = new HashMap<>();
    private int meditationStage = -1;
    private Track pillPath;
    private double pillMultiplier = 1.0D;
    private long pillExpiry;
    private int herbGrants;
    private double herbGrantTotal;

    /**
     * One active meditation pill boost (canon A11): the path it
     * quickens, the yield multiplier it pays, and the absolute game
     * time it expires at.
     *
     * @param path the boosted cultivation path
     * @param multiplier the yield multiplier while it lasts
     * @param expiresAt the game time the boost ends at
     */
    public record PillBoost(Track path, double multiplier, long expiresAt) {
    }

    /** Fresh, empty cultivation state (capability construction / NBT load). */
    public CultivationData() {
    }

    /**
     * @param track the track
     * @return the zero-based tier index the player stands in
     */
    public int tier(Track track) {
        return tiers[track.ordinal()];
    }

    /**
     * @param track the track
     * @return fractional progress inside the current tier's layers
     */
    public double layerProgress(Track track) {
        return progress[track.ordinal()];
    }

    /** @return the current focus target id (M2 selector stub) */
    public String focus() {
        return focus;
    }

    /**
     * Sets the focus target (the selector's write; ids come from the
     * focus system - realm, aspect, group, research, form, infusion,
     * general) and owes a sync.
     *
     * @param focus the focus id
     */
    public void setFocus(String focus) {
        this.focus = focus;
        dirty = true;
    }

    /**
     * @param familyId the alchemy family id ({@code pills} ...)
     * @return the unlocked research tier index (0 = nothing researched)
     */
    public int researchTier(String familyId) {
        return research.getOrDefault(familyId, 0);
    }

    /**
     * Sets a family's unlocked research tier (M4's research writer);
     * non-positive drops the entry - nothing researched is the default.
     *
     * @param familyId the alchemy family id
     * @param tier the unlocked tier index
     */
    public void setResearch(String familyId, int tier) {
        if (tier <= 0) {
            research.remove(familyId);
        } else {
            research.put(familyId, tier);
        }
        dirty = true;
    }

    /** @return an immutable copy of the research state (sync + display) */
    public Map<String, Integer> research() {
        return Map.copyOf(research);
    }

    /**
     * The fractional bank a family's research payouts accumulate in
     * (M2's research writer): tiers are whole, the sit's yield is not,
     * so the remainder waits here until the next payout tips it over.
     * Server-side state only - the display shows whole tiers.
     *
     * @param familyId the alchemy family
     * @return the banked points (0 when none)
     */
    public double researchProgress(String familyId) {
        return researchProgress.getOrDefault(familyId, 0.0D);
    }

    /**
     * @param familyId the alchemy family
     * @param value the banked points to store
     */
    public void setResearchProgress(String familyId, double value) {
        if (familyId == null) {
            return;
        }
        if (value <= 0.0D) {
            researchProgress.remove(familyId);
            return;
        }
        researchProgress.put(familyId, value);
    }

    /**
     * Records one focus payout's landing on an aspect (M2's focus
     * writers): the map the left pane's per-path stat line reads, so
     * the menu can show what each path has actually fed into each
     * stat. Only the aspect write sites pay in here - realm progress,
     * research and form mastery are not stat gains.
     *
     * @param aspectId the aspect that received the gain
     * @param amount the attribute delta that actually landed
     */
    public void addFocusGain(String aspectId, double amount) {
        if (aspectId == null || amount <= 0.0D) {
            return;
        }
        focusGains.merge(aspectId, amount, Double::sum);
        dirty = true;
    }

    /**
     * @param aspectId the aspect id ({@code str} ... {@code ki_purity})
     * @return the accumulated focus gain for that aspect (0 when the
     *     path has never paid it out)
     */
    public double focusGain(String aspectId) {
        return focusGains.getOrDefault(aspectId, 0.0D);
    }

    /** @return an immutable copy of the focus gains (sync + display) */
    public Map<String, Double> focusGains() {
        return Map.copyOf(focusGains);
    }

    /** @return how many permanent spirit-herb grants landed (diminishing) */
    public int herbGrants() {
        return herbGrants;
    }

    /** @return lifetime herb-granted aspect points (pre-curve, capped) */
    public double herbGrantTotal() {
        return herbGrantTotal;
    }

    /**
     * Records one permanent spirit-herb grant (issue #2): the count
     * feeds the diminishing-returns step, the total feeds the lifetime
     * cap - both persist and clone with the state.
     *
     * @param amount the granted points this eat paid
     */
    public void addHerbGrant(double amount) {
        if (amount <= 0.0D) {
            return;
        }
        herbGrants++;
        herbGrantTotal += amount;
        dirty = true;
    }

    /**
     * The meditation stage this player's sit has reached ({@code -1}
     * when not meditating): the session-only state the aura outline
     * renders from - synced, never saved.
     *
     * @return the stage index (0 Calm .. 4 Transcendent, -1 none)
     */
    public int meditationStage() {
        return meditationStage;
    }

    /**
     * Records the sit's current stage (the popup's head line, every
     * 20 ticks); only a change owes a sync.
     *
     * @param stage the stage index ({@code -1} when the sit ends)
     */
    public void setMeditationStage(int stage) {
        if (this.meditationStage != stage) {
            this.meditationStage = stage;
            dirty = true;
        }
    }

    /**
     * Stamps a temporary pill boost, replacing any previous one (canon
     * A11: one active dose at a time). Only a matching focus path ever
     * reads it back as a multiplier.
     *
     * @param path the cultivation path the pill quickens
     * @param multiplier the yield multiplier while it lasts
     * @param expiryGameTime the absolute game time the boost ends at
     */
    public void applyPillBoost(Track path, double multiplier, long expiryGameTime) {
        pillPath = path;
        pillMultiplier = path == null ? 1.0D : Math.max(1.0D, multiplier);
        pillExpiry = path == null ? 0L : expiryGameTime;
        dirty = true;
    }

    /**
     * Reads the active pill boost: an expired one is cleared (lazy
     * logout/rejoin cleanup - the save carries the absolute expiry, so
     * a stale boost can never pay out after its time).
     *
     * @param gameTime the current game time
     * @return the active boost, or null when absent or expired
     */
    public PillBoost pillBoost(long gameTime) {
        if (pillPath == null) {
            return null;
        }
        if (gameTime >= pillExpiry) {
            clearPillBoost();
            return null;
        }
        return new PillBoost(pillPath, pillMultiplier, pillExpiry);
    }

    /** Drops the pill boost (expiry cleanup; owes a sync). */
    public void clearPillBoost() {
        if (pillPath == null) {
            return;
        }
        pillPath = null;
        pillMultiplier = 1.0D;
        pillExpiry = 0L;
        dirty = true;
    }

    /**
     * @return the boost's path id for the sync packet ("" when none)
     */
    public String pillPathId() {
        return pillPath == null ? "" : pillPath.id();
    }

    /** @return the raw synced yield multiplier (1.0 when none) */
    public double pillMultiplier() {
        return pillMultiplier;
    }

    /** @return the raw synced absolute expiry game time (0 when none) */
    public long pillExpiry() {
        return pillExpiry;
    }

    /**
     * Overwrites the pill state from a server sync (client side);
     * never re-marks dirty - it is the truth arriving, exactly like
     * {@link #applySync}.
     *
     * @param syncedPath the boosted path id ("" when none)
     * @param syncedMultiplier the yield multiplier
     * @param syncedExpiry the absolute expiry game time
     */
    public void applyPillSync(String syncedPath, double syncedMultiplier,
                              long syncedExpiry) {
        pillPath = syncedPath == null || syncedPath.isEmpty()
                ? null : Track.byId(syncedPath).orElse(null);
        pillMultiplier = pillPath == null
                ? 1.0D : Math.max(1.0D, syncedMultiplier);
        pillExpiry = pillPath == null ? 0L : syncedExpiry;
    }

    /**
     * The usage-progress multiplier for one entry (decision 7: cultivation
     * sets the rate). Indexes the entry's row by this player's tier on the
     * row's track; disabled config returns 1.0 so DMZ usage stays stock.
     *
     * @param kind the progression kind (skills / techniques / forms)
     * @param entryId the entry being progressed
     * @return the multiplier to apply to gained usage progress
     */
    public double usageRate(String kind, String entryId) {
        if (!CultivationConfig.enabled()) {
            return 1.0D;
        }
        EntryProgress row = ProgressionManager.INSTANCE.lookup(kind, entryId);
        return row.rateAt(tier(row.track()));
    }

    /**
     * The usage-rate multiplier for a whole kind (no entry override) -
     * the technique XP seam, where the grant path carries no entry id.
     *
     * @param kind the progression kind (skills / techniques / forms)
     * @return the kind-default multiplier
     */
    public double usageRate(String kind) {
        if (!CultivationConfig.enabled()) {
            return 1.0D;
        }
        EntryProgress row = ProgressionManager.INSTANCE.lookup(kind, null);
        return row.rateAt(tier(row.track()));
    }
    /**
     * The highest entry level reachable now (decision 7: cultivation sets
     * the ceiling; the entry's own max level still bounds it at the call
     * site). Disabled config returns {@link Integer#MAX_VALUE}.
     *
     * @param kind the progression kind (skills / techniques / forms)
     * @param entryId the entry being levelled
     * @return the ceiling rung
     */
    public int levelCeiling(String kind, String entryId) {
        if (!CultivationConfig.enabled()) {
            return Integer.MAX_VALUE;
        }
        EntryProgress row = ProgressionManager.INSTANCE.lookup(kind, entryId);
        return row.ceilingAt(tier(row.track()));
    }
    /**
     * The banked usage XP for one skill (decision 7 + Option A: XP keeps
     * banking at the ceiling and pops levels when cultivation grows).
     *
     * @param skillId the skill (lowercase, DMZ's map key)
     * @return the XP banked for that skill (0 when none)
     */
    public double skillXp(String skillId) {
        return skillXp.getOrDefault(skillId, 0.0D);
    }

    /**
     * Writes a skill's banked XP; non-positive amounts drop the entry
     * (an exhausted bank is the same as an empty one).
     *
     * @param skillId the skill (lowercase, DMZ's map key)
     * @param amount the XP to bank
     */
    public void setSkillXp(String skillId, double amount) {
        if (amount <= 0.0D) {
            skillXp.remove(skillId);
        } else {
            skillXp.put(skillId, amount);
        }
    }

    /**
     * Marks the state as changed so the server tick flushes a sync to
     * the client (the client's copy is read by the creator's lock and
     * the ladder displays).
     */
    public void markDirty() {
        dirty = true;
    }

    /** @return whether a sync is owed to the client */
    public boolean isDirty() {
        return dirty;
    }

    /** Clears the sync flag (after a flush). */
    public void clearDirty() {
        dirty = false;
    }

    /**
     * Overwrites this state from a server sync (client side); never
     * re-marks dirty - it is the truth arriving.
     *
     * @param syncedTiers the tier per track
     * @param syncedProgress the layer progress per track
     * @param syncedDivinity the divinity flag
     * @param syncedFocus the focus target id (ignored when empty)
     * @param syncedResearch the alchemy research tier per family
     * @param syncedStage the meditation stage (-1 when not meditating)
     * @param syncedFocusGains the accumulated focus gain per aspect
     */
    public void applySync(int[] syncedTiers, double[] syncedProgress,
                          boolean syncedDivinity, String syncedFocus,
                          Map<String, Integer> syncedResearch,
                          int syncedStage,
                          Map<String, Double> syncedFocusGains) {
        System.arraycopy(syncedTiers, 0, tiers, 0,
                Math.min(syncedTiers.length, TRACKS));
        System.arraycopy(syncedProgress, 0, progress, 0,
                Math.min(syncedProgress.length, TRACKS));
        divinity = syncedDivinity;
        if (syncedFocus != null && !syncedFocus.isEmpty()) {
            focus = syncedFocus;
        }
        research.clear();
        if (syncedResearch != null) {
            research.putAll(syncedResearch);
        }
        focusGains.clear();
        if (syncedFocusGains != null) {
            focusGains.putAll(syncedFocusGains);
        }
        meditationStage = syncedStage;
        dirty = false;
    }

    /**
     * Adds realm progress for a track, scaled by config and clamped at the
     * current tier's layer ceiling.
     *
     * @param track the track
     * @param baseAmount the unscaled gain
     * @return the progress actually applied (0 when disabled or saturated)
     */
    public double addProgress(Track track, double baseAmount) {
        if (!CultivationConfig.enabled() || baseAmount <= 0.0D) {
            return 0.0D;
        }
        RealmLadder ladder = RealmLadderManager.INSTANCE.ladder(track).orElse(null);
        if (ladder == null || tiers[track.ordinal()] > ladder.lastIndex()) {
            return 0.0D;
        }
        Tier current = ladder.tier(tiers[track.ordinal()]);
        double amount = baseAmount * CultivationConfig.progressRateMultiplier();
        double room = current.layers() - progress[track.ordinal()];
        double applied = Math.min(amount, room);
        if (applied > 0.0D) {
            progress[track.ordinal()] += applied;
            dirty = true;
        }
        return applied;
    }

    /**
     * Spends realm progress from a track (technique creation's price,
     * the owner's C2 ruling: creation draws on the player's cultivation).
     *
     * @param track the track to draw from
     * @param amount the progress to spend
     * @return the progress actually spent (0 when disabled, saturated
     *     track edge, or non-positive amount)
     */
    public double spendProgress(Track track, double amount) {
        if (!CultivationConfig.enabled() || amount <= 0.0D) {
            return 0.0D;
        }
        RealmLadder ladder = RealmLadderManager.INSTANCE.ladder(track).orElse(null);
        if (ladder == null || tiers[track.ordinal()] > ladder.lastIndex()) {
            return 0.0D;
        }
        double available = progress[track.ordinal()];
        double applied = Math.min(amount, available);
        if (applied > 0.0D) {
            progress[track.ordinal()] -= applied;
            dirty = true;
        }
        return applied;
    }

    /**
     * Writes a track's tier outright - the admin setter's write surface
     * (the command validates against the ladder first; this clamps
     * defensively so no caller can strand the state outside it). The
     * progress folds into the new tier's layer ceiling and the change
     * owes a sync, exactly like a breakthrough's write.
     *
     * @param track the track
     * @param tier the zero-based tier index to write
     */
    public void setTier(Track track, int tier) {
        RealmLadder ladder = RealmLadderManager.INSTANCE.ladder(track).orElse(null);
        if (ladder == null) {
            return;
        }
        int written = Math.min(Math.max(tier, 0), ladder.lastIndex());
        tiers[track.ordinal()] = written;
        double ceiling = ladder.tier(written).layers();
        progress[track.ordinal()] = Math.min(
                Math.max(progress[track.ordinal()], 0.0D), ceiling);
        dirty = true;
    }

    /**
     * Writes a track's layer progress outright (the admin setter's write
     * surface): clamped into the current tier's layers the way a gain
     * is, and owed a sync.
     *
     * @param track the track
     * @param value the fractional progress inside the current tier's layers
     */
    public void setLayerProgress(Track track, double value) {
        RealmLadder ladder = RealmLadderManager.INSTANCE.ladder(track).orElse(null);
        if (ladder == null) {
            return;
        }
        int tier = Math.min(Math.max(tiers[track.ordinal()], 0), ladder.lastIndex());
        progress[track.ordinal()] = Math.min(Math.max(value, 0.0D),
                ladder.tier(tier).layers());
        dirty = true;
    }

    /**
     * @param track the track
     * @return true when the current tier is filled and a higher tier exists
     */
    public boolean canBreakthrough(Track track) {
        return RealmLadderManager.INSTANCE.ladder(track).map(ladder -> {
            int tier = tiers[track.ordinal()];
            if (tier >= ladder.lastIndex()
                    || progress[track.ordinal()] < ladder.tier(tier).layers()) {
                return false;
            }
            // The divine band opens only for divines (divine ki or a god
            // form - detection hooks land with the DMZ integration).
            Tier next = ladder.tier(tier + 1);
            return !next.divine() || divinity;
        }).orElse(false);
    }

    /**
     * @return whether this player has attained divinity (divine ki
     *     enhancement or a god form - DMZ/Sparking)
     */
    public boolean isDivine() {
        return divinity;
    }

    /**
     * Grants divinity, opening every ladder's divine band (called by the
     * detection hooks when divine ki is obtained or a god form unlocks).
     */
    public void grantDivinity() {
        divinity = true;
        dirty = true;
    }

    /**
     * Advances one tier and resets layer progress. The realm/grade IS
     * the breakthrough reward now (owner ruling: the flat attribute
     * gains are gone - the multiplier they would have bought lives in
     * {@code RealmGradeMultiplier}), so nothing else is written to the
     * six main stats. Canon A69 adds ONE exception: the breakthrough's
     * path purity aspect takes a configured step (purity is a modifier
     * stat, not one of the ruled attributes - flagged for owner), paid
     * through {@link AspectCatalog#pay} so the no-cap curve, the
     * {@code focusGains} ledger and the single SOURCE modifier apply -
     * the same seam an AP purchase and an aspect-focus payout land in,
     * so the channels compose without double-counting.
     *
     * @param holder the breakthrough's holder (the purity grant needs
     *     a player; a null or non-player holder just skips the grant)
     * @param track the track
     * @return true when the breakthrough happened
     */
    public boolean tryBreakthrough(LivingEntity holder, Track track) {
        if (!canBreakthrough(track)) {
            return false;
        }
        tiers[track.ordinal()]++;
        progress[track.ordinal()] = 0.0D;
        dirty = true;
        grantBreakthroughPurity(holder, track);
        return true;
    }

    /**
     * Canon A69's dynamic-growth step: the track's purity aspect
     * ({@code blood Purity} on the physical ladder, {@code ki
     * Purity} on the energy ladder; the spiritual ladder has no
     * purity) takes the configured gain through the normal aspect
     * payout - curve, ledger and modifier included. A zero knob, a
     * non-player holder or a spiritual breakthrough pays nothing.
     *
     * @param holder the breakthrough's holder
     * @param track the track that broke through
     */
    private static void grantBreakthroughPurity(LivingEntity holder, Track track) {
        double gain = CultivationConfig.purityBreakthroughGain();
        if (!(gain > 0.0D) || !(holder instanceof Player player)) {
            return;
        }
        String purity = switch (track) {
            case PHYSICAL -> AspectCatalog.BLOOD_PURITY;
            case ENERGY -> AspectCatalog.KI_PURITY;
            case SPIRITUAL -> null;
        };
        if (purity != null) {
            AspectCatalog.pay(player, purity, gain);
        }
    }

    /**
     * @return the NBT snapshot of this state
     */
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray(KEY_TIERS, tiers.clone());
        for (int i = 0; i < TRACKS; i++) {
            tag.putDouble(KEY_PROGRESS + i, progress[i]);
        }
        tag.putString(KEY_FOCUS, focus);
        tag.putBoolean(KEY_DIVINITY, divinity);
        CompoundTag xpTag = new CompoundTag();
        for (Map.Entry<String, Double> entry : skillXp.entrySet()) {
            xpTag.putDouble(entry.getKey(), entry.getValue());
        }
        tag.put(KEY_SKILL_XP, xpTag);
        CompoundTag researchTag = new CompoundTag();
        for (Map.Entry<String, Integer> entry : research.entrySet()) {
            researchTag.putInt(entry.getKey(), entry.getValue());
        }
        tag.put(KEY_RESEARCH, researchTag);
        CompoundTag bankTag = new CompoundTag();
        for (Map.Entry<String, Double> entry : researchProgress.entrySet()) {
            bankTag.putDouble(entry.getKey(), entry.getValue());
        }
        tag.put(KEY_RESEARCH_PROGRESS, bankTag);
        CompoundTag gainsTag = new CompoundTag();
        for (Map.Entry<String, Double> entry : focusGains.entrySet()) {
            gainsTag.putDouble(entry.getKey(), entry.getValue());
        }
        tag.put(KEY_FOCUS_GAINS, gainsTag);
        tag.putString(KEY_PILL_PATH, pillPathId());
        tag.putDouble(KEY_PILL_MULTIPLIER, pillMultiplier);
        tag.putLong(KEY_PILL_EXPIRY, pillExpiry);
        tag.putInt(KEY_HERB_GRANTS, herbGrants);
        tag.putDouble(KEY_HERB_GRANT_TOTAL, herbGrantTotal);
        return tag;
    }

    /**
     * Restores state written by {@link #save()}; missing keys keep the
     * current defaults (forward migration).
     *
     * @param tag the snapshot
     */
    public void load(CompoundTag tag) {
        if (tag.contains(KEY_TIERS)) {
            int[] saved = tag.getIntArray(KEY_TIERS);
            System.arraycopy(saved, 0, tiers, 0, Math.min(saved.length, TRACKS));
        }
        for (int i = 0; i < TRACKS; i++) {
            if (tag.contains(KEY_PROGRESS + i)) {
                progress[i] = tag.getDouble(KEY_PROGRESS + i);
            }
        }
        if (tag.contains(KEY_FOCUS)) {
            focus = tag.getString(KEY_FOCUS);
        }
        divinity = tag.getBoolean(KEY_DIVINITY);
        skillXp.clear();
        if (tag.contains(KEY_SKILL_XP, CompoundTag.TAG_COMPOUND)) {
            CompoundTag xpTag = tag.getCompound(KEY_SKILL_XP);
            for (String key : xpTag.getAllKeys()) {
                skillXp.put(key, xpTag.getDouble(key));
            }
        }
        research.clear();
        if (tag.contains(KEY_RESEARCH, CompoundTag.TAG_COMPOUND)) {
            CompoundTag researchTag = tag.getCompound(KEY_RESEARCH);
            for (String key : researchTag.getAllKeys()) {
                research.put(key, researchTag.getInt(key));
            }
        }
        researchProgress.clear();
        if (tag.contains(KEY_RESEARCH_PROGRESS, CompoundTag.TAG_COMPOUND)) {
            CompoundTag bankTag = tag.getCompound(KEY_RESEARCH_PROGRESS);
            for (String key : bankTag.getAllKeys()) {
                researchProgress.put(key, bankTag.getDouble(key));
            }
        }
        focusGains.clear();
        if (tag.contains(KEY_FOCUS_GAINS, CompoundTag.TAG_COMPOUND)) {
            CompoundTag gainsTag = tag.getCompound(KEY_FOCUS_GAINS);
            for (String key : gainsTag.getAllKeys()) {
                focusGains.put(key, gainsTag.getDouble(key));
            }
        }
        String savedPill = tag.contains(KEY_PILL_PATH)
                ? tag.getString(KEY_PILL_PATH) : "";
        pillPath = savedPill.isEmpty() ? null : Track.byId(savedPill).orElse(null);
        pillMultiplier = tag.contains(KEY_PILL_MULTIPLIER)
                ? Math.max(1.0D, tag.getDouble(KEY_PILL_MULTIPLIER)) : 1.0D;
        pillExpiry = pillPath == null ? 0L : tag.getLong(KEY_PILL_EXPIRY);
        if (pillPath == null) {
            pillMultiplier = 1.0D;
        }
        herbGrants = Math.max(0, tag.getInt(KEY_HERB_GRANTS));
        herbGrantTotal = Math.max(0.0D, tag.getDouble(KEY_HERB_GRANT_TOTAL));
    }

    /**
     * Copies another player's state over this one (respawn / clone).
     *
     * @param other the source state
     */
    public void copyFrom(CultivationData other) {
        System.arraycopy(other.tiers, 0, tiers, 0, TRACKS);
        System.arraycopy(other.progress, 0, progress, 0, TRACKS);
        focus = other.focus;
        divinity = other.divinity;
        dirty = true;
        skillXp.clear();
        skillXp.putAll(other.skillXp);
        research.clear();
        research.putAll(other.research);
        researchProgress.clear();
        researchProgress.putAll(other.researchProgress);
        focusGains.clear();
        focusGains.putAll(other.focusGains);
        pillPath = other.pillPath;
        pillMultiplier = other.pillMultiplier;
        pillExpiry = other.pillExpiry;
        herbGrants = other.herbGrants;
        herbGrantTotal = other.herbGrantTotal;
    }

    /** Registers the capability (mod bus). */
    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.register(CultivationData.class);
    }

    /**
     * Attaches the capability to players (game bus).
     *
     * @param event the attach event
     */
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            event.addCapability(
                    new ResourceLocation(DragonMineZCultivation.MOD_ID, "cultivation"),
                    new Provider());
        }
    }

    /**
     * Keeps cultivation across death and respawn (game bus). The
     * AttributeMap does not travel with the clone (vanilla copies no
     * attributes, DMZ clones only StatsData), so the purity divisors are
     * rebuilt from the ledger - remove first, then re-add, which keeps
     * the rebuild idempotent across death and dimension changes alike.
     * The pill boost does NOT survive death: vanilla clears mob effects
     * on respawn (ServerPlayer.copyFrom carries none), so the internal
     * state dies with the HUD line (canon A30) instead of paying out
     * invisibly.
     *
     * @param event the clone event
     */
    public static void onPlayerClone(PlayerEvent.Clone event) {
        CultivationData original = event.getOriginal().getCapability(INSTANCE)
                .resolve().orElse(null);
        CultivationData revived = event.getEntity().getCapability(INSTANCE)
                .resolve().orElse(null);
        if (original != null && revived != null) {
            revived.copyFrom(original);
            if (event.isWasDeath()) {
                revived.clearPillBoost();
            }
        }
        if (revived != null) {
            restorePurity(event.getEntity(), revived, AspectCatalog.KI_PURITY);
            restorePurity(event.getEntity(), revived,
                    AspectCatalog.BLOOD_PURITY);
        }
    }

    /**
     * Re-applies one accumulated purity gain as the cultivation
     * modifier on the clone's fresh AttributeMap.
     *
     * @param player the clone receiving the divisor
     * @param data their cultivation state (carries the ledger)
     * @param aspectId the purity aspect ({@code ki_purity} / {@code blood_purity})
     */
    private static void restorePurity(Player player, CultivationData data,
                                      String aspectId) {
        double gain = data.focusGain(aspectId);
        if (gain <= 0.0D) {
            return;
        }
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation(DragonMineZCultivation.MOD_ID, aspectId));
        AttributeInstance instance = attribute == null
                ? null : player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        AttributeWrites.removeGain(instance, AspectCatalog.SOURCE);
        AttributeWrites.addGain(instance, AspectCatalog.SOURCE, gain);
    }

    /**
     * Standard capability provider - serializable, so the cultivation
     * state (tiers, layer progress, focus, research, skill banks) is
     * written into the player's NBT and restored on load. Without the
     * serialization the state would vanish on every restart (the
     * owner's "progress is not being saved" report).
     */
    private static final class Provider implements ICapabilityProvider,
            ICapabilitySerializable<CompoundTag> {

        private final CultivationData data = new CultivationData();
        private final LazyOptional<CultivationData> optional = LazyOptional.of(() -> data);

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
            return INSTANCE.orEmpty(cap, optional);
        }

        /** Called by forge on invalidation. */
        public void invalidateCaps() {
            optional.invalidate();
        }

        @Override
        public CompoundTag serializeNBT() {
            return data.save();
        }

        @Override
        public void deserializeNBT(CompoundTag nbt) {
            data.load(nbt);
        }
    }
}
//?}
