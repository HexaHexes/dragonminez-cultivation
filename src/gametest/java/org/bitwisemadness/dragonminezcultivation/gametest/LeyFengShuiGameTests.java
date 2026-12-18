//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.Map;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import org.bitwisemadness.dragonminezcultivation.meditation.MeditationYield;
import org.bitwisemadness.dragonminezcultivation.fengshui.FengShuiCodec;
import org.bitwisemadness.dragonminezcultivation.fengshui.FengShuiElements;
import org.bitwisemadness.dragonminezcultivation.fengshui.FengShuiManager;
import org.bitwisemadness.dragonminezcultivation.fengshui.FengShuiSite;
import org.bitwisemadness.dragonminezcultivation.fengshui.FengShuiTerms;
import com.mojang.serialization.JsonOps;
import java.util.HashMap;
import net.minecraftforge.fml.ModList;
import org.bitwisemadness.dragonminezcultivation.ley.LeyInterop;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritSpawnMath;
import net.minecraft.world.phys.AABB;
import java.util.ArrayList;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraft.nbt.CompoundTag;
import org.bitwisemadness.dragonminezcultivation.spirit.HerbAccrualMath;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.bitwisemadness.dragonminezcultivation.registry.Items;
import java.util.List;
import net.minecraft.util.RandomSource;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadderManager;
import net.minecraft.server.level.ServerLevel;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritOreDrops;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritRoll;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSources;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritStamps;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * Ley lines and feng-shui sites: neutral reads, mock-site spawn
 * scaling, config knobs and shipped site-table scoring.
 *
 * <p>Keep the {@code expectedTests} count in
 * {@code build.forge.gradle} in sync with the total number of
 * {@code @GameTest} methods in this package, or the harness fails.
 * </p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LeyFengShuiGameTests {

    private LeyFengShuiGameTests() {
    }

    /**
     * The site factor (cultivation#1 M2): the shipped feng-shui rows
     * load through decision 9's discipline (a broken elements file
     * keeps its last good row, removed files drop their rows), and
     * the reader scores a bare open spot lowest, an arranged
     * five-element ring above it, and a back-to-wall + water-front
     * grotto highest (relative ordering only - skylight may lag the
     * placements).
     */
    @GameTest(template = "empty")
    public static void fengshui_site_scores(GameTestHelper helper) {
        helper.setDayTime(1000);
        helper.setBlock(new BlockPos(0, 0, 0), Blocks.STONE);
        ServerPlayer player = new FakePlayer(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "fengshui-test"));
        BlockPos feet = helper.absolutePos(new BlockPos(0, 1, 0));
        player.setPos(feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D);
        // Facing east (+X): the wall goes behind (-X), water in front.
        player.setYRot(270.0F);

        Optional<FengShuiElements> shippedElements =
                FengShuiManager.INSTANCE.elements();
        Optional<FengShuiTerms> shippedTerms =
                FengShuiManager.INSTANCE.terms();
        try {
            if (shippedElements.isEmpty() || shippedTerms.isEmpty()) {
                throw new IllegalStateException("the shipped fengshui"
                        + " rows must load from src/generated/resources");
            }

            // A bare, open, daylit spot scores the lowest...
            double bare = FengShuiSite.scan(player);

            // ...an arranged five-element ring (back/side arc only, so
            // the form terms stay identical) ranks above it...
            helper.setBlock(new BlockPos(0, 1, -1), Blocks.OAK_LOG);
            helper.setBlock(new BlockPos(0, 1, 1), Blocks.MAGMA_BLOCK);
            helper.setBlock(new BlockPos(-1, 1, -1), Blocks.DIRT);
            helper.setBlock(new BlockPos(-1, 1, 1), Blocks.IRON_BLOCK);
            helper.setBlock(new BlockPos(-1, 1, 0), Blocks.ICE);
            double ring = FengShuiSite.scan(player);
            helper.setBlock(new BlockPos(0, 1, -1), Blocks.AIR);
            helper.setBlock(new BlockPos(0, 1, 1), Blocks.AIR);
            helper.setBlock(new BlockPos(-1, 1, -1), Blocks.AIR);
            helper.setBlock(new BlockPos(-1, 1, 1), Blocks.AIR);
            helper.setBlock(new BlockPos(-1, 1, 0), Blocks.AIR);

            // ...and a real grotto - two deep, two high stone backing
            // plus water in front - tops the ring.
            helper.setBlock(new BlockPos(-1, 1, 0), Blocks.STONE);
            helper.setBlock(new BlockPos(-2, 1, 0), Blocks.STONE);
            helper.setBlock(new BlockPos(-1, 2, 0), Blocks.STONE);
            helper.setBlock(new BlockPos(-2, 2, 0), Blocks.STONE);
            helper.setBlock(new BlockPos(1, 1, 0), Blocks.WATER);
            double grotto = FengShuiSite.scan(player);
            if (!(grotto > ring && ring > bare)) {
                throw new IllegalStateException("expected grotto > ring"
                        + " > bare, got " + grotto + " / " + ring + " / "
                        + bare);
            }

            // The reload discipline on a synthetic elements row.
            ResourceLocation elementsId = new ResourceLocation(
                    DragonMineZCultivation.MOD_ID, "elements");
            JsonObject file = new JsonObject();
            file.addProperty("minCount", 3);
            file.addProperty("monocultureFactor", 0.5D);
            JsonObject one = new JsonObject();
            one.addProperty("weight", 0.1D);
            one.addProperty("cap", 0.5D);
            JsonArray blocks = new JsonArray();
            blocks.add("minecraft:bedrock");
            one.add("blocks", blocks);
            JsonObject table = new JsonObject();
            table.add("testel", one);
            file.add("elements", table);
            FengShuiManager.INSTANCE.apply(Map.of(elementsId, file));
            if (!FengShuiManager.INSTANCE.elements().orElseThrow()
                    .elements().containsKey("testel")) {
                throw new IllegalStateException("a valid row must load");
            }

            // A file that parses but fails keeps its last good row.
            FengShuiManager.INSTANCE.apply(
                    Map.of(elementsId, new JsonPrimitive("broken")));
            if (!FengShuiManager.INSTANCE.elements().orElseThrow()
                    .elements().containsKey("testel")) {
                throw new IllegalStateException("a broken file must keep"
                        + " the last good row");
            }

            // Removed files drop their rows (decision 9).
            FengShuiManager.INSTANCE.apply(Map.of());
            if (FengShuiManager.INSTANCE.elements().isPresent()
                    || FengShuiManager.INSTANCE.terms().isPresent()) {
                throw new IllegalStateException("removed files must drop"
                        + " both rows");
            }
        } finally {
            restoreShippedFengShui(shippedElements, shippedTerms);
        }
        helper.succeed();
    }

    /**
     * The ley economy (the ley spec's gametest): Sky's Ley Lines is staged
     * for this run (modRuntimeOnly) and an off-line position - the empty
     * template sits on neither a line nor a nexus - must read exactly
     * neutral: field 0, rate 1, draw 0, recovery factor 1, and the
     * composed yield identical to the feng-shui chain alone. If this
     * world's seed happens to drop the template onto a ley line the terms
     * must still fold as the model says (bounded, never below neutral);
     * the mod-ABSENT path has no load state to fake here, so it is
     * covered by LeyInterop's own guard (neutral without touching the
     * API) plus LeyMathTest.
     */
    @GameTest(template = "empty")
    public static void ley_site_reads_neutral(GameTestHelper helper) {
        if (!ModList.get().isLoaded("skysleylines")) {
            throw new IllegalStateException("Sky's Ley Lines must be"
                    + " staged (modRuntimeOnly) for the ley gametest");
        }
        ServerPlayer player = new FakePlayer(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "ley-test"));
        BlockPos feet = helper.absolutePos(new BlockPos(0, 1, 0));
        player.setPos(feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D);

        double field = LeyInterop.fieldAt(player);
        double rate = LeyInterop.rate(player);
        double draw = LeyInterop.draw(player);
        // A direct draw never settles itself: give back what it reserved
        // so this check leaves the ledger exactly as it found it.
        LeyInterop.settleDraw(false);
        double recovery = LeyInterop.recoveryFactor(
                player, LeyInterop.Regen.HEALTH);
        if (field == 0.0D) {
            if (rate != 1.0D || draw != 0.0D || recovery != 1.0D) {
                throw new IllegalStateException("an off-line sit must read"
                        + " exactly neutral, got rate=" + rate + " draw="
                        + draw + " recovery=" + recovery);
            }
        } else if (rate < 1.0D || draw < 0.0D || recovery < 1.0D) {
            throw new IllegalStateException("ley terms must never dip"
                    + " below neutral (field=" + field + " rate=" + rate
                    + " draw=" + draw + " recovery=" + recovery + ")");
        }
        // The neutral site keeps the composed yield on the feng-shui
        // chain - the spec's "yield unchanged" contract.
        double yield = MeditationYield.compose(0.05D, 0, 2.0D, 0.0D, 1.0D,
                new MeditationYield.SiteFactors(1.0D, rate, draw));
        double expected = MeditationYield.compose(0.05D, 0, 2.0D, 0.0D,
                1.0D, MeditationYield.SiteFactors.NEUTRAL);
        if (field == 0.0D && Math.abs(yield - expected) > 1.0E-12D) {
            throw new IllegalStateException("an off-line sit must pay the"
                    + " feng-shui chain exactly (got " + yield + ", want "
                    + expected + ")");
        }
        helper.succeed();
    }

    /**
     * The A51 spawn curves graded with mock ley readings: quantity gates
     * the site to zero, purity enriches on top, and the base rates come
     * back out scaled by both - the exact functions the herb feature and
     * the spawn hook call.
     */
    @GameTest(template = "empty")
    public static void ley_spawn_scales_with_mock_site(GameTestHelper helper) {
        SpiritSpawnMath.Curves curves =
                new SpiritSpawnMath.Curves(1.0D, 0.5D);
        SpiritSpawnMath.Factors dead = SpiritSpawnMath.factors(
                true, 0.0D, 0.8D, false, curves);
        if (SpiritSpawnMath.attempts(4.0D, dead, 0.99D) != 0
                || SpiritSpawnMath.beastChance(1.0D, dead) != 0.0D) {
            throw new IllegalStateException("an off-line site must spawn"
                    + " nothing at any base rate");
        }
        SpiritSpawnMath.Factors full = SpiritSpawnMath.factors(
                true, 1.0D, 1.0D, false, curves);
        int attempts = SpiritSpawnMath.attempts(2.0D, full, 0.5D);
        double chance = SpiritSpawnMath.beastChance(0.02D, full);
        if (attempts != 3 || Math.abs(chance - 0.03D) > 1.0E-12D) {
            throw new IllegalStateException("the full site must run base x"
                    + " 1.5 (attempts " + attempts + ", chance " + chance
                    + ")");
        }
        SpiritSpawnMath.Factors half = SpiritSpawnMath.factors(
                true, 0.5D, 0.0D, false, curves);
        if (SpiritSpawnMath.attempts(4.0D, half, 0.9D) != 2
                || Math.abs(SpiritSpawnMath.beastChance(0.02D, half)
                        - 0.01D) > 1.0E-12D) {
            throw new IllegalStateException("half field must halve both"
                    + " rates at zero purity");
        }
        helper.succeed();
    }

    /**
     * The ley-off fallback through the real read: with ley.enabled down
     * {@code siteAt} answers empty without touching Sky's API, the
     * default knob resolves that to no spirit spawns, and the stock
     * knob restores the un-scaled base rates.
     */
    @GameTest(template = "empty")
    public static void ley_spawn_off_reads_neutral(GameTestHelper helper) {
        ForgeConfigSpec.BooleanValue enabled = GameTestUtil.spawnBooleanKnob("LEY_ENABLED");
        ForgeConfigSpec.BooleanValue fallback =
                GameTestUtil.spawnBooleanKnob("LEY_SPAWN_STOCK_FALLBACK");
        boolean wasEnabled = enabled.get();
        boolean wasFallback = fallback.get();
        try {
            GameTestUtil.setKnobSticky(enabled, false);
            if (CultivationConfig.leyEnabled()) {
                throw new IllegalStateException("the ley switch must take");
            }
            Optional<LeyInterop.SiteSample> site = LeyInterop.siteAt(
                    helper.getLevel(),
                    helper.absolutePos(new BlockPos(0, 1, 0)));
            if (site.isPresent()) {
                throw new IllegalStateException("ley.enabled=false must"
                        + " make the spawn read empty");
            }
            SpiritSpawnMath.Curves curves = new SpiritSpawnMath.Curves(
                    CultivationConfig.leySpawnQuantityExponent(),
                    CultivationConfig.leySpawnPurityScale());
            SpiritSpawnMath.Factors neutral = SpiritSpawnMath.factors(
                    false, 0.0D, 0.0D, CultivationConfig
                            .leySpawnStockFallback(), curves);
            if (SpiritSpawnMath.attempts(4.0D, neutral, 0.9D) != 0
                    || SpiritSpawnMath.beastChance(1.0D, neutral) != 0.0D) {
                throw new IllegalStateException("ley off with the default"
                        + " fallback must spawn nothing");
            }
            GameTestUtil.setKnobSticky(fallback, true);
            SpiritSpawnMath.Factors stock = SpiritSpawnMath.factors(
                    false, 0.0D, 0.0D, CultivationConfig
                            .leySpawnStockFallback(), curves);
            if (SpiritSpawnMath.attempts(3.0D, stock, 0.9D) != 3
                    || Math.abs(SpiritSpawnMath.beastChance(0.02D, stock)
                            - 0.02D) > 1.0E-12D) {
                throw new IllegalStateException("the stock fallback knob"
                        + " must restore the base rates exactly");
            }
        } finally {
            GameTestUtil.setKnobSticky(enabled, wasEnabled);
            GameTestUtil.setKnobSticky(fallback, wasFallback);
        }
        helper.succeed();
    }

    /**
     * The shipped knob defaults and one live drive: the getters answer
     * the documented defaults and a set value flows straight into the
     * rates (set through the spec, restored in finally).
     */
    @GameTest(template = "empty")
    public static void ley_spawn_knobs_drive_the_rates(GameTestHelper helper) {
        double baseAttempts = CultivationConfig.leySpawnHerbAttemptsPerChunk();
        double baseChance = CultivationConfig.leySpawnBeastChance();
        double exponent = CultivationConfig.leySpawnQuantityExponent();
        double purityScale = CultivationConfig.leySpawnPurityScale();
        if (Math.abs(baseAttempts - 1.0D) > 1.0E-12D
                || Math.abs(baseChance - 0.01D) > 1.0E-12D
                || Math.abs(exponent - 1.0D) > 1.0E-12D
                || Math.abs(purityScale - 0.5D) > 1.0E-12D
                || CultivationConfig.leySpawnStockFallback()) {
            throw new IllegalStateException("the ley.spawns defaults must"
                    + " ship as documented");
        }
        ForgeConfigSpec.DoubleValue chance =
                GameTestUtil.spawnDoubleKnob("LEY_SPAWN_BEAST_CHANCE");
        ForgeConfigSpec.DoubleValue attempts =
                GameTestUtil.spawnDoubleKnob("LEY_SPAWN_HERB_ATTEMPTS");
        double wasChance = chance.get();
        double wasAttempts = attempts.get();
        try {
            GameTestUtil.setKnobSticky(chance, 0.5D);
            GameTestUtil.setKnobSticky(attempts, 8.0D);
            if (Math.abs(CultivationConfig.leySpawnBeastChance()
                    - 0.5D) > 1.0E-12D
                    || Math.abs(CultivationConfig
                            .leySpawnHerbAttemptsPerChunk()
                            - 8.0D) > 1.0E-12D) {
                throw new IllegalStateException("the set knob values must"
                        + " drive the getters");
            }
            SpiritSpawnMath.Factors full = SpiritSpawnMath.factors(
                    true, 1.0D, 0.0D, false,
                    new SpiritSpawnMath.Curves(1.0D, 0.0D));
            double driven = SpiritSpawnMath.beastChance(
                    CultivationConfig.leySpawnBeastChance(), full);
            if (Math.abs(driven - 0.5D) > 1.0E-12D) {
                throw new IllegalStateException("the beast chance knob"
                        + " must reach the roll (got " + driven + ")");
            }
        } finally {
            GameTestUtil.setKnobSticky(chance, wasChance);
            GameTestUtil.setKnobSticky(attempts, wasAttempts);
        }
        helper.succeed();
    }

    /**
     * Re-applies the shipped feng-shui rows the synthetic pass
     * dropped, so later cycles score against the real datapack table
     * again.
     *
     * @param elements the captured shipped element row
     * @param terms the captured shipped form/light row
     */
    private static void restoreShippedFengShui(
            Optional<FengShuiElements> elements,
            Optional<FengShuiTerms> terms) {
        Map<ResourceLocation, JsonElement> rows = new HashMap<>();
        elements.ifPresent(row -> rows.put(new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "elements"),
                FengShuiCodec.ELEMENTS.encodeStart(JsonOps.INSTANCE, row)
                        .getOrThrow(false, message -> {
                            throw new IllegalStateException(message);
                        })));
        terms.ifPresent(row -> rows.put(new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "site"),
                FengShuiCodec.TERMS.encodeStart(JsonOps.INSTANCE, row)
                        .getOrThrow(false, message -> {
                            throw new IllegalStateException(message);
                        })));
        FengShuiManager.INSTANCE.apply(rows);
    }

    /**
     * A66 + A66.1: the mining drop - the shipped chance is 1%, the
     * block map covers the stone-variant ores only (FLAGged scope),
     * the realm/grade rule is EXACTLY the herb wild-start at every
     * ley reading, the chance and the ley both gate the drop (dead or
     * absent ley drops nothing), the config knob drives the seam, and
     * the live BreakEvent path never drops when the knob says 0.
     */
    @GameTest(template = "empty")
    public static void spirit_ore_drops_ley_derived(GameTestHelper helper) {
        // A66.1: the shipped default.
        if (Math.abs(CultivationConfig.spiritOreDropChance() - 0.01D) > 1.0E-12D) {
            throw new IllegalStateException("the spirit ore drop chance must"
                    + " ship at 0.01 (A66.1), got "
                    + CultivationConfig.spiritOreDropChance());
        }

        // A76 + A66: stone AND deepslate ores of a raw metal map to
        // that metal (they drop the same raw item); nether gold
        // (nuggets), gete debris, ancient debris and blocks never do.
        if (!"iron".equals(SpiritSources.bySourceBlock(
                        new ResourceLocation("minecraft", "iron_ore"))
                        .map(SpiritSources.Entry::id).orElse(""))
                || !"iron".equals(SpiritSources.bySourceBlock(
                        new ResourceLocation("minecraft", "deepslate_iron_ore"))
                        .map(SpiritSources.Entry::id).orElse(""))
                || !"copper".equals(SpiritSources.bySourceBlock(
                        new ResourceLocation("dragonminez",
                                "namek_deepslate_copper_ore"))
                        .map(SpiritSources.Entry::id).orElse(""))
                || SpiritSources.bySourceBlock(
                        new ResourceLocation("minecraft", "nether_gold_ore"))
                        .isPresent()
                || SpiritSources.bySourceBlock(
                        new ResourceLocation("minecraft", "ancient_debris"))
                        .isPresent()
                || SpiritSources.bySourceBlock(
                        new ResourceLocation("dragonminez", "gete_debris_ore"))
                        .isPresent()
                || SpiritSources.bySourceBlock(
                        new ResourceLocation("minecraft", "cobblestone"))
                        .isPresent()) {
            throw new IllegalStateException("the source map must claim the raw"
                    + " metal ores (stone + deepslate + namek twins) and nothing"
                    + " else, iron=" + SpiritSources.bySourceBlock(
                            new ResourceLocation("minecraft", "iron_ore"))
                    + " netherGold=" + SpiritSources.bySourceBlock(
                            new ResourceLocation("minecraft", "nether_gold_ore"))
                    + " gete=" + SpiritSources.bySourceBlock(
                            new ResourceLocation("dragonminez",
                                    "gete_debris_ore")));
        }

        // The SAME rule as spirit herbs: ladderFor must equal the herb
        // wild-start at every reading (canon A66 "same rule").
        HerbAccrualMath.Curves curves = new HerbAccrualMath.Curves(
                CultivationConfig.herbAccrualBaseRate(),
                CultivationConfig.herbAccrualQuantityExponent(),
                CultivationConfig.herbAccrualPurityScale());
        int realmCap = RealmLadderManager.INSTANCE.requireLadder(Track.ENERGY)
                .tiers().size();
        double[][] readings = {{1.0D, 1.0D}, {0.5D, 0.25D}, {0.1D, 0.9D},
                {0.0D, 1.0D}};
        for (double[] reading : readings) {
            HerbAccrualMath.Ladder herbStart = HerbAccrualMath.startLadder(
                    reading[0], reading[1], curves, realmCap,
                    SpiritRoll.MAX_GRADE);
            if (!herbStart.equals(SpiritOreDrops.ladderFor(
                    reading[0], reading[1]))) {
                throw new IllegalStateException("the ore drop must start exactly"
                        + " where a wild herb starts at (" + reading[0] + ", "
                        + reading[1] + "), got "
                        + SpiritOreDrops.ladderFor(reading[0], reading[1])
                        + " vs " + herbStart);
            }
        }

        RandomSource random = helper.getLevel().getRandom();
        SpiritSources.Entry iron = SpiritSources.byId("iron").orElseThrow();
        LeyInterop.SiteSample full = new LeyInterop.SiteSample(1.0D, 1.0D);
        LeyInterop.SiteSample dead = new LeyInterop.SiteSample(0.0D, 0.7D);

        // Chance gating on mock readings: forced 1.0 always drops a
        // stamped ore at the ladder's top (full field + full purity),
        // forced 0.0 never does.
        ItemStack always = SpiritOreDrops.rollDrop(1.0D, Optional.of(full),
                iron, random);
        CompoundTag alwaysTag = always.getItem() == Items.SPIRIT_ORE.get()
                ? always.getTag() : null;
        if (alwaysTag == null || alwaysTag.getInt(SpiritStamps.REALM_STAGE)
                != realmCap || alwaysTag.getInt(SpiritStamps.GRADE)
                != SpiritRoll.MAX_GRADE
                || !"iron".equals(alwaysTag.getString(SpiritSources.STAMP))) {
            throw new IllegalStateException("a full field at full purity must"
                    + " drop a top-of-ladder iron spirit ore, got " + alwaysTag);
        }
        // A76: the drop names its counterpart verbatim.
        if (!"Raw Iron".equals(always.getHoverName().getString())) {
            throw new IllegalStateException("a spirit ore must name its"
                    + " counterpart verbatim (A76), got "
                    + always.getHoverName().getString());
        }
        if (!SpiritOreDrops.rollDrop(0.0D, Optional.of(full), iron, random)
                .isEmpty()) {
            throw new IllegalStateException("chance 0 must never drop");
        }

        // Ley dead (quantity 0) or absent drops nothing - A51's zero
        // principle (the random fallback was the flagged alternative).
        if (!SpiritOreDrops.rollDrop(1.0D, Optional.empty(), iron, random)
                .isEmpty()
                || !SpiritOreDrops.rollDrop(1.0D, Optional.of(dead), iron, random)
                        .isEmpty()) {
            throw new IllegalStateException("a dead or absent ley must drop"
                    + " nothing at any chance");
        }

        // The config knob drives the getter (set through the spec,
        // restored in finally - the ley_spawn_knobs pattern).
        ForgeConfigSpec.DoubleValue knob =
                GameTestUtil.spawnDoubleKnob("SPIRIT_ORE_DROP_CHANCE");
        double was = knob.get();
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(0, 1, 0));
        // House-pattern mock player: makeMockServerPlayerInLevel runs
        // a full placeNewPlayer login whose channel-less Connection
        // NPEs here - the other BreakEvent tests use FakePlayer.
        ServerPlayer player = new FakePlayer(level,
                new GameProfile(UUID.randomUUID(), "spirit-ore-drop-test"));
        player.getAbilities().instabuild = false;
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                new ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE));
        try {
            GameTestUtil.setKnobSticky(knob, 0.5D);
            if (Math.abs(CultivationConfig.spiritOreDropChance() - 0.5D)
                    > 1.0E-12D) {
                throw new IllegalStateException("the knob must drive the"
                        + " getter, got "
                        + CultivationConfig.spiritOreDropChance());
            }
            // The live seam with the chance off: an iron-ore break as a
            // real (non-creative) player with a proper tool must drop
            // nothing, whatever the ley under the structure reads.
            GameTestUtil.setKnobSticky(knob, 0.0D);
            SpiritOreDrops.onBlockBreak(new BlockEvent.BreakEvent(level, pos,
                    Blocks.IRON_ORE.defaultBlockState(), player));
            if (countSpiritOreDrops(level, pos) != 0) {
                throw new IllegalStateException("chance 0 must drop nothing"
                        + " through the live break seam");
            }
            // Chance on: the seam either finds a dead ley (no drop) or
            // spawns exactly one stamped ore - never two, never a
            // malformed stamp.
            GameTestUtil.setKnobSticky(knob, 1.0D);
            SpiritOreDrops.onBlockBreak(new BlockEvent.BreakEvent(level, pos,
                    Blocks.IRON_ORE.defaultBlockState(), player));
            int drops = countSpiritOreDrops(level, pos);
            if (drops > 1) {
                throw new IllegalStateException("one break may drop at most"
                        + " one spirit ore, got " + drops);
            }
            for (ItemEntity entity : spiritOreDrops(level, pos)) {
                CompoundTag tag = entity.getItem().getTag();
                if (tag == null || tag.getInt(SpiritStamps.REALM_STAGE) < 1
                        || tag.getInt(SpiritStamps.REALM_STAGE) > realmCap
                        || tag.getInt(SpiritStamps.GRADE) < SpiritRoll.MIN_GRADE
                        || tag.getInt(SpiritStamps.GRADE) > SpiritRoll.MAX_GRADE
                        || !"iron".equals(tag.getString(SpiritSources.STAMP))) {
                    throw new IllegalStateException("a live drop must carry a"
                            + " ley-derived realm/grade and its source, got "
                            + tag);
                }
            }
        } finally {
            GameTestUtil.setKnobSticky(knob, was);
        }
        helper.succeed();
    }

    /**
     * @param level the level the seam ran in
     * @param pos the break position
     * @return every spirit ore entity the seam spawned there
     */
    private static List<ItemEntity> spiritOreDrops(ServerLevel level, BlockPos pos) {
        AABB box = new AABB(pos).inflate(2.0D);
        List<ItemEntity> found = new ArrayList<>();
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, box)) {
            if (entity.getItem().getItem() == Items.SPIRIT_ORE.get()) {
                found.add(entity);
            }
        }
        return found;
    }

    /**
     * @param level the level the seam ran in
     * @param pos the break position
     * @return how many spirit ore entities the seam spawned there
     */
    private static int countSpiritOreDrops(ServerLevel level, BlockPos pos) {
        return spiritOreDrops(level, pos).size();
    }
}
//?}
