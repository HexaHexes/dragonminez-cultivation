//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.config.FormConfig;
import com.dragonminez.common.config.TpSource;
import com.dragonminez.common.init.MainEffects;
import com.dragonminez.common.quest.rewards.AttributePointsReward;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.client.MeditationAuraStyle;
import org.bitwisemadness.dragonminezcultivation.client.color.RealmTints;
import org.bitwisemadness.dragonminezcultivation.meditation.MeditationTimeText;
import org.bitwisemadness.dragonminezcultivation.meditation.SitGain;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.yami.dmzsparking.meditation.Meditation;
import com.yami.dmzsparking.meditation.MeditationConfig;
import com.yami.dmzsparking.meditation.MeditationRules;
import java.lang.reflect.Field;
import java.util.UUID;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import java.util.HashMap;
import org.bitwisemadness.dragonminezcultivation.focus.AspectCatalog;
import org.bitwisemadness.dragonminezcultivation.growth.AttributeWrites;
import org.bitwisemadness.dragonminezcultivation.attribute.CultivationAttributes;
import com.dragonminez.common.config.GeneralServerConfig;
import com.google.gson.Gson;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Locale;
import java.nio.charset.StandardCharsets;
import org.bitwisemadness.dragonminezcultivation.meditation.TrainingZones;
import static org.bitwisemadness.dragonminezcultivation.gametest.GameTestUtil.expectNear;
import static org.bitwisemadness.dragonminezcultivation.gametest.GameTestUtil.purityAttribute;

