//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import com.google.gson.JsonObject;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.teaching.TeachingCosts;
import org.bitwisemadness.dragonminezcultivation.creation.CreationCosts;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.bitwisemadness.dragonminezcultivation.network.PricesSyncS2C;
import org.bitwisemadness.dragonminezcultivation.network.CultivationSyncS2C;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.util.DisplayPrecision;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraftforge.fml.config.ConfigTracker;
import net.minecraftforge.fml.config.ModConfig;
import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.toml.TomlFormat;

/**
 * Network sync: prices, display precision and cultivation payloads
 * round-trip through Forge buffers.
 *
 * <p>Keep the {@code expectedTests} count in
 * {@code build.forge.gradle} in sync with the total number of
 * {@code @GameTest} methods in this package, or the harness fails.
 * </p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SyncGameTests {

    private SyncGameTests() {
    }

    /**
     * WP4-D2 price sync: the wire round-trips exactly - teaching rows,
     * the teaching default, creation rows and the creation default all
     * survive encode/decode byte-for-byte (the client cache builds its
     * lookup semantics from this packet).
     */
    @GameTest(template = "empty")
    public static void prices_sync(GameTestHelper helper) {
        JsonObject teachFile = new JsonObject();
        JsonObject teachDefault = new JsonObject();
        teachDefault.addProperty("item", "minecraft:nether_star");
        teachDefault.addProperty("count", 3);
        teachFile.add("default", teachDefault);
        JsonObject teachEntries = new JsonObject();
        JsonObject heal = new JsonObject();
        heal.addProperty("item", "minecraft:golden_apple");
        heal.addProperty("count", 2);
        teachEntries.add("heal", heal);
        teachFile.add("entries", teachEntries);
        try {
            TeachingCosts.INSTANCE.apply(Map.of(
                    new ResourceLocation(DragonMineZCultivation.MOD_ID, "costs"),
                    teachFile));

            JsonObject createFile = new JsonObject();
            JsonObject createDefault = new JsonObject();
            createDefault.addProperty("track", "energy");
            createDefault.addProperty("progress", 4.5D);
            createDefault.addProperty("resource", "ki");
            createDefault.addProperty("amount", 150.0D);
            createFile.add("default", createDefault);
            createFile.add("entries", new JsonObject());
            CreationCosts.INSTANCE.apply(Map.of(
                    new ResourceLocation(DragonMineZCultivation.MOD_ID, "costs"),
                    createFile));

            PricesSyncS2C original = PricesSyncS2C.fromManagers();
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            PricesSyncS2C.encode(original, buffer);
            PricesSyncS2C decoded = PricesSyncS2C.decode(buffer);

            if (decoded.teachingEntries().size() != 1) {
                throw new IllegalStateException("expected one teaching entry, got "
                        + decoded.teachingEntries().size());
            }
            PricesSyncS2C.TeachingRow entry = decoded.teachingEntries().get(0);
            if (!"heal".equals(entry.key())
                    || !"minecraft:golden_apple".equals(entry.item())
                    || entry.count() != 2) {
                throw new IllegalStateException("teaching entry must round-trip, got " + entry);
            }
            if (!"minecraft:nether_star".equals(decoded.teachingDefault().item())
                    || decoded.teachingDefault().count() != 3) {
                throw new IllegalStateException("teaching default must round-trip, got "
                        + decoded.teachingDefault());
            }
            PricesSyncS2C.CreationRow creation = decoded.creationDefault();
            if (!"energy".equals(creation.track())
                    || Math.abs(creation.progress() - 4.5D) > 1.0E-9D
                    || !"ki".equals(creation.resource())
                    || Math.abs(creation.amount() - 150.0D) > 1.0E-9D) {
                throw new IllegalStateException("creation default must round-trip, got "
                        + creation);
            }
            if (!decoded.creationEntries().isEmpty()) {
                throw new IllegalStateException("no creation entries were loaded");
            }
        } finally {
            TeachingCosts.INSTANCE.clear();
            CreationCosts.INSTANCE.clear();
        }
        helper.succeed();
    }

    /**
     * Display precision (issue #4 box 4) rides Forge's server-config sync,
     * not our packet: the login handshake ships the server's config file
     * bytes and applies them with {@code ModConfig#acceptSyncedConfig}. This
     * pushes edited bytes through that same entry point, checks the config
     * value and the display holder both move, then restores the file bytes
     * and checks both come back to the default.
     */
    @GameTest(template = "empty")
    public static void display_precision_sync_round_trip(GameTestHelper helper) {
        ModConfig config = ConfigTracker.INSTANCE.fileMap()
                .get(CultivationConfig.FILE_NAME);
        if (config == null) {
            throw new IllegalStateException("our server config is not registered");
        }
        try {
            if (!Files.exists(config.getFullPath())) {
                config.save();
            }
        } catch (RuntimeException error) {
            throw new IllegalStateException("our server config file could not be written", error);
        }
        byte[] original;
        Path serverConfigDir;
        try {
            original = Files.readAllBytes(config.getFullPath());
            // getFullPath reads the live file config, so capture the folder
            // before the sync bytes below replace it with an in-memory one.
            serverConfigDir = config.getFullPath().getParent();
        } catch (IOException error) {
            throw new IllegalStateException("our server config file is missing", error);
        }
        try {
            Config raw = TomlFormat.instance().createParser()
                    .parse(new ByteArrayInputStream(original));
            if (!(raw instanceof CommentedConfig parsed)) {
                throw new IllegalStateException("our server config did not parse as TOML");
            }
            parsed.set(List.of("display", "precisionDecimals"), 2);
            ByteArrayOutputStream edited = new ByteArrayOutputStream();
            TomlFormat.instance().createWriter().write(parsed, edited);
            config.acceptSyncedConfig(edited.toByteArray());
            if (CultivationConfig.displayPrecisionDecimals() != 2) {
                throw new IllegalStateException("the synced bytes must read 2, got "
                        + CultivationConfig.displayPrecisionDecimals());
            }
            if (DisplayPrecision.decimals() != 2) {
                throw new IllegalStateException("the display holder must follow the sync, got "
                        + DisplayPrecision.decimals());
            }
        } finally {
            // Reopen the file so the tracker's shutdown save finds its file
            // config again instead of the in-memory copy the sync left.
            config.acceptSyncedConfig(original);
            ConfigTracker.INSTANCE.loadConfigs(ModConfig.Type.SERVER, serverConfigDir);
        }
        if (CultivationConfig.displayPrecisionDecimals() != DisplayPrecision.DEFAULT
                || DisplayPrecision.decimals() != DisplayPrecision.DEFAULT) {
            throw new IllegalStateException("the original bytes must restore the default");
        }
        helper.succeed();
    }
    /**
     * Cultivation state sync (foundation for D2's lock and D3b's
     * ladders): mutators mark the state dirty, the packet round-trips
     * tiers/progress/divinity byte-for-byte, and applySync overwrites
     * a client copy and clears the flag - never re-marking.
     */
    @GameTest(template = "empty")
    public static void cultivation_sync(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData cultivation = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        if (cultivation.isDirty()) {
            throw new IllegalStateException("a fresh state owes no sync");
        }
        cultivation.addProgress(Track.ENERGY, 5.0D);
        cultivation.setFocus("aspect:ki");
        cultivation.setResearch("pills", 2);
        cultivation.setMeditationStage(3);
        cultivation.addFocusGain("hp", 12.5D);
        if (!cultivation.isDirty()) {
            throw new IllegalStateException("a mutator must mark the state dirty");
        }
        CultivationSyncS2C packet = CultivationSyncS2C.from(cultivation);
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        CultivationSyncS2C.encode(packet, buffer);
        CultivationSyncS2C decoded = CultivationSyncS2C.decode(buffer);
        if (decoded.tiers().length != Track.values().length
                || decoded.progress().length != Track.values().length) {
            throw new IllegalStateException("track counts must round-trip");
        }
        double expectedProgress = GameTestUtil.accrual(player, 5.0D);
        if (Math.abs(decoded.progress()[Track.ENERGY.ordinal()] - expectedProgress)
                > 1.0E-9D) {
            throw new IllegalStateException("progress must round-trip ("
                    + expectedProgress + "), got "
                    + decoded.progress()[Track.ENERGY.ordinal()]);
        }
        if (!"aspect:ki".equals(decoded.focus())
                || decoded.research().getOrDefault("pills", 0) != 2
                || decoded.meditationStage() != 3
                || Math.abs(decoded.focusGains().getOrDefault("hp", 0.0D)
                        - 12.5D) > 1.0E-9D) {
            throw new IllegalStateException("focus, research, stage and gains"
                    + " must round-trip, got " + decoded.focus() + " / "
                    + decoded.research() + " / " + decoded.meditationStage()
                    + " / " + decoded.focusGains());
        }
        CultivationData clientCopy = new CultivationData();
        clientCopy.applySync(decoded.tiers(), decoded.progress(), decoded.divinity(),
                decoded.focus(), decoded.research(), decoded.meditationStage(),
                decoded.focusGains());
        if (Math.abs(clientCopy.layerProgress(Track.ENERGY) - expectedProgress)
                > 1.0E-9D
                || clientCopy.isDirty()) {
            throw new IllegalStateException("applySync must overwrite and clear the"
                    + " flag (got progress=" + clientCopy.layerProgress(Track.ENERGY)
                    + " dirty=" + clientCopy.isDirty() + ")");
        }
        if (!"aspect:ki".equals(clientCopy.focus())
                || clientCopy.researchTier("pills") != 2
                || clientCopy.meditationStage() != 3
                || Math.abs(clientCopy.focusGain("hp") - 12.5D) > 1.0E-9D) {
            throw new IllegalStateException("applySync must carry focus, research,"
                    + " stage and gains (got focus=" + clientCopy.focus() + " pills="
                    + clientCopy.researchTier("pills") + " stage="
                    + clientCopy.meditationStage() + " hp="
                    + clientCopy.focusGain("hp") + ")");
        }
        // The gains also survive the death-clone copy and the NBT round trip.
        CultivationData cloned = new CultivationData();
        cloned.copyFrom(clientCopy);
        CultivationData restored = new CultivationData();
        restored.load(cloned.save());
        if (Math.abs(restored.focusGain("hp") - 12.5D) > 1.0E-9D) {
            throw new IllegalStateException("focus gains must survive copy and"
                    + " NBT (got " + restored.focusGain("hp") + ")");
        }
        // A breakthrough marks again (respawn clone path included).
        clientCopy.clearDirty();
        GameTestUtil.fillTrack(clientCopy, Track.ENERGY);
        if (!clientCopy.tryBreakthrough(null, Track.ENERGY) || !clientCopy.isDirty()) {
            throw new IllegalStateException("a breakthrough must owe a sync");
        }
        // The pill boost rides the same packet and the same NBT.
        cultivation.applyPillBoost(Track.SPIRITUAL, 1.75D, 7777L);
        CultivationSyncS2C pillPacket = CultivationSyncS2C.from(cultivation);
        FriendlyByteBuf pillBuffer = new FriendlyByteBuf(Unpooled.buffer());
        CultivationSyncS2C.encode(pillPacket, pillBuffer);
        CultivationSyncS2C pillDecoded = CultivationSyncS2C.decode(pillBuffer);
        CultivationData pillClient = new CultivationData();
        pillClient.applySync(pillDecoded.tiers(), pillDecoded.progress(),
                pillDecoded.divinity(), pillDecoded.focus(),
                pillDecoded.research(), pillDecoded.meditationStage(),
                pillDecoded.focusGains());
        pillClient.applyPillSync(pillDecoded.pillPath(),
                pillDecoded.pillMultiplier(), pillDecoded.pillExpiry());
        CultivationData.PillBoost pillBoost = pillClient.pillBoost(7776L);
        if (pillBoost == null || pillBoost.path() != Track.SPIRITUAL
                || Math.abs(pillBoost.multiplier() - 1.75D) > 1.0E-9D
                || pillBoost.expiresAt() != 7777L) {
            throw new IllegalStateException("the pill boost must round-trip the"
                    + " packet, got " + pillBoost);
        }
        if (pillClient.pillBoost(7777L) != null) {
            throw new IllegalStateException("the synced expiry must still expire");
        }
        helper.succeed();
    }
}
//?}
