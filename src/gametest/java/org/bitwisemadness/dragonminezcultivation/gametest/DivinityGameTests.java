//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import com.dragonminez.common.stats.StatsData;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.netty.buffer.Unpooled;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.divinity.DivineFormTags;
import org.bitwisemadness.dragonminezcultivation.network.CultivationSyncS2C;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.wish.ResetCultivationWish;

/**
 * Canon A93 + A94: divinity IS having a divine form unlocked in
 * DMZ (the derived reading - the pre-A93 flag had zero callers and
 * the divine band was locked for everyone), and any reset of the
 * player's FORMS revokes it while A80's cultivation reset keeps it.
 *
 * <p>Every test answers through DMZ's own form-unlock state
 * ({@code godforms} skill on the saiyan godforms group), never
 * through a flag of ours - the band gate
 * ({@code canBreakthrough} at the mortal cap) is the observable.
 * Keep the {@code expectedTests} count in
 * {@code build.forge.gradle} in sync with the total number of
 * {@code @GameTest} methods in this package, or the harness fails.
 * </p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DivinityGameTests {

    private DivinityGameTests() {
    }

    /**
     * Canon A93, the opening half: a player standing on the mortal
     * cap is locked out of the divine band until a divine form is
     * unlocked, and the moment DMZ's godforms skill unlocks one the
     * derived {@code isDivine()} reads true and the gate into
     * realm 10 opens - the flag-free acquisition path, persisted
     * through an NBT round trip because the save writes the live
     * derivation (an old save's stale byte can never disagree).
     */
    @GameTest(template = "empty")
    public static void divine_form_unlock_opens_divine_band(
            GameTestHelper helper) {
        FakePlayer player = GameTestUtil.spiritPlayer(helper, "divine-opener");
        CultivationData data = cultivation(player);
        climbToMortalCap(data);

        if (data.isDivine()) {
            throw new IllegalStateException(
                    "a fresh player must not read as divine (A93)");
        }
        if (data.canBreakthrough(Track.ENERGY)) {
            throw new IllegalStateException(
                    "the divine band must stay locked without a divine form");
        }
        GameTestUtil.unlockGodForm(player);
        if (!data.isDivine()) {
            throw new IllegalStateException(
                    "the divine-form unlock must read as divinity (A93)");
        }
        if (!data.canBreakthrough(Track.ENERGY)) {
            throw new IllegalStateException(
                    "a divine form must open the band for realm 10");
        }
        if (!data.tryBreakthrough(null, Track.ENERGY)
                || data.tier(Track.ENERGY) != 9) {
            throw new IllegalStateException(
                    "the open band must take the breakthrough into realm 10");
        }
        CultivationData restored = new CultivationData();
        restored.load(data.save());
        if (restored.tier(Track.ENERGY) != 9 || !restored.isDivine()) {
            throw new IllegalStateException(
                    "the NBT round trip must carry the tier and the derived"
                            + " divinity (got tier " + restored.tier(Track.ENERGY)
                            + " divine " + restored.isDivine() + ")");
        }
        helper.succeed();
    }

    /**
     * Canon A93, the locking half: with no divine form unlocked the
     * derived state reads false and the band stays shut at the
     * mortal cap - the contrast the old dead flag could never show,
     * because it was false for everyone by construction.
     */
    @GameTest(template = "empty")
    public static void divine_form_absent_locks_divine_band(
            GameTestHelper helper) {
        FakePlayer player = GameTestUtil.spiritPlayer(helper, "mortal-only");
        CultivationData data = cultivation(player);
        climbToMortalCap(data);

        if (data.isDivine()) {
            throw new IllegalStateException(
                    "no divine form means no divinity (A93)");
        }
        if (data.canBreakthrough(Track.ENERGY)) {
            throw new IllegalStateException(
                    "the divine band must stay locked without a divine form");
        }
        helper.succeed();
    }

    /**
     * Canon A94: every form-reset surface revokes divinity - the
     * {@code /dmzstats reset} and Dende's "Reset Stats" dialogue
     * (both core in {@code StatsData.resetPlayerProgress} with
     * {@code keepSkills = false}, which wipes the form skills and
     * the active form), {@code /dmzform remove godforms} and
     * {@code /dmzform set godforms 0} (both core in
     * {@code Skills.removeSkill}/{@code Skills.setSkillLevel}).
     * Under the derived reading no revoke hook exists or is
     * needed: the band re-locks because the form is gone, and the
     * flip owes the client its sync through the tick refresh.
     */
    @GameTest(template = "empty")
    public static void form_reset_revokes_divinity(GameTestHelper helper) {
        FakePlayer player = GameTestUtil.spiritPlayer(helper, "form-resetter");
        CultivationData data = cultivation(player);
        StatsData stats = GameTestUtil.dmzStats(player);
        climbToMortalCap(data);
        GameTestUtil.unlockGodForm(player);
        data.refreshDivinity(player);
        if (!data.isDivine() || !data.canBreakthrough(Track.ENERGY)) {
            throw new IllegalStateException(
                    "the divine form must open the band first");
        }
        data.clearDirty();

        // Surface 1: the stat-reset core call - /dmzstats reset
        // (StatsCommand:173) and Dende's dialogue (NPCActionC2S:247)
        // both land here with keepSkills=false.
        stats.resetPlayerProgress(player, null, false, false);
        if (data.isDivine()) {
            throw new IllegalStateException(
                    "a form reset must revoke divinity (A94)");
        }
        if (data.canBreakthrough(Track.ENERGY)) {
            throw new IllegalStateException(
                    "the divine band must re-lock once the forms are wiped");
        }
        if (Math.abs(data.layerProgress(Track.ENERGY)
                - data.realmXpTotal(Track.ENERGY)) > 1.0E-9D) {
            throw new IllegalStateException(
                    "a DMZ stat reset never moves a path (A88.2) - only the"
                            + " band may close");
        }
        data.refreshDivinity(player);
        if (!data.isDirty()) {
            throw new IllegalStateException(
                    "the revoke must owe the client a sync (A94)");
        }

        // Surface 2: /dmzform remove godforms - the form skill leaves.
        data.clearDirty();
        GameTestUtil.unlockGodForm(player);
        data.refreshDivinity(player);
        if (!data.isDivine()) {
            throw new IllegalStateException(
                    "re-unlocking the divine form must restore divinity");
        }
        stats.getSkills().removeSkill("godforms");
        if (data.isDivine() || data.canBreakthrough(Track.ENERGY)) {
            throw new IllegalStateException(
                    "removing the divine form skill must revoke divinity and"
                            + " re-lock the band (A94)");
        }

        // Surface 3: /dmzform set godforms 0 - the level drops to zero.
        GameTestUtil.unlockGodForm(player);
        if (!data.isDivine()) {
            throw new IllegalStateException(
                    "re-unlocking the divine form must restore divinity");
        }
        stats.getSkills().setSkillLevel("godforms", 0);
        if (data.isDivine() || data.canBreakthrough(Track.ENERGY)) {
            throw new IllegalStateException(
                    "zeroing the divine form skill must revoke divinity"
                            + " (A94)");
        }
        helper.succeed();
    }

    /**
     * Canon A80 x A94's contrast pair: the cultivation reset (the
     * A80 {@code ResetCultivationWish}) wipes the paths but never
     * touches DMZ's form skills, so divinity survives it - while a
     * FORM reset revokes it (see {@link #form_reset_revokes_divinity}).
     * The same holds for DMZ's stat reset run with
     * {@code keepSkills = true}: forms kept, divinity kept - only a
     * reset that actually resets the forms revokes.
     */
    @GameTest(template = "empty")
    public static void cultivation_reset_keeps_divinity(
            GameTestHelper helper) {
        FakePlayer player = GameTestUtil.spiritPlayer(helper, "cult-keeper");
        CultivationData data = cultivation(player);
        StatsData stats = GameTestUtil.dmzStats(player);
        climbToMortalCap(data);
        GameTestUtil.unlockGodForm(player);
        if (!data.isDivine() || !data.canBreakthrough(Track.ENERGY)) {
            throw new IllegalStateException(
                    "the divine form must open the band first");
        }

        new ResetCultivationWish("wish.test.reset.name",
                "wish.test.reset.desc").grant(player);
        for (Track track : Track.values()) {
            if (data.tier(track) != 0
                    || Math.abs(data.layerProgress(track)) > 1.0E-9D) {
                throw new IllegalStateException(
                        "the A80 cultivation reset must wipe every path"
                                + " (got tier " + data.tier(track) + ")");
            }
        }
        if (!data.isDivine()) {
            throw new IllegalStateException(
                    "an A80 cultivation reset must keep divinity"
                            + " (contrast A94)");
        }

        // A DMZ stat reset that KEEPS the skills keeps the forms,
        // so it keeps divinity too - only a form reset revokes.
        stats.resetPlayerProgress(player, null, true, false);
        if (!data.isDivine()) {
            throw new IllegalStateException(
                    "keepSkills=true leaves the forms in place, so divinity"
                            + " must survive (A94 boundary)");
        }
        helper.succeed();
    }

    /**
     * Canon A93's persistence ruling: old saves carry a stale
     * {@code divinity = true} byte with no divine form behind it
     * (the dead flag could only ever be written by hand). The
     * chosen correction is immediate re-derivation, not a one-shot
     * migration: the server never trusts the byte, so the stale
     * value reads false at once, the tick refresh corrects the
     * carrier (and owes the sync), and the re-saved NBT carries
     * the truth.
     */
    @GameTest(template = "empty")
    public static void stale_divinity_nbt_rederives_false(
            GameTestHelper helper) {
        FakePlayer player = GameTestUtil.spiritPlayer(helper, "stale-flag");
        CultivationData data = cultivation(player);

        CompoundTag stale = data.save();
        stale.putBoolean("divinity", true);
        data.load(stale);
        if (data.isDivine()) {
            throw new IllegalStateException(
                    "a stale divinity byte with no divine form must re-derive"
                            + " to false on read (A93 immediate re-derive)");
        }
        data.refreshDivinity(player);
        if (data.isDivine()) {
            throw new IllegalStateException(
                    "the refresh must correct the carrier to false");
        }
        if (!data.isDirty()) {
            throw new IllegalStateException(
                    "the correction must owe the client a sync");
        }
        if (data.save().getBoolean("divinity")) {
            throw new IllegalStateException(
                    "the corrected save must carry divinity=false");
        }
        helper.succeed();
    }

    /**
     * Canon A93's sync half: the packet carries the derived truth
     * (a divine form unlocks on the server, the client copy reads
     * divine), and a form reset flips the next packet the same way
     * - the client's carrier can never drift from the server's
     * derivation.
     */
    @GameTest(template = "empty")
    public static void sync_carries_derived_divinity(
            GameTestHelper helper) {
        FakePlayer player = GameTestUtil.spiritPlayer(helper, "divine-sync");
        CultivationData data = cultivation(player);
        StatsData stats = GameTestUtil.dmzStats(player);

        GameTestUtil.unlockGodForm(player);
        data.refreshDivinity(player);
        CultivationData clientCopy = applyPacket(
                CultivationSyncS2C.from(data), data.isDivine());
        if (!clientCopy.isDivine()) {
            throw new IllegalStateException(
                    "the sync must carry the derived divinity to the client");
        }
        data.clearDirty();

        stats.getSkills().removeSkill("godforms");
        data.refreshDivinity(player);
        if (!data.isDirty()) {
            throw new IllegalStateException(
                    "the form reset must owe the client a sync (A94)");
        }
        clientCopy = applyPacket(CultivationSyncS2C.from(data), data.isDivine());
        if (clientCopy.isDivine()) {
            throw new IllegalStateException(
                    "the revoked state must sync to the client as not divine");
        }
        helper.succeed();
    }

    /**
     * Canon A93.1: Gold Frieza and Black Frieza are the frost
     * demon race's divine forms - they live in the STACK group
     * {@code frostgodforms} (formType {@code frostgodforms},
     * members {@code golden}/{@code black}), which the A93.2 tag
     * lists as divine. A frostdemon standing on the mortal cap is
     * locked out until Gold Frieza ({@code frostgodforms.golden},
     * unlockOnSkillLevel 1) unlocks, then the band into realm 10
     * opens; without it the race stays non-divine even though every
     * other shipped race carries a god-typed group.
     */
    @GameTest(template = "empty")
    public static void frost_gold_frieza_opens_divine_band(
            GameTestHelper helper) {
        FakePlayer player = GameTestUtil.spiritPlayer(helper, "gold-frieza");
        CultivationData data = cultivation(player);
        GameTestUtil.dmzStats(player).getCharacter().setRace("frostdemon");
        climbToMortalCap(data);

        if (data.isDivine()) {
            throw new IllegalStateException(
                    "a frost demon without Gold Frieza must not be divine"
                            + " (A93.1)");
        }
        if (data.canBreakthrough(Track.ENERGY)) {
            throw new IllegalStateException(
                    "the divine band must stay locked for a frost demon"
                            + " without Gold Frieza");
        }
        GameTestUtil.unlockFrostGodForm(player);
        if (!data.isDivine()) {
            throw new IllegalStateException(
                    "Gold Frieza must read as divinity (A93.1)");
        }
        if (!data.canBreakthrough(Track.ENERGY)) {
            throw new IllegalStateException(
                    "Gold Frieza must open the band for realm 10");
        }
        if (!data.tryBreakthrough(null, Track.ENERGY)
                || data.tier(Track.ENERGY) != 9) {
            throw new IllegalStateException(
                    "the open band must take the breakthrough into realm 10");
        }
        helper.succeed();
    }

    /**
     * Canons A93.3 + A93.3.1: divine KI counts as divinity from
     * both sources - DMZ's Glind RACIAL divine ki (the glind race
     * with the shipped racial-skill configs on: enableRacialSkills,
     * glind.enabled and glind.divineKi all default true) and the
     * generic {@code divineki} skill for any holder (read through
     * DMZ Sparking's {@code GodKiRules.learned}, which is
     * {@code divineki > 0 || the same racial half}). A capped
     * player flips divine when the race turns Glind, back off when
     * it leaves, divine again when the skill lands and off when it
     * leaves - every flip opening and re-locking the band with no
     * form involved, proving the derivation reads live state.
     */
    @GameTest(template = "empty")
    public static void divine_ki_sources_open_divine_band(
            GameTestHelper helper) {
        FakePlayer player = GameTestUtil.spiritPlayer(helper, "divine-ki");
        CultivationData data = cultivation(player);
        StatsData stats = GameTestUtil.dmzStats(player);
        climbToMortalCap(data);

        if (data.isDivine() || data.canBreakthrough(Track.ENERGY)) {
            throw new IllegalStateException(
                    "a mortal with no form and no divine ki must stay"
                            + " locked");
        }
        // A93.3: the Glind racial divine ki - race in, band open.
        stats.getCharacter().setRace("glind");
        if (!data.isDivine() || !data.canBreakthrough(Track.ENERGY)) {
            throw new IllegalStateException(
                    "Glind racial divine ki must count as divinity"
                            + " (A93.3)");
        }
        // Race out: the racial source flips off - live state, no latch.
        stats.getCharacter().setRace("human");
        if (data.isDivine() || data.canBreakthrough(Track.ENERGY)) {
            throw new IllegalStateException(
                    "leaving the glind race must revoke the racial"
                            + " divine ki");
        }
        // A93.3.1: the generic divineki skill, any holder.
        stats.getSkills().registerDefaultSkill("divineki", 3);
        stats.getSkills().setSkillLevel("divineki", 1);
        if (!data.isDivine() || !data.canBreakthrough(Track.ENERGY)) {
            throw new IllegalStateException(
                    "the generic divineki skill must count as divinity"
                            + " (A93.3.1)");
        }
        // Skill out: locked again before the band is used.
        stats.getSkills().removeSkill("divineki");
        if (data.isDivine() || data.canBreakthrough(Track.ENERGY)) {
            throw new IllegalStateException(
                    "removing the divineki skill must revoke the divine ki");
        }
        // Skill back in: the band takes the breakthrough into realm 10.
        stats.getSkills().setSkillLevel("divineki", 1);
        if (!data.tryBreakthrough(null, Track.ENERGY)
                || data.tier(Track.ENERGY) != 9) {
            throw new IllegalStateException(
                    "divine ki must open the band into realm 10");
        }
        helper.succeed();
    }

    /**
     * Canon A93.4: the Ultra Instinct and Ultra Ego STACK forms
     * are divine forms - their rows ship in {@code default.json},
     * so unlocking either stack flips the derived divinity and
     * removing it flips back, purely data-side (A93.2).
     */
    @GameTest(template = "empty")
    public static void ultra_instinct_and_ego_read_divine(
            GameTestHelper helper) {
        FakePlayer player = GameTestUtil.spiritPlayer(helper, "ui-ue");
        CultivationData data = cultivation(player);
        StatsData stats = GameTestUtil.dmzStats(player);

        if (data.isDivine()) {
            throw new IllegalStateException(
                    "a fresh player must not read divine (A93.4)");
        }
        // Ultra Instinct: the stack group's first form (sign) at
        // unlockOnSkillLevel 1, no requisite.
        stats.getSkills().registerDefaultSkill("ultrainstinct", 2);
        stats.getSkills().setSkillLevel("ultrainstinct", 1);
        if (!data.isDivine()) {
            throw new IllegalStateException(
                    "an unlocked Ultra Instinct must read as divinity"
                            + " (A93.4)");
        }
        stats.getSkills().removeSkill("ultrainstinct");
        if (data.isDivine()) {
            throw new IllegalStateException(
                    "removing Ultra Instinct must revoke it (A93.4)");
        }
        // Ultra Ego: same shape, its own row.
        stats.getSkills().registerDefaultSkill("ultraego", 2);
        stats.getSkills().setSkillLevel("ultraego", 1);
        if (!data.isDivine()) {
            throw new IllegalStateException(
                    "an unlocked Ultra Ego must read as divinity (A93.4)");
        }
        helper.succeed();
    }

    /**
     * Canon A93.2: the divine-form TAG drives {@code isDivine()} -
     * no code path decides the boundary. Through the reload seam
     * (the same {@code apply} the datapack listener feeds): a group
     * row makes an unlocked untagged form divine, a
     * {@code group.form} row gates exactly that form (third is
     * tagged but locked at skill level 1, so not divine; second is
     * tagged and unlocked, so divine), and REMOVING the row revokes
     * divinity on the next reload. The shipped set is snapshotted
     * and restored around the windows so concurrent suite members
     * always see the default rows.
     */
    @GameTest(template = "empty")
    public static void divine_form_tag_rows_drive_divinity(
            GameTestHelper helper) {
        FakePlayer player = GameTestUtil.spiritPlayer(helper, "tag-driven");
        CultivationData data = cultivation(player);
        StatsData stats = GameTestUtil.dmzStats(player);
        stats.getCharacter().setRace("frostdemon");
        // evolutionforms rides the superforms skill (DMZ maps the
        // superforms type to that skill); level 1 unlocks only
        // "second" (unlockOnSkillLevel 1, no requisite).
        stats.getSkills().registerDefaultSkill("superforms", 8);
        stats.getSkills().setSkillLevel("superforms", 1);
        if (stats.getSkills().getSkillLevel("superforms") != 1) {
            throw new IllegalStateException(
                    "the superforms skill must take level 1");
        }

        Set<String> shipped = DivineFormTags.INSTANCE.rows();
        // Canon-critical rows stay pinned (A93/A93.1/A93.4);
        // contains-pins, not an exact set, so future data adds
        // never need a test edit (A93.2).
        for (String canonRow : new String[]{"godforms", "frostgodforms",
                "ultrainstinct", "ultraego"}) {
            if (!shipped.contains(canonRow)) {
                throw new IllegalStateException(
                        "the shipped divine-form tag must keep the canon row "
                                + canonRow + " (A93/A93.1/A93.4), got "
                                + shipped);
            }
        }
        try {
            if (data.isDivine()) {
                throw new IllegalStateException(
                        "an untagged group must not read divine (A93.2)");
            }
            applyTagRows(withRow(shipped, "evolutionforms"));
            if (!data.isDivine()) {
                throw new IllegalStateException(
                        "a tagged group's unlocked form must read divine"
                                + " (A93.2)");
            }
            applyTagRows(withRow(shipped, "evolutionforms.third"));
            if (data.isDivine()) {
                throw new IllegalStateException(
                        "a group.form row must gate the exact form - third"
                                + " stays locked at skill level 1");
            }
            applyTagRows(withRow(shipped, "evolutionforms.second"));
            if (!data.isDivine()) {
                throw new IllegalStateException(
                        "the exact tagged unlocked form must read divine");
            }
            applyTagRows(shipped);
            if (data.isDivine()) {
                throw new IllegalStateException(
                        "a removed row must revoke divinity on reload"
                                + " (A93.2)");
            }
        } finally {
            applyTagRows(shipped);
        }
        helper.succeed();
    }

    /**
     * Climbs the energy ladder to the mortal cap (tier 8) with the
     * ladder brimming - the state the divine band gate reads.
     *
     * @param data the climber's cultivation state
     */
    private static void climbToMortalCap(CultivationData data) {
        while (data.tier(Track.ENERGY) < 8) {
            GameTestUtil.fillTrack(data, Track.ENERGY);
            if (!data.tryBreakthrough(null, Track.ENERGY)) {
                throw new IllegalStateException(
                        "climb blocked at tier " + data.tier(Track.ENERGY));
            }
        }
        GameTestUtil.fillTrack(data, Track.ENERGY);
        GameTestUtil.expectNear(data.layerProgress(Track.ENERGY),
                data.realmXpTotal(Track.ENERGY),
                "the mortal cap must brim at its curve total");
    }

    /**
     * @param player the holder
     * @return their cultivation state
     */
    private static CultivationData cultivation(FakePlayer player) {
        return player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(
                        () -> new IllegalStateException("CultivationData missing"));
    }

    /**
     * Feeds rows through the tag's reload seam (the exact
     * {@code DivineFormTags.apply} the datapack listener calls),
     * replacing the state the way one datapack reload does.
     *
     * @param rows the divine-form rows to apply
     */
    private static void applyTagRows(Collection<String> rows) {
        JsonObject file = new JsonObject();
        JsonArray values = new JsonArray();
        for (String row : rows) {
            values.add(row);
        }
        file.add("values", values);
        DivineFormTags.INSTANCE.apply(Map.of(
                new ResourceLocation(DragonMineZCultivation.MOD_ID,
                        "gametest"), file));
    }

    /**
     * @param rows the base row set
     * @param row the row to add
     * @return a copy of the base set with one row added
     */
    private static Set<String> withRow(Set<String> rows, String row) {
        Set<String> next = new HashSet<>(rows);
        next.add(row);
        return next;
    }

    /**
     * Round-trips one sync packet the way the network does and
     * applies it to a fresh detached client copy.
     *
     * @param packet the server's packet
     * @param expectDivine the divinity the server derived (checked
     *     against the encoded byte)
     * @return the client copy after applySync
     */
    private static CultivationData applyPacket(CultivationSyncS2C packet,
                                               boolean expectDivine) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        CultivationSyncS2C.encode(packet, buffer);
        CultivationSyncS2C decoded = CultivationSyncS2C.decode(buffer);
        if (decoded.divinity() != expectDivine) {
            throw new IllegalStateException(
                    "the encoded divinity byte must match the server's"
                            + " derivation (got " + decoded.divinity() + ")");
        }
        CultivationData clientCopy = new CultivationData();
        clientCopy.applySync(decoded.tiers(), decoded.progress(),
                decoded.divinity(), decoded.focus(), decoded.research(),
                decoded.meditationStage(), decoded.focusGains());
        return clientCopy;
    }
}
//?}