/**
 * Meditation: payout redirects, the sit session lifecycle, its
 * timeout, and form-mastery exclusion.
 *
 * <p>Keep the {@code expectedTests} count in
 * {@code build.forge.gradle} in sync with the total number of
 * {@code @GameTest} methods in this package, or the harness fails.
 * </p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MeditationGameTests {

    private MeditationGameTests() {
    }

    /**
     * M2a: a meditation sit pays focus-directed cultivation progress, not
     * TP (cultivation#6). The session starts through Sparking's own
     * command - the keybind's server entry - and is driven through its
     * real tick loop (Phase.END, one cycle per 100 ticks); after a full
     * cycle realm progress must have moved while TP stayed put, with the
     * budget gate and interruption rules running untouched around it.
     */
    @GameTest(template = "empty")
    public static void meditation_payout_redirects(GameTestHelper helper) {
        // Sparking refuses airborne starts; stand a fake player (no-op
        // connection, no chat) on the test floor and let collision set the
        // grounded flag the way the game does.
        helper.setBlock(new BlockPos(0, 0, 0), Blocks.STONE);
        ServerPlayer player = new FakePlayer(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "meditation-test"));
        BlockPos feet = helper.absolutePos(new BlockPos(0, 1, 0));
        player.setPos(feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D);
        player.move(MoverType.SELF, new Vec3(0.0D, -0.5D, 0.0D));

        CultivationData cultivation = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
        double tpBefore = stats.getResources().getTrainingPointsExact();
        double progressBefore = cultivation.layerProgress(Track.ENERGY);

        CommandDispatcher<CommandSourceStack> dispatcher =
                helper.getLevel().getServer().getCommands().getDispatcher();
        dispatchMeditate(dispatcher, player);
        if (!Meditation.meditating(player.getUUID())) {
            throw new IllegalStateException("the sit did not start (Sparking refused)");
        }

        // The mock player is never ticked by the world, so drive Sparking's
        // loop ourselves: 105 END phases = one full 100-tick cycle.
        TickEvent.PlayerTickEvent endPhase = new TickEvent.PlayerTickEvent(
                TickEvent.Phase.END, player);
        for (int i = 0; i < 105; i++) {
            Meditation.tick(endPhase);
        }
        if (!Meditation.meditating(player.getUUID())) {
            throw new IllegalStateException("the sit ended early (interruption fired)");
        }

        double gained = cultivation.layerProgress(Track.ENERGY) - progressBefore;
        if (gained <= 0.0D) {
            throw new IllegalStateException("the redirect must write realm progress"
                    + " (gained " + gained + ")");
        }
        double sitGain = SitGain.of(player.getUUID());
        if (sitGain <= 0.0D) {
            throw new IllegalStateException("the payout must feed the status"
                    + " popup's sit total (got " + sitGain + ")");
        }
        double tpAfter = stats.getResources().getTrainingPointsExact();
        if (Math.abs(tpAfter - tpBefore) > 1.0E-6D) {
            throw new IllegalStateException("TP must not move while meditating: "
                    + tpBefore + " -> " + tpAfter);
        }

        // Toggle off again so the session does not outlive the test.
        dispatchMeditate(dispatcher, player);
        helper.succeed();
    }

    /**
     * Canon A40/A40.1: the character screen's line is the multiplier's
     * one definition, and A40.1 moves what it shows off TP and onto the
     * cultivation sit and the attribute-point grant. DMZ's own TP_GAIN
     * effect is the lever (jar-verified: amplifier 3 doubles the figure
     * through {@code getBonusFromAmplifier}), so this grades the reflow
     * against the live figure instead of a hard-coded constant: TP
     * answers raw while the figure is non-neutral, the quest grant
     * lands scaled, and two otherwise identical sits pay in exactly the
     * figure's ratio.
     */
    @GameTest(template = "empty")
    public static void tp_multiplier_reflows(GameTestHelper helper) {
        helper.setBlock(new BlockPos(0, 0, 0), Blocks.STONE);
        ServerPlayer player = new FakePlayer(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "multiplier-reflow-test"));
        BlockPos feet = helper.absolutePos(new BlockPos(0, 1, 0));
        player.setPos(feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D);
        player.move(MoverType.SELF, new Vec3(0.0D, -0.5D, 0.0D));

        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
        CommandDispatcher<CommandSourceStack> dispatcher =
                helper.getLevel().getServer().getCommands().getDispatcher();

        // Ley's pool is debited by every landed payout, so it would make
        // the two sits differ for a reason A40.1 has nothing to do with;
        // the feng-shui term needs no such care (it reads the spot).
        ForgeConfigSpec.BooleanValue leyEnabled = CultivationConfig.SPEC.isLoaded()
                ? cultivationLeyEnabled() : null;
        boolean wasLey = leyEnabled != null && leyEnabled.get();
        if (leyEnabled != null) {
            GameTestUtil.setKnobSticky(leyEnabled, false);
        }
        try {
            double figureBefore = stats.getTpSourceMultiplier(TpSource.KILL);
            if (!(figureBefore > 0.0D)) {
                throw new IllegalStateException("the figure must start positive ("
                        + figureBefore + ")");
            }
            double first = sitOnce(helper, dispatcher, player);

            // The lever: DMZ's own TP_GAIN effect, amplifier 3 = x2.
            player.addEffect(new MobEffectInstance(MainEffects.TP_GAIN.get(),
                    20 * 60 * 20, 3));
            double figureAfter = stats.getTpSourceMultiplier(TpSource.KILL);
            if (!(figureAfter > figureBefore)) {
                throw new IllegalStateException("the TP_GAIN lever must move the"
                        + " figure: " + figureBefore + " -> " + figureAfter);
            }

            // TP is raw: both funnels ignore a figure they used to fold in.
            int storyTp = stats.calculateTPGain(100, TpSource.KILL);
            if (storyTp != 100) {
                throw new IllegalStateException("TP gain must stay"
                        + " unmultiplied (100 became " + storyTp + ")");
            }
            int eventTp = stats.applyTpBoosts(TpSource.KILL, 100);
            if (eventTp != 100) {
                throw new IllegalStateException("event TP boosts must stay"
                        + " unmultiplied (100 became " + eventTp + ")");
            }

            // The quest grant takes the figure: 10 points land scaled.
            int pendingBefore = stats.getResources().getPendingAttributePoints();
            new AttributePointsReward(10).giveReward(player);
            int granted = stats.getResources().getPendingAttributePoints()
                    - pendingBefore;
            int raw = (int) Math.round(10 * figureBefore);
            int scaled = (int) Math.round(10 * figureAfter);
            if (granted != scaled) {
                throw new IllegalStateException("attribute points must take the"
                        + " figure: expected +" + scaled + ", got +" + granted);
            }
            if (scaled <= raw) {
                throw new IllegalStateException("the lever must scale the grant"
                        + " past its raw " + raw + " (figure " + figureAfter + ")");
            }

            // The sit scales by exactly that ratio, twice over.
            double second = sitOnce(helper, dispatcher, player);
            double expected = first * (figureAfter / figureBefore);
            if (Math.abs(second - expected)
                    > 1.0E-9D * Math.max(1.0D, expected)) {
                throw new IllegalStateException("the sit yield must scale with"
                        + " the figure: expected " + expected + ", got " + second);
            }
        } finally {
            if (leyEnabled != null) {
                GameTestUtil.setKnobSticky(leyEnabled, wasLey);
            }
        }
        helper.succeed();
    }

    /**
     * One full Sparking cycle (105 END phases) behind the payout
     * redirect: the budget keys start the session exactly where a first
     * sit starts, the loop is driven by hand because the mock player is
     * never world-ticked, and the sit is stopped again so nothing
     * outlives the call.
     *
     * @param helper the running test
     * @param dispatcher the server's command dispatcher
     * @param player the sitting player
     * @return the yield that sit recorded
     */
    private static double sitOnce(GameTestHelper helper,
                                  CommandDispatcher<CommandSourceStack> dispatcher,
                                  ServerPlayer player) {
        long now = helper.getLevel().getGameTime();
        CompoundTag root = player.getPersistentData().getCompound(MeditationRules.ROOT);
        root.putInt("heute", 0);
        root.putInt("sitzung", 0);
        root.putLong("zuletzt", now);
        root.putLong("tag", Math.floorDiv(now, 24000L));
        player.getPersistentData().put(MeditationRules.ROOT, root);

        dispatchMeditate(dispatcher, player);
        if (!Meditation.meditating(player.getUUID())) {
            throw new IllegalStateException("the sit did not start (Sparking refused)");
        }
        TickEvent.PlayerTickEvent endPhase = new TickEvent.PlayerTickEvent(
                TickEvent.Phase.END, player);
        for (int i = 0; i < 105; i++) {
            Meditation.tick(endPhase);
        }
        if (!Meditation.meditating(player.getUUID())) {
            throw new IllegalStateException("the sit ended early (interruption fired)");
        }
        double paid = SitGain.of(player.getUUID());
        dispatchMeditate(dispatcher, player);
        if (paid <= 0.0D) {
            throw new IllegalStateException("the sit must pay a yield (got " + paid + ")");
        }
        return paid;
    }

    /**
     * Session timeout (owner ruling: session time at 0 terminates): a
     * sit whose session budget is exhausted ends on the cycle that reads
     * it - the daily limit keeps announcing and continuing. The budget is
     * stamped through Sparking's own NBT keys with the cooldown's
     * last-touch kept fresh, and the stop must land inside the cycle:
     * the sit survives 99 END phases (no interruption) and is gone once
     * the 100-tick cycle has run. Grades the stock behaviour with A74.3's
     * knob explicitly OFF (its owner default is ON).
     */
    @GameTest(template = "empty")
    public static void meditation_session_timeout_ends_sit(GameTestHelper helper) {
        // A74.3 ships the knob on - pin it off for this run so Sparking's
        // stock budget behaviour is what gets graded.
        ForgeConfigSpec.BooleanValue knob = noTimeLimits();
        boolean was = knob.get();
        GameTestUtil.setKnobSticky(knob, false);
        try {
            // Same grounded fake player as the payout test: Sparking refuses
            // airborne starts and the interruption rules expect the floor.
            helper.setBlock(new BlockPos(0, 0, 0), Blocks.STONE);
            ServerPlayer player = new FakePlayer(helper.getLevel(),
                    new GameProfile(UUID.randomUUID(), "session-timeout-test"));
            BlockPos feet = helper.absolutePos(new BlockPos(0, 1, 0));
            player.setPos(feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D);
            player.move(MoverType.SELF, new Vec3(0.0D, -0.5D, 0.0D));

            CommandDispatcher<CommandSourceStack> dispatcher =
                    helper.getLevel().getServer().getCommands().getDispatcher();
            dispatchMeditate(dispatcher, player);
            if (!Meditation.meditating(player.getUUID())) {
                throw new IllegalStateException("the sit did not start (Sparking refused)");
            }

            // Sparking's budget keys (tag/heute/sitzung/zuletzt): session at
            // int max exhausts any configured limit, today stays 0 so the day
            // budget is untouched, last = now stops the cooldown resetting it.
            long now = helper.getLevel().getGameTime();
            CompoundTag root = player.getPersistentData()
                    .getCompound(MeditationRules.ROOT);
            root.putInt("heute", 0);
            root.putInt("sitzung", Integer.MAX_VALUE);
            root.putLong("zuletzt", now);
            root.putLong("tag", Math.floorDiv(now, 24000L));
            player.getPersistentData().put(MeditationRules.ROOT, root);

            // The mock player is never world-ticked: drive Sparking's loop.
            TickEvent.PlayerTickEvent endPhase = new TickEvent.PlayerTickEvent(
                    TickEvent.Phase.END, player);
            for (int i = 0; i < 99; i++) {
                Meditation.tick(endPhase);
            }
            if (!Meditation.meditating(player.getUUID())) {
                throw new IllegalStateException("the interruption rules fired before"
                        + " the session budget could run out");
            }
            // The 100th phase runs cycle(): the exhausted budget must end the
            // sit through the limit.session redirect.
            for (int i = 0; i < 6; i++) {
                Meditation.tick(endPhase);
            }
            if (Meditation.meditating(player.getUUID())) {
                throw new IllegalStateException("the sit must end when its session"
                        + " time runs out");
            }
            helper.succeed();
        } finally {
            GameTestUtil.setKnobSticky(knob, was);
        }
    }

    /**
     * Decision 7's last form-mastery channel: a pay cycle whose setup makes
     * instinct eligible (Deep stage, the Ultra Instinct skill at the sign
     * form's unlock level, Sparking's configured rate above zero) banks no
     * mastery on any form of the group and leaves the session's mastery
     * total - the popup's mastery line gate - at zero, while the focus
     * payout still lands. The same session with our config off pays
     * Sparking's stock rate again, so the pin proves the redirect rather
     * than an inert setup.
     */
    @GameTest(template = "empty")
    public static void meditation_pays_no_form_mastery(GameTestHelper helper) {
        // Same grounded fake player as the payout test: Sparking refuses
        // airborne starts and the interruption rules expect the floor.
        helper.setBlock(new BlockPos(0, 0, 0), Blocks.STONE);
        ServerPlayer player = new FakePlayer(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "ui-mastery-test"));
        BlockPos feet = helper.absolutePos(new BlockPos(0, 1, 0));
        player.setPos(feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D);
        player.move(MoverType.SELF, new Vec3(0.0D, -0.5D, 0.0D));

        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
        com.dragonminez.common.stats.character.Character character = stats.getCharacter();
        FormConfig group = ConfigManager.getStackFormGroup("ultrainstinct");
        if (group == null || group.getForms() == null || group.getForms().isEmpty()) {
            throw new IllegalStateException("the ultrainstinct stack group must load"
                    + " for instinct to be eligible at all");
        }
        // instinct's own pick: the group's first unlock-gated form.
        FormConfig.FormData target = group.getForms().values().stream()
                .filter(f -> f.getUnlockOnSkillLevel() != null)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "no unlock-gated ultrainstinct form to be eligible"));
        int level = target.getUnlockOnSkillLevel();
        double rate = uiMasteryRate();
        if (level < 1 || rate <= 0.0D
                || MeditationRules.uiMastery(3, rate, 0.0D, 1.0D, true, false)
                        <= 0.0D) {
            throw new IllegalStateException("instinct-eligible config required: form "
                    + target.getName() + " unlocks at level " + level + ", rate "
                    + rate);
        }
        if ("ultrainstinct".equals(character.getActiveStackFormGroup())) {
            throw new IllegalStateException("worn UI would refuse the payout anyway");
        }
        // Grounded sits only: the float needs the meditation skill as well.
        if (stats.getSkills().getMaxSkillLevel("meditation") > 0) {
            stats.getSkills().setSkillLevel("meditation", 0);
        }
        if (stats.getSkills().getMaxSkillLevel("ultrainstinct") < level) {
            stats.getSkills().registerDefaultSkill("ultrainstinct", level);
        }
        stats.getSkills().setSkillLevel("ultrainstinct", level);
        if (stats.getSkills().getSkillLevel("ultrainstinct") != level) {
            throw new IllegalStateException("the Ultra Instinct skill must sit at "
                    + level + " for instinct to own the payout");
        }
        Map<String, FormConfig.FormData> forms = group.getForms();
        Map<String, Double> formBefore = new HashMap<>();
        Map<String, Double> stackBefore = new HashMap<>();
        for (Map.Entry<String, FormConfig.FormData> entry : forms.entrySet()) {
            String name = entry.getValue().getName();
            formBefore.put(entry.getKey(),
                    character.getFormMasteries().getMastery("ultrainstinct", name));
            stackBefore.put(entry.getKey(),
                    character.getStackFormMasteries().getMastery("ultrainstinct", name));
        }

        CommandDispatcher<CommandSourceStack> dispatcher =
                helper.getLevel().getServer().getCommands().getDispatcher();
        dispatchMeditate(dispatcher, player);
        if (!Meditation.meditating(player.getUUID())) {
            throw new IllegalStateException("the sit did not start (Sparking refused)");
        }

        Object session = meditationSession(player);
        // Deep stage needs 300 sitting seconds: jump the session just below
        // the boundary so the next 100-tick pay cycle runs at stage 3.
        setSessionInt(session, "ticks", 5900);
        TickEvent.PlayerTickEvent endPhase = new TickEvent.PlayerTickEvent(
                TickEvent.Phase.END, player);
        for (int i = 0; i < 105; i++) {
            Meditation.tick(endPhase);
        }
        if (!Meditation.meditating(player.getUUID())) {
            throw new IllegalStateException("the sit ended early (interruption fired)");
        }
        if (sessionInt(session, "ticks") < 6000
                || sessionInt(session, "topStage") < 3) {
            throw new IllegalStateException(
                    "the paying cycle must run at the Deep stage");
        }
        if (SitGain.of(player.getUUID()) <= 0.0D) {
            throw new IllegalStateException("the focus payout must land, or this pin"
                    + " would cover a cycle that never paid");
        }
        double sessionMastery = sessionDouble(session, "mastery");
        if (sessionMastery != 0.0D) {
            throw new IllegalStateException("the session mastery total must stay at"
                    + " zero, got " + sessionMastery);
        }
        for (Map.Entry<String, FormConfig.FormData> entry : forms.entrySet()) {
            String name = entry.getValue().getName();
            double formNow = character.getFormMasteries()
                    .getMastery("ultrainstinct", name);
            double stackNow = character.getStackFormMasteries()
                    .getMastery("ultrainstinct", name);
            if (formNow != formBefore.get(entry.getKey())
                    || stackNow != stackBefore.get(entry.getKey())) {
                throw new IllegalStateException("meditation must bank no mastery on "
                        + entry.getKey() + ": form " + formBefore.get(entry.getKey())
                        + " -> " + formNow + ", stack " + stackBefore.get(entry.getKey())
                        + " -> " + stackNow);
            }
        }

        // Config-off transparency: with the switch down the same eligible
        // cycle must pay Sparking's stock instinct rate again.
        if (CultivationConfig.SPEC.isLoaded()) {
            ForgeConfigSpec.BooleanValue enabled = cultivationEnabled();
            boolean wasEnabled = enabled.get();
            try {
                GameTestUtil.setKnobSticky(enabled, false);
                if (CultivationConfig.enabled()) {
                    throw new IllegalStateException("the config-off switch must take");
                }
                setSessionInt(session, "ticks", 5900);
                for (int i = 0; i < 105; i++) {
                    Meditation.tick(endPhase);
                }
                double stockMastery = sessionDouble(session, "mastery");
                double stockSign = character.getStackFormMasteries()
                        .getMastery("ultrainstinct", target.getName());
                if (!(stockMastery > 0.0D)
                        || !(stockSign > stackBefore.get(target.getName()))) {
                    throw new IllegalStateException("config-off must pay Sparking's"
                            + " stock instinct rate (session mastery " + stockMastery
                            + ", sign stack " + stockSign + ")");
                }
            } finally {
                GameTestUtil.setKnobSticky(enabled, wasEnabled);
            }
        }

        // Toggle off again so the session does not outlive the test.
        dispatchMeditate(dispatcher, player);
        helper.succeed();
    }

    /**
     * A33 (end-of-sit reward line): the summary's reward section reads
     * {@code +<gain> <reward name>} - "+1.54 Realm Breakthrough" in the
     * ruling's example - with no TP unit and no mastery clause bolted
     * on. The redirect only swaps Sparking's two dead slots; the
     * wording itself lives in our summary key, so the shipped en_us
     * value is what this pins: the reward section renders exactly
     * "+%4$s %5$s", and the ruling's numbers come through it.
     */
    @GameTest(template = "empty")
    public static void meditation_summary_reward_line(GameTestHelper helper) {
        String summary = shippedLang(
                "message.dragonminez_cultivation.meditation.summary");
        if (!summary.contains("Reward: +%4$s %5$s")) {
            throw new IllegalStateException("the summary's reward section"
                    + " must read +<gain> <reward name>, got " + summary);
        }
        if (summary.contains("TP")
                || summary.toLowerCase(Locale.ROOT).contains("mastery")) {
            throw new IllegalStateException("the summary must claim neither TP"
                    + " nor mastery any more, got " + summary);
        }
        String rendered = summary;
        String[] slots = {"your session time ran out", "12:34", "Deep",
                "1.54", "Realm Breakthrough", "30m", "1h"};
        for (int i = 0; i < slots.length; i++) {
            rendered = rendered.replace("%" + (i + 1) + "$s", slots[i]);
        }
        if (!rendered.contains("+1.54 Realm Breakthrough")) {
            throw new IllegalStateException("the ruling's reward must render"
                    + " as +1.54 Realm Breakthrough, got " + rendered);
        }
        helper.succeed();
    }

    /**
     * The shipped English value of one of our message keys, read from
     * the mod's own resources - a headless run never reloads the
     * language tables, so {@code Component#getString} cannot grade it.
     * Package-private so the purity suite can audit the same keys.
     *
     * @param key the translation key
     * @return the key's shipped en_us value
     */
    static String shippedLang(String key) {
        try (InputStream in = SmokeGameTests.class.getResourceAsStream(
                "/assets/dragonminez_cultivation/lang/en_us.json")) {
            if (in == null) {
                throw new IllegalStateException("the mod's en_us.json is"
                        + " missing from the classpath");
            }
            JsonObject lang = new Gson().fromJson(
                    new InputStreamReader(in, StandardCharsets.UTF_8),
                    JsonObject.class);
            JsonElement value = lang.get(key);
            if (value == null || !value.isJsonPrimitive()) {
                throw new IllegalStateException("the shipped lang carries no"
                        + " value for " + key);
            }
            return value.getAsString();
        } catch (IOException broken) {
            throw new IllegalStateException("the shipped en_us.json could not"
                    + " be read: " + broken);
        }
    }

    /**
     * Canon A74.1: the aura stage is session state, so every way a sit
     * ends must drop it - the automatic ends included. Three legs, one
     * per mechanism: the {@code stop} HEAD clear on the interruption
     * path, the live-session guard that stops {@code showLine} from
     * re-recording a stage after {@code cycle} has already stopped the
     * sit (javap: {@code tick} runs {@code showLine} at offset 250
     * after {@code cycle} at offset 226), and the per-tick sweep that
     * clears a stage whose session is gone whatever dropped it.
     *
     * @param helper the test harness
     */
    @GameTest(template = "empty")
    public static void meditation_auto_end_clears_outline_state(
            GameTestHelper helper) {
        // A74.3 ships the knob on - leg (b) grades Sparking's stock
        // budget end (cycle() stopping on limit.session), so pin the
        // knob off for this run and restore whatever it held.
        ForgeConfigSpec.BooleanValue knob = noTimeLimits();
        boolean was = knob.get();
        GameTestUtil.setKnobSticky(knob, false);
        try {
            autoEndOutlineState(helper);
        } finally {
            GameTestUtil.setKnobSticky(knob, was);
        }
    }

    /**
     * The three auto-end legs themselves, run with A74.3's knob off so
     * the session budget can actually run out in leg (b).
     *
     * @param helper the test harness
     */
    private static void autoEndOutlineState(GameTestHelper helper) {
        helper.setBlock(new BlockPos(0, 0, 0), Blocks.STONE);
        ServerPlayer player = new FakePlayer(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "outline-auto-end"));
        BlockPos feet = helper.absolutePos(new BlockPos(0, 1, 0));
        player.setPos(feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D);
        player.move(MoverType.SELF, new Vec3(0.0D, -0.5D, 0.0D));

        CultivationData cultivation = player.getCapability(
                        CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
        CommandDispatcher<CommandSourceStack> dispatcher =
                helper.getLevel().getServer().getCommands().getDispatcher();
        TickEvent.PlayerTickEvent endPhase = new TickEvent.PlayerTickEvent(
                TickEvent.Phase.END, player);

        dispatchMeditate(dispatcher, player);
        if (!Meditation.meditating(player.getUUID())) {
            throw new IllegalStateException("the sit did not start (Sparking refused)");
        }
        for (int i = 0; i < 25; i++) {
            Meditation.tick(endPhase);
        }
        if (cultivation.meditationStage() < 0) {
            throw new IllegalStateException("a live sit must wear an aura stage"
                    + " before its end can be graded, got "
                    + cultivation.meditationStage());
        }

        // (a) The automatic move end: interruption() answers "moved",
        // tick funnels it into stop(), and stop's HEAD must clear the
        // stage the outline fades from.
        player.setPos(player.getX() + 2.0D, player.getY(), player.getZ());
        Meditation.tick(endPhase);
        if (Meditation.meditating(player.getUUID())) {
            throw new IllegalStateException("stepping off the anchor must end"
                    + " the sit (Sparking's moved interruption)");
        }
        if (cultivation.meditationStage() >= 0) {
            throw new IllegalStateException("an automatic end must clear the"
                    + " outline stage, got " + cultivation.meditationStage());
        }

        // (b) The session-clock end, the leg that used to resurrect the
        // stage: cycle() stops the sit on limit.session and tick still
        // runs showLine() with the stale session right after it.
        dispatchMeditate(dispatcher, player);
        if (!Meditation.meditating(player.getUUID())) {
            throw new IllegalStateException("the sit must restart for leg (b)");
        }
        setSessionInt(meditationSession(player), "ticks", 99);
        long now = helper.getLevel().getGameTime();
        CompoundTag root = player.getPersistentData()
                .getCompound(MeditationRules.ROOT);
        root.putInt("heute", 0);
        root.putInt("sitzung", Integer.MAX_VALUE);
        root.putLong("zuletzt", now);
        root.putLong("tag", Math.floorDiv(now, 24000L));
        player.getPersistentData().put(MeditationRules.ROOT, root);
        Meditation.tick(endPhase);
        if (Meditation.meditating(player.getUUID())) {
            throw new IllegalStateException("the exhausted session budget must"
                    + " end the sit");
        }
        if (cultivation.meditationStage() >= 0) {
            throw new IllegalStateException("showLine re-recorded the stage"
                    + " after cycle() stopped the sit - the outline would"
                    + " never fade: " + cultivation.meditationStage());
        }

        // (c) The sweep: a stage that outlived its session by any other
        // route is cleared on the next player tick.
        cultivation.setMeditationStage(3);
        Meditation.tick(endPhase);
        if (cultivation.meditationStage() >= 0) {
            throw new IllegalStateException("the session-state sweep must"
                    + " clear a stale stage, got "
                    + cultivation.meditationStage());
        }
        helper.succeed();
    }

    /**
     * Canon A74.3: with {@code meditation.noTimeLimits} on, an
     * exhausted session budget stops ending the sit - the pays gate
     * reads the budgets as unlimited - and every player-facing
     * time-limit sentence is gone from the shipped lang: the summary
     * drops its "Today ... left / session ... left" tail (its reward
     * section still reads the A33 {@code +<gain> <name>}), and the
     * status line states there is no clock. Off, the stock summary
     * keeps the tail - and {@code meditation_session_timeout_ends_sit}
     * pins the stock behaviour ending the sit (it grades the OFF state
     * explicitly, since A74.3's owner default is now ON).
     *
     * @param helper the test harness
     */
    @GameTest(template = "empty")
    public static void meditation_no_time_limits_knob(GameTestHelper helper) {
        String stock = shippedLang(
                "message.dragonminez_cultivation.meditation.summary");
        if (!stock.contains("Today %6$s left")
                || !stock.contains("session %7$s left")) {
            throw new IllegalStateException("the stock summary must keep its"
                    + " time-left tail, got " + stock);
        }
        String unlimited = shippedLang(
                "message.dragonminez_cultivation.meditation.summary.unlimited");
        if (unlimited.contains("left") || unlimited.contains("Today")
                || unlimited.contains("session")) {
            throw new IllegalStateException("the unlimited summary must carry"
                    + " no time-limit wording, got " + unlimited);
        }
        if (!unlimited.contains("Reward: +%4$s %5$s")) {
            throw new IllegalStateException("the A33 reward section must"
                    + " survive on both summary keys, got " + unlimited);
        }
        String status = shippedLang(
                "message.dragonminez_cultivation.meditation.status.unlimited");
        if (status.isEmpty() || status.contains("left")) {
            throw new IllegalStateException("the unlimited status line must"
                    + " state the absence of a clock, got " + status);
        }

        ForgeConfigSpec.BooleanValue knob = noTimeLimits();
        boolean was = knob.get();
        if (!CultivationConfig.meditationNoTimeLimits()) {
            throw new IllegalStateException("the knob must ship on (A74.3's"
                    + " owner default) so sits run without time limits");
        }
        helper.setBlock(new BlockPos(0, 0, 0), Blocks.STONE);
        ServerPlayer player = new FakePlayer(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "no-time-limits"));
        BlockPos feet = helper.absolutePos(new BlockPos(0, 1, 0));
        player.setPos(feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D);
        player.move(MoverType.SELF, new Vec3(0.0D, -0.5D, 0.0D));
        CommandDispatcher<CommandSourceStack> dispatcher =
                helper.getLevel().getServer().getCommands().getDispatcher();
        TickEvent.PlayerTickEvent endPhase = new TickEvent.PlayerTickEvent(
                TickEvent.Phase.END, player);
        GameTestUtil.setKnobSticky(knob, true);
        try {
            dispatchMeditate(dispatcher, player);
            if (!Meditation.meditating(player.getUUID())) {
                throw new IllegalStateException("the sit did not start"
                        + " (Sparking refused)");
            }
            long now = helper.getLevel().getGameTime();
            CompoundTag root = player.getPersistentData()
                    .getCompound(MeditationRules.ROOT);
            root.putInt("heute", 0);
            root.putInt("sitzung", Integer.MAX_VALUE);
            root.putLong("zuletzt", now);
            root.putLong("tag", Math.floorDiv(now, 24000L));
            player.getPersistentData().put(MeditationRules.ROOT, root);
            for (int i = 0; i < 110; i++) {
                Meditation.tick(endPhase);
            }
            if (!Meditation.meditating(player.getUUID())) {
                throw new IllegalStateException("no time limits means the"
                        + " exhausted budget must not end the sit");
            }
        } finally {
            GameTestUtil.setKnobSticky(knob, was);
            if (Meditation.meditating(player.getUUID())) {
                dispatchMeditate(dispatcher, player);
            }
        }
        helper.succeed();
    }

    /**
     * Our config's no-time-limits switch - the private {@code
     * MEDITATION_NO_TIME_LIMITS} the summary, the pays gate and the
     * limit lines read, opened so a test can hold it.
     *
     * @return the live knob
     */
    private static ForgeConfigSpec.BooleanValue noTimeLimits() {
        try {
            Field field = CultivationConfig.class.getDeclaredField(
                    "MEDITATION_NO_TIME_LIMITS");
            field.setAccessible(true);
            return (ForgeConfigSpec.BooleanValue) field.get(null);
        } catch (ReflectiveOperationException broken) {
            throw new IllegalStateException("the no-time-limits knob is not"
                    + " readable: " + broken);
        }
    }

    /**
     * Sparking's live session object - the package-private state inside
     * {@code Meditation}'s ACTIVE map.
     *
     * @param player the sitting player
     * @return the player's session object
     */
    private static Object meditationSession(ServerPlayer player) {
        try {
            Field active = Meditation.class.getDeclaredField("ACTIVE");
            active.setAccessible(true);
            Object session = ((Map<?, ?>) active.get(null)).get(player.getUUID());
            if (session == null) {
                throw new IllegalStateException("the sit must have a session to shape");
            }
            return session;
        } catch (ReflectiveOperationException broken) {
            throw new IllegalStateException("Meditation's session map unreadable: "
                    + broken);
        }
    }

    /**
     * @param session the session object
     * @param name the package-private field to open
     * @return the opened field
     */
    private static Field sessionField(Object session, String name) {
        try {
            Field field = session.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException broken) {
            throw new IllegalStateException("session." + name + " unreadable: "
                    + broken);
        }
    }

    /**
     * @param session the session object
     * @param name the int field to read
     * @return the field's value
     */
    private static int sessionInt(Object session, String name) {
        try {
            return sessionField(session, name).getInt(session);
        } catch (IllegalAccessException broken) {
            throw new IllegalStateException("session." + name + " unreadable: "
                    + broken);
        }
    }

    /**
     * @param session the session object
     * @param name the int field to write
     * @param value the value to store
     */
    private static void setSessionInt(Object session, String name, int value) {
        try {
            sessionField(session, name).setInt(session, value);
        } catch (IllegalAccessException broken) {
            throw new IllegalStateException("session." + name + " unwritable: "
                    + broken);
        }
    }

    /**
     * @param session the session object
     * @param name the double field to read
     * @return the field's value
     */
    private static double sessionDouble(Object session, String name) {
        try {
            return sessionField(session, name).getDouble(session);
        } catch (IllegalAccessException broken) {
            throw new IllegalStateException("session." + name + " unreadable: "
                    + broken);
        }
    }

    /**
     * Sparking's configured Ultra Instinct rate - the package-private
     * value {@code instinct} reads, opened the way MeditationConfig
     * itself guards it.
     *
     * @return the configured mastery per minute
     */
    private static double uiMasteryRate() {
        try {
            Field specField = MeditationConfig.class.getDeclaredField("SPEC");
            specField.setAccessible(true);
            Field rateField = MeditationConfig.class.getDeclaredField("UI_MASTERY");
            rateField.setAccessible(true);
            ForgeConfigSpec spec = (ForgeConfigSpec) specField.get(null);
            ForgeConfigSpec.DoubleValue rate =
                    (ForgeConfigSpec.DoubleValue) rateField.get(null);
            return spec.isLoaded() ? rate.get() : rate.getDefault();
        } catch (ReflectiveOperationException broken) {
            throw new IllegalStateException("Sparking's UI mastery rate unreadable: "
                    + broken);
        }
    }

    /**
     * Our config's on/off switch - the private {@code ENABLED} value every
     * payout handler reads.
     *
     * @return the live enable switch
     */
    private static ForgeConfigSpec.BooleanValue cultivationEnabled() {
        try {
            Field field = CultivationConfig.class.getDeclaredField("ENABLED");
            field.setAccessible(true);
            return (ForgeConfigSpec.BooleanValue) field.get(null);
        } catch (ReflectiveOperationException broken) {
            throw new IllegalStateException("the cultivation enable switch is not"
                    + " readable: " + broken);
        }
    }

    /**
     * Our config's ley master switch - the private {@code LEY_ENABLED}
     * the site terms read, so the two-sit ratio test can hold the pool
     * still while it compares.
     *
     * @return the live ley switch
     */
    private static ForgeConfigSpec.BooleanValue cultivationLeyEnabled() {
        try {
            Field field = CultivationConfig.class.getDeclaredField("LEY_ENABLED");
            field.setAccessible(true);
            return (ForgeConfigSpec.BooleanValue) field.get(null);
        } catch (ReflectiveOperationException broken) {
            throw new IllegalStateException("the ley switch is not readable: "
                    + broken);
        }
    }

    /**
     * Runs {@code /dmzsparking meditate} for the player, registering the
     * subtree first when this headless graph has no dmzsparking command
     * root yet.
     *
     * @param dispatcher the server's command dispatcher
     * @param player the sitting player
     */
    private static void dispatchMeditate(CommandDispatcher<CommandSourceStack> dispatcher,
                                         ServerPlayer player) {
        try {
            dispatcher.execute("dmzsparking meditate", player.createCommandSourceStack());
        } catch (CommandSyntaxException first) {
            dispatcher.register(Commands.literal("dmzsparking").then(Meditation.node()));
            try {
                dispatcher.execute("dmzsparking meditate",
                        player.createCommandSourceStack());
            } catch (CommandSyntaxException second) {
                throw new IllegalStateException("dmzsparking meditate failed to parse: "
                        + second.getMessage());
            }
        }
    }

    /**
     * The gate list's meditation channel, end to end: a full Sparking
     * sit on the ki Purity aspect focus grows the divisor through the
     * payout redirect, and the modifier carries exactly the ledgered
     * total.
     */
    @GameTest(template = "empty")
    public static void meditation_focus_pays_purity(GameTestHelper helper) {
        helper.setBlock(new BlockPos(0, 0, 0), Blocks.STONE);
        ServerPlayer player = new FakePlayer(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "purity-sit-test"));
        BlockPos feet = helper.absolutePos(new BlockPos(0, 1, 0));
        player.setPos(feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D);
        player.move(MoverType.SELF, new Vec3(0.0D, -0.5D, 0.0D));
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
        data.setFocus("aspect:" + AspectCatalog.KI_PURITY);

        CommandDispatcher<CommandSourceStack> dispatcher =
                helper.getLevel().getServer().getCommands().getDispatcher();
        double paid = sitOnce(helper, dispatcher, player);
        if (!(paid > 0.0D)) {
            throw new IllegalStateException("the sit must pay a yield");
        }
        double ki = CultivationAttributes.purityValue(player,
                AspectCatalog.KI_PURITY);
        if (!(ki > 1.0D)) {
            throw new IllegalStateException(
                    "the aspect sit must grow ki Purity, divisor is " + ki);
        }
        expectNear(AttributeWrites.gainAmount(
                        player.getAttribute(purityAttribute(
                                AspectCatalog.KI_PURITY)),
                        AspectCatalog.SOURCE),
                data.focusGain(AspectCatalog.KI_PURITY),
                "the sit's modifier must carry the ledgered total");
        helper.succeed();
    }

    /**
     * Canon A75's gate, unit level: Sparking's stock
     * {@code MeditationRules.pays} refuses a training zone outright
     * (the block that zeroed meditation in the time chamber), our
     * gate drops that flag while the knob is on - budgets still
     * decide - and restores it byte-for-byte when the knob is off.
     */
    @GameTest(template = "empty")
    public static void training_zone_gate_logic(GameTestHelper helper) {
        MeditationRules.Budget budget = new MeditationRules.Budget();
        // The cited block: the stock gate answers false for a zone.
        if (MeditationRules.pays(budget, 3600, 1200, true)) {
            throw new IllegalStateException(
                    "Sparking's stock gate must block a training zone"
                            + " (the A75 block)");
        }
        // Default: the block is removed, the budget alone decides.
        if (!CultivationConfig.meditationAllowTrainingZones()) {
            throw new IllegalStateException(
                    "meditation.allowTrainingZones must default to on");
        }
        boolean open = TrainingZones.pays(budget, 3600, 1200, true);
        boolean normal = MeditationRules.pays(budget, 3600, 1200, false);
        if (open != normal || !open) {
            throw new IllegalStateException(
                    "with the knob on a zone must pay like a normal spot");
        }
        // The budgets still hold inside the zone.
        MeditationRules.Budget exhausted = new MeditationRules.Budget();
        java.lang.reflect.Field session;
        try {
            session = MeditationRules.Budget.class.getDeclaredField("session");
            session.setAccessible(true);
            session.setInt(exhausted, 1200);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                    "Sparking's Budget.session must stay reachable", e);
        }
        if (TrainingZones.pays(exhausted, 3600, 1200, true)) {
            throw new IllegalStateException(
                    "an exhausted session budget must not pay even with"
                            + " the block removed");
        }

        // Knob off: the stock block returns, normal spots unchanged.
        ForgeConfigSpec.BooleanValue allow = booleanKnob(
                "MEDITATION_ALLOW_TRAINING_ZONES");
        try {
            GameTestUtil.setKnobSticky(allow, false);
            if (CultivationConfig.meditationAllowTrainingZones()) {
                throw new IllegalStateException(
                        "the knob must turn the removal off");
            }
            if (TrainingZones.pays(budget, 3600, 1200, true)) {
                throw new IllegalStateException(
                        "with the knob off the stock training-zone block"
                                + " must hold");
            }
            if (!TrainingZones.pays(budget, 3600, 1200, false)) {
                throw new IllegalStateException(
                        "with the knob off a normal spot must still pay");
            }
        } finally {
            GameTestUtil.setKnobSticky(allow, true);
        }
        helper.succeed();
    }

    /**
     * Canon A75/A75.1, end to end: a real Sparking sit inside a
     * forced training zone (the world's ambient gravity above 1 -
     * the same flag the chamber flips) pays NOTHING with the knob
     * off (Sparking's stock "training" block) and pays a full yield
     * with the knob on - the chamber's dimension bonus rides a
     * separate mechanism that this gate never touches.
     */
    @GameTest(template = "empty")
    public static void training_zone_sit_pays_end_to_end(
            GameTestHelper helper) {
        helper.setBlock(new BlockPos(0, 0, 0), Blocks.STONE);
        ServerPlayer player = new FakePlayer(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "training-zone-test"));
        BlockPos feet = helper.absolutePos(new BlockPos(0, 1, 0));
        player.setPos(feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D);
        player.move(MoverType.SELF, new Vec3(0.0D, -0.5D, 0.0D));
        CommandDispatcher<CommandSourceStack> dispatcher =
                helper.getLevel().getServer().getCommands().getDispatcher();

        GeneralServerConfig.GravityConfig gravity =
                ConfigManager.getServerConfig().getGravity();
        java.util.Map<String, Double> worlds = gravity.getGravityPerWorld();
        if (worlds == null) {
            throw new IllegalStateException(
                    "DMZ's gravityPerWorld map must ship populated");
        }
        String dimId = helper.getLevel().dimension().location().toString();
        Double wasGravity = worlds.get(dimId);
        ForgeConfigSpec.BooleanValue allow = booleanKnob(
                "MEDITATION_ALLOW_TRAINING_ZONES");
        try {
            worlds.put(dimId, 8.0D);

            // Knob off: the stock block zeroes the zone's sit.
            GameTestUtil.setKnobSticky(allow, false);
            double blocked = sitQuiet(helper, dispatcher, player);
            if (blocked > 0.0D) {
                throw new IllegalStateException(
                        "with the block restored a training-zone sit must"
                                + " pay nothing, paid " + blocked);
            }

            // Knob on: the same zone pays a full yield (A75).
            GameTestUtil.setKnobSticky(allow, true);
            double paid = sitOnce(helper, dispatcher, player);
            if (!(paid > 0.0D)) {
                throw new IllegalStateException(
                        "with the block removed the zone's sit must pay");
            }
        } finally {
            GameTestUtil.setKnobSticky(allow, true);
            if (wasGravity == null) {
                worlds.remove(dimId);
            } else {
                worlds.put(dimId, wasGravity);
            }
        }
        helper.succeed();
    }

    /**
     * Runs one full sit without asserting its payout (the A75 block's
     * zero-pay phase) and returns what the cycle recorded.
     *
     * @param helper the running test
     * @param dispatcher the server's command dispatcher
     * @param player the sitting player
     * @return the yield that sit recorded (0 when blocked)
     */
    private static double sitQuiet(GameTestHelper helper,
                                   CommandDispatcher<CommandSourceStack> dispatcher,
                                   ServerPlayer player) {
        long now = helper.getLevel().getGameTime();
        CompoundTag root = player.getPersistentData()
                .getCompound(MeditationRules.ROOT);
        root.putInt("heute", 0);
        root.putInt("sitzung", 0);
        root.putLong("zuletzt", now);
        root.putLong("tag", Math.floorDiv(now, 24000L));
        player.getPersistentData().put(MeditationRules.ROOT, root);

        dispatchMeditate(dispatcher, player);
        if (!Meditation.meditating(player.getUUID())) {
            throw new IllegalStateException("the sit did not start (Sparking refused)");
        }
        TickEvent.PlayerTickEvent endPhase = new TickEvent.PlayerTickEvent(
                TickEvent.Phase.END, player);
        for (int i = 0; i < 105; i++) {
            Meditation.tick(endPhase);
        }
        double paid = SitGain.of(player.getUUID());
        dispatchMeditate(dispatcher, player);
        return paid;
    }

    /**
     * Canon A102.1: the info popup's clock lines obey the
     * {@code noTimeLimits} knob. Sparking's {@code showLine} joins
     * {@code line.today} ("Today %s left"), {@code line.session}
     * ("Session %s left") and the {@code line.unpaid.day/session}
     * notices into the board with {@code " . "} (javap: adds at
     * offsets 290/321/349) - the surface A74.3's sweep missed,
     * because its status-line redirect hangs on {@code Meditation
     * .status}, not on {@code showLine}. The rule lives in
     * {@link MeditationTimeText}; the three showLine redirects that
     * apply it are jar-verified ordinals 4/5/6.
     *
     * @param helper the test harness
     */
    @GameTest(template = "empty")
    public static void meditation_popup_time_lines_obey_no_time_limits(
            GameTestHelper helper) {
        String prefix = "message.dmzsparking.meditation.";
        String[] clocks = {prefix + "line.today", prefix + "line.session",
                prefix + "line.unpaid.day", prefix + "line.unpaid.session"};
        String[] content = {prefix + "line.head", prefix + "line.tp",
                prefix + "line.mastery", prefix + "line.place",
                prefix + "line.group", prefix + "line.unpaid.training"};
        ForgeConfigSpec.BooleanValue knob = noTimeLimits();
        boolean was = knob.get();
        try {
            // Stock: every line stands, clocks included.
            knob.set(false);
            for (String key : clocks) {
                if (MeditationTimeText.suppressed(key)) {
                    throw new IllegalStateException("with the knob off the"
                            + " popup must keep " + key);
                }
            }
            // Unlimited: the clocks go, the content stays.
            knob.set(true);
            for (String key : clocks) {
                if (!MeditationTimeText.suppressed(key)) {
                    throw new IllegalStateException("with the knob on the"
                            + " popup must drop " + key);
                }
            }
            for (String key : content) {
                if (MeditationTimeText.suppressed(key)) {
                    throw new IllegalStateException("the knob drops clocks,"
                            + " never content - " + key + " must stay");
                }
            }
        } finally {
            knob.set(was);
        }
        helper.succeed();
    }

    /**
     * Canon A102.5: the ki outline's two poles are the FOCUS path's
     * realm colour and grade swatch - the tables the stamped items
     * wear, so the path resolution, the two 1-based conversions and
     * the breath are graded here against {@link RealmTints} itself
     * (A103's grade re-pick therefore reaches the outline for free).
     * The mixin's wiring into the shader uniforms is client-provable
     * only.
     *
     * @param helper the test harness
     */
    @GameTest(template = "empty")
    public static void meditation_outline_poles_follow_focus_path(
            GameTestHelper helper) {
        helper.assertTrue(
                MeditationAuraStyle.focusPath("realm:physical")
                        == Track.PHYSICAL,
                "a realm focus pays its own path");
        helper.assertTrue(
                MeditationAuraStyle.focusPath("aspect:ki_purity")
                        == Track.ENERGY,
                "an energy aspect focus resolves to the ki path");
        helper.assertTrue(
                MeditationAuraStyle.focusPath("aspect:str")
                        == Track.PHYSICAL,
                "a physical aspect focus resolves to the body path");
        helper.assertTrue(
                MeditationAuraStyle.focusPath("form") == Track.SPIRITUAL,
                "the form focus lives on the spirit path");
        helper.assertTrue(
                MeditationAuraStyle.focusPath("") == Track.ENERGY,
                "the default sit reads as the ki path (the ki outline)");
        helper.assertTrue(
                MeditationAuraStyle.focusPath("group:removed")
                        == Track.ENERGY,
                "a stale group id falls back to the ki path, never null");

        // Both poles are the item tables at their 1-based stamps - the
        // figure CultivationData carries is zero-based on both counts.
        for (Track path : Track.values()) {
            for (int tier : new int[]{0, 3, 11}) {
                int pole = MeditationAuraStyle.realmPole(path, tier);
                if (pole != RealmTints.getRealmColor(path, tier + 1)) {
                    throw new IllegalStateException("the realm pole must"
                            + " be RealmTints' table for " + path + " tier"
                            + tier + ", got " + Integer.toHexString(pole));
                }
            }
            for (int grade : new int[]{0, 4, 8}) {
                int pole = MeditationAuraStyle.gradePole(path, grade);
                if (pole != RealmTints.getGradeColor(path, grade + 1)) {
                    throw new IllegalStateException("the grade pole must"
                            + " be RealmTints' swatch for " + path + " grade"
                            + grade + ", got " + Integer.toHexString(pole));
                }
            }
        }
        // The focus path picks the family: body and ki wear different
        // tables at the same tier (A34's split).
        if (MeditationAuraStyle.realmPole(Track.PHYSICAL, 0)
                == MeditationAuraStyle.realmPole(Track.ENERGY, 0)) {
            throw new IllegalStateException("the physical and ki paths must"
                    + " not share a realm pole");
        }

        // The breath can only ever read the two poles or a blend of
        // them - never a third colour (A32's stage pair is gone).
        int realm = MeditationAuraStyle.realmPole(Track.ENERGY, 2);
        int grade = MeditationAuraStyle.gradePole(Track.ENERGY, 5);
        helper.assertTrue(MeditationAuraStyle.oscillate(realm, grade, 0.0F)
                        == realm,
                "breath 0 must read the realm pole");
        helper.assertTrue(MeditationAuraStyle.oscillate(realm, grade, 1.0F)
                        == grade,
                "breath 1 must read the grade pole");
        helper.assertTrue(MeditationAuraStyle.oscillate(realm, grade, -4.0F)
                        == realm,
                "the breath clamps below zero");
        helper.assertTrue(MeditationAuraStyle.oscillate(realm, grade, 9.0F)
                        == grade,
                "the breath clamps above one");
        int mid = MeditationAuraStyle.oscillate(realm, grade, 0.5F);
        for (int shift = 0; shift < 3; shift++) {
            int mask = 0xFF << (shift * 8);
            int low = Math.min(realm & mask, grade & mask);
            int high = Math.max(realm & mask, grade & mask);
            int channel = mid & mask;
            if (channel < low || channel > high) {
                throw new IllegalStateException("a mid breath must stay"
                        + " between the two poles on every channel");
            }
        }
        helper.succeed();
    }

    /**
     * Reflects one of the suite's boolean config knobs.
     *
     * @param name the field name on {@link CultivationConfig}
     * @return the knob
     */
    private static ForgeConfigSpec.BooleanValue booleanKnob(String name) {
        try {
            java.lang.reflect.Field field =
                    CultivationConfig.class.getDeclaredField(name);
            field.setAccessible(true);
            return (ForgeConfigSpec.BooleanValue) field.get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                    "the " + name + " knob must stay reachable", e);
        }
    }
}
//?}
