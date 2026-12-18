//? if neoforge {
/*package org.bitwisemadness.dragonminezcultivation.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;

/^*
 * Smoke test: proves the mod loads and the GameTest harness runs.
 *
 * <p>Keep the {@code expectedTests} count in the node's build script in sync
 * with the number of {@code @GameTest} methods here, or the harness fails
 * the run.</p>
 ^/
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SmokeGameTests {

    private SmokeGameTests() {
    }

    /^* The mod is loaded and the empty structure template resolves. ^/
    @GameTest(template = "empty")
    public static void mod_loads(GameTestHelper helper) {
        helper.succeed();
    }
}
*///?}
//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.BonusStats;
import com.dragonminez.common.stats.character.BonusStats.StatBonus;
import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.config.FormConfig;
import com.dragonminez.common.config.GeneralServerConfig;
import com.dragonminez.common.config.TpSource;
import com.dragonminez.common.init.MainEffects;
import com.dragonminez.common.quest.rewards.AttributePointsReward;
import com.dragonminez.common.quest.rewards.TPSReward;
import com.dragonminez.common.stats.character.Resources;
import com.dragonminez.common.init.entities.MobBattlePowerHelper;
import com.dragonminez.common.wish.Wish;
import com.dragonminez.common.wish.WishManager;
import com.dragonminez.common.wish.wishes.AttributesWish;
import com.dragonminez.common.wish.wishes.TPSWish;
import org.bitwisemadness.dragonminezcultivation.attribute.PurityPurchase;
import com.google.gson.Gson;
import org.bitwisemadness.dragonminezcultivation.client.PurityOctagonGeometry;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.core.NonNullList;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.progression.CultivationRates;
import org.bitwisemadness.dragonminezcultivation.progression.ProgressionManager;
import org.bitwisemadness.dragonminezcultivation.progression.SkillProgress;
import org.bitwisemadness.dragonminezcultivation.teaching.TeachingCosts;
import org.bitwisemadness.dragonminezcultivation.creation.CreationCosts;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.bitwisemadness.dragonminezcultivation.network.PricesSyncS2C;
import org.bitwisemadness.dragonminezcultivation.network.CultivationSyncS2C;
import org.bitwisemadness.dragonminezcultivation.meditation.SitGain;
import org.bitwisemadness.dragonminezcultivation.meditation.TrainingZones;
import org.bitwisemadness.dragonminezcultivation.pills.PillBoosts;
import org.bitwisemadness.dragonminezcultivation.pills.PillItem;
import org.bitwisemadness.dragonminezcultivation.pills.SenzuPillItem;
import org.bitwisemadness.dragonminezcultivation.realm.RealmGradeMultiplier;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadder;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadderManager;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.registry.Effects;
import org.bitwisemadness.dragonminezcultivation.registry.Items;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSources;
import org.bitwisemadness.dragonminezcultivation.recipe.RefineRecipe;
import org.bitwisemadness.dragonminezcultivation.util.DisplayPrecision;
import org.bitwisemadness.dragonminezcultivation.util.NoCapCurve;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.yami.dmzsparking.meditation.Meditation;
import com.yami.dmzsparking.meditation.MeditationConfig;
import com.yami.dmzsparking.meditation.MeditationRules;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ConfigTracker;
import net.minecraftforge.fml.config.ModConfig;
import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.toml.TomlFormat;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import org.bitwisemadness.dragonminezcultivation.alchemy.AlchemyFamily;
import org.bitwisemadness.dragonminezcultivation.alchemy.AlchemyManager;
import org.bitwisemadness.dragonminezcultivation.focus.AspectCatalog;
import org.bitwisemadness.dragonminezcultivation.focus.FocusOptions;
import org.bitwisemadness.dragonminezcultivation.focus.FocusReconcile;
import org.bitwisemadness.dragonminezcultivation.focus.FocusWriters;
import org.bitwisemadness.dragonminezcultivation.meditation.MeditationYield;
import org.bitwisemadness.dragonminezcultivation.trickle.MinigameRow;
import org.bitwisemadness.dragonminezcultivation.trickle.TrickleManager;
import org.bitwisemadness.dragonminezcultivation.fengshui.FengShuiCodec;
import org.bitwisemadness.dragonminezcultivation.fengshui.FengShuiElements;
import org.bitwisemadness.dragonminezcultivation.fengshui.FengShuiManager;
import org.bitwisemadness.dragonminezcultivation.fengshui.FengShuiSite;
import org.bitwisemadness.dragonminezcultivation.fengshui.FengShuiTerms;
import com.mojang.serialization.JsonOps;
import java.util.HashMap;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import org.bitwisemadness.dragonminezcultivation.attribute.CultivationAttributes;
import org.bitwisemadness.dragonminezcultivation.block.AlchemyBlastFurnaceBlockEntity;
import org.bitwisemadness.dragonminezcultivation.block.AlchemyFurnaceBlockEntity;
import org.bitwisemadness.dragonminezcultivation.block.AlchemyMachine;
import org.bitwisemadness.dragonminezcultivation.block.AlchemySmokerBlockEntity;
import org.bitwisemadness.dragonminezcultivation.block.SpiritHerbBlockEntity;
import org.bitwisemadness.dragonminezcultivation.growth.AttributeWrites;
import net.minecraftforge.fml.ModList;
import org.bitwisemadness.dragonminezcultivation.ley.LeyInterop;
import org.bitwisemadness.dragonminezcultivation.registry.BlockEntities;
import org.bitwisemadness.dragonminezcultivation.spirit.GrowthMath;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritBeast;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritEligibility;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritBeastGrowth;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritCoreDrops;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritRoll;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritSpawnMath;
import org.bitwisemadness.dragonminezcultivation.worldgen.SpiritHerbFeature;
import org.bitwisemadness.dragonminezcultivation.LoaderAccess;
import org.bitwisemadness.dragonminezcultivation.client.color.AlchemyTintHelper;
import org.bitwisemadness.dragonminezcultivation.client.BeastAuraStyle;
import net.minecraftforge.event.entity.player.PlayerEvent;
import org.bitwisemadness.dragonminezcultivation.client.color.BeastCoreTintHelper;
import org.bitwisemadness.dragonminezcultivation.client.color.RealmTints;
import org.bitwisemadness.dragonminezcultivation.item.PouchCategory;
import org.bitwisemadness.dragonminezcultivation.item.PouchItem;
import org.bitwisemadness.dragonminezcultivation.item.PouchKind;
import org.bitwisemadness.dragonminezcultivation.item.StampedItem;
import org.bitwisemadness.dragonminezcultivation.item.TabMatrix;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritStamps;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritOreDrops;
import org.bitwisemadness.dragonminezcultivation.spirit.HerbAccrualMath;
import net.minecraftforge.event.level.BlockEvent;
import org.bitwisemadness.dragonminezcultivation.storage.PouchTags;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.BundleTooltip;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.SimpleContainer;
import net.p3pp3rf1y.sophisticatedbackpacks.api.CapabilityBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeHandler;
import org.bitwisemadness.dragonminezcultivation.storage.BackpackTags;
import org.bitwisemadness.dragonminezcultivation.client.color.SpatialBackpackColorSync;
import org.bitwisemadness.dragonminezcultivation.storage.SbpLootStrip;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.storage.loot.LootDataId;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import org.bitwisemadness.dragonminezcultivation.wish.DragonWishInjector;
import org.bitwisemadness.dragonminezcultivation.wish.DragonWishRealms;
import org.bitwisemadness.dragonminezcultivation.wish.RealmMaterialWish;
import org.bitwisemadness.dragonminezcultivation.wish.TpApConversion;
import java.util.Random;

/**
 * Smoke test (forge variant): proves the mod loads and the GameTest harness
 * runs on the pack's loader, with DragonMine Z and its mandatory
 * dependencies on the classpath.
 *
 * <p>Keep the {@code expectedTests} count in {@code build.forge.gradle} in
 * sync with the number of {@code @GameTest} methods here, or the harness
 * fails the run.</p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SmokeGameTests {

    private SmokeGameTests() {
    }

    /** The mod is loaded and the empty structure template resolves. */
    @GameTest(template = "empty")
    public static void mod_loads(GameTestHelper helper) {
        helper.succeed();
    }

    /**
     * The realm ladders load from the jar's generated datapack: counts
     * from the plan (9/8/8) and tribulation flags on the top three tiers.
     */
    @GameTest(template = "empty")
    public static void realm_ladders_load(GameTestHelper helper) {
        RealmLadder energy = RealmLadderManager.INSTANCE.requireLadder(Track.ENERGY);
        RealmLadder physical = RealmLadderManager.INSTANCE.requireLadder(Track.PHYSICAL);
        RealmLadder spiritual = RealmLadderManager.INSTANCE.requireLadder(Track.SPIRITUAL);
        if (energy.tiers().size() != 12 || physical.tiers().size() != 12
                || spiritual.tiers().size() != 12) {
            throw new IllegalStateException("ladder sizes must be 12/12/12 (9 mortal"
                    + " + 3 divine, equal per track), got "
                    + energy.tiers().size() + "/" + physical.tiers().size() + "/"
                    + spiritual.tiers().size());
        }
        if (!"ascension".equals(energy.tier(8).id())
                || !"immortal_physique".equals(physical.tier(8).id())
                || !"primordial_spirit".equals(spiritual.tier(8).id())) {
            throw new IllegalStateException("mortal caps do not match the plan");
        }
        if (energy.tier(8).divine() || !energy.tier(9).divine()
                || !physical.tier(9).divine() || !spiritual.tier(9).divine()) {
            throw new IllegalStateException(
                    "the divine band must start at index 9 on every track");
        }
        for (Track track : Track.values()) {
            RealmLadder ladder = RealmLadderManager.INSTANCE.requireLadder(track);
            for (int i = 0; i < ladder.tiers().size(); i++) {
                boolean expected = i >= ladder.tiers().size() - 3;
                if (ladder.tier(i).tribulation() != expected) {
                    throw new IllegalStateException("tribulation flags must sit on the"
                            + " top three tiers of " + track.id() + ", wrong at " + i);
                }
            }
        }
        helper.succeed();
    }

    /**
     * CultivationData progresses, clamps at the tier ceiling, breaks
     * through, and survives an NBT round trip.
     */
    @GameTest(template = "empty")
    public static void cultivation_data_progresses(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        double added = data.addProgress(Track.ENERGY, 5.0D);
        if (Math.abs(added - 5.0D) > 1.0E-6D) {
            throw new IllegalStateException("expected 5.0 at rate 1.0, got " + added);
        }
        double saturating = data.addProgress(Track.ENERGY, 1000.0D);
        if (Math.abs(data.layerProgress(Track.ENERGY) - 9.0D) > 1.0E-6D
                || Math.abs(saturating - 4.0D) > 1.0E-6D) {
            throw new IllegalStateException("progress must clamp at the tier's 9 layers"
                    + " (progress " + data.layerProgress(Track.ENERGY)
                    + ", applied " + saturating + ")");
        }
        if (!data.canBreakthrough(Track.ENERGY) || !data.tryBreakthrough(player, Track.ENERGY)) {
            throw new IllegalStateException("a filled tier must break through");
        }
        if (data.tier(Track.ENERGY) != 1 || data.layerProgress(Track.ENERGY) != 0.0D) {
            throw new IllegalStateException("breakthrough must advance the tier and reset");
        }
        // Climb to the mortal cap, then prove the divine band stays closed.
        while (data.tier(Track.ENERGY) < 8) {
            data.addProgress(Track.ENERGY, 1000.0D);
            if (!data.tryBreakthrough(player, Track.ENERGY)) {
                throw new IllegalStateException(
                        "mortal climb blocked at tier " + data.tier(Track.ENERGY));
            }
        }
        data.addProgress(Track.ENERGY, 1000.0D);
        if (data.canBreakthrough(Track.ENERGY)) {
            throw new IllegalStateException(
                    "the divine band must stay closed without divinity");
        }
        data.grantDivinity();
        if (!data.tryBreakthrough(player, Track.ENERGY) || data.tier(Track.ENERGY) != 9) {
            throw new IllegalStateException("divinity must open the divine band");
        }
        CultivationData restored = new CultivationData();
        restored.load(data.save());
        if (restored.tier(Track.ENERGY) != 9 || !restored.isDivine()) {
            throw new IllegalStateException("NBT round trip lost the tier or divinity");
        }
        helper.succeed();
    }

    /**
     * Usage modifiers: the shipped default row (0.5x rate / level-2
     * ceiling at tier 0, growing with the realm) and per-entry overrides
     * from a datapack row.
     */
    @GameTest(template = "empty")
    public static void progression_modifiers(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        double rate0 = data.usageRate("techniques", "anything");
        int ceiling0 = data.levelCeiling("techniques", "anything");
        if (Math.abs(rate0 - 0.5D) > 1.0E-9D || ceiling0 != 2) {
            throw new IllegalStateException("default row must start at 0.5x / level 2,"
                    + " got " + rate0 + " / " + ceiling0);
        }
        while (data.tier(Track.ENERGY) < 3) {
            data.addProgress(Track.ENERGY, 1000.0D);
            if (!data.tryBreakthrough(player, Track.ENERGY)) {
                throw new IllegalStateException("climb blocked at " + data.tier(Track.ENERGY));
            }
        }
        double rate3 = data.usageRate("techniques", "anything");
        int ceiling3 = data.levelCeiling("techniques", "anything");
        if (rate3 <= rate0 || Math.abs(rate3 - (0.5D + 3 * (1.5D / 11.0D))) > 1.0E-9D
                || ceiling3 != 8) {
            throw new IllegalStateException("tier 3 must read 0.5 + 3*1.5/11 rate and"
                    + " ceiling 8, got " + rate3 + " / " + ceiling3);
        }
        // A synthetic datapack row overrides the default for one entry.
        JsonObject file = new JsonObject();
        JsonObject defaultRow = new JsonObject();
        defaultRow.addProperty("track", "energy");
        defaultRow.add("rate", singleArray(1.0D));
        defaultRow.add("ceiling", singleIntArray(2));
        file.add("default", defaultRow);
        JsonObject special = new JsonObject();
        special.addProperty("track", "physical");
        special.add("rate", singleArray(9.0D));
        special.add("ceiling", singleIntArray(42));
        JsonObject entries = new JsonObject();
        entries.add("special", special);
        file.add("entries", entries);
        ProgressionManager.INSTANCE.apply(Map.of(
                new ResourceLocation(DragonMineZCultivation.MOD_ID, "techniques"), file));
        if (Math.abs(data.usageRate("techniques", "special") - 9.0D) > 1.0E-9D
                || data.levelCeiling("techniques", "special") != 42) {
            throw new IllegalStateException("the entry row must beat the kind default");
        }
        ProgressionManager.INSTANCE.clear();
        helper.succeed();
    }

    private static JsonArray singleArray(double value) {
        JsonArray array = new JsonArray();
        array.add(value);
        return array;
    }

    private static JsonArray singleIntArray(int value) {
        JsonArray array = new JsonArray();
        array.add(value);
        return array;
    }

    /**
     * Technique XP scales with cultivation: the same grant returns more at
     * a higher realm. This pins the rate math and the capability plumbing;
     * the four call-site redirects themselves are proven structurally at
     * boot (a wrong target fails mixin apply under {@code require = 1} and
     * the grading greps for it). The mock player is not a ServerPlayer, so
     * DMZ's racial multiplier guard would pass the scaled input straight
     * through - expected values are exact: 100 x 0.5 = 50 at tier 0,
     * 100 x (0.5 + 3 x 1.5/11) = 91 at tier 3.
     */
    @GameTest(template = "empty")
    public static void technique_xp_rate(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        StatsData data = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
        CultivationData cultivation = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        int atTier0 = CultivationRates.scaleTechniqueXp(data, 100);
        while (cultivation.tier(Track.ENERGY) < 3) {
            cultivation.addProgress(Track.ENERGY, 1000.0D);
            if (!cultivation.tryBreakthrough(player, Track.ENERGY)) {
                throw new IllegalStateException(
                        "climb blocked at " + cultivation.tier(Track.ENERGY));
            }
        }
        int atTier3 = CultivationRates.scaleTechniqueXp(data, 100);
        if (atTier0 != 50 || atTier3 != 91) {
            throw new IllegalStateException("expected 50 at tier 0 and 91 at tier 3,"
                    + " got " + atTier0 + " and " + atTier3);
        }
        helper.succeed();
    }

    /**
     * Form mastery scales with cultivation through the gainMastery HEAD
     * mixin - called end-to-end (not through the helper) so the mixin's
     * application is proven, not just its math: 40 raw grants bank 20 at
     * tier 0 (0.5x) and 36.36... at tier 3 (0.5 + 3 x 1.5/11). The mock
     * player is not a ServerPlayer, so DMZ's racial mastery multiplier
     * guard passes the scaled input straight through (the same guard the
     * technique test relies on); grants stay under the stock 100 cap for
     * unconfigured forms so no clamp hides a regression.
     */
    @GameTest(template = "empty")
    public static void forms_mastery_rate(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
        CultivationData cultivation = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        com.dragonminez.common.stats.character.Character character = stats.getCharacter();
        character.gainMastery("super", "ssj", 40.0D);
        double atTier0 = character.getFormMasteries().getMastery("super", "ssj");
        while (cultivation.tier(Track.ENERGY) < 3) {
            cultivation.addProgress(Track.ENERGY, 1000.0D);
            if (!cultivation.tryBreakthrough(player, Track.ENERGY)) {
                throw new IllegalStateException(
                        "climb blocked at " + cultivation.tier(Track.ENERGY));
            }
        }
        character.gainMastery("super", "ssj", 40.0D);
        double atTier3 = character.getFormMasteries().getMastery("super", "ssj");
        double expectedTier3 = 20.0D + 40.0D * (0.5D + 3 * (1.5D / 11.0D));
        if (Math.abs(atTier0 - 20.0D) > 1.0E-9D
                || Math.abs(atTier3 - expectedTier3) > 1.0E-6D) {
            throw new IllegalStateException("expected 20 at tier 0 and "
                    + expectedTier3 + " at tier 3, got " + atTier0 + " and " + atTier3);
        }
        helper.succeed();
    }

    /**
     * The skill ladder: usage banks rate-scaled XP, levels pop while banked
     * XP covers one (threshold 100), the rung is min(entry max level,
     * cultivation ceiling) - 2 at tier 0 (default row) even though this
     * skill's own max is 3 - XP banks past the rung (Option A), pops the
     * backlog when cultivation grows, and the skill's own max level stops
     * it for good. Survives an NBT round trip.
     */
    @GameTest(template = "empty")
    public static void skill_xp_levels(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
        CultivationData cultivation = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        stats.getSkills().registerDefaultSkill("wp4b2_test", 3);

        // Tier 0, rate 0.5: 100 base -> 50 banked, below the 100 threshold.
        SkillProgress.grant(player, "wp4b2_test", 100.0D);
        if (stats.getSkills().getSkillLevel("wp4b2_test") != 0
                || Math.abs(cultivation.skillXp("wp4b2_test") - 50.0D) > 1.0E-9D) {
            throw new IllegalStateException("expected level 0 with 50 banked, got level "
                    + stats.getSkills().getSkillLevel("wp4b2_test") + " with "
                    + cultivation.skillXp("wp4b2_test"));
        }
        // Another 50 banked pops exactly one level (100 covers one).
        SkillProgress.grant(player, "wp4b2_test", 100.0D);
        if (stats.getSkills().getSkillLevel("wp4b2_test") != 1
                || Math.abs(cultivation.skillXp("wp4b2_test")) > 1.0E-9D) {
            throw new IllegalStateException("expected level 1 with an empty bank, got level "
                    + stats.getSkills().getSkillLevel("wp4b2_test") + " with "
                    + cultivation.skillXp("wp4b2_test"));
        }
        // 500 banked stops at the tier-0 ceiling rung 2 (not max level 3)
        // with 400 still banked for later.
        SkillProgress.grant(player, "wp4b2_test", 1000.0D);
        if (stats.getSkills().getSkillLevel("wp4b2_test") != 2
                || Math.abs(cultivation.skillXp("wp4b2_test") - 400.0D) > 1.0E-9D) {
            throw new IllegalStateException("expected level 2 at the ceiling rung with"
                    + " 400 banked, got level "
                    + stats.getSkills().getSkillLevel("wp4b2_test") + " with "
                    + cultivation.skillXp("wp4b2_test"));
        }
        // Growing cultivation raises the rung to the skill's own max (3):
        // the backlog pops immediately on the next grant.
        while (cultivation.tier(Track.ENERGY) < 3) {
            cultivation.addProgress(Track.ENERGY, 1000.0D);
            if (!cultivation.tryBreakthrough(player, Track.ENERGY)) {
                throw new IllegalStateException(
                        "climb blocked at " + cultivation.tier(Track.ENERGY));
            }
        }
        SkillProgress.grant(player, "wp4b2_test", 1.0D);
        double expectedBank = 300.0D + 1.0D * (0.5D + 3 * (1.5D / 11.0D));
        if (stats.getSkills().getSkillLevel("wp4b2_test") != 3
                || Math.abs(cultivation.skillXp("wp4b2_test") - expectedBank) > 1.0E-6D) {
            throw new IllegalStateException("expected level 3 (own max) with "
                    + expectedBank + " banked, got level "
                    + stats.getSkills().getSkillLevel("wp4b2_test") + " with "
                    + cultivation.skillXp("wp4b2_test"));
        }
        CultivationData restored = new CultivationData();
        restored.load(cultivation.save());
        if (Math.abs(restored.skillXp("wp4b2_test") - expectedBank) > 1.0E-6D) {
            throw new IllegalStateException("NBT round trip lost the banked skill XP");
        }
        helper.succeed();
    }
    /**
     * Teaching prices: datapack rows with log-and-skip (unknown item
     * entries fall back to the default), the shipped placeholder default,
     * and the material payment round trip - pay removes exactly the
     * priced count, an empty wallet is refused, count 0 teaches free.
     */
    @GameTest(template = "empty")
    public static void teaching_costs(GameTestHelper helper) {
        JsonObject file = new JsonObject();
        JsonObject defaultRow = new JsonObject();
        defaultRow.addProperty("item", "minecraft:nether_star");
        defaultRow.addProperty("count", 2);
        file.add("default", defaultRow);
        JsonObject entries = new JsonObject();
        JsonObject special = new JsonObject();
        special.addProperty("item", "minecraft:diamond");
        special.addProperty("count", 1);
        entries.add("special", special);
        JsonObject broken = new JsonObject();
        broken.addProperty("item", "minecraft:not_a_real_item");
        broken.addProperty("count", 9);
        entries.add("broken", broken);
        JsonObject free = new JsonObject();
        free.addProperty("item", "minecraft:dirt");
        free.addProperty("count", 0);
        entries.add("free", free);
        file.add("entries", entries);
        TeachingCosts.INSTANCE.apply(Map.of(
                new ResourceLocation(DragonMineZCultivation.MOD_ID, "costs"),
                file));

        TeachingCosts.MaterialCost fallback = TeachingCosts.INSTANCE.costFor("anything")
                .orElseThrow(() -> new IllegalStateException("default price missing"));
        if (!fallback.item().toString().equals("minecraft:nether_star")
                || fallback.count() != 2) {
            throw new IllegalStateException("default price must be nether_star x2, got "
                    + fallback);
        }
        TeachingCosts.MaterialCost specialCost = TeachingCosts.INSTANCE
                .costFor("special")
                .orElseThrow(() -> new IllegalStateException("special price missing"));
        if (!specialCost.item().toString().equals("minecraft:diamond")
                || specialCost.count() != 1) {
            throw new IllegalStateException("entry override must win, got " + specialCost);
        }
        TeachingCosts.MaterialCost brokenCost = TeachingCosts.INSTANCE.costFor("broken")
                .orElseThrow(() -> new IllegalStateException(
                        "broken entry must fall back to the default"));
        if (brokenCost.count() != 2) {
            throw new IllegalStateException(
                    "unknown-item entry must be skipped (default applies), got "
                            + brokenCost);
        }
        if (TeachingCosts.INSTANCE.costFor("free").orElseThrow().count() != 0) {
            throw new IllegalStateException("count 0 must survive as a free entry");
        }

        // Payment round trip: 3 stars, price 2 -> 1 left; empty wallet refused.
        Player rich = helper.makeMockPlayer();
        rich.getInventory().add(new net.minecraft.world.item.ItemStack(
                net.minecraft.world.item.Items.NETHER_STAR, 3));
        if (!TeachingCosts.tryPay(rich, "anything")) {
            throw new IllegalStateException("a funded payment must succeed");
        }
        if (rich.getInventory().countItem(net.minecraft.world.item.Items.NETHER_STAR)
                != 1) {
            throw new IllegalStateException("payment must remove exactly the priced"
                    + " count, left "
                    + rich.getInventory().countItem(net.minecraft.world.item.Items.NETHER_STAR));
        }
        Player poor = helper.makeMockPlayer();
        if (TeachingCosts.tryPay(poor, "anything")) {
            throw new IllegalStateException("an empty wallet must be refused");
        }
        TeachingCosts.INSTANCE.clear();
        helper.succeed();
    }
    /**
     * Technique creation prices (C2 ruling): datapack rows keyed by
     * KiType with log-and-skip (invalid rows fall back to the default),
     * and CultivationData.spendProgress draining the current tier's
     * progress - exact when funded, floored at zero when not.
     */
    @GameTest(template = "empty")
    public static void creation_costs(GameTestHelper helper) {
        JsonObject file = new JsonObject();
        JsonObject defaultRow = new JsonObject();
        defaultRow.addProperty("track", "energy");
        defaultRow.addProperty("progress", 2.0D);
        defaultRow.addProperty("resource", "ki");
        defaultRow.addProperty("amount", 200.0D);
        file.add("default", defaultRow);
        JsonObject entries = new JsonObject();
        JsonObject beam = new JsonObject();
        beam.addProperty("track", "physical");
        beam.addProperty("progress", 1.0D);
        beam.addProperty("resource", "hp");
        beam.addProperty("amount", 50.0D);
        entries.add("BEAM", beam);
        JsonObject bad = new JsonObject();
        bad.addProperty("track", "energy");
        bad.addProperty("progress", 1.0D);
        bad.addProperty("resource", "stamina");
        bad.addProperty("amount", 10.0D);
        entries.add("bad", bad);
        file.add("entries", entries);
        CreationCosts.INSTANCE.apply(Map.of(
                new ResourceLocation(DragonMineZCultivation.MOD_ID, "costs"), file));

        CreationCosts.CreationCost fallback = CreationCosts.INSTANCE
                .costFor("SMALL_BALL")
                .orElseThrow(() -> new IllegalStateException("default price missing"));
        if (fallback.track() != Track.ENERGY || fallback.progress() != 2.0D
                || !"ki".equals(fallback.resource()) || fallback.amount() != 200.0D) {
            throw new IllegalStateException("default price must be energy/2.0/ki/200,"
                    + " got " + fallback);
        }
        CreationCosts.CreationCost beamCost = CreationCosts.INSTANCE.costFor("beam")
                .orElseThrow(() -> new IllegalStateException("beam price missing"));
        if (beamCost.track() != Track.PHYSICAL || beamCost.amount() != 50.0D) {
            throw new IllegalStateException("KiType entry override must win (keys are"
                    + " uppercased), got " + beamCost);
        }
        if (CreationCosts.INSTANCE.costFor("bad").orElseThrow().progress() != 2.0D) {
            throw new IllegalStateException("invalid-resource entry must be skipped"
                    + " (default applies)");
        }

        // spendProgress: funded draw is exact, overdraw floors at zero.
        Player player = helper.makeMockPlayer();
        CultivationData cultivation = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        cultivation.addProgress(Track.ENERGY, 5.0D);
        double spent = cultivation.spendProgress(Track.ENERGY, 2.0D);
        if (Math.abs(spent - 2.0D) > 1.0E-9D
                || Math.abs(cultivation.layerProgress(Track.ENERGY) - 3.0D) > 1.0E-9D) {
            throw new IllegalStateException("funded spend must be exact (2 of 5), got"
                    + " spent=" + spent + " left="
                    + cultivation.layerProgress(Track.ENERGY));
        }
        double overdraw = cultivation.spendProgress(Track.ENERGY, 10.0D);
        if (Math.abs(overdraw - 3.0D) > 1.0E-9D
                || cultivation.layerProgress(Track.ENERGY) != 0.0D) {
            throw new IllegalStateException("overdraw must floor at the available"
                    + " progress, got spent=" + overdraw + " left="
                    + cultivation.layerProgress(Track.ENERGY));
        }
        CreationCosts.INSTANCE.clear();
        helper.succeed();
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
        TeachingCosts.INSTANCE.clear();
        CreationCosts.INSTANCE.clear();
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
        if (Math.abs(decoded.progress()[Track.ENERGY.ordinal()] - 5.0D) > 1.0E-9D) {
            throw new IllegalStateException("progress must round-trip, got "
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
        if (Math.abs(clientCopy.layerProgress(Track.ENERGY) - 5.0D) > 1.0E-9D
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
        clientCopy.addProgress(Track.ENERGY, 1000.0D);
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
    /**
     * WP4 grandfathering (issue #4 acceptance): an existing level far
     * above the current cultivation ceiling survives untouched - the
     * ladder only ever increments, never clamps down - and it resumes
     * climbing the moment cultivation's ceiling grows past it.
     */
    @GameTest(template = "empty")
    public static void grandfathered_levels_survive(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData cultivation = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));

        // A pre-existing character: level 7 while tier 0's ceiling is 2.
        stats.getSkills().registerDefaultSkill("old_skill", 10);
        stats.getSkills().setSkillLevel("old_skill", 7);
        if (cultivation.levelCeiling("skills", "old_skill") != 2) {
            throw new IllegalStateException("expected ceiling 2 at tier 0, got "
                    + cultivation.levelCeiling("skills", "old_skill"));
        }
        SkillProgress.grant(player, "old_skill", 100000.0D);
        if (stats.getSkills().getSkillLevel("old_skill") != 7) {
            throw new IllegalStateException("a grandfathered level must never be"
                    + " clamped down, got " + stats.getSkills().getSkillLevel("old_skill"));
        }

        // When cultivation's ceiling grows past it, climbing resumes.
        while (cultivation.tier(Track.ENERGY) < 3) {
            cultivation.addProgress(Track.ENERGY, 1000.0D);
            if (!cultivation.tryBreakthrough(player, Track.ENERGY)) {
                throw new IllegalStateException(
                        "climb blocked at " + cultivation.tier(Track.ENERGY));
            }
        }
        SkillProgress.grant(player, "old_skill", 100000.0D);
        int resumed = stats.getSkills().getSkillLevel("old_skill");
        if (resumed != 8) {
            throw new IllegalStateException("climbing must resume at the new rung"
                    + " (min(10, ceiling 8) = 8), got " + resumed);
        }
        helper.succeed();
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
            leyEnabled.set(false);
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
                leyEnabled.set(wasLey);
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
        knob.set(false);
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
            knob.set(was);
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
                enabled.set(false);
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
                enabled.set(wasEnabled);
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
     *
     * @param key the translation key
     * @return the key's shipped en_us value
     */
    private static String shippedLang(String key) {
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
        knob.set(false);
        try {
            autoEndOutlineState(helper);
        } finally {
            knob.set(was);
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
        knob.set(true);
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
            knob.set(was);
            if (Meditation.meditating(player.getUUID())) {
                dispatchMeditate(dispatcher, player);
            }
        }
        helper.succeed();
    }

    /**
     * Canon A52.1: the grade rides the twin syncable attribute, so the
     * client's brightness ramp has a channel to read - the supplier
     * carries it for every non-player type, a promotion writes it, an
     * unpromoted mob stays 0, and the StartTracking fix-up stamps both
     * slots for a beast saved before either existed. The ring colour
     * proves the ramp itself: grade 9 is the plain realm colour, grade
     * 1 is A35's 75% floor of it.
     *
     * @param helper the test harness
     */
    @GameTest(template = "empty")
    public static void spirit_beast_stamps_grade_attribute(
            GameTestHelper helper) {
        AttributeSupplier cowSupplier =
                DefaultAttributes.getSupplier(EntityType.COW);
        helper.assertTrue(cowSupplier != null,
                "the cow type has a supplier at all");
        helper.assertTrue(
                cowSupplier.hasAttribute(CultivationAttributes.SPIRIT_GRADE.get()),
                "the cow supplier carries spirit_grade from the"
                        + " attribute-modification event");
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        Sheep sheep = helper.spawn(EntityType.SHEEP, new BlockPos(3, 1, 1));
        SpiritRoll.Roll roll = SpiritRoll.roll(7, "spirit");
        SpiritBeast.promote(cow, roll);
        helper.assertTrue(cow.getAttributeValue(
                        CultivationAttributes.SPIRIT_GRADE.get())
                        == roll.grade(),
                "the promoted beast carries its grade");
        helper.assertTrue(sheep.getAttributeValue(
                        CultivationAttributes.SPIRIT_GRADE.get()) == 0.0D,
                "an unstamped mob stays at grade 0");

        // The brightness ramp the synced grade feeds (A35's curve).
        int full = BeastAuraStyle.ringColor(4, 9);
        int floor = BeastAuraStyle.ringColor(4, 1);
        if (full != BeastAuraStyle.ringColor(4)) {
            throw new IllegalStateException("grade 9 must read the plain"
                    + " realm colour");
        }
        if (floor == full
                || (RealmTints.applyGradeIntensity(full, 1) != floor)) {
            throw new IllegalStateException("grade 1 must read A35's 75%"
                    + " floor of the realm colour");
        }

        // The tracking fix-up: a beast saved before the attributes
        // existed earns both stamps the moment a player watches it.
        Cow legacy = helper.spawn(EntityType.COW, new BlockPos(5, 1, 1));
        legacy.addTag(SpiritBeast.TAG);
        CompoundTag stamps = new CompoundTag();
        stamps.putInt(SpiritStamps.GRADE, 6);
        stamps.putInt(SpiritStamps.REALM_STAGE, 9);
        legacy.getPersistentData()
                .put(DragonMineZCultivation.MOD_ID, stamps);
        SpiritBeast.onStartTracking(new PlayerEvent.StartTracking(
                helper.makeMockPlayer(), legacy));
        helper.assertTrue(legacy.getAttributeValue(
                        CultivationAttributes.SPIRIT_GRADE.get()) == 6.0D,
                "the StartTracking fix-up must stamp the grade");
        helper.assertTrue(legacy.getAttributeValue(
                        CultivationAttributes.SPIRIT_REALM.get()) == 9.0D,
                "the StartTracking fix-up must stamp the realm too");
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
     * The login reconcile (spec 2c): focus gains land as BonusStats
     * entries, DMZ's reset clears them the way
     * {@code resetPlayerProgress -> clearAllStats()} does, and the
     * reconcile rebuilds every entry from the ledger - same names,
     * same values - while aspects with no ledger stay out.
     */
    @GameTest(template = "empty")
    public static void focus_bonuses_reconcile(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
        BonusStats bonuses = stats.getBonusStats();

        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("aspect:str"), 10.0D)
                || !FocusWriters.pay(player, data,
                MeditationYield.parseFocus("aspect:pwr"), 10.0D)) {
            throw new IllegalStateException("both aspects must take their payout");
        }
        double strLedger = data.focusGain("str");
        double pwrLedger = data.focusGain("pwr");
        if (strLedger <= 0.0D || pwrLedger <= 0.0D) {
            throw new IllegalStateException("both payouts must be ledgered");
        }
        if (bonus(bonuses, "STR", AspectCatalog.BONUS_NAME) == null
                || bonus(bonuses, "PWR", AspectCatalog.BONUS_NAME) == null) {
            throw new IllegalStateException("both payouts must sit in BonusStats"
                    + " before the reset");
        }

        // DMZ's reset wipes every bonus entry; the ledger survives in
        // our capability, which is what makes the rebuild possible.
        bonuses.clearAllStats();
        if (!bonuses.getBonuses("STR").isEmpty()
                || !bonuses.getBonuses("PWR").isEmpty()) {
            throw new IllegalStateException("clearAllStats must empty the buckets");
        }

        FocusReconcile.reconcile(player, data);
        StatBonus str = bonus(bonuses, "STR", AspectCatalog.BONUS_NAME);
        StatBonus pwr = bonus(bonuses, "PWR", AspectCatalog.BONUS_NAME);
        if (str == null || pwr == null
                || Math.abs(str.value - strLedger) > 1.0E-9D
                || Math.abs(pwr.value - pwrLedger) > 1.0E-9D) {
            throw new IllegalStateException("the reconcile must restore every"
                    + " entry at its ledger total, got " + str + " / " + pwr);
        }
        if (bonus(bonuses, "VIT", AspectCatalog.BONUS_NAME) != null) {
            throw new IllegalStateException("an aspect with no ledger entry"
                    + " must gain no bonus entry");
        }
        helper.succeed();
    }

    /**
     * Realm/grade as the total multiplier (owner ruling: injected
     * into DMZ's {@code getTotalMultiplier} like forms): a fresh
     * player reads exactly 1.0, physical progress raises the VIT
     * multiplier and {@code getSpeed()} to {@code 1 + perGrade x
     * completed grades}, progress inside a grade leaves both flat,
     * crossing a grade steps them up by exactly one knob step, and
     * spiritual progress - attribute-less by the same ruling -
     * changes nothing (owner stepping ruling: "increase only with
     * each grade and realm and not with a grade's progress").
     */
    @GameTest(template = "empty")
    public static void realm_multiplier_grows(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        double perGrade = CultivationConfig.realmMultiplierPerGrade();

        double neutralVit = stats.getTotalMultiplier("VIT");
        double neutralSpeed = stats.getSpeed();
        if (Math.abs(neutralVit - 1.0D) > 1.0E-9D) {
            throw new IllegalStateException("a fresh player must read a neutral"
                    + " 1.0 total multiplier, got " + neutralVit);
        }

        // Tier 0 holds 9 layers: ten points clamp there - 9 grades.
        data.addProgress(Track.PHYSICAL, 1000.0D);
        double firstExpected = 1.0D + perGrade * 9.0D;
        double firstVit = stats.getTotalMultiplier("VIT");
        double firstSpeed = stats.getSpeed();
        if (Math.abs(firstVit - firstExpected) > 1.0E-9D
                || Math.abs(firstSpeed - neutralSpeed * firstExpected)
                > 1.0E-9D) {
            throw new IllegalStateException("physical progress must scale VIT"
                    + " and speed by 1 + perGrade x 9, got " + firstVit + " / "
                    + firstSpeed + " (expected " + firstExpected + " / "
                    + neutralSpeed * firstExpected + ")");
        }

        // A breakthrough banks the finished tier's 9 grades; the next
        // tier counts completed grades only (owner stepping ruling):
        // 4.5 layers in = 4 grades, so 13 - not the old 13.5.
        if (!data.tryBreakthrough(player, Track.PHYSICAL)) {
            throw new IllegalStateException("a filled physical tier must"
                    + " break through");
        }
        data.addProgress(Track.PHYSICAL, 4.5D);
        double secondExpected = 1.0D + perGrade * 13.0D;
        double secondVit = stats.getTotalMultiplier("VIT");
        if (Math.abs(secondVit - secondExpected) > 1.0E-9D
                || !(stats.getSpeed() > firstSpeed)) {
            throw new IllegalStateException("a stepped realm must raise both"
                    + " by 1 + perGrade x 13, got VIT " + secondVit
                    + " (expected " + secondExpected + ")");
        }

        // Progress inside a grade must not move the factor (4.5 ->
        // 4.75 stays in grade four), while completing that grade
        // (-> 5.0) steps it up by exactly one knob step.
        data.addProgress(Track.PHYSICAL, 0.25D);
        if (Math.abs(stats.getTotalMultiplier("VIT") - secondExpected)
                > 1.0E-9D) {
            throw new IllegalStateException("progress inside a grade must"
                    + " not move the realm multiplier, got "
                    + stats.getTotalMultiplier("VIT") + " (expected "
                    + secondExpected + ")");
        }
        data.addProgress(Track.PHYSICAL, 0.25D);
        double steppedExpected = secondExpected + perGrade;
        if (Math.abs(stats.getTotalMultiplier("VIT") - steppedExpected)
                > 1.0E-9D) {
            throw new IllegalStateException("crossing a grade must step the"
                    + " realm multiplier up by one knob step, got "
                    + stats.getTotalMultiplier("VIT") + " (expected "
                    + steppedExpected + ")");
        }

        // Canon A72: spiritual progress scales EVERY stat - its own
        // factor steps by perGrade x spiritualScale (half the
        // physical/energy step at the 0.5 default) per grade earned.
        data.addProgress(Track.SPIRITUAL, 1000.0D);
        double spiritGrades = RealmGradeMultiplier.gradesEarned(
                Track.SPIRITUAL, data);
        double spiritStep = perGrade * CultivationConfig.realmSpiritualScale();
        double spiritFactor = 1.0D + spiritStep * spiritGrades;
        double vitOwn = 1.0D + perGrade
                * RealmGradeMultiplier.gradesEarned(Track.PHYSICAL, data);
        double eneOwn = 1.0D + perGrade
                * RealmGradeMultiplier.gradesEarned(Track.ENERGY, data);
        if (Math.abs(stats.getTotalMultiplier("VIT") - vitOwn * spiritFactor)
                > 1.0E-9D
                || Math.abs(stats.getTotalMultiplier("ENE") - eneOwn * spiritFactor)
                > 1.0E-9D) {
            throw new IllegalStateException("spiritual progress must scale"
                    + " every stat at the smaller scale (VIT "
                    + stats.getTotalMultiplier("VIT") + " expected "
                    + vitOwn * spiritFactor + ", ENE "
                    + stats.getTotalMultiplier("ENE") + " expected "
                    + eneOwn * spiritFactor + ")");
        }
        if (Math.abs(spiritStep - perGrade * 0.5D) > 1.0E-12D) {
            throw new IllegalStateException(
                    "the spiritual scale must default to half the"
                            + " physical/energy step, got " + spiritStep);
        }
        helper.succeed();
    }

    /**
     * The alchemy pane's data backbone (cultivation#1's M4 design, the
     * pane directive): five families load from the datapack in pane
     * order with five-tier ladders, the research state round-trips
     * through NBT, and the focus picker validates against the loaded
     * families - minus the ruling's de-gated research picks (potions,
     * charms, improvements), which leave the picker while the families
     * themselves stay.
     */
    @GameTest(template = "empty")
    public static void alchemy_families_load(GameTestHelper helper) {
        List<AlchemyFamily> families = AlchemyManager.INSTANCE.families();
        String[] expected = {"pills", "improvements", "potions", "charms",
                "growing"};
        if (families.size() != expected.length) {
            throw new IllegalStateException("five alchemy families must load, got "
                    + families.size());
        }
        for (int i = 0; i < expected.length; i++) {
            AlchemyFamily family = families.get(i);
            if (!expected[i].equals(family.id())) {
                throw new IllegalStateException("family order must follow the"
                        + " datapack order, got " + family.id() + " at " + i);
            }
            if (family.tiers().size() != 5) {
                throw new IllegalStateException("family " + family.id()
                        + " must carry five research tiers, got "
                        + family.tiers().size());
            }
        }
        CultivationData data = new CultivationData();
        data.setResearch("pills", 3);
        CultivationData restored = new CultivationData();
        restored.load(data.save());
        if (restored.researchTier("pills") != 3
                || restored.researchTier("charms") != 0) {
            throw new IllegalStateException("research must round-trip through NBT"
                    + " (pills=" + restored.researchTier("pills") + " charms="
                    + restored.researchTier("charms") + ")");
        }
        if (!FocusOptions.known("research:pills")
                || !FocusOptions.known("research:growing")
                || !FocusOptions.known("realm:spiritual")
                || !FocusOptions.known("aspect:" + AspectCatalog.KI_PURITY)
                || FocusOptions.known("research:not_a_family")
                || FocusOptions.known("research:potions")
                || FocusOptions.known("research:charms")
                || FocusOptions.known("research:improvements")) {
            throw new IllegalStateException("the focus picker must validate against"
                    + " the loaded families and the plan's option lists, minus the"
                    + " ruling's de-gated research picks");
        }
        // The picker's shape (owner rulings): no groups, no
        // everything, the held item under spirit alone, and the realm
        // option named for what it does.
        List<FocusOptions.Option> physical =
                FocusOptions.optionsFor(Track.PHYSICAL);
        for (FocusOptions.Option option : physical) {
            if (option.id().startsWith("group:")
                    || option.id().startsWith("general:")
                    || option.id().equals("infusion")) {
                throw new IllegalStateException("the physical picker must offer"
                        + " neither groups, everything nor the held item, got "
                        + option.id());
            }
        }
        if (!"gui.dragonminez_cultivation.focus.realm_breakthrough"
                .equals(physical.get(0).labelKey())) {
            throw new IllegalStateException("the realm option must read Realm"
                    + " Breakthrough, got " + physical.get(0).labelKey());
        }
        List<FocusOptions.Option> spiritual =
                FocusOptions.optionsFor(Track.SPIRITUAL);
        boolean heldItem = spiritual.stream()
                .anyMatch(option -> option.id().equals("infusion"));
        if (!heldItem) {
            throw new IllegalStateException("the held item must live under the"
                    + " spiritual menu alone");
        }
        // The ruling: potions, charms and improvements leave the
        // spiritual picker; pills and growing keep their research
        // options, and the families themselves all still load.
        List<String> spiritualIds = spiritual.stream()
                .map(FocusOptions.Option::id).toList();
        if (!spiritualIds.contains("research:pills")
                || !spiritualIds.contains("research:growing")
                || spiritualIds.contains("research:potions")
                || spiritualIds.contains("research:charms")
                || spiritualIds.contains("research:improvements")) {
            throw new IllegalStateException("the spiritual picker must offer only"
                    + " the gated families' research options, got " + spiritualIds);
        }
        // A saved de-gated research id still labels as its family
        // (the family exists), never a missing translation key.
        Component staleResearch = FocusOptions.labelFor("research:potions");
        if (!(staleResearch.getContents() instanceof TranslatableContents potions)
                || !"gui.dragonminez_cultivation.alchemy.potions"
                        .equals(potions.getKey())) {
            throw new IllegalStateException("a saved de-gated research id must"
                    + " fall back to its family label, got " + staleResearch);
        }
        // The sit popup states the focus the way the picker names it.
        Component realmLabel = FocusOptions.labelFor("realm:physical");
        if (!(realmLabel.getContents() instanceof TranslatableContents realm)
                || !"gui.dragonminez_cultivation.focus.realm_breakthrough"
                        .equals(realm.getKey())) {
            throw new IllegalStateException("the popup must name the realm"
                    + " focus Realm Breakthrough, got " + realmLabel);
        }
        Component aspectLabel = FocusOptions.labelFor("aspect:str");
        if (!(aspectLabel.getContents() instanceof TranslatableContents aspect)
                || !"gui.dragonminez_cultivation.focus.aspect.str"
                        .equals(aspect.getKey())) {
            throw new IllegalStateException("the popup must name an aspect"
                    + " focus by its stat name, not a raw id, got "
                    + aspectLabel);
        }
        if (!"not_a_group".equals(
                FocusOptions.labelFor("group:not_a_group").getString())) {
            throw new IllegalStateException("a stale focus id must fall back"
                    + " to plain text, never a translation key");
        }
        helper.succeed();
    }

    /**
     * M2 focus writers: a main-stat aspect pays a BonusStats entry
     * named Cultivation &lt;STAT&gt; at its ledger total while the
     * attribute base stays put (realm/grade multipliers replaced the
     * flat feeding), ki Purity grows its cost-divisor modifier, a
     * stale group focus refuses (groups are gone), research banks a
     * tier and stops at the spirit ceiling, the ruling's de-gated
     * families refuse a stale research focus and every share of the
     * spiritual spread, general spreads across
     * the track, an unfilled form focus refuses, and a realm focus
     * moves the ladder at points-to-layers scale.
     */
    @GameTest(template = "empty")
    public static void focus_writers_pay(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
        BonusStats bonuses = stats.getBonusStats();

        // A main-stat aspect grows its bonus entry, never the base -
        // the attribute stays the storage the no-cap curve reads.
        Attribute strength = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation("dragonminez", "strength"));
        if (strength == null) {
            throw new IllegalStateException("DMZ main stats must be registered");
        }
        double strBaseBefore = player.getAttribute(strength).getBaseValue();
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("aspect:str"), 10.0D)) {
            throw new IllegalStateException("the str aspect must take the payout");
        }
        if (player.getAttribute(strength).getBaseValue() != strBaseBefore) {
            throw new IllegalStateException("the str aspect must not write"
                    + " its base any more");
        }
        StatBonus strBonus = bonus(bonuses, "STR",
                AspectCatalog.BONUS_NAME);
        if (strBonus == null || data.focusGain("str") <= 0.0D
                || Math.abs(strBonus.value - data.focusGain("str"))
                > 1.0E-9D) {
            throw new IllegalStateException("the str payout must land as "
                    + AspectCatalog.BONUS_NAME + " at the ledger total"
                    + " (entry " + strBonus + ", ledger "
                    + data.focusGain("str") + ")");
        }
        if (!"+".equals(strBonus.operation) || !strBonus.applyMultipliers) {
            throw new IllegalStateException("the str bonus must be additive"
                    + " and composed before scaling, got " + strBonus);
        }

        // PWR pays the same way (it is base-read in DMZ, so a base
        // write would be the only thing that ever showed before).
        Attribute kiPower = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation("dragonminez", "ki_power"));
        if (kiPower == null) {
            throw new IllegalStateException("DMZ main stats must be registered");
        }
        double pwrBaseBefore = player.getAttribute(kiPower).getBaseValue();
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("aspect:pwr"), 10.0D)) {
            throw new IllegalStateException("the pwr aspect must pay");
        }
        if (player.getAttribute(kiPower).getBaseValue() != pwrBaseBefore) {
            throw new IllegalStateException("main-stat aspects must not"
                    + " write bases");
        }
        StatBonus pwrBonus = bonus(bonuses, "PWR",
                AspectCatalog.BONUS_NAME);
        if (pwrBonus == null || data.focusGain("pwr") <= 0.0D
                || Math.abs(pwrBonus.value - data.focusGain("pwr"))
                > 1.0E-9D) {
            throw new IllegalStateException("the pwr payout must land as "
                    + AspectCatalog.BONUS_NAME + " at the ledger total,"
                    + " got " + pwrBonus);
        }

        // ki Purity is the cost divisor: it grows its attribute
        // modifier - never a BonusStats entry - and the ledger records
        // the same amount the modifier carries.
        Attribute kiPurity = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation("dragonminez_cultivation",
                        AspectCatalog.KI_PURITY));
        if (kiPurity == null
                || CultivationAttributes.KI_PURITY.get() != kiPurity) {
            throw new IllegalStateException(
                    "ki_purity must be registered under our namespace");
        }
        AttributeInstance purity = player.getAttribute(kiPurity);
        if (purity == null) {
            throw new IllegalStateException("ki_purity must sit on players");
        }
        double purityBefore = purity.getValue();
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("aspect:" + AspectCatalog.KI_PURITY),
                10.0D)) {
            throw new IllegalStateException(
                    "the ki Purity aspect must take the payout");
        }
        if (purity.getValue() <= purityBefore) {
            throw new IllegalStateException(
                    "the ki Purity payout must grow the divisor");
        }
        if (Math.abs(AttributeWrites.gainAmount(purity, AspectCatalog.SOURCE)
                - data.focusGain(AspectCatalog.KI_PURITY)) > 1.0E-9D) {
            throw new IllegalStateException("the modifier must carry the"
                    + " ledgered ki Purity total");
        }

        // A group focus pays nothing now (owner ruling: groups are
        // gone) - the log line documents the removal for stale saves.
        if (FocusWriters.pay(player, data,
                MeditationYield.parseFocus("group:vitality"), 10.0D)) {
            throw new IllegalStateException(
                    "a stale group focus must refuse to pay");
        }

        // Research: a fresh spirit (tier 0) caps at one tier; ten
        // points at cost five take it there, the next is refused.
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("research:pills"), 10.0D)) {
            throw new IllegalStateException("research must bank its first tier");
        }
        if (data.researchTier("pills") != 1) {
            throw new IllegalStateException("ten points at cost five must tip"
                    + " exactly one tier, got " + data.researchTier("pills"));
        }
        if (FocusWriters.pay(player, data,
                MeditationYield.parseFocus("research:pills"), 10.0D)) {
            throw new IllegalStateException(
                    "the spirit ceiling must hold the second payout");
        }

        // The ruling's de-gated families refuse a stale research
        // payout: log-and-skip, banking nothing (never the wrong track).
        if (FocusWriters.pay(player, data,
                MeditationYield.parseFocus("research:potions"), 10.0D)) {
            throw new IllegalStateException(
                    "a de-gated family's research focus must refuse to pay");
        }
        if (data.researchTier("potions") != 0
                || data.researchProgress("potions") != 0.0D) {
            throw new IllegalStateException("a refused de-gated payout must"
                    + " bank nothing, got tier " + data.researchTier("potions")
                    + " progress " + data.researchProgress("potions"));
        }

        // The spiritual spread still pays the gated families, but a
        // de-gated family never receives a share of it.
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("general:spiritual"), 10.0D)) {
            throw new IllegalStateException("the spiritual spread must still"
                    + " pay the gated families");
        }
        if (data.researchTier("potions") != 0) {
            throw new IllegalStateException("the spiritual spread must not"
                    + " feed a de-gated family");
        }

        // General spreads across the track: the str bonus grows.
        StatBonus beforeSpread = bonus(bonuses, "STR",
                AspectCatalog.BONUS_NAME);
        if (beforeSpread == null) {
            throw new IllegalStateException("the str bonus must exist"
                    + " before the spread");
        }
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("general:physical"), 10.0D)) {
            throw new IllegalStateException("a general focus must spread");
        }
        StatBonus afterSpread = bonus(bonuses, "STR",
                AspectCatalog.BONUS_NAME);
        if (afterSpread == null || !(afterSpread.value > beforeSpread.value)) {
            throw new IllegalStateException("the spread must reach strength"
                    + " (was " + beforeSpread.value + ", now "
                    + (afterSpread == null ? "gone" : afterSpread.value) + ")");
        }

        // No current form: the form focus refuses instead of guessing.
        if (FocusWriters.pay(player, data,
                MeditationYield.parseFocus("form"), 10.0D)) {
            throw new IllegalStateException("without a selected form the"
                    + " form focus must pay nothing");
        }

        // A realm focus advances the ladder (points -> layers: 100 = 1).
        double progressBefore = data.layerProgress(Track.ENERGY);
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("realm:energy"), 100.0D)) {
            throw new IllegalStateException("the realm focus must pay");
        }
        if (Math.abs(data.layerProgress(Track.ENERGY) - progressBefore - 1.0D)
                > 1.0E-9D) {
            throw new IllegalStateException("one hundred points must be one"
                    + " layer, got " + (data.layerProgress(Track.ENERGY)
                    - progressBefore));
        }
        helper.succeed();
    }

    /**
     * Finds one aspect's entry in a bonus bucket by its stored name.
     *
     * @param bonuses the holder's bonus stats
     * @param bucket the bucket to search ({@code STR} ... {@code ENE})
     * @param name the entry name ({@code Cultivation STR} ...)
     * @return the entry, or null when absent
     */
    private static StatBonus bonus(BonusStats bonuses, String bucket,
                                   String name) {
        for (StatBonus entry : bonuses.getBonuses(bucket)) {
            if (name.equals(entry.name)) {
                return entry;
            }
        }
        return null;
    }

    /**
     * The world-trickle table (decision 2): a row pays its tracks at
     * its rate, a file that parses but fails keeps its last good row,
     * and a removed file silences its source - datapackable,
     * log-and-skip, removal-aware (decision 9).
     */
    @GameTest(template = "empty")
    public static void trickle_table_pays(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
        ResourceLocation id = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "combat");
        try {
            JsonObject row = new JsonObject();
            row.addProperty("id", "combat");
            JsonArray tracks = new JsonArray();
            tracks.add("physical");
            row.add("tracks", tracks);
            row.addProperty("rate", 5.0D);
            TrickleManager.INSTANCE.apply(Map.of(id, row));

            double before = data.layerProgress(Track.PHYSICAL);
            TrickleManager.INSTANCE.pay(player, "combat", 10.0D);
            if (Math.abs(data.layerProgress(Track.PHYSICAL) - before - 0.5D)
                    > 1.0E-9D) {
                throw new IllegalStateException("a row must pay rate x units"
                        + " / 100 layers, got "
                        + (data.layerProgress(Track.PHYSICAL) - before));
            }

            // A file that parses but fails keeps its last good row.
            TrickleManager.INSTANCE.apply(
                    Map.of(id, new JsonPrimitive("broken")));
            TrickleManager.INSTANCE.pay(player, "combat", 10.0D);
            if (Math.abs(data.layerProgress(Track.PHYSICAL) - before - 1.0D)
                    > 1.0E-9D) {
                throw new IllegalStateException("a broken file must keep the"
                        + " last good row paying");
            }

            // A removed file silences its source; unknown sources never pay.
            TrickleManager.INSTANCE.apply(Map.of());
            TrickleManager.INSTANCE.pay(player, "combat", 10.0D);
            TrickleManager.INSTANCE.pay(player, "mining", 10.0D);
            if (Math.abs(data.layerProgress(Track.PHYSICAL) - before - 1.0D)
                    > 1.0E-9D) {
                throw new IllegalStateException("a removed source must pay"
                        + " nothing");
            }
        } finally {
            TrickleManager.INSTANCE.clear();
        }
        helper.succeed();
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
        ForgeConfigSpec.BooleanValue enabled = spawnBooleanKnob("LEY_ENABLED");
        ForgeConfigSpec.BooleanValue fallback =
                spawnBooleanKnob("LEY_SPAWN_STOCK_FALLBACK");
        boolean wasEnabled = enabled.get();
        boolean wasFallback = fallback.get();
        try {
            enabled.set(false);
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
            fallback.set(true);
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
            enabled.set(wasEnabled);
            fallback.set(wasFallback);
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
                spawnDoubleKnob("LEY_SPAWN_BEAST_CHANCE");
        ForgeConfigSpec.DoubleValue attempts =
                spawnDoubleKnob("LEY_SPAWN_HERB_ATTEMPTS");
        double wasChance = chance.get();
        double wasAttempts = attempts.get();
        try {
            chance.set(0.5D);
            attempts.set(8.0D);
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
            chance.set(wasChance);
            attempts.set(wasAttempts);
        }
        helper.succeed();
    }

    /**
     * One private config knob by its field name.
     *
     * @param name the CultivationConfig field to read
     * @return the live spec value
     */
    private static ForgeConfigSpec.BooleanValue spawnBooleanKnob(
            String name) {
        try {
            Field field = CultivationConfig.class.getDeclaredField(name);
            field.setAccessible(true);
            return (ForgeConfigSpec.BooleanValue) field.get(null);
        } catch (ReflectiveOperationException broken) {
            throw new IllegalStateException(
                    "the " + name + " knob must stay reachable", broken);
        }
    }

    /**
     * One private config knob by its field name.
     *
     * @param name the CultivationConfig field to read
     * @return the live spec value
     */
    private static ForgeConfigSpec.DoubleValue spawnDoubleKnob(
            String name) {
        try {
            Field field = CultivationConfig.class.getDeclaredField(name);
            field.setAccessible(true);
            return (ForgeConfigSpec.DoubleValue) field.get(null);
        } catch (ReflectiveOperationException broken) {
            throw new IllegalStateException(
                    "the " + name + " knob must stay reachable", broken);
        }
    }

    /**
     * One private list config knob by its field name.
     *
     * @param name the CultivationConfig field to read
     * @return the live spec value
     */
    @SuppressWarnings("unchecked")
    private static ForgeConfigSpec.ConfigValue<List<? extends Double>>
            spawnListKnob(String name) {
        try {
            Field field = CultivationConfig.class.getDeclaredField(name);
            field.setAccessible(true);
            return (ForgeConfigSpec.ConfigValue<List<? extends Double>>)
                    field.get(null);
        } catch (ReflectiveOperationException broken) {
            throw new IllegalStateException(
                    "the " + name + " knob must stay reachable", broken);
        }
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
     * The training-minigame trickle (cultivation#1's minigame table):
     * fractional payouts bank until whole stat points accumulate, a
     * file that parses but fails keeps its last good row, and unknown
     * or removed sources pay nothing (decision 9).
     */
    @GameTest(template = "empty")
    public static void minigame_trickle_pays(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        StatsData data = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "StatsData missing"));
        ResourceLocation id = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "minigame_control");
        // Loading the mixin targets proves the two training mixins
        // apply: a bad Coerce/accessor signature fails here loudly
        // instead of the first live minigame (docs/mixin-rules.md).
        try {
            Class.forName(
                    "com.dragonminez.common.training.MinigameSessionManager",
                    false, SmokeGameTests.class.getClassLoader());
            Class.forName("com.dragonminez.common.stats.character.Resources",
                    false, SmokeGameTests.class.getClassLoader());
        } catch (ClassNotFoundException exception) {
            throw new IllegalStateException("DMZ training classes missing",
                    exception);
        }
        int before = data.getStats().getEnergy();
        try {
            JsonObject row = new JsonObject();
            row.addProperty("id", "minigame_control");
            row.addProperty("stat", "ene");
            row.addProperty("rate", 0.5D);
            TrickleManager.INSTANCE.apply(Map.of(id, row));

            // Half a point banks; the whole one grants.
            TrickleManager.INSTANCE.payMinigame(
                    player, "minigame_control", 1.0D);
            if (data.getStats().getEnergy() != before) {
                throw new IllegalStateException("half a point must bank, not"
                        + " grant, got "
                        + (data.getStats().getEnergy() - before));
            }
            TrickleManager.INSTANCE.payMinigame(
                    player, "minigame_control", 1.0D);
            if (data.getStats().getEnergy() != before + 1) {
                throw new IllegalStateException("a whole banked point must"
                        + " grant, got "
                        + (data.getStats().getEnergy() - before));
            }

            // A file that parses but fails keeps its last good row.
            TrickleManager.INSTANCE.apply(
                    Map.of(id, new JsonPrimitive("broken")));
            TrickleManager.INSTANCE.payMinigame(
                    player, "minigame_control", 2.0D);
            if (data.getStats().getEnergy() != before + 2) {
                throw new IllegalStateException("a broken file must keep the"
                        + " last good row paying");
            }

            // Unknown and removed sources pay nothing.
            TrickleManager.INSTANCE.payMinigame(
                    player, "minigame_gravity", 10.0D);
            TrickleManager.INSTANCE.apply(Map.of());
            TrickleManager.INSTANCE.payMinigame(
                    player, "minigame_control", 10.0D);
            if (data.getStats().getEnergy() != before + 2) {
                throw new IllegalStateException("unknown or removed sources"
                        + " must pay nothing");
            }
        } finally {
            TrickleManager.INSTANCE.clear();
        }
        helper.succeed();
    }

    /**
     * The alchemy slice's registry contract (canon A41/A41.1): the
     * seven items resolve under our namespace at their pinned stack
     * sizes (64 pills/oils, 1 bundle pouch), the three legacy pill ids
     * are gone from the registry, pouches are BundleItem subclasses
     * (canon A3.3) - with the gem pouch present only while Apotheosis
     * is loaded (A9.1) - and the Cultivation creative tab is
     * registered.
     */
    @GameTest(template = "empty")
    public static void alchemy_items_register(GameTestHelper helper) {
        for (String id : new String[] {
                "pill", "pill_senzu", "oil_ki", "oil_demonic"}) {
            Item item = ForgeRegistries.ITEMS.getValue(
                    new ResourceLocation(DragonMineZCultivation.MOD_ID, id));
            if (item == null || item == net.minecraft.world.item.Items.AIR
                    || item.getMaxStackSize() != 64) {
                throw new IllegalStateException(id
                        + " must register as a 64-stack, got " + item);
            }
        }
        // A62/A63: the refined trio registers as spirit materials
        // (16-stack like every other spirit material, issue #2 - FLAG
        // in the report: 64 was the alternative).
        for (String id : new String[] {
                "liquid_essence", "spirit_ore", "spirit_ingot"}) {
            Item item = ForgeRegistries.ITEMS.getValue(
                    new ResourceLocation(DragonMineZCultivation.MOD_ID, id));
            if (item == null || item == net.minecraft.world.item.Items.AIR
                    || item.getMaxStackSize() != 16) {
                throw new IllegalStateException(id
                        + " must register as a 16-stack, got " + item);
            }
        }
        boolean gemRegisters = PouchKind.registers(PouchKind.GEM, LoaderAccess::isLoaded);
        // A41's clean registry swap: the three per-path ids vanish.
        for (String id : new String[] {
                "pill_body", "pill_ki", "pill_spirit"}) {
            Item item = ForgeRegistries.ITEMS.getValue(
                    new ResourceLocation(DragonMineZCultivation.MOD_ID, id));
            if (item != null && item != net.minecraft.world.item.Items.AIR) {
                throw new IllegalStateException(id
                        + " must no longer register (canon A41), got " + item);
            }
        }
        // A41.1: the senzu pill names itself from its senzu_type stamp.
        Item senzu = ForgeRegistries.ITEMS.getValue(
                new ResourceLocation(DragonMineZCultivation.MOD_ID,
                        "pill_senzu"));
        if (senzu == null || senzu == net.minecraft.world.item.Items.AIR) {
            throw new IllegalStateException(
                    "pill_senzu must register as a 64-stack, got none");
        }
        ItemStack stampedSenzu = new ItemStack(senzu);
        stampedSenzu.getOrCreateTag().putString(
                SenzuPillItem.TAG_SENZU_TYPE, SenzuPillItem.TYPE_HEALTH);
        if (!"Senzu Pill (§cHealth§r)".equals(stampedSenzu.getHoverName().getString())) {
            throw new IllegalStateException("a health-stamped senzu pill must"
                    + " name itself, got " + stampedSenzu.getHoverName().getString());
        }
        if (!"Senzu Pill".equals(new ItemStack(senzu).getHoverName().getString())) {
            throw new IllegalStateException("an unstamped senzu pill must keep"
                    + " the plain name");
        }
        // A49: the senzu pill lists no effect yet - its restore lands
        // with the pill branch (M6).
        List<Component> senzuLines = new ArrayList<>();
        stampedSenzu.getItem().appendHoverText(stampedSenzu,
                helper.getLevel(), senzuLines, TooltipFlag.NORMAL);
        if (!senzuLines.isEmpty()) {
            throw new IllegalStateException("the senzu pill lists no effect"
                    + " until M6, got " + senzuLines);
        }
        for (String id : new String[] {
                "pouch_pill", "pouch_materials", "pouch_gem"}) {
            ResourceLocation key = new ResourceLocation(
                    DragonMineZCultivation.MOD_ID, id);
            // ITEMS is a defaulted registry: getValue answers air for a
            // missing id, so presence must be asked with containsKey.
            boolean present = ForgeRegistries.ITEMS.containsKey(key);
            if ("pouch_gem".equals(id) && !gemRegisters) {
                if (present) {
                    throw new IllegalStateException(
                            "the gem pouch must not register without Apotheosis (A9.1)");
                }
                continue;
            }
            Item item = present ? ForgeRegistries.ITEMS.getValue(key) : null;
            if (item == null || !(item instanceof BundleItem)
                    || item.getMaxStackSize() != 1) {
                throw new IllegalStateException(id
                        + " must register as a 1-stack BundleItem, got " + item);
            }
        }
        for (String tab : new String[]{"beast_cores", "spirit_herbs", "pills",
                "oils", "pouches", "liquid_essence", "spirit_ores",
                "spirit_ingots"}) {
            if (!BuiltInRegistries.CREATIVE_MODE_TAB.containsKey(
                    new ResourceLocation(DragonMineZCultivation.MOD_ID, tab))) {
                throw new IllegalStateException(
                        "the " + tab + " creative tab must be registered (A55)");
            }
        }
        helper.succeed();
    }

    /**
     * The 7th/8th-stat scope (rulings 3 and 4 + the flagged track
     * mapping): both purity attributes register neutral on players,
     * the PHYSICAL focus gains the blood Purity aspect (which grows
     * its modifier, never a bonus entry), the purity rows answer
     * their focus track, and the excluded channel holds - a
     * training-minigame row naming a purity stat is rejected by
     * {@link MinigameRow}'s codec, because DMZ's six stats are all
     * such a row may train.
     */
    @GameTest(template = "empty")
    public static void purity_stats_scope(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();

        // Ruling 4: both attributes ship under our namespace, neutral
        // 1.0, range 1.0-10.0, carried by players from day one.
        Attribute kiPurity = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation(DragonMineZCultivation.MOD_ID,
                        "ki_purity"));
        Attribute bloodPurity = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation(DragonMineZCultivation.MOD_ID,
                        "blood_purity"));
        if (kiPurity == null || bloodPurity == null
                || CultivationAttributes.KI_PURITY.get() != kiPurity
                || CultivationAttributes.BLOOD_PURITY.get() != bloodPurity) {
            throw new IllegalStateException(
                    "both purity attributes must register under our namespace");
        }
        if (bloodPurity.getDefaultValue() != 1.0D) {
            throw new IllegalStateException(
                    "blood_purity must ship 1.0-neutral, got "
                            + bloodPurity.getDefaultValue());
        }
        // AttributeMap only tracks client-syncable attributes in its
        // dirty set, so without the flag a purchase never reaches the
        // client rows (the owner's stats-menu bug), pinned headless.
        if (!kiPurity.isClientSyncable()
                || !bloodPurity.isClientSyncable()) {
            throw new IllegalStateException(
                    "both purity attributes must be client-syncable"
                            + " (server writes would never reach the"
                            + " stat rows)");
        }
        AttributeInstance carried = player.getAttribute(bloodPurity);
        if (carried == null || carried.getValue() != 1.0D) {
            throw new IllegalStateException(
                    "players must carry a neutral blood_purity from day one");
        }

        // Ruling 4: the PHYSICAL focus gains blood Purity, and its
        // payout grows the attribute through the modifier path (the
        // ledger records the same amount).
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        if (!AspectCatalog.aspectIds(Track.PHYSICAL)
                .contains(AspectCatalog.BLOOD_PURITY)
                || !AspectCatalog.aspectIds(Track.ENERGY)
                .contains(AspectCatalog.KI_PURITY)) {
            throw new IllegalStateException(
                    "PHYSICAL must offer blood_purity and ENERGY ki_purity");
        }
        double before = CultivationAttributes.purityValue(player,
                AspectCatalog.BLOOD_PURITY);
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("aspect:" + AspectCatalog.BLOOD_PURITY),
                10.0D)) {
            throw new IllegalStateException(
                    "the blood Purity aspect must take the payout");
        }
        if (CultivationAttributes.purityValue(player,
                AspectCatalog.BLOOD_PURITY) <= before
                || data.focusGain(AspectCatalog.BLOOD_PURITY) <= 0.0D) {
            throw new IllegalStateException(
                    "the blood Purity payout must grow the divisor and ledger");
        }

        // The payout landed as a modifier: the BonusStats buckets
        // stay empty (a purity aspect is a cost divisor, not feeding).
        AspectCatalog.payBonus(stats(player).getBonusStats(),
                AspectCatalog.BLOOD_PURITY, 5.0D);
        for (String bucket : new String[]{"STR", "SKP", "RES", "VIT", "PWR",
                "ENE"}) {
            if (!stats(player).getBonusStats().getBonuses(bucket).isEmpty()) {
                throw new IllegalStateException(
                        "a purity aspect must never land as a BonusStats entry"
                                + " (bucket " + bucket + " is not empty)");
            }
        }

        // The rows' cultivation line reads this mapping (flagged
        // owner default): ki Purity rides ENERGY, blood Purity PHYSICAL.
        if (RealmGradeMultiplier.trackForAspect(AspectCatalog.KI_PURITY)
                != Track.ENERGY
                || RealmGradeMultiplier.trackForAspect(
                        AspectCatalog.BLOOD_PURITY) != Track.PHYSICAL) {
            throw new IllegalStateException(
                    "the purity rows must state their focus track's realm factor");
        }

        // The cost funnels: the configured factors ship as real
        // increases (ruling 5) and the BPR divisor reads neutral here.
        if (CultivationConfig.kiCostMultiplier() <= 1.0D
                || CultivationConfig.staminaCostMultiplier() <= 1.0D
                || CultivationConfig.healthCostMultiplier() <= 1.0D) {
            throw new IllegalStateException(
                    "every cost multiplier must default above 1.0, got "
                            + CultivationConfig.kiCostMultiplier() + "/"
                            + CultivationConfig.staminaCostMultiplier() + "/"
                            + CultivationConfig.healthCostMultiplier());
        }

        // Ruling 3: the excluded channel holds - a minigame row may
        // train DMZ's six stats only, so every purity key fails the
        // codec and a stock key still parses.
        JsonObject row = new JsonObject();
        row.addProperty("id", "minigame_control");
        row.addProperty("stat", "kip");
        row.addProperty("rate", 1.0D);
        for (String rejected : new String[]{"kip", "ki_purity",
                "blood_purity"}) {
            row.addProperty("stat", rejected);
            if (MinigameRow.CODEC.parse(JsonOps.INSTANCE, row)
                    .result().isPresent()) {
                throw new IllegalStateException(
                        "a minigame row must reject the purity stat '" + rejected
                                + "' (ruling 3)");
            }
        }
        row.addProperty("stat", "ene");
        if (MinigameRow.CODEC.parse(JsonOps.INSTANCE, row)
                .result().isEmpty()) {
            throw new IllegalStateException(
                    "a stock six-stat minigame row must still parse");
        }
        helper.succeed();
    }

    /**
     * M1 pouch insert gates (canons A1, A2, line 26, A20.1, A64): a
     * carried pouch takes a matching stack, swallows a wrong-category
     * stack and a nested pouch without moving anything, both click
     * directions are covered, the herb filter proves the datapack tag
     * end-to-end, and the oils take the pill bag only (A64).
     */
    @GameTest(template = "empty")
    public static void pouch_filters_and_nesting(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        ItemStack pouch = new ItemStack(Items.POUCH_PILL.get());

        Slot slot = slotWith(new ItemStack(Items.PILL.get(), 16));
        boolean handled = pouch.overrideStackedOnOther(slot,
                ClickAction.SECONDARY, player);
        if (!handled || !slot.getItem().isEmpty() || storedCount(pouch) != 16) {
            throw new IllegalStateException("a matching pill stack must insert whole,"
                    + " handled=" + handled + " slot=" + slot.getItem()
                    + " stored=" + storedCount(pouch));
        }

        Slot herbs = slotWith(new ItemStack(Items.BEAST_CORE.get(), 4));
        pouch.overrideStackedOnOther(herbs, ClickAction.SECONDARY, player);
        if (herbs.getItem().getCount() != 4 || storedCount(pouch) != 16) {
            throw new IllegalStateException("a core must never enter the pill bag,"
                    + " slot=" + herbs.getItem() + " stored=" + storedCount(pouch));
        }

        Slot nested = slotWith(new ItemStack(Items.POUCH_MATERIALS.get()));
        pouch.overrideStackedOnOther(nested, ClickAction.SECONDARY, player);
        if (!(nested.getItem().getItem() instanceof PouchItem)
                || storedCount(pouch) != 16) {
            throw new IllegalStateException("a pouch must never nest in a pouch,"
                    + " slot=" + nested.getItem() + " stored=" + storedCount(pouch));
        }

        ItemStack slotPouch = new ItemStack(Items.POUCH_PILL.get());
        Slot carrier = slotWith(slotPouch);
        ItemStack carried = new ItemStack(Items.PILL.get(), 8);
        slotPouch.overrideOtherStackedOnMe(carried, carrier,
                ClickAction.SECONDARY, player, SlotAccess.NULL);
        if (!carried.isEmpty() || storedCount(slotPouch) != 8) {
            throw new IllegalStateException("a carried pill must insert into the slot pouch,"
                    + " carried=" + carried + " stored=" + storedCount(slotPouch));
        }

        // A20.1: the herb filter reads #dragonminez_cultivation:spirit_herbs -
        // a tagged herb inserts end-to-end only when the datapack tag loaded.
        ItemStack materials = new ItemStack(Items.POUCH_MATERIALS.get());
        Slot herbSlot = slotWith(new ItemStack(
                Items.spiritItem("zenkai_lotus").orElseThrow(), 8));
        materials.overrideStackedOnOther(herbSlot, ClickAction.SECONDARY, player);
        if (!herbSlot.getItem().isEmpty() || storedCount(materials) != 8) {
            throw new IllegalStateException("a tagged spirit herb must insert into the"
                    + " materials pouch, slot=" + herbSlot.getItem()
                    + " stored=" + storedCount(materials));
        }

        // ... and the tag did not loosen the rest of the filter.
        Slot wrong = slotWith(new ItemStack(Items.PILL.get(), 4));
        materials.overrideStackedOnOther(wrong, ClickAction.SECONDARY, player);
        if (wrong.getItem().getCount() != 4 || storedCount(materials) != 8) {
            throw new IllegalStateException("a pill must never enter the materials pouch,"
                    + " slot=" + wrong.getItem() + " stored=" + storedCount(materials));
        }

        // A64: oils route into the pill bag (they matched nothing before
        // this ruling) and stay out of the materials pouch.
        Slot oils = slotWith(new ItemStack(Items.OIL_KI.get(), 4));
        pouch.overrideStackedOnOther(oils, ClickAction.SECONDARY, player);
        if (!oils.getItem().isEmpty() || storedCount(pouch) != 20) {
            throw new IllegalStateException("an oil must insert into the pill bag"
                    + " (A64), slot=" + oils.getItem()
                    + " stored=" + storedCount(pouch));
        }
        Slot oilWrong = slotWith(new ItemStack(Items.OIL_DEMONIC.get(), 4));
        materials.overrideStackedOnOther(oilWrong, ClickAction.SECONDARY, player);
        if (oilWrong.getItem().getCount() != 4 || storedCount(materials) != 8) {
            throw new IllegalStateException("an oil must never enter the materials"
                    + " pouch (A64), slot=" + oilWrong.getItem()
                    + " stored=" + storedCount(materials));
        }
        helper.succeed();
    }

    /**
     * M1 stamped and config caps (canons A3.1, A60.3, A71) plus the
     * untouched vanilla extract: the stamped current cap binds first,
     * an unstamped pouch reads the shared config ceiling, a full
     * category swallows the click, an empty slot pulls the stored entry
     * back out whole (A3.3), the tooltip reports the pouch's own
     * capacity (A60.3), and the shared ceiling reaches past 64 while
     * vanilla's bundle weight total stops binding (A71).
     */
    @GameTest(template = "empty")
    public static void pouch_caps_and_extract(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();

        ItemStack stamped = new ItemStack(Items.POUCH_PILL.get());
        stamped.getOrCreateTag().putInt(PouchTags.currentKey(PouchCategory.PILL), 4);
        Slot slot = slotWith(new ItemStack(Items.PILL.get(), 16));
        stamped.overrideStackedOnOther(slot, ClickAction.SECONDARY, player);
        if (storedCount(stamped) != 4 || slot.getItem().getCount() != 12) {
            throw new IllegalStateException("the stamped cap must bind before the stack,"
                    + " stored=" + storedCount(stamped) + " slot=" + slot.getItem());
        }
        stamped.overrideStackedOnOther(slot, ClickAction.SECONDARY, player);
        if (slot.getItem().getCount() != 12 || storedCount(stamped) != 4) {
            throw new IllegalStateException("a full category must swallow the click,"
                    + " slot=" + slot.getItem() + " stored=" + storedCount(stamped));
        }

        ItemStack plain = new ItemStack(Items.POUCH_PILL.get());
        int ceiling = CultivationConfig.maxCapacity(PouchCategory.PILL);
        Slot stack = slotWith(new ItemStack(Items.PILL.get(), 64));
        plain.overrideStackedOnOther(stack, ClickAction.SECONDARY, player);
        // A71: one offered stack can never exceed its own size; the
        // ceiling itself is pinned by the beyond-64 block below.
        int expected = Math.min(64, ceiling);
        if (storedCount(plain) != expected || stack.getItem().getCount() != 64 - expected) {
            throw new IllegalStateException("an offered stack must insert whole up to"
                    + " its size under the config ceiling " + ceiling + ", stored="
                    + storedCount(plain) + " slot=" + stack.getItem());
        }

        Slot empty = slotWith(ItemStack.EMPTY);
        plain.overrideStackedOnOther(empty, ClickAction.SECONDARY, player);
        // Vanilla removeOne hands back the whole selected entry, untouched (A3.3).
        if (empty.getItem().getCount() != expected || storedCount(plain) != 0) {
            throw new IllegalStateException("the vanilla extract must move the whole"
                    + " stored entry, slot=" + empty.getItem()
                    + " stored=" + storedCount(plain));
        }

        // A60.3: the tooltip reports the pouch's own capacity - the
        // stamped realm/grade floor (A46.2), the config ceiling when
        // unstamped (A39) - never the vanilla hardcoded 64 line.
        int realms = RealmLadderManager.INSTANCE
                .requireLadder(Track.SPIRITUAL).tiers().size();
        ItemStack tabLow = null;
        for (ItemStack row : TabMatrix.pouches()) {
            if (row.getItem() == Items.POUCH_PILL.get()) {
                tabLow = row;
                break;
            }
        }
        if (tabLow == null) {
            throw new IllegalStateException("the matrix must carry a pill pouch row");
        }
        int floorCap = PouchKind.derivedCapacity(
                CultivationConfig.maxCapacity(PouchCategory.BEAN), 1, 1, realms)
                + PouchKind.derivedCapacity(
                CultivationConfig.maxCapacity(PouchCategory.PILL), 1, 1, realms);
        List<Component> display = new ArrayList<>();
        tabLow.getItem().appendHoverText(tabLow, helper.getLevel(), display,
                TooltipFlag.NORMAL);
        if (hasTranslatable(display, "item.minecraft.bundle.fullness")
                || !hasTranslatableArg(display,
                        "gui.dragonminez_cultivation.tooltip.pouchCapacity", "0")
                || !hasTranslatableArg(display,
                        "gui.dragonminez_cultivation.tooltip.pouchCapacity",
                        String.valueOf(floorCap))) {
            throw new IllegalStateException("a stamped pouch must report its derived"
                    + " floor " + floorCap + " without the vanilla 64 line, got "
                    + display);
        }
        display.clear();
        plain.getItem().appendHoverText(plain, helper.getLevel(), display,
                TooltipFlag.NORMAL);
        int configCap = CultivationConfig.maxCapacity(PouchCategory.BEAN)
                + CultivationConfig.maxCapacity(PouchCategory.PILL);
        if (hasTranslatable(display, "item.minecraft.bundle.fullness")
                || !hasTranslatableArg(display,
                        "gui.dragonminez_cultivation.tooltip.pouchCapacity",
                        String.valueOf(configCap))) {
            throw new IllegalStateException("an unstamped pouch must report the config"
                    + " ceiling " + configCap + ", got " + display);
        }

        // A71: ONE shared ceiling for every category of the three
        // pouches, and it must reach past 64.
        int shared = CultivationConfig.maxCapacity(PouchCategory.PILL);
        if (shared <= 64) {
            throw new IllegalStateException("the shared pouch ceiling must exceed 64"
                    + " (canon A71), got " + shared);
        }
        for (PouchCategory category : PouchCategory.values()) {
            if (CultivationConfig.maxCapacity(category) != shared) {
                throw new IllegalStateException("every pouch category must share the"
                        + " one A71 ceiling " + shared + ", but " + category
                        + " reads " + CultivationConfig.maxCapacity(category));
            }
        }

        // Beyond64: two clicks carry a pill pouch past vanilla's 64-
        // weight bundle total - the bypass the ruling exists for.
        ItemStack beyond = new ItemStack(Items.POUCH_PILL.get());
        Slot firstBatch = slotWith(new ItemStack(Items.PILL.get(), 64));
        beyond.overrideStackedOnOther(firstBatch, ClickAction.SECONDARY, player);
        Slot secondBatch = slotWith(new ItemStack(Items.PILL.get(), 10));
        beyond.overrideStackedOnOther(secondBatch, ClickAction.SECONDARY, player);
        int held = Math.min(74, shared);
        if (held <= 64 || storedCount(beyond) != held
                || !secondBatch.getItem().isEmpty()) {
            throw new IllegalStateException("a pouch must accept more than 64 items"
                    + " (A71), stored=" + storedCount(beyond)
                    + " slot=" + secondBatch.getItem());
        }
        display.clear();
        beyond.getItem().appendHoverText(beyond, helper.getLevel(), display,
                TooltipFlag.NORMAL);
        if (!hasTranslatableArg(display,
                "gui.dragonminez_cultivation.tooltip.pouchCapacity",
                String.valueOf(held))) {
            throw new IllegalStateException("the capacity line must report the past-64"
                    + " hold " + held + ", got " + display);
        }

        // The knob itself stores past-64 values (A71's range): Forge
        // exposes no public range getter, so pin the behaviour - write
        // a non-default past-64 value through the spec and read it back.
        try {
            Field knobField = CultivationConfig.class
                    .getDeclaredField("MAX_POUCH_CAPACITY");
            knobField.setAccessible(true);
            ForgeConfigSpec.IntValue knob =
                    (ForgeConfigSpec.IntValue) knobField.get(null);
            int wasKnob = knob.get();
            try {
                knob.set(512);
                if (knob.get() != 512) {
                    throw new IllegalStateException("the shared knob must store past-64"
                            + " values (A71 range), got " + knob.get());
                }
            } finally {
                knob.set(wasKnob);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("the shared pouch knob must be reflectable",
                    e);
        }
        helper.succeed();
    }

    /**
     * The tab matrices (canons A11, A12, A46, A47, A50, A54, A55):
     * every family x the unified ladder's 12 realms x the FULL grade
     * band (A55 retired A22's kept {1,9} filter), each row stamped
     * with that family's vocabulary at maximum purity/class plus the
     * realm+grade-derived capacity (A46.2), and the stamped rows
     * carrying the A50.3 combined realm/grade line in its segment
     * colours (A47), with herb names class-free (A50.4a). Seeds stay
     * plain (A54.4), the herb matrix holds the SpiritSpecies set only
     * (A61 reversed the pack-crop expansion), and the five category
     * tabs each show only their own family and chain in the A55 order.
     */
    @GameTest(template = "empty")
    public static void tab_matrices_shape(GameTestHelper helper) {
        int physical = RealmLadderManager.INSTANCE.requireLadder(Track.PHYSICAL)
                .tiers().size();
        int energy = RealmLadderManager.INSTANCE.requireLadder(Track.ENERGY)
                .tiers().size();
        int spiritual = RealmLadderManager.INSTANCE.requireLadder(Track.SPIRITUAL)
                .tiers().size();
        // A55: one ladder everywhere (12 realms) and the FULL grade
        // band - A22's kept floor/ceiling filter is superseded.
        int grades = TabMatrix.GRADE_MAX - TabMatrix.GRADE_MIN + 1;

        // A41/A53 + the senzu follow-up: meditation spans all three
        // paths and the senzu pill its three type-mirrored ladders -
        // both axes x the full grade band (A55).
        List<ItemStack> pills = TabMatrix.pills();
        int expectedPills = 2 * (physical + energy + spiritual) * grades;
        // oil_ki -> energy, oil_demonic -> physical (A37.1).
        List<ItemStack> oils = TabMatrix.oils();
        int expectedOils = (energy + physical) * grades;
        // A55: cores and herbs split into their own matrices; the core
        // adds the bloodline axis - five classes per realm x grade cell.
        List<ItemStack> cores = TabMatrix.cores();
        int expectedCores = SpiritRoll.BLOODLINE_CLASSES.size() * energy * grades;
        // A54.4: the seed species leave the x12x9 product - one plain
        // row each, carrying neither realm nor grade.
        int seedCount = (int) SpiritSpecies.ALL.stream()
                .filter(SpiritSpecies.Entry::seed).count();
        List<ItemStack> herbs = TabMatrix.herbs();
        int expectedHerbs = (SpiritSpecies.ALL.size() - seedCount) * energy * grades
                + seedCount;
        int pouchCount = ourItemCount("pouch_");
        List<ItemStack> pouches = TabMatrix.pouches();
        int expectedPouches = pouchCount * spiritual * grades * 2;
        // A62: the eight textured crops x ladder x grade; A63: the
        // spirit materials run the SAME ladder over the sources this
        // environment carries (IE's rows only when IE is loaded).
        List<ItemStack> essence = TabMatrix.essence();
        int expectedEssence = SpiritSpecies.ESSENCE_CROPS.size()
                * energy * grades;
        int sourceCount = SpiritSources.available().size();
        List<ItemStack> ores = TabMatrix.spiritOres();
        int expectedOres = sourceCount * energy * grades;
        List<ItemStack> ingots = TabMatrix.spiritIngots();
        int expectedIngots = sourceCount * energy * grades;

        if (pills.size() != expectedPills || oils.size() != expectedOils
                || cores.size() != expectedCores || herbs.size() != expectedHerbs
                || pouches.size() != expectedPouches
                || essence.size() != expectedEssence
                || ores.size() != expectedOres
                || ingots.size() != expectedIngots) {
            throw new IllegalStateException("matrix sizes must be " + expectedPills + "/"
                    + expectedOils + "/" + expectedCores + "/" + expectedHerbs + "/"
                    + expectedPouches + "/" + expectedEssence + "/" + expectedOres
                    + "/" + expectedIngots + ", got " + pills.size() + "/" + oils.size()
                    + "/" + cores.size() + "/" + herbs.size() + "/" + pouches.size()
                    + "/" + essence.size() + "/" + ores.size() + "/" + ingots.size());
        }
        if (sourceCount < 1) {
            throw new IllegalStateException("vanilla sources must always be"
                    + " available, got " + sourceCount);
        }

        // A55: the full grade band is really present - one cell of the
        // pill matrix carries every grade exactly once.
        boolean[] seenGrade = new boolean[TabMatrix.GRADE_MAX + 1];
        int distinctGrades = 0;
        for (ItemStack row : pills) {
            CompoundTag rowTag = row.getTag();
            if (rowTag != null
                    && "body".equals(rowTag.getString(PillItem.TAG_PILL_PATH))
                    && rowTag.getInt(PouchTags.PILL_REALM) == 1) {
                int cellGrade = rowTag.getInt(AlchemyTintHelper.TAG_SPIRIT_RANK);
                if (cellGrade >= TabMatrix.GRADE_MIN
                        && cellGrade <= TabMatrix.GRADE_MAX
                        && !seenGrade[cellGrade]) {
                    seenGrade[cellGrade] = true;
                    distinctGrades++;
                }
            }
        }
        if (distinctGrades != grades) {
            throw new IllegalStateException("one pill cell must carry all " + grades
                    + " grades exactly once, got " + distinctGrades);
        }

        CompoundTag pillTag = pills.get(0).getTag();
        int pillGrade = pillTag == null ? -1
                : pillTag.getInt(AlchemyTintHelper.TAG_SPIRIT_RANK);
        if (pillTag == null || pillTag.getFloat(AlchemyTintHelper.TAG_PURITY) != 1.0F
                || pillGrade < TabMatrix.GRADE_MIN || pillGrade > TabMatrix.GRADE_MAX
                || pillTag.getInt(PouchTags.PILL_REALM) < 1) {
            throw new IllegalStateException("pill rows must stamp an in-band grade,"
                    + " purity 1.0 and the realm tier, got " + pillTag);
        }
        // A41/A53: meditation rows carry BOTH keys; senzu rows carry
        // THEIR axis instead - senzu_type + pill_type=senzu, never
        // pill_path (the tint maps the type onto the path axis).
        for (ItemStack row : pills) {
            CompoundTag tag = row.getTag();
            if (row.getItem() == Items.PILL_SENZU.get()) {
                if (tag == null || SenzuPillItem.typeOf(row) == null
                        || !PillItem.TYPE_SENZU.equals(
                                tag.getString(PillItem.TAG_PILL_TYPE))
                        || !tag.getString(PillItem.TAG_PILL_PATH).isEmpty()) {
                    throw new IllegalStateException("senzu matrix rows must stamp"
                            + " senzu_type + pill_type=senzu and no pill_path, got "
                            + tag);
                }
            } else if (tag == null
                    || tag.getString(PillItem.TAG_PILL_PATH).isEmpty()
                    || !PillItem.TYPE_MEDITATION.equals(
                            tag.getString(PillItem.TAG_PILL_TYPE))) {
                throw new IllegalStateException("meditation pill rows must"
                        + " stamp pill_path and pill_type=meditation, got "
                        + tag);
            }
        }
        CompoundTag oilTag = oils.get(0).getTag();
        if (oilTag == null || oilTag.getFloat(AlchemyTintHelper.TAG_PURITY) != 1.0F
                || oilTag.getInt(PouchTags.PILL_REALM) < 1) {
            throw new IllegalStateException("oil rows must stamp purity 1.0 and the"
                    + " realm tier, got " + oilTag);
        }

        CompoundTag materialTag = null;
        for (ItemStack row : herbs) {
            CompoundTag tag = row.getTag();
            if (tag != null && tag.contains(SpiritStamps.SOURCE_SPECIES)) {
                materialTag = tag;
                break;
            }
        }
        int grade = materialTag == null ? -1 : materialTag.getInt(SpiritStamps.GRADE);
        if (materialTag == null || grade < TabMatrix.GRADE_MIN
                || grade > TabMatrix.GRADE_MAX
                || !TabMatrix.TOP_BLOODLINE_CLASS.equals(
                        materialTag.getString(SpiritStamps.BLOODLINE_CLASS))
                || materialTag.getInt(SpiritStamps.REALM_STAGE) < 1
                || materialTag.getInt(SpiritStamps.REALM_STAGE) > energy
                || materialTag.getFloat(SpiritStamps.ENERGY_DENSITY) != 1.0F
                || Math.abs(materialTag.getFloat(SpiritStamps.ENERGY_AMOUNT)
                        - 100.0F * grade) > 1.0E-6F) {
            throw new IllegalStateException("material rows must carry issue #2's stamps at"
                    + " top-of-band values, got " + materialTag);
        }

        CompoundTag coreTag = cores.isEmpty() ? null : cores.get(0).getTag();
        int coreGrade = coreTag == null ? -1 : coreTag.getInt(SpiritStamps.GRADE);
        String bloodline = coreTag == null ? ""
                : coreTag.getString(SpiritStamps.BLOODLINE_CLASS);
        if (coreTag == null || !SpiritRoll.BLOODLINE_CLASSES.contains(bloodline)
                || coreGrade < TabMatrix.GRADE_MIN || coreGrade > TabMatrix.GRADE_MAX
                || coreTag.getInt(SpiritStamps.REALM_STAGE) < 1
                || coreTag.getInt(SpiritStamps.REALM_STAGE) > energy) {
            throw new IllegalStateException("beast core rows must carry a bloodline x"
                    + " realm x grade stamp, got " + coreTag);
        }

        for (ItemStack row : pouches) {
            CompoundTag tag = row.getTag();
            int pouchGrade = tag == null ? -1 : tag.getInt(AlchemyTintHelper.TAG_POUCH_GRADE);
            String infusion = tag == null ? "" : tag.getString(AlchemyTintHelper.TAG_INFUSION_TYPE);
            if (pouchGrade < TabMatrix.GRADE_MIN || pouchGrade > TabMatrix.GRADE_MAX
                    || !("KI".equals(infusion) || AlchemyTintHelper.INFUSION_DEMONIC.equals(infusion))
                    || tag.getInt(PouchTags.POUCH_REALM) < 1) {
                throw new IllegalStateException("pouch rows must stamp grade, infusion and"
                        + " the realm tier, got " + tag);
            }
            // A46.2: each held category stamps the realm+grade-derived
            // cap (bounded by config) - never the flat config fallback;
            // unstamped pouches keep reading config (caps_and_extract).
            ResourceLocation rowId = BuiltInRegistries.ITEM.getKey(row.getItem());
            PouchKind kind = PouchKind.of(rowId.toString()).orElseThrow(
                    () -> new IllegalStateException("pouch row without a kind: " + rowId));
            for (PouchCategory category : kind.categories()) {
                int configMax = CultivationConfig.maxCapacity(category);
                int derived = PouchKind.derivedCapacity(configMax,
                        tag.getInt(PouchTags.POUCH_REALM), pouchGrade, spiritual);
                if (derived > configMax
                        || tag.getInt(PouchTags.maxKey(category)) != derived
                        || tag.getInt(PouchTags.currentKey(category)) != derived) {
                    throw new IllegalStateException("pouch rows must stamp the derived cap "
                            + derived + " for " + category + ", got max="
                            + tag.getInt(PouchTags.maxKey(category)) + " current="
                            + tag.getInt(PouchTags.currentKey(category)));
                }
            }
        }

        // A54.4: seed rows are PLAIN - one row per seed, neither realm
        // nor grade stamped, no realm/grade lines, COMMON rarity (A16).
        List<String> seedPaths = SpiritSpecies.ALL.stream()
                .filter(SpiritSpecies.Entry::seed)
                .map(entry -> SpiritSpecies.spiritPath(entry.id()))
                .toList();
        int plainRows = 0;
        for (ItemStack row : herbs) {
            if (row.hasTag()) {
                continue;
            }
            plainRows++;
            String path = BuiltInRegistries.ITEM.getKey(row.getItem()).getPath();
            if (!seedPaths.contains(path)) {
                throw new IllegalStateException("only seed rows may be plain"
                        + " (A54.4), got a blank " + path);
            }
            List<Component> seedLines = new ArrayList<>();
            row.getItem().appendHoverText(row, helper.getLevel(), seedLines,
                    TooltipFlag.NORMAL);
            if (hasTranslatable(seedLines,
                    "gui.dragonminez_cultivation.tooltip.stampedRealm")
                    || hasTranslatable(seedLines,
                    "gui.dragonminez_cultivation.tooltip.stampedGrade")) {
                throw new IllegalStateException("a plain seed row must show no"
                        + " realm/grade lines, got " + seedLines);
            }
            if (row.getItem().getRarity(row) != Rarity.COMMON) {
                throw new IllegalStateException("an unstamped seed must read"
                        + " COMMON rarity (A16), got " + row.getItem().getRarity(row));
            }
        }
        if (plainRows != seedCount) {
            throw new IllegalStateException("the matrix must carry exactly " + seedCount
                    + " plain seed rows, got " + plainRows);
        }

        // A55: five category tabs, each showing only its own family.
        CreativeModeTab.ItemDisplayParameters params =
                new CreativeModeTab.ItemDisplayParameters(
                        FeatureFlags.DEFAULT_FLAGS, true,
                        helper.getLevel().registryAccess());

        CreativeModeTab coresTab = Items.BEAST_CORES_TAB.get();
        coresTab.buildContents(params);
        for (ItemStack shown : coresTab.getDisplayItems()) {
            String path = BuiltInRegistries.ITEM.getKey(shown.getItem()).getPath();
            if (!"beast_core".equals(path) || shown.getTag() == null
                    || !shown.getTag().contains(SpiritStamps.REALM_STAGE)) {
                throw new IllegalStateException("the Beast Cores tab must show only"
                        + " stamped cores, found " + path + " " + shown);
            }
        }

        CreativeModeTab herbsTab = Items.SPIRIT_HERBS_TAB.get();
        herbsTab.buildContents(params);
        for (ItemStack shown : herbsTab.getDisplayItems()) {
            String path = BuiltInRegistries.ITEM.getKey(shown.getItem()).getPath();
            boolean seed = seedPaths.contains(path);
            // A61: SpiritSpecies set only; A67 machines ride as PLAIN
            // rows (tab-home FLAGGED; id tiebreak puts them before the
            // seeds), so the stamp pin below skips them.
            boolean machine = path.startsWith("alchemy_");
            if (!(seed || machine || path.startsWith("spirit_"))) {
                throw new IllegalStateException("the Spirit Herbs tab must show only"
                        + " DMZ spirit items and A67 machines, found " + path);
            }
            if (machine) {
                continue;
            }
            if (seed ? shown.hasTag()
                    : (shown.getTag() == null
                            || !shown.getTag().contains(SpiritStamps.REALM_STAGE))) {
                throw new IllegalStateException("herb rows must be stamped and seed"
                        + " rows plain (A54.4), found " + path + " " + shown.getTag());
            }
        }

        CreativeModeTab pillsTab = Items.PILLS_TAB.get();
        pillsTab.buildContents(params);
        boolean blankPill = false;
        boolean blankSenzu = false;
        for (ItemStack shown : pillsTab.getDisplayItems()) {
            String path = BuiltInRegistries.ITEM.getKey(shown.getItem()).getPath();
            if (!"pill".equals(path) && !path.startsWith("pill_")) {
                throw new IllegalStateException("the Pills tab must show only pill"
                        + " items (A55 split the oils off), found " + path);
            }
            if (!shown.hasTag()) {
                blankPill |= "pill".equals(path);
                blankSenzu |= "pill_senzu".equals(path);
            }
        }
        if (!blankPill || !blankSenzu) {
            throw new IllegalStateException("pills keep their blank rows (A24"
                    + " asymmetry), blankPill=" + blankPill + " senzu=" + blankSenzu);
        }

        CreativeModeTab oilsTab = Items.OILS_TAB.get();
        oilsTab.buildContents(params);
        for (ItemStack shown : oilsTab.getDisplayItems()) {
            String path = BuiltInRegistries.ITEM.getKey(shown.getItem()).getPath();
            if (!path.startsWith("oil_") || shown.getTag() == null
                    || !shown.getTag().contains(AlchemyTintHelper.TAG_PILL_REALM)) {
                throw new IllegalStateException("the Oils tab must show only stamped"
                        + " oil rows (A24), found " + path + " " + shown);
            }
        }

        CreativeModeTab essenceTab = Items.LIQUID_ESSENCE_TAB.get();
        essenceTab.buildContents(params);
        List<String> cropIds = SpiritSpecies.ESSENCE_CROPS.stream()
                .map(SpiritSpecies.Entry::id).toList();
        for (ItemStack shown : essenceTab.getDisplayItems()) {
            String path = BuiltInRegistries.ITEM.getKey(shown.getItem()).getPath();
            CompoundTag tag = shown.getTag();
            if (!"liquid_essence".equals(path) || tag == null
                    || !tag.contains(SpiritStamps.REALM_STAGE)
                    || !tag.contains(SpiritStamps.GRADE)
                    || !tag.contains(SpiritStamps.SOURCE_SPECIES)) {
                throw new IllegalStateException("the Liquid Essence tab must show"
                        + " only stamped essence rows (A62/A24), found " + path
                        + " " + tag);
            }
            if (!cropIds.contains(tag.getString(SpiritStamps.SOURCE_SPECIES))) {
                throw new IllegalStateException("an essence row must carry one of"
                        + " the eight textured crops (A62.1: never senzu), got "
                        + tag.getString(SpiritStamps.SOURCE_SPECIES));
            }
            // A62: generic name, no bloodline class riding along (A25
            // would prefix the stack from it).
            if (tag.contains(SpiritStamps.BLOODLINE_CLASS)
                    || !"Liquid Essence".equals(shown.getHoverName().getString())) {
                throw new IllegalStateException("essence rows must stay"
                        + " class-free and named Liquid Essence, got tag "
                        + tag + " name " + shown.getHoverName().getString());
            }
        }

        List<String> availableSources = SpiritSources.available().stream()
                .map(SpiritSources.Entry::id).toList();
        List<String> sortedSources = availableSources.stream().sorted().toList();
        CreativeModeTab oresTab = Items.SPIRIT_ORES_TAB.get();
        oresTab.buildContents(params);
        for (ItemStack shown : oresTab.getDisplayItems()) {
            String path = BuiltInRegistries.ITEM.getKey(shown.getItem()).getPath();
            CompoundTag tag = shown.getTag();
            if (!"spirit_ore".equals(path) || tag == null
                    || !tag.contains(SpiritStamps.REALM_STAGE)
                    || !availableSources.contains(
                            tag.getString(SpiritSources.STAMP))) {
                throw new IllegalStateException("the Spirit Ores tab must show"
                        + " only stamped rows over AVAILABLE sources (A63:"
                        + " an absent optional mod has no rows), found " + path
                        + " " + tag);
            }
            if (tag.contains(SpiritStamps.BLOODLINE_CLASS)) {
                throw new IllegalStateException("spirit ore rows must not carry"
                        + " a bloodline class, got " + tag);
            }
        }

        CreativeModeTab ingotsTab = Items.SPIRIT_INGOTS_TAB.get();
        ingotsTab.buildContents(params);
        for (ItemStack shown : ingotsTab.getDisplayItems()) {
            String path = BuiltInRegistries.ITEM.getKey(shown.getItem()).getPath();
            CompoundTag tag = shown.getTag();
            if (!"spirit_ingot".equals(path) || tag == null
                    || !tag.contains(SpiritStamps.REALM_STAGE)
                    || !availableSources.contains(
                            tag.getString(SpiritSources.STAMP))) {
                throw new IllegalStateException("the Spirit Ingots tab must show"
                        + " only stamped rows over available sources, found "
                        + path + " " + tag);
            }
            if (tag.contains(SpiritStamps.BLOODLINE_CLASS)) {
                throw new IllegalStateException("spirit ingot rows must not carry"
                        + " a bloodline class, got " + tag);
            }
        }
        // A76: every ore/ingot row names its counterpart VERBATIM
        // (including IE's "Raw Bauxite"/"Aluminium Ingot" spellings);
        // the NBT stamps are the only stack distinction.
        Map<String, String> oreNames = Map.of(
                "iron", "Raw Iron", "gold", "Raw Gold",
                "copper", "Raw Copper", "lead", "Raw Lead",
                "silver", "Raw Silver", "uranium", "Raw Uranium",
                "aluminum", "Raw Bauxite", "nickel", "Raw Nickel");
        Map<String, String> ingotNames = Map.of(
                "iron", "Iron Ingot", "gold", "Gold Ingot",
                "copper", "Copper Ingot", "lead", "Lead Ingot",
                "silver", "Silver Ingot", "uranium", "Uranium Ingot",
                "aluminum", "Aluminium Ingot", "nickel", "Nickel Ingot");
        requireCounterpartNames(oresTab.getDisplayItems(), oreNames,
                availableSources, "Spirit Ores");
        requireCounterpartNames(ingotsTab.getDisplayItems(), ingotNames,
                availableSources, "Spirit Ingots");

        // The IE gate: without Immersive Engineering its sources are
        // simply absent from both ladders (canon A63, the Apotheosis
        // gem-pouch pattern).
        if (ModList.get().isLoaded("immersiveengineering")
                != availableSources.stream().anyMatch(id -> id.startsWith("ie_"))) {
            throw new IllegalStateException("IE sources must appear iff"
                    + " Immersive Engineering is loaded, sources="
                    + availableSources);
        }

        CreativeModeTab pouchesTab = Items.POUCHES_TAB.get();
        pouchesTab.buildContents(params);
        boolean pouchShown = false;
        int backpackRows = 0;
        for (ItemStack shown : pouchesTab.getDisplayItems()) {
            String path = BuiltInRegistries.ITEM.getKey(shown.getItem()).getPath();
            boolean backpack = "spatial_backpack".equals(path);
            if (!path.startsWith("pouch_") && !backpack) {
                throw new IllegalStateException("the Pouches tab must show only"
                        + " pouches and the backpack (A55), found " + path);
            }
            pouchShown |= path.startsWith("pouch_");
            if (backpack) {
                backpackRows++;
                // A60.2: the spread carries the pouch tint keys; max_storage
                // stays M4b's stamp (the wrapper keeps SBP sizing until then).
                if (shown.getTag() == null
                        || !shown.getTag().contains(AlchemyTintHelper.TAG_POUCH_REALM)
                        || !shown.getTag().contains(AlchemyTintHelper.TAG_POUCH_GRADE)
                        || shown.getTag().getString(
                                AlchemyTintHelper.TAG_INFUSION_TYPE).isEmpty()) {
                    throw new IllegalStateException("backpack rows must carry the"
                            + " pouch tint keys (A60.2), got " + shown.getTag());
                }
            } else if (shown.getTag() == null
                    || !shown.getTag().contains(AlchemyTintHelper.TAG_POUCH_GRADE)) {
                throw new IllegalStateException("pouch rows must all be stamped (A24),"
                        + " found a blank " + path);
            }
        }
        if (!pouchShown) {
            throw new IllegalStateException("the Pouches tab must still show the pouches");
        }
        if ((backpackRows > 0) != Items.SPATIAL_BACKPACK.isPresent()) {
            throw new IllegalStateException("the spatial backpack rows must show iff"
                    + " Sophisticated Backpacks is loaded, rows=" + backpackRows);
        }
        if (Items.SPATIAL_BACKPACK.isPresent()) {
            // A60.2: the full spread (both infusions x ladder x grades)
            // and the renamed display name.
            if (backpackRows != 2 * spiritual * grades) {
                throw new IllegalStateException("the backpack spread must be 2 x "
                        + spiritual + " x " + grades + " rows, got " + backpackRows);
            }
            for (ItemStack shown : pouchesTab.getDisplayItems()) {
                if (!"spatial_backpack".equals(
                        BuiltInRegistries.ITEM.getKey(shown.getItem()).getPath())) {
                    continue;
                }
                if (!"Spatial Backpack".equals(shown.getHoverName().getString())) {
                    throw new IllegalStateException("the backpack must be named"
                            + " Spatial Backpack (A60.2), got "
                            + shown.getHoverName().getString());
                }
                break;
            }
        }

        // A60.1: every tab's rows follow the family sort - the walk
        // pins every step, the ends pin the extremes.
        requireTabOrder(coresTab.getDisplayItems(), TabMatrix.CORES_ORDER,
                "Beast Cores");
        requireTabOrder(herbsTab.getDisplayItems(), TabMatrix.HERBS_ORDER,
                "Spirit Herbs");
        requireTabOrder(pillsTab.getDisplayItems(), TabMatrix.PILL_ORDER, "Pills");
        requireTabOrder(oilsTab.getDisplayItems(), TabMatrix.OILS_ORDER, "Oils");
        requireTabOrder(essenceTab.getDisplayItems(), TabMatrix.ESSENCE_ORDER,
                "Liquid Essence");
        requireTabOrder(oresTab.getDisplayItems(), TabMatrix.ORES_ORDER,
                "Spirit Ores");
        requireTabOrder(ingotsTab.getDisplayItems(), TabMatrix.INGOTS_ORDER,
                "Spirit Ingots");
        requireTabOrder(pouchesTab.getDisplayItems(), TabMatrix.POUCHES_ORDER,
                "Pouches");

        // A63: the new tabs open on realm1/grade1 (species/source
        // tiebreak) and close on the ladder's top cell.
        ItemStack firstEssence = firstStamped(essenceTab.getDisplayItems());
        CompoundTag essenceFirstTag = firstEssence == null ? null : firstEssence.getTag();
        if (essenceFirstTag == null || firstEssence.getItem() != Items.LIQUID_ESSENCE.get()
                || essenceFirstTag.getInt(SpiritStamps.REALM_STAGE) != 1
                || essenceFirstTag.getInt(SpiritStamps.GRADE) != 1
                || !"aura_lily".equals(
                        essenceFirstTag.getString(SpiritStamps.SOURCE_SPECIES))) {
            throw new IllegalStateException("the Liquid Essence tab must open with"
                    + " the aura_lily realm1 grade1 row, got " + essenceFirstTag);
        }
        ItemStack lastEssence = lastStamped(essenceTab.getDisplayItems());
        CompoundTag essenceLastTag = lastEssence == null ? null : lastEssence.getTag();
        if (essenceLastTag == null
                || essenceLastTag.getInt(SpiritStamps.REALM_STAGE) != energy
                || essenceLastTag.getInt(SpiritStamps.GRADE) != TabMatrix.GRADE_MAX
                || !"zenkai_lotus".equals(
                        essenceLastTag.getString(SpiritStamps.SOURCE_SPECIES))) {
            throw new IllegalStateException("the Liquid Essence tab must close with"
                    + " the zenkai_lotus realm" + energy + " grade"
                    + TabMatrix.GRADE_MAX + " cell, got " + essenceLastTag);
        }
        requireTabOpenClose(oresTab.getDisplayItems(),
                sortedSources.get(0), sortedSources.get(sortedSources.size() - 1),
                energy, "Spirit Ores");
        requireTabOpenClose(ingotsTab.getDisplayItems(),
                sortedSources.get(0), sortedSources.get(sortedSources.size() - 1),
                energy, "Spirit Ingots");

        ItemStack firstCore = firstStamped(coresTab.getDisplayItems());
        CompoundTag coreFirstTag = firstCore == null ? null : firstCore.getTag();
        if (coreFirstTag == null
                || !"mortal".equals(
                        coreFirstTag.getString(SpiritStamps.BLOODLINE_CLASS))
                || coreFirstTag.getInt(SpiritStamps.REALM_STAGE) != 1
                || coreFirstTag.getInt(SpiritStamps.GRADE) != 1) {
            throw new IllegalStateException("the Beast Cores tab must open with"
                    + " mortal/realm1/grade1, got " + coreFirstTag);
        }
        ItemStack lastCore = lastStamped(coresTab.getDisplayItems());
        CompoundTag coreLastTag = lastCore == null ? null : lastCore.getTag();
        if (coreLastTag == null
                || !"divine".equals(
                        coreLastTag.getString(SpiritStamps.BLOODLINE_CLASS))
                || coreLastTag.getInt(SpiritStamps.REALM_STAGE) != energy
                || coreLastTag.getInt(SpiritStamps.GRADE) != TabMatrix.GRADE_MAX) {
            throw new IllegalStateException("the Beast Cores tab must close with"
                    + " divine/realm" + energy + "/grade" + TabMatrix.GRADE_MAX
                    + ", got " + coreLastTag);
        }

        ItemStack firstPill = firstStamped(pillsTab.getDisplayItems());
        CompoundTag pillFirstTag = firstPill == null ? null : firstPill.getTag();
        if (pillFirstTag == null || firstPill.getItem() != Items.PILL.get()
                || !"body".equals(pillFirstTag.getString(PillItem.TAG_PILL_PATH))
                || pillFirstTag.getInt(PouchTags.PILL_REALM) != 1
                || pillFirstTag.getInt(PouchTags.SPIRIT_RANK) != 1) {
            throw new IllegalStateException("the Pills tab must open with the"
                    + " meditation body realm1 grade1 row, got " + pillFirstTag);
        }
        ItemStack lastPill = lastStamped(pillsTab.getDisplayItems());
        CompoundTag pillLastTag = lastPill == null ? null : lastPill.getTag();
        if (pillLastTag == null || lastPill.getItem() != Items.PILL_SENZU.get()
                || !"stamina".equals(
                        pillLastTag.getString(SenzuPillItem.TAG_SENZU_TYPE))
                || pillLastTag.getInt(PouchTags.PILL_REALM) != spiritual
                || pillLastTag.getInt(PouchTags.SPIRIT_RANK) != TabMatrix.GRADE_MAX) {
            throw new IllegalStateException("the Pills tab must close with the senzu"
                    + " stamina top cell, got " + pillLastTag);
        }

        ItemStack firstOil = firstStamped(oilsTab.getDisplayItems());
        CompoundTag oilFirstTag = firstOil == null ? null : firstOil.getTag();
        if (oilFirstTag == null || firstOil.getItem() != Items.OIL_DEMONIC.get()
                || oilFirstTag.getInt(PouchTags.PILL_REALM) != 1
                || oilFirstTag.getInt(PouchTags.SPIRIT_RANK) != 1) {
            throw new IllegalStateException("the Oils tab must open with the demonic"
                    + " realm1 grade1 row (physical path first), got " + oilFirstTag);
        }
        ItemStack lastOil = lastStamped(oilsTab.getDisplayItems());
        CompoundTag oilLastTag = lastOil == null ? null : lastOil.getTag();
        if (oilLastTag == null || lastOil.getItem() != Items.OIL_KI.get()
                || oilLastTag.getInt(PouchTags.PILL_REALM) != energy
                || oilLastTag.getInt(PouchTags.SPIRIT_RANK) != TabMatrix.GRADE_MAX) {
            throw new IllegalStateException("the Oils tab must close with the ki"
                    + " top cell, got " + oilLastTag);
        }

        // A67: machines are plain rows and the id tiebreak sorts
        // alchemy_* before spirit_* - the tab opens with the machines,
        // then the blue seed; the pin walks that prefix untagged.
        List<ItemStack> herbDisplay =
                new ArrayList<>(herbsTab.getDisplayItems());
        String[] herbOpenWith = {"alchemy_blast_furnace", "alchemy_furnace",
                "alchemy_smoker", "spirit_senzu_bean_seeds_blue"};
        for (int i = 0; i < herbOpenWith.length; i++) {
            if (i >= herbDisplay.size()) {
                throw new IllegalStateException("the Spirit Herbs tab must"
                        + " open with " + herbOpenWith.length + " plain rows,"
                        + " got " + herbDisplay.size());
            }
            ItemStack row = herbDisplay.get(i);
            String rowPath = BuiltInRegistries.ITEM.getKey(row.getItem()).getPath();
            if (!herbOpenWith[i].equals(rowPath) || row.hasTag()) {
                throw new IllegalStateException("the Spirit Herbs tab must open with the"
                        + " plain " + herbOpenWith[i] + " row, got " + row);
            }
        }
        ItemStack lastHerb = lastStamped(herbsTab.getDisplayItems());
        CompoundTag herbLastTag = lastHerb == null ? null : lastHerb.getTag();
        if (herbLastTag == null
                || herbLastTag.getInt(SpiritStamps.REALM_STAGE) != energy
                || herbLastTag.getInt(SpiritStamps.GRADE) != TabMatrix.GRADE_MAX) {
            throw new IllegalStateException("the Spirit Herbs tab must close with the"
                    + " realm" + energy + " grade" + TabMatrix.GRADE_MAX
                    + " cell, got " + herbLastTag);
        }
        if (lastHerb == null || !DragonMineZCultivation.MOD_ID.equals(
                BuiltInRegistries.ITEM.getKey(lastHerb.getItem()).getNamespace())) {
            throw new IllegalStateException("the Spirit Herbs tab must close on a DMZ"
                    + " spirit item (A61 - no foreign crop may sort last), got "
                    + lastHerb);
        }

        ItemStack firstPouch = firstStamped(pouchesTab.getDisplayItems());
        CompoundTag pouchFirstTag = firstPouch == null ? null : firstPouch.getTag();
        if (pouchFirstTag == null || firstPouch.getItem() != Items.POUCH_MATERIALS.get()
                || !PouchTags.INFUSION_DEMONIC.equals(
                        pouchFirstTag.getString(AlchemyTintHelper.TAG_INFUSION_TYPE))
                || pouchFirstTag.getInt(PouchTags.POUCH_REALM) != 1
                || pouchFirstTag.getInt(PouchTags.POUCH_GRADE) != 1) {
            throw new IllegalStateException("the Pouches tab must open with the"
                    + " pouch_materials demonic realm1 grade1 row (id tiebreak),"
                    + " got " + pouchFirstTag);
        }
        ItemStack lastPouch = lastStamped(pouchesTab.getDisplayItems());
        CompoundTag pouchLastTag = lastPouch == null ? null : lastPouch.getTag();
        if (pouchLastTag == null
                || !PouchTags.INFUSION_KI.equals(
                        pouchLastTag.getString(AlchemyTintHelper.TAG_INFUSION_TYPE))
                || pouchLastTag.getInt(PouchTags.POUCH_REALM) != spiritual
                || pouchLastTag.getInt(PouchTags.POUCH_GRADE) != TabMatrix.GRADE_MAX) {
            throw new IllegalStateException("the Pouches tab must close with the ki"
                    + " top cell, got " + pouchLastTag);
        }
        if (Items.SPATIAL_BACKPACK.isPresent()
                && !"spatial_backpack".equals(
                        BuiltInRegistries.ITEM.getKey(lastPouch.getItem()).getPath())) {
            throw new IllegalStateException("with SBP loaded the Pouches tab must"
                    + " close on the backpack's ki top cell, got " + lastPouch);
        }

        // A24/A47/A50.3: every stamped family shows the ONE combined
        // line - realm segment in its realm colour, grade segment in
        // the grade ramp colour; herb names stay class-free (A50.4a).
        Item herb = Items.spiritItem(SpiritSpecies.ALL.get(0).id()).orElseThrow();
        requireRealmGradeLines(rowAt(cores, Items.BEAST_CORE.get(),
                SpiritStamps.REALM_STAGE, 1, SpiritStamps.GRADE, 1),
                helper, Track.ENERGY, "beast core rows");
        requireRealmGradeLines(rowAt(herbs, herb,
                SpiritStamps.REALM_STAGE, 1, SpiritStamps.GRADE, 1),
                helper, Track.ENERGY, "spirit herb rows");
        requireRealmGradeLines(pillRow(pills, "body", 1, 1),
                helper, Track.PHYSICAL, "body pill rows");
        requireRealmGradeLines(pillRow(pills, "ki", 1, 1),
                helper, Track.ENERGY, "ki pill rows");
        requireRealmGradeLines(pillRow(pills, "spirit", 1, 1),
                helper, Track.SPIRITUAL, "spirit pill rows");
        // The first senzu row is the health type - its type-mirrored
        // ladder is the physical one (ClientColorEvents.senzuPath).
        requireRealmGradeLines(rowAt(pills, Items.PILL_SENZU.get(),
                PouchTags.PILL_REALM, 1, PouchTags.SPIRIT_RANK, 1),
                helper, Track.PHYSICAL, "senzu pill rows");
        requireRealmGradeLines(rowAt(oils, Items.OIL_KI.get(),
                PouchTags.PILL_REALM, 1, PouchTags.SPIRIT_RANK, 1),
                helper, Track.ENERGY, "ki oil rows");
        requireRealmGradeLines(rowAt(oils, Items.OIL_DEMONIC.get(),
                PouchTags.PILL_REALM, 1, PouchTags.SPIRIT_RANK, 1),
                helper, Track.PHYSICAL, "demonic oil rows");
        requireRealmGradeLines(rowAt(pouches, Items.POUCH_PILL.get(),
                PouchTags.POUCH_REALM, 1, PouchTags.POUCH_GRADE, 1),
                helper, Track.SPIRITUAL, "pill pouch rows");
        requireRealmGradeLines(rowAt(pouches, Items.POUCH_MATERIALS.get(),
                PouchTags.POUCH_REALM, 1, PouchTags.POUCH_GRADE, 1),
                helper, Track.SPIRITUAL, "materials pouch rows");
        // A62/A63: the refined trio carries the same combined line on
        // the ki ladder (A36: essence, ores and ingots are energy-path
        // materials like herbs and cores).
        requireRealmGradeLines(rowAt(essence, Items.LIQUID_ESSENCE.get(),
                SpiritStamps.REALM_STAGE, 1, SpiritStamps.GRADE, 1),
                helper, Track.ENERGY, "liquid essence rows");
        requireRealmGradeLines(rowAt(ores, Items.SPIRIT_ORE.get(),
                SpiritStamps.REALM_STAGE, 1, SpiritStamps.GRADE, 1),
                helper, Track.ENERGY, "spirit ore rows");
        requireRealmGradeLines(rowAt(ingots, Items.SPIRIT_INGOT.get(),
                SpiritStamps.REALM_STAGE, 1, SpiritStamps.GRADE, 1),
                helper, Track.ENERGY, "spirit ingot rows");
        String herbName = rowAt(herbs, herb, SpiritStamps.REALM_STAGE, 1,
                SpiritStamps.GRADE, 1).getHoverName().getString();
        for (String prefix : new String[]{"Mortal ", "Spirit ", "Demon ",
                "Holy ", "Divine "}) {
            if (herbName.startsWith(prefix)) {
                throw new IllegalStateException("herb names must drop the bloodline"
                        + " class (A50.4a), got " + herbName);
            }
        }
        List<Component> lines = new ArrayList<>();
        ItemStack blankPillStack = new ItemStack(Items.PILL.get());
        blankPillStack.getItem().appendHoverText(blankPillStack, helper.getLevel(),
                lines, TooltipFlag.NORMAL);
        if (hasTranslatable(lines, "gui.dragonminez_cultivation.tooltip.stampedRealm")) {
            throw new IllegalStateException("a blank pill must not show the realm line");
        }

        // A55 + A63: eight tabs - A63's families sit after Oils
        // (the brief's stated default), Pouches stays the storage tail.
        ResourceLocation beastCoresId = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "beast_cores");
        ResourceLocation spiritHerbsId = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "spirit_herbs");
        ResourceLocation pillsId = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "pills");
        ResourceLocation oilsId = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "oils");
        ResourceLocation essenceId = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "liquid_essence");
        ResourceLocation oresId = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "spirit_ores");
        ResourceLocation ingotsId = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "spirit_ingots");
        if (!Items.BEAST_CORES_TAB.get().tabsBefore.isEmpty()
                || !Items.SPIRIT_HERBS_TAB.get().tabsBefore.contains(beastCoresId)
                || !Items.PILLS_TAB.get().tabsBefore.contains(spiritHerbsId)
                || !Items.OILS_TAB.get().tabsBefore.contains(pillsId)
                || !Items.LIQUID_ESSENCE_TAB.get().tabsBefore.contains(oilsId)
                || !Items.SPIRIT_ORES_TAB.get().tabsBefore.contains(essenceId)
                || !Items.SPIRIT_INGOTS_TAB.get().tabsBefore.contains(oresId)
                || !Items.POUCHES_TAB.get().tabsBefore.contains(ingotsId)) {
            throw new IllegalStateException("the tabs must chain Beast Cores | Spirit"
                    + " Herbs | Pills | Oils | Liquid Essence | Spirit Ores |"
                    + " Spirit Ingots | Pouches, got cores="
                    + Items.BEAST_CORES_TAB.get().tabsBefore + " herbs="
                    + Items.SPIRIT_HERBS_TAB.get().tabsBefore + " pills="
                    + Items.PILLS_TAB.get().tabsBefore + " oils="
                    + Items.OILS_TAB.get().tabsBefore + " essence="
                    + Items.LIQUID_ESSENCE_TAB.get().tabsBefore + " ores="
                    + Items.SPIRIT_ORES_TAB.get().tabsBefore + " ingots="
                    + Items.SPIRIT_INGOTS_TAB.get().tabsBefore + " pouches="
                    + Items.POUCHES_TAB.get().tabsBefore);
        }
        helper.succeed();
    }

    /**
     * A48/A50: layer0 is realm-driven for every family and layer1 is
     * grade-driven (A50.1) - real matrix rows at the ladder's floor vs
     * top realm (same kept grade) must tint differently on layer0, the
     * three paths never share a colour at one realm, the grade
     * intensity still rides on layer0, and layer1 follows the grade
     * alone (never the realm).
     */
    @GameTest(template = "empty")
    public static void tint_realm_drives_layer0(GameTestHelper helper) {
        int realms = RealmLadderManager.INSTANCE.requireLadder(Track.SPIRITUAL)
                .tiers().size();
        List<ItemStack> pills = TabMatrix.pills();
        List<ItemStack> oils = TabMatrix.oils();
        List<ItemStack> cores = TabMatrix.cores();
        List<ItemStack> herbs = TabMatrix.herbs();
        List<ItemStack> pouches = TabMatrix.pouches();
        List<ItemStack> essence = TabMatrix.essence();

        // A36: each pill colours by its own path's realm ladder.
        requireRealmDrivesTint(pillColor(pills, Items.PILL.get(), Track.PHYSICAL,
                0, 1, 1), pillColor(pills, Items.PILL.get(), Track.PHYSICAL,
                0, realms, 1), "body pill");
        requireRealmDrivesTint(pillColor(pills, Items.PILL.get(), Track.ENERGY,
                0, 1, 1), pillColor(pills, Items.PILL.get(), Track.ENERGY,
                0, realms, 1), "ki pill");
        requireRealmDrivesTint(pillColor(pills, Items.PILL.get(), Track.SPIRITUAL,
                0, 1, 1), pillColor(pills, Items.PILL.get(), Track.SPIRITUAL,
                0, realms, 1), "spirit pill");

        // Oils follow their infusion path (A37.1: demonic = physical).
        requireRealmDrivesTint(oilColor(oils, Items.OIL_KI.get(), false, 0, 1, 1),
                oilColor(oils, Items.OIL_KI.get(), false, 0, realms, 1), "ki oil");
        requireRealmDrivesTint(oilColor(oils, Items.OIL_DEMONIC.get(), true, 0, 1, 1),
                oilColor(oils, Items.OIL_DEMONIC.get(), true, 0, realms, 1),
                "demonic oil");

        // Cores and herbs ride the ki ladder (A36).
        requireRealmDrivesTint(materialColor(cores, Items.BEAST_CORE.get(), 0,
                1, 1), materialColor(cores, Items.BEAST_CORE.get(), 0,
                realms, 1), "beast core");
        Item herb = Items.spiritItem(SpiritSpecies.ALL.get(0).id()).orElseThrow();
        requireRealmDrivesTint(materialColor(herbs, herb, 0, 1, 1),
                materialColor(herbs, herb, 0, realms, 1), "spirit herb");

        // Pouches colour by infusion (A37: ki = energy, demonic = physical).
        requireRealmDrivesTint(pouchColor(pouches, Items.POUCH_PILL.get(), 0, 1, 1),
                pouchColor(pouches, Items.POUCH_PILL.get(), 0, realms, 1),
                "pill pouch");
        requireRealmDrivesTint(pouchColor(pouches, Items.POUCH_MATERIALS.get(), 0,
                1, 1), pouchColor(pouches, Items.POUCH_MATERIALS.get(), 0,
                realms, 1), "materials pouch");

        // A62/A63 + A76: essence rides the ki ladder on layer0 (the
        // shared RealmTints bucket); ore/ingot register no colour
        // handler - their pins live in the tab test's name checks.
        requireRealmDrivesTint(spiritColor(essence, Items.LIQUID_ESSENCE.get(), 0,
                1, 1), spiritColor(essence, Items.LIQUID_ESSENCE.get(), 0, realms, 1),
                "liquid essence");

        // The three paths never share a colour at the same realm (A36).
        int physical = pillColor(pills, Items.PILL.get(), Track.PHYSICAL,
                0, 5, 9);
        int energy = pillColor(pills, Items.PILL.get(), Track.ENERGY, 0, 5, 9);
        int spiritual = pillColor(pills, Items.PILL.get(), Track.SPIRITUAL,
                0, 5, 9);
        if (physical == energy || energy == spiritual || physical == spiritual) {
            throw new IllegalStateException("the three paths must tint apart at one realm,"
                    + " got " + Integer.toHexString(physical) + "/"
                    + Integer.toHexString(energy) + "/" + Integer.toHexString(spiritual));
        }

        // Grade intensity still rides on top of the realm colour (A35).
        requireGradeDrivesTint(pillColor(pills, Items.PILL.get(), Track.ENERGY,
                0, 5, 1), pillColor(pills, Items.PILL.get(), Track.ENERGY,
                0, 5, 9), "ki pill layer0");
        requireGradeDrivesTint(pouchColor(pouches, Items.POUCH_PILL.get(), 0, 5, 1),
                pouchColor(pouches, Items.POUCH_PILL.get(), 0, 5, 9),
                "pill pouch layer0");
        requireGradeDrivesTint(materialColor(cores, Items.BEAST_CORE.get(), 0,
                5, 1), materialColor(cores, Items.BEAST_CORE.get(), 0, 5, 9),
                "beast core layer0");

        // A50.1: layer1 wears the grade for pills, oils, cores, pouches.
        requireGradeDrivesTint(pillColor(pills, Items.PILL.get(), Track.ENERGY,
                1, 5, 1), pillColor(pills, Items.PILL.get(), Track.ENERGY,
                1, 5, 9), "ki pill layer1");
        requireGradeDrivesTint(oilColor(oils, Items.OIL_KI.get(), false, 1, 5, 1),
                oilColor(oils, Items.OIL_KI.get(), false, 1, 5, 9), "ki oil layer1");
        requireGradeDrivesTint(materialColor(cores, Items.BEAST_CORE.get(), 1,
                5, 1), materialColor(cores, Items.BEAST_CORE.get(), 1, 5, 9),
                "beast core layer1");
        requireGradeDrivesTint(pouchColor(pouches, Items.POUCH_PILL.get(), 1, 5, 1),
                pouchColor(pouches, Items.POUCH_PILL.get(), 1, 5, 9),
                "pill pouch layer1");

        // A62/A63 + A76: grade intensity rides essence' layer0 (A35),
        // and essence' layer1 wears the grade ramp like every
        // two-layer family (ore/ingot stay untinted - A76).
        requireGradeDrivesTint(spiritColor(essence, Items.LIQUID_ESSENCE.get(), 0,
                5, 1), spiritColor(essence, Items.LIQUID_ESSENCE.get(), 0, 5, 9),
                "liquid essence layer0");
        requireGradeDrivesTint(spiritColor(essence, Items.LIQUID_ESSENCE.get(), 1,
                5, 1), spiritColor(essence, Items.LIQUID_ESSENCE.get(), 1, 5, 9),
                "liquid essence layer1");
        // The grade color itself is the shared ramp (A26/A50.1): the
        // value the tooltip's grade segment shows.
        if (spiritColor(essence, Items.LIQUID_ESSENCE.get(), 1, 5, 7)
                != RealmTints.getGradeColor(7)) {
            throw new IllegalStateException("the essence layer1 must be the shared"
                    + " grade ramp, got " + Integer.toHexString(spiritColor(essence,
                            Items.LIQUID_ESSENCE.get(), 1, 5, 7)));
        }

        // A50.1: layer1 ignores the realm - the grade alone drives it.
        if (pillColor(pills, Items.PILL.get(), Track.ENERGY, 1, 1, 1)
                != pillColor(pills, Items.PILL.get(), Track.ENERGY, 1, realms, 1)) {
            throw new IllegalStateException("layer1 must follow the grade only, not the"
                    + " realm (A50.1)");
        }
        if (spiritColor(essence, Items.LIQUID_ESSENCE.get(), 1, 1, 1)
                != spiritColor(essence, Items.LIQUID_ESSENCE.get(), 1, realms, 1)) {
            throw new IllegalStateException("the essence layer1 must follow the"
                    + " grade only, not the realm (A50.1)");
        }
        helper.succeed();
    }

    private static Slot slotWith(ItemStack stack) {
        return new Slot(new SimpleContainer(stack), 0, 0, 0);
    }

    /** A62/A63: a refined-family row's tint through the shared helper. */
    private static int spiritColor(List<ItemStack> rows, Item item, int tintIndex,
            int realm, int grade) {
        return AlchemyTintHelper.getSpiritTint(rowAt(rows, item,
                SpiritStamps.REALM_STAGE, realm, SpiritStamps.GRADE, grade),
                tintIndex);
    }

    /**
     * One 1x1 crafting grid holding exactly the given stack - the
     * shape the refine match requires (one occupied slot, canon A62).
     *
     * @param stack the single input
     * @return the grid
     */
    private static TransientCraftingContainer gridOf(ItemStack stack) {
        // A real menu keeps every constructor parameter non-null
        // (SpotBugs' NP rules); the grid itself never moves slots.
        AbstractContainerMenu menu = new AbstractContainerMenu(
                MenuType.CRAFTING, 0) {
            @Override
            public ItemStack quickMoveStack(Player player, int index) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return true;
            }
        };
        return new TransientCraftingContainer(menu, 1, 1,
                NonNullList.of(ItemStack.EMPTY, stack));
    }

    /**
     * @param manager the level's recipe manager
     * @param path the recipe path under our namespace
     * @return that recipe, cast to the refine type
     */
    private static RefineRecipe refineRecipe(RecipeManager manager, String path) {
        Optional<? extends Recipe<?>> recipe = manager.byKey(
                new ResourceLocation(DragonMineZCultivation.MOD_ID, path));
        if (recipe.isEmpty() || !(recipe.get() instanceof RefineRecipe)) {
            throw new IllegalStateException("the " + path + " refine recipe must"
                    + " ship as our serializer, got " + recipe);
        }
        return (RefineRecipe) recipe.get();
    }

    /**
     * A62 + A62.1: THE refining seam - the datapack rows exist and are
     * typed as ours, they answer the crafting-table recipe type, a
     * stamped herb refines 1:1 into essence keeping realm, grade and
     * species (and every other canon stamp but the bloodline class,
     * which would rename the output), the display name stays generic,
     * a senzu bean or a senzu spirit crop NEVER matches, a wrong input
     * matches nothing, and spirit ore refines to spirit ingot keeping
     * its stamps and its {@code source}.
     */
    @GameTest(template = "empty")
    public static void liquid_essence_refine_keeps_stamps(GameTestHelper helper) {
        RecipeManager manager = helper.getLevel().getServer().getRecipeManager();

        // The nine shipped rows (8 crops + the ore/ingot pair) exist,
        // carry our serializer, and answer RecipeType.CRAFTING - the
        // mechanism that puts them in front of a crafting table.
        List<String> shipped = new ArrayList<>();
        for (SpiritSpecies.Entry crop : SpiritSpecies.ESSENCE_CROPS) {
            shipped.add("liquid_essence_" + crop.id());
        }
        shipped.add("spirit_ingot_from_spirit_ore");
        for (String path : shipped) {
            RefineRecipe recipe = refineRecipe(manager, path);
            if (recipe.getType() != RecipeType.CRAFTING) {
                throw new IllegalStateException(path + " must be craftable in a"
                        + " crafting table (RecipeType.CRAFTING), got "
                        + recipe.getType());
            }
        }
        if (shipped.size() != SpiritSpecies.ESSENCE_CROPS.size() + 1
                || SpiritSpecies.ESSENCE_CROPS.size() != 8) {
            throw new IllegalStateException("A62/A62.1: exactly eight crop rows"
                    + " plus the ingot row must ship, got " + shipped.size());
        }

        // 1) herb -> essence keeps the canon stamps (A62).
        Item herb = Items.spiritItem("zenkai_lotus").orElseThrow();
        ItemStack input = new ItemStack(herb);
        CompoundTag stamps = input.getOrCreateTag();
        stamps.putInt(SpiritStamps.REALM_STAGE, 5);
        stamps.putInt(SpiritStamps.GRADE, 7);
        stamps.putString(SpiritStamps.SOURCE_SPECIES, "zenkai_lotus");
        stamps.putString(SpiritStamps.BLOODLINE_CLASS, "divine");
        stamps.putFloat(SpiritStamps.ENERGY_AMOUNT, 700.0F);
        stamps.putFloat(SpiritStamps.ENERGY_DENSITY, 1.0F);
        TransientCraftingContainer grid = gridOf(input);
        RefineRecipe essenceRecipe = refineRecipe(manager,
                "liquid_essence_zenkai_lotus");
        if (!essenceRecipe.matches(grid, helper.getLevel())) {
            throw new IllegalStateException("a stamped zenkai lotus must refine");
        }
        ItemStack essence = essenceRecipe.assemble(grid,
                helper.getLevel().registryAccess());
        CompoundTag outTag = essence.getTag();
        if (essence.getItem() != Items.LIQUID_ESSENCE.get() || outTag == null
                || outTag.getInt(SpiritStamps.REALM_STAGE) != 5
                || outTag.getInt(SpiritStamps.GRADE) != 7
                || !"zenkai_lotus".equals(
                        outTag.getString(SpiritStamps.SOURCE_SPECIES))
                || Math.abs(outTag.getFloat(SpiritStamps.ENERGY_AMOUNT)
                        - 700.0F) > 1.0E-6F
                || outTag.contains(SpiritStamps.BLOODLINE_CLASS)) {
            throw new IllegalStateException("refining must transfer realm, grade,"
                    + " species and energy but never the bloodline class, got "
                    + outTag);
        }
        if (!"Liquid Essence".equals(essence.getHoverName().getString())) {
            throw new IllegalStateException("an essence must keep the generic"
                    + " name (A62 flag), got "
                    + essence.getHoverName().getString());
        }

        // 2) A62.1: senzu beans never refine - neither the DMZ bean
        // nor our senzu spirit crop matches ANY shipped row.
        List<ItemStack> senzuInputs = new ArrayList<>();
        ResourceLocation dmzBean = new ResourceLocation("dragonminez",
                "senzu_bean_blue");
        if (ForgeRegistries.ITEMS.containsKey(dmzBean)) {
            Item bean = ForgeRegistries.ITEMS.getValue(dmzBean);
            if (bean != null) {
                senzuInputs.add(new ItemStack(bean));
            }
        }
        senzuInputs.add(new ItemStack(
                Items.spiritItem("senzu_blue").orElseThrow()));
        for (ItemStack senzu : senzuInputs) {
            TransientCraftingContainer senzuGrid = gridOf(senzu);
            for (String path : shipped) {
                if (refineRecipe(manager, path).matches(senzuGrid,
                        helper.getLevel())) {
                    throw new IllegalStateException("senzu input must never"
                            + " refine (A62.1), matched " + path + " for "
                            + senzu);
                }
            }
        }

        // 3) A wrong input matches no refine row at all (the crafting
        // table's no-op) - and no shipped row claims it either.
        TransientCraftingContainer wrong = gridOf(
                new ItemStack(net.minecraft.world.item.Items.COBBLESTONE));
        for (String path : shipped) {
            if (refineRecipe(manager, path).matches(wrong, helper.getLevel())) {
                throw new IllegalStateException("cobblestone must never refine,"
                        + " matched " + path);
            }
        }

        // 4) spirit ore -> spirit ingot keeps the stamps and the source
        // (A63: the same mechanism, the metal art follows the source).
        ItemStack ore = new ItemStack(Items.SPIRIT_ORE.get());
        CompoundTag oreStamps = ore.getOrCreateTag();
        oreStamps.putInt(SpiritStamps.REALM_STAGE, 3);
        oreStamps.putInt(SpiritStamps.GRADE, 9);
        oreStamps.putString(SpiritSources.STAMP, "iron");
        oreStamps.putFloat(SpiritStamps.ENERGY_AMOUNT, 900.0F);
        TransientCraftingContainer oreGrid = gridOf(ore);
        RefineRecipe ingotRecipe =
                refineRecipe(manager, "spirit_ingot_from_spirit_ore");
        if (!ingotRecipe.matches(oreGrid, helper.getLevel())) {
            throw new IllegalStateException("a stamped spirit ore must refine");
        }
        ItemStack ingot = ingotRecipe.assemble(oreGrid,
                helper.getLevel().registryAccess());
        CompoundTag ingotTag = ingot.getTag();
        if (ingot.getItem() != Items.SPIRIT_INGOT.get() || ingotTag == null
                || ingotTag.getInt(SpiritStamps.REALM_STAGE) != 3
                || ingotTag.getInt(SpiritStamps.GRADE) != 9
                || !"iron".equals(ingotTag.getString(SpiritSources.STAMP))
                || ingotTag.contains(SpiritStamps.BLOODLINE_CLASS)) {
            throw new IllegalStateException("ore refining must keep realm, grade"
                    + " and source, got " + ingotTag);
        }
        // A76: the refined ingot names its counterpart verbatim.
        if (!"Iron Ingot".equals(ingot.getHoverName().getString())) {
            throw new IllegalStateException("a refined ingot must name its"
                    + " counterpart verbatim (A76), got "
                    + ingot.getHoverName().getString());
        }
        helper.succeed();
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
                spawnDoubleKnob("SPIRIT_ORE_DROP_CHANCE");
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
            knob.set(0.5D);
            if (Math.abs(CultivationConfig.spiritOreDropChance() - 0.5D)
                    > 1.0E-12D) {
                throw new IllegalStateException("the knob must drive the"
                        + " getter, got "
                        + CultivationConfig.spiritOreDropChance());
            }
            // The live seam with the chance off: an iron-ore break as a
            // real (non-creative) player with a proper tool must drop
            // nothing, whatever the ley under the structure reads.
            knob.set(0.0D);
            SpiritOreDrops.onBlockBreak(new BlockEvent.BreakEvent(level, pos,
                    Blocks.IRON_ORE.defaultBlockState(), player));
            if (countSpiritOreDrops(level, pos) != 0) {
                throw new IllegalStateException("chance 0 must drop nothing"
                        + " through the live break seam");
            }
            // Chance on: the seam either finds a dead ley (no drop) or
            // spawns exactly one stamped ore - never two, never a
            // malformed stamp.
            knob.set(1.0D);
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
            knob.set(was);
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

    /**
     * @param lines the tooltip lines being asserted on
     * @param key the translation key to look for
     * @return whether any line carries that key (composed lines walk their siblings)
     */
    private static boolean hasTranslatable(List<Component> lines, String key) {
        return findTranslatable(lines, key) != null;
    }

    /**
     * @param lines the tooltip lines being asserted on
     * @param key the translation key to look for
     * @return the segment component carrying that key, null when absent
     */
    private static Component findTranslatable(List<Component> lines, String key) {
        for (Component line : lines) {
            Component found = findTranslatable(line, key);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static Component findTranslatable(Component root, String key) {
        if (root.getContents() instanceof TranslatableContents contents
                && key.equals(contents.getKey())) {
            return root;
        }
        for (Component sibling : root.getSiblings()) {
            Component found = findTranslatable(sibling, key);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    /**
     * @param segment one styled tooltip segment
     * @return its explicit RGB colour, -1 when the segment carries none
     */
    private static int segmentColor(Component segment) {
        TextColor color = segment.getStyle().getColor();
        return color == null ? -1 : color.getValue();
    }

    /**
     * A24/A47/A50.3: a stamped row must show the ONE combined line -
     * the realm segment coloured by its realm colour, the grade segment
     * by the grade ramp colour.
     *
     * @param row the stamped stack
     * @param helper the test helper (supplies the level)
     * @param track the ladder the family stamps its realm on
     * @param who the family name for the failure message
     */
    private static void requireRealmGradeLines(ItemStack row, GameTestHelper helper,
            Track track, String who) {
        List<Component> lines = new ArrayList<>();
        row.getItem().appendHoverText(row, helper.getLevel(), lines, TooltipFlag.NORMAL);
        String realmKey = "gui.dragonminez_cultivation.tooltip.stampedRealm";
        String gradeKey = "gui.dragonminez_cultivation.tooltip.stampedGrade";
        Component realmSeg = findTranslatable(lines, realmKey);
        Component gradeSeg = findTranslatable(lines, gradeKey);
        if (realmSeg == null || gradeSeg == null) {
            throw new IllegalStateException(who + " must show the combined realm/grade"
                    + " line, got " + lines);
        }
        int realm = StampedItem.realmOf(row);
        int grade = StampedItem.gradeOf(row);
        if (segmentColor(realmSeg) != RealmTints.getRealmColor(track, realm)
                || segmentColor(gradeSeg) != RealmTints.getGradeColor(grade)) {
            throw new IllegalStateException(who + " segments must be coloured by their"
                    + " realm/grade values, got " + lines);
        }
    }

    /**
     * @param rows the matrix rows
     * @param item the family item
     * @param realmKey the realm stamp key the family carries
     * @param realm the stamped realm to find
     * @param gradeKey the grade stamp key the family carries
     * @param grade the stamped grade to find
     * @return the first row matching every stamp
     */
    private static ItemStack rowAt(List<ItemStack> rows, Item item, String realmKey,
            int realm, String gradeKey, int grade) {
        for (ItemStack row : rows) {
            CompoundTag tag = row.getTag();
            if (row.getItem() == item && tag != null && tag.getInt(realmKey) == realm
                    && tag.getInt(gradeKey) == grade) {
                return row;
            }
        }
        throw new IllegalStateException("no " + item + " row at realm " + realm
                + " grade " + grade);
    }

    /** The single pill item's matrix row for a path stamp (canon A41/A53). */
    private static ItemStack pillRow(List<ItemStack> rows, String path,
            int realm, int grade) {
        for (ItemStack row : rows) {
            CompoundTag tag = row.getTag();
            if (row.getItem() == Items.PILL.get() && tag != null
                    && path.equals(tag.getString(PillItem.TAG_PILL_PATH))
                    && tag.getInt(PouchTags.PILL_REALM) == realm
                    && tag.getInt(PouchTags.SPIRIT_RANK) == grade) {
                return row;
            }
        }
        throw new IllegalStateException("no pill row for path " + path
                + " realm " + realm + " grade " + grade);
    }

    /**
     * A48: layer0 must change when only the realm changes.
     *
     * @param lowRealm the tint at the ladder's floor realm
     * @param highRealm the tint at the ladder's top realm
     * @param who the family name for the failure message
     */
    private static void requireRealmDrivesTint(int lowRealm, int highRealm, String who) {
        if (lowRealm == highRealm) {
            throw new IllegalStateException(who + " layer0 must change with the realm,"
                    + " both " + Integer.toHexString(lowRealm));
        }
    }

    /**
     * A35/A48: the grade intensity must still ride on top of the realm colour.
     *
     * @param floorGrade the tint at grade 1
     * @param ceilingGrade the tint at grade 9
     * @param who the family name for the failure message
     */
    private static void requireGradeDrivesTint(int floorGrade, int ceilingGrade,
                                               String who) {
        if (floorGrade == ceilingGrade) {
            throw new IllegalStateException(who + " layer0 must still ride the grade"
                    + " intensity, both " + Integer.toHexString(floorGrade));
        }
    }

    /** A48/A50: a pill row's tint on its own path's ladder (A36). */
    private static int pillColor(List<ItemStack> rows, Item item, Track path,
            int tintIndex, int realm, int grade) {
        return AlchemyTintHelper.getPillTint(rowAt(rows, item, PouchTags.PILL_REALM,
                realm, PouchTags.SPIRIT_RANK, grade), tintIndex, path);
    }

    /** A48/A50: an oil row's tint on its infusion path (A37.1: demonic = physical). */
    private static int oilColor(List<ItemStack> rows, Item item, boolean demonic,
            int tintIndex, int realm, int grade) {
        return AlchemyTintHelper.getOilTint(rowAt(rows, item, PouchTags.PILL_REALM,
                realm, PouchTags.SPIRIT_RANK, grade), tintIndex, demonic);
    }

    /** A48/A50: a carrier row's tint - the core through its model, the herb shared. */
    private static int materialColor(List<ItemStack> rows, Item item, int tintIndex,
            int realm, int grade) {
        ItemStack row = rowAt(rows, item, SpiritStamps.REALM_STAGE, realm,
                SpiritStamps.GRADE, grade);
        return item == Items.BEAST_CORE.get()
                ? BeastCoreTintHelper.getTint(row, tintIndex)
                : AlchemyTintHelper.getHerbTint(row, tintIndex);
    }

    /** A48/A50: a pouch row's tint on its infusion path (A37). */
    private static int pouchColor(List<ItemStack> rows, Item item, int tintIndex,
            int realm, int grade) {
        return AlchemyTintHelper.getPouchTint(rowAt(rows, item, PouchTags.POUCH_REALM,
                realm, PouchTags.POUCH_GRADE, grade), tintIndex);
    }

    /**
     * Deep variant for composed lines (canon A49): the vanilla potion
     * tooltip wraps the effect key inside {@code potion.withDuration},
     * so the search walks siblings and translatable args too.
     *
     * @param component the component tree being searched
     * @param key the translation key to look for
     * @return whether the tree carries the key anywhere
     */
    private static boolean treeHasKey(Component component, String key) {
        if (component.getContents() instanceof TranslatableContents contents) {
            if (key.equals(contents.getKey())) {
                return true;
            }
            for (Object arg : contents.getArgs()) {
                if (arg instanceof Component child && treeHasKey(child, key)) {
                    return true;
                }
            }
        }
        for (Component sibling : component.getSiblings()) {
            if (treeHasKey(sibling, key)) {
                return true;
            }
        }
        return false;
    }

    /**
     * @param lines the tooltip lines being asserted on
     * @param key the translation key to look for
     * @param arg the rendered argument a line must carry
     * @return whether a line with that key carries the argument
     */
    private static boolean hasTranslatableArg(List<Component> lines, String key,
                                              String arg) {
        Component found = findTranslatable(lines, key);
        if (found == null
                || !(found.getContents() instanceof TranslatableContents contents)) {
            return false;
        }
        for (Object value : contents.getArgs()) {
            if (String.valueOf(value).equals(arg)) {
                return true;
            }
        }
        return false;
    }

    /**
     * @param display the tab's display items in order
     * @return the first row that carries a stamp, null when none does
     */
    private static ItemStack firstStamped(Collection<ItemStack> display) {
        for (ItemStack row : display) {
            if (row.hasTag()) {
                return row;
            }
        }
        return null;
    }

    /**
     * @param display the tab's display items in order
     * @return the last row that carries a stamp, null when none does
     */
    private static ItemStack lastStamped(Collection<ItemStack> display) {
        ItemStack last = null;
        for (ItemStack row : display) {
            if (row.hasTag()) {
                last = row;
            }
        }
        return last;
    }

    /**
     * A60.1: the tab's rows follow the family's sort keys - every step
     * along the display stays non-decreasing (plain rows carry no keys
     * and sort first; List.sort is stable, so equal keys keep
     * insertion order).
     *
     * @param display the tab's display items in order
     * @param order the comparator the tab sorts with
     * @param who the tab name for the failure message
     */
    private static void requireTabOrder(Collection<ItemStack> display,
            Comparator<ItemStack> order, String who) {
        ItemStack previous = null;
        for (ItemStack row : display) {
            if (previous != null && order.compare(previous, row) > 0) {
                throw new IllegalStateException("the " + who + " tab must follow the"
                        + " A60.1 sort, but " + describe(previous) + " precedes "
                        + describe(row));
            }
            previous = row;
        }
    }

    /**
     * A63: a source-keyed tab's open/close cells - realm1/grade1 on
     * the alphabetically first source, the ladder's top cell on the
     * last (the source string is the family's deterministic tiebreak).
     *
     * @param display the tab's display items in order
     * @param firstSource the source that must open the tab
     * @param lastSource the source that must close it
     * @param topRealm the ladder's top realm
     * @param who the tab name for the failure message
     */
    private static void requireTabOpenClose(Collection<ItemStack> display,
            String firstSource, String lastSource, int topRealm, String who) {
        ItemStack first = firstStamped(display);
        CompoundTag firstTag = first == null ? null : first.getTag();
        if (firstTag == null || firstTag.getInt(SpiritStamps.REALM_STAGE) != 1
                || firstTag.getInt(SpiritStamps.GRADE) != 1
                || !firstSource.equals(firstTag.getString(SpiritSources.STAMP))) {
            throw new IllegalStateException("the " + who + " tab must open with the "
                    + firstSource + " realm1 grade1 row, got " + firstTag);
        }
        ItemStack last = lastStamped(display);
        CompoundTag lastTag = last == null ? null : last.getTag();
        if (lastTag == null || lastTag.getInt(SpiritStamps.REALM_STAGE) != topRealm
                || lastTag.getInt(SpiritStamps.GRADE) != TabMatrix.GRADE_MAX
                || !lastSource.equals(lastTag.getString(SpiritSources.STAMP))) {
            throw new IllegalStateException("the " + who + " tab must close with the "
                    + lastSource + " realm" + topRealm + " grade"
                    + TabMatrix.GRADE_MAX + " cell, got " + lastTag);
        }
    }

    /**
     * A76: a source-keyed tab's rows must each carry their
     * counterpart's exact string, and every available source must
     * appear (an absent optional mod contributes no rows and no
     * expectations).
     *
     * @param display the tab's display items in order
     * @param expected the source id to its verbatim counterpart name
     * @param available the sources this environment carries
     * @param who the tab name for the failure message
     */
    private static void requireCounterpartNames(Collection<ItemStack> display,
            Map<String, String> expected, Collection<String> available,
            String who) {
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (ItemStack row : display) {
            CompoundTag tag = row.getTag();
            if (tag == null) {
                continue;
            }
            String source = tag.getString(SpiritSources.STAMP);
            String want = expected.get(source);
            if (want == null) {
                throw new IllegalStateException(who + " row names an unknown"
                        + " source '" + source + "'");
            }
            if (!want.equals(row.getHoverName().getString())) {
                throw new IllegalStateException(who + " rows must carry the"
                        + " counterpart's verbatim name (A76): source " + source
                        + " must read '" + want + "', got '"
                        + row.getHoverName().getString() + "'");
            }
            seen.add(source);
        }
        if (!seen.equals(new java.util.HashSet<>(available))) {
            throw new IllegalStateException(who + " must show every available"
                    + " source exactly, got " + seen + " vs " + available);
        }
    }

    private static String describe(ItemStack row) {
        CompoundTag tag = row.getTag();
        return BuiltInRegistries.ITEM.getKey(row.getItem())
                + (tag == null ? " plain" : " " + tag);
    }

    private static int storedCount(ItemStack pouch) {
        TooltipComponent view = pouch.getTooltipImage().orElse(null);
        if (!(view instanceof BundleTooltip tooltip)) {
            return -1;
        }
        int stored = 0;
        for (ItemStack entry : tooltip.getItems()) {
            stored += entry.getCount();
        }
        return stored;
    }

    private static int ourItemCount(String pathPrefix) {
        int count = 0;
        for (ResourceLocation id : ForgeRegistries.ITEMS.getKeys()) {
            if (id.getNamespace().equals(DragonMineZCultivation.MOD_ID)
                    && id.getPath().startsWith(pathPrefix)) {
                count++;
            }
        }
        return count;
    }

    /**
     * The spirit-variant command slice (issue #2): the tree registers, beast
     * convert tags and stamps a spawned mob, herb convert stamps a planted
     * DMZ crop in place - block unchanged, roll in the block entity - by
     * position and by the look raycast, herb place plants the source crop
     * stamped, the harvest seam proves the stamped drop and the silk-touch
     * carve-out, and both give commands hand out stacks capped at 16
     * carrying the stamps the arguments asked for - omitted arguments roll
     * stamps inside the 1-9 grade and five-class bands.
     */
    @GameTest(template = "empty")
    public static void spirit_commands_slice(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CommandDispatcher<CommandSourceStack> dispatcher =
                level.getServer().getCommands().getDispatcher();
        CommandSourceStack source = spiritSource(spiritPlayer(helper, "spirit-convert"), helper);

        // beast convert: the explicit stamps, then the omitted-argument roll.
        Entity beast = EntityType.COW.create(level);
        if (beast == null) {
            throw new IllegalStateException("a cow must be creatable");
        }
        BlockPos beastPos = helper.absolutePos(new BlockPos(1, 1, 1));
        beast.setPos(beastPos.getX() + 0.5D, beastPos.getY(), beastPos.getZ() + 0.5D);
        level.addFreshEntity(beast);
        runCommand(dispatcher, source,
                "cultivation beast convert @e[type=minecraft:cow] 7 demon");
        if (!beast.getTags().contains("spirit_beast")) {
            throw new IllegalStateException("beast convert must tag the mob");
        }
        CompoundTag stamps = beast.getPersistentData()
                .getCompound(DragonMineZCultivation.MOD_ID);
        if (stamps.getInt("grade") != 7
                || !"demon".equals(stamps.getString("bloodline_class"))
                || stamps.getInt("realm_stage") != 7) {
            throw new IllegalStateException("the convert stamps must carry the arguments,"
                    + " got " + stamps);
        }
        runCommand(dispatcher, source, "cultivation beast convert @e[type=minecraft:cow]");
        stamps = beast.getPersistentData().getCompound(DragonMineZCultivation.MOD_ID);
        int rolledGrade = stamps.getInt("grade");
        if (rolledGrade < SpiritRoll.MIN_GRADE || rolledGrade > SpiritRoll.MAX_GRADE
                || stamps.getInt("realm_stage") != rolledGrade
                || !SpiritRoll.BLOODLINE_CLASSES.contains(stamps.getString("bloodline_class"))) {
            throw new IllegalStateException("an omitted roll must land inside the bands,"
                    + " got " + stamps);
        }

        // beast spawn: an explicit species and grade at the default position,
        // which is the executor's own spot - so stand the source on the test.
        FakePlayer spawnPlayer = spiritPlayer(helper, "spirit-spawn");
        BlockPos spawnFeet = helper.absolutePos(new BlockPos(5, 1, 0));
        spawnPlayer.setPos(spawnFeet.getX() + 0.5D, spawnFeet.getY(),
                spawnFeet.getZ() + 0.5D);
        CommandSourceStack spawnSource = spiritSource(spawnPlayer, helper);
        runCommand(dispatcher, spawnSource, "cultivation beast spawn minecraft:pig 4 spirit");
        AABB area = new AABB(helper.absolutePos(new BlockPos(-16, -16, -16)),
                helper.absolutePos(new BlockPos(16, 16, 16)));
        boolean pigPromoted = false;
        for (Entity pig : level.getEntitiesOfClass(Entity.class, area,
                entity -> entity.getType() == EntityType.PIG)) {
            if (!pig.getTags().contains("spirit_beast")) {
                continue;
            }
            CompoundTag pigStamps = pig.getPersistentData()
                    .getCompound(DragonMineZCultivation.MOD_ID);
            if (pigStamps.getInt("grade") != 4
                    || !"spirit".equals(pigStamps.getString("bloodline_class"))) {
                throw new IllegalStateException("spawn must stamp the summoned mob, got "
                        + pigStamps);
            }
            pigPromoted = true;
        }
        if (!pigPromoted) {
            throw new IllegalStateException("beast spawn must summon and promote the pig");
        }
        if (EntityType.byString(CultivationConfig.spiritVariantsDefaultSpecies()).isEmpty()) {
            throw new IllegalStateException("the spiritVariants default species must resolve");
        }
        runCommand(dispatcher, spawnSource, "cultivation beast spawn minecraft:cow");

        // herb convert by address: the crop keeps its block and gains the stamp.
        Block crop = ForgeRegistries.BLOCKS.getValue(
                new ResourceLocation("dragonminez", "zenkai_lotus_crop"));
        if (crop == null) {
            throw new IllegalStateException("DMZ's zenkai_lotus_crop must be registered");
        }
        Item herbItem = ForgeRegistries.ITEMS.getValue(
                new ResourceLocation(DragonMineZCultivation.MOD_ID, "spirit_zenkai_lotus"));
        if (herbItem == null) {
            throw new IllegalStateException("the zenkai_lotus spirit item must be registered");
        }
        if (!BlockEntities.SPIRIT_HERB.get().isValid(crop.defaultBlockState())) {
            throw new IllegalStateException("the spirit herb type must accept crops");
        }
        // The test platform floats in air: give every test crop soil, and
        // keep the crops two blocks apart - a neighbour's shape update
        // survival-checks a crop and can uproot it in a cascade.
        helper.setBlock(new BlockPos(2, 0, 0), Blocks.FARMLAND);
        helper.setBlock(new BlockPos(8, 0, 0), Blocks.FARMLAND);
        helper.setBlock(new BlockPos(12, 0, 0), Blocks.FARMLAND);
        helper.setBlock(new BlockPos(16, 0, 0), Blocks.FARMLAND);
        BlockPos plantedRel = new BlockPos(2, 1, 0);
        BlockPos planted = helper.absolutePos(plantedRel);
        helper.setBlock(plantedRel, crop.defaultBlockState());
        runCommand(dispatcher, source,
                "cultivation herb convert 6 holy " + coords(planted));
        helper.assertBlockPresent(crop, plantedRel);
        BlockEntity stored = level.getBlockEntity(planted);
        if (!(stored instanceof SpiritHerbBlockEntity herb)) {
            throw new IllegalStateException("the crop must carry the block entity");
        }
        if (herb.roll().grade() != 6 || !"holy".equals(herb.roll().bloodlineClass())
                || herb.roll().realmStage() != 6) {
            throw new IllegalStateException("herb convert must store the arguments, got "
                    + herb.roll());
        }

        // harvest (canon A54.5): an immature stamped crop drops nothing
        // at all, the mature one drops its stamped spirit item, while an
        // unstamped crop and a silk-touch harvest keep the crop's own loot.
        List<ItemStack> immatureDrops = level.getBlockState(planted).getDrops(
                lootAt(level, planted, herb, ItemStack.EMPTY));
        if (!immatureDrops.isEmpty()) {
            throw new IllegalStateException("an immature stamped crop must drop nothing,"
                    + " got " + immatureDrops);
        }
        helper.setBlock(plantedRel,
                crop.defaultBlockState().setValue(CropBlock.AGE, CropBlock.MAX_AGE));
        List<ItemStack> stampedDrops = level.getBlockState(planted).getDrops(
                lootAt(level, planted, herb, ItemStack.EMPTY));
        if (stampedDrops.size() != 1 || !stampedDrops.get(0).is(herbItem)
                || stampedDrops.get(0).getTag() == null
                || stampedDrops.get(0).getTag().getInt("grade") != 6
                || !"holy".equals(stampedDrops.get(0).getTag().getString("bloodline_class"))) {
            throw new IllegalStateException("a stamped crop must drop its stamped spirit"
                    + " item, got " + stampedDrops);
        }
        BlockPos plainRel = new BlockPos(12, 1, 0);
        BlockPos plain = helper.absolutePos(plainRel);
        helper.setBlock(plainRel, crop.defaultBlockState());
        BlockEntity plainStored = level.getBlockEntity(plain);
        if (!(plainStored instanceof SpiritHerbBlockEntity plainHerb)
                || plainHerb.isStamped()) {
            throw new IllegalStateException("a fresh crop must host an unstamped entity");
        }
        for (ItemStack stack : crop.defaultBlockState().getDrops(
                lootAt(level, plain, plainHerb, ItemStack.EMPTY))) {
            if (stack.is(herbItem)) {
                throw new IllegalStateException("an unstamped crop must drop its own loot");
            }
        }
        ItemStack silkTool = new ItemStack(net.minecraft.world.item.Items.DIAMOND_HOE);
        silkTool.enchant(Enchantments.SILK_TOUCH, 1);
        for (ItemStack stack : level.getBlockState(planted).getDrops(
                lootAt(level, planted, herb, silkTool))) {
            if (stack.is(herbItem)) {
                throw new IllegalStateException("silk touch must keep the crop's own loot");
            }
        }

        // herb convert by look: the raycast fallback with no position given.
        BlockPos lookedRel = new BlockPos(8, 1, 0);
        BlockPos looked = helper.absolutePos(lookedRel);
        // Clear the ray's column first: an air-on-air write is a no-op, while
        // a real change here would survival-check the crop placed below it.
        helper.setBlock(lookedRel.above(), Blocks.AIR);
        helper.setBlock(lookedRel.above().above(), Blocks.AIR);
        helper.setBlock(lookedRel, crop.defaultBlockState());
        FakePlayer looker = spiritPlayer(helper, "spirit-looker");
        BlockPos feet = helper.absolutePos(lookedRel.above());
        looker.setPos(feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D);
        looker.setXRot(90.0F);
        helper.assertBlockPresent(crop, lookedRel);
        // A never-ticked player still carries rotation zero in the "old"
        // fields the zero-partial-tick ray reads, so snapshot them.
        looker.setOldPosAndRot();
        HitResult probe = looker.pick(8.0D, 0.0F, false);
        if (probe.getType() != HitResult.Type.BLOCK
                || !((BlockHitResult) probe).getBlockPos().equals(looked)) {
            throw new IllegalStateException("the look ray must land on the plant, eye="
                    + looker.getEyePosition(0.0F) + " view=" + looker.getViewVector(0.0F)
                    + " probe=" + probe);
        }
        runCommand(dispatcher, spiritSource(looker, helper), "cultivation herb convert");
        helper.assertBlockPresent(crop, lookedRel);
        BlockEntity lookedStored = level.getBlockEntity(looked);
        if (!(lookedStored instanceof SpiritHerbBlockEntity lookedHerb)) {
            throw new IllegalStateException("the looked plant must convert too");
        }
        int lookedGrade = lookedHerb.roll().grade();
        if (lookedGrade < SpiritRoll.MIN_GRADE || lookedGrade > SpiritRoll.MAX_GRADE) {
            throw new IllegalStateException("the raycast roll must land in band, got "
                    + lookedGrade);
        }

        // herb place: the source crop lands stamped with the arguments.
        Block placedCrop = ForgeRegistries.BLOCKS.getValue(
                new ResourceLocation("dragonminez", "meteor_flower_crop"));
        if (placedCrop == null) {
            throw new IllegalStateException("DMZ's meteor_flower_crop must be registered");
        }
        BlockPos placedRel = new BlockPos(16, 1, 0);
        BlockPos placed = helper.absolutePos(placedRel);
        BlockState placedBefore = level.getBlockState(placed);
        try {
            runCommand(dispatcher, source,
                    "cultivation herb place meteor_flower 9 demon " + coords(placed));
        } catch (RuntimeException failure) {
            // The dump rides the top-level message: the reporter prints the
            // root cause, which would otherwise hide where the plant landed.
            throw new IllegalStateException("herb place failed: " + failure.getMessage()
                    + " [at " + placed + " before=" + placedBefore
                    + " after=" + level.getBlockState(placed)
                    + " entity=" + level.getBlockEntity(placed) + "]");
        }
        helper.assertBlockPresent(placedCrop, placedRel);
        BlockEntity placedStored = level.getBlockEntity(placed);
        if (!(placedStored instanceof SpiritHerbBlockEntity placedHerb)
                || placedHerb.roll().grade() != 9
                || !"demon".equals(placedHerb.roll().bloodlineClass())) {
            throw new IllegalStateException("herb place must store the arguments");
        }

        // herb give: twenty items split into stacks of at most sixteen.
        FakePlayer herbGiver = spiritPlayer(helper, "spirit-herb-giver");
        runCommand(dispatcher, spiritSource(herbGiver, helper),
                "cultivation herb give @s zenkai_lotus 20 5 holy");
        CompoundTag herbStamp = stampedStacks(herbGiver, herbItem, 20);
        if (herbStamp.getInt("grade") != 5
                || !"holy".equals(herbStamp.getString("bloodline_class"))
                || !"zenkai_lotus".equals(herbStamp.getString("source_species"))) {
            throw new IllegalStateException("herb give must stamp the arguments, got "
                    + herbStamp);
        }

        // The omitted species rolls a registered one, stamps in band.
        FakePlayer randomGiver = spiritPlayer(helper, "spirit-random-giver");
        runCommand(dispatcher, spiritSource(randomGiver, helper), "cultivation herb give @s 3");
        int randomTotal = 0;
        int randomLargest = 0;
        CompoundTag randomStamp = null;
        ResourceLocation randomItemId = null;
        for (ItemStack stack : randomGiver.getInventory().items) {
            if (stack.isEmpty()) {
                continue;
            }
            ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(stack.getItem());
            if (itemId == null || !itemId.getPath().startsWith("spirit_")) {
                continue;
            }
            randomTotal += stack.getCount();
            randomLargest = Math.max(randomLargest, stack.getCount());
            randomStamp = stack.getTag();
            randomItemId = itemId;
        }
        if (randomTotal != 3 || randomLargest > 16 || randomStamp == null) {
            throw new IllegalStateException("the omitted species give must hand out three items"
                    + " in stacks of at most 16, got total " + randomTotal + " largest "
                    + randomLargest);
        }
        int randomGrade = randomStamp.getInt("grade");
        String randomSpecies = randomStamp.getString("source_species");
        if (randomGrade < SpiritRoll.MIN_GRADE || randomGrade > SpiritRoll.MAX_GRADE
                || randomStamp.getInt("realm_stage") != randomGrade
                || !SpiritRoll.BLOODLINE_CLASSES
                        .contains(randomStamp.getString("bloodline_class"))
                || !randomItemId.getPath().equals("spirit_" + randomSpecies)) {
            throw new IllegalStateException("an omitted herb roll must land in band and name"
                    + " its species, got " + randomStamp);
        }

        // core give: twenty cores split the same way, no species key.
        Item core = ForgeRegistries.ITEMS.getValue(
                new ResourceLocation(DragonMineZCultivation.MOD_ID, "beast_core"));
        if (core == null) {
            throw new IllegalStateException("the beast_core item must be registered");
        }
        FakePlayer coreGiver = spiritPlayer(helper, "spirit-core-giver");
        runCommand(dispatcher, spiritSource(coreGiver, helper),
                "cultivation core give @s 20 8 divine");
        CompoundTag coreStamp = stampedStacks(coreGiver, core, 20);
        if (coreStamp.getInt("grade") != 8
                || !"divine".equals(coreStamp.getString("bloodline_class"))
                || coreStamp.getInt("realm_stage") != 8
                || !coreStamp.getString("source_species").isEmpty()) {
            throw new IllegalStateException("core give must stamp the arguments, got "
                    + coreStamp);
        }
        FakePlayer bareGiver = spiritPlayer(helper, "spirit-bare-giver");
        runCommand(dispatcher, spiritSource(bareGiver, helper),
                "cultivation core give @s 2");
        CompoundTag bareStamp = stampedStacks(bareGiver, core, 2);
        int bareGrade = bareStamp.getInt("grade");
        if (bareGrade < SpiritRoll.MIN_GRADE || bareGrade > SpiritRoll.MAX_GRADE
                || bareStamp.getInt("realm_stage") != bareGrade
                || !SpiritRoll.BLOODLINE_CLASSES
                        .contains(bareStamp.getString("bloodline_class"))) {
            throw new IllegalStateException("an omitted core roll must land inside the bands,"
                    + " got " + bareStamp);
        }
        helper.succeed();
    }

    /**
     * Canon A54 (+ A54.5): a stamped spirit herb's age advance waits for
     * its realm-and-grade interval while unstamped crops keep stock
     * growth (A54.1, driven through the real random-tick path with a
     * roll-always-hits source), bonemeal rides the same gate and only
     * the vanilla max age yields the stamped drop (A54.5), a
     * player-planted spirit crop starts at realm 1 / grade 1 (A54.2,
     * through the real item-use -> place-event path), and ley accrual
     * walks the joint ladder to its cap without ever banking on the
     * first tick or falling back down.
     */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void spirit_herb_maturity_slice(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Block block = ForgeRegistries.BLOCKS.getValue(
                new ResourceLocation("dragonminez", "zenkai_lotus_crop"));
        if (!(block instanceof CropBlock crop)) {
            throw new IllegalStateException("DMZ's zenkai_lotus_crop must be a crop");
        }
        CommandDispatcher<CommandSourceStack> dispatcher =
                level.getServer().getCommands().getDispatcher();
        CommandSourceStack source = spiritSource(
                spiritPlayer(helper, "herb-maturity"), helper);

        // Three crops on farmland, two blocks apart so no neighbour's
        // survival check uproots a sibling, with a glowstone holding the
        // light level the stock random tick demands whatever the sky does.
        helper.setBlock(new BlockPos(20, 0, 0), Blocks.FARMLAND);
        helper.setBlock(new BlockPos(22, 0, 0), Blocks.FARMLAND);
        helper.setBlock(new BlockPos(24, 0, 0), Blocks.FARMLAND);
        helper.setBlock(new BlockPos(20, 1, 1), Blocks.GLOWSTONE);
        helper.setBlock(new BlockPos(22, 1, 1), Blocks.GLOWSTONE);
        helper.setBlock(new BlockPos(24, 1, 1), Blocks.GLOWSTONE);

        // The control: an unstamped crop keeps stock growth.
        BlockPos plainRel = new BlockPos(20, 1, 0);
        helper.setBlock(plainRel, crop.defaultBlockState());
        BlockPos plain = helper.absolutePos(plainRel);

        // The floor herb: realm 1 / grade 1 costs one attempt per age step.
        BlockPos floorRel = new BlockPos(22, 1, 0);
        runCommand(dispatcher, source, "cultivation herb place zenkai_lotus 1 mortal "
                + coords(helper.absolutePos(floorRel)));
        helper.assertBlockPresent(crop, floorRel);
        BlockPos floor = helper.absolutePos(floorRel);

        // The high herb: realm 9 / grade 9 costs fifteen attempts under
        // the shipped knobs (1 x (1 + 0.5 x 8) x (1 + 0.25 x 8) = 15).
        BlockPos highRel = new BlockPos(24, 1, 0);
        runCommand(dispatcher, source, "cultivation herb place zenkai_lotus 9 demon "
                + coords(helper.absolutePos(highRel)));
        helper.assertBlockPresent(crop, highRel);
        BlockPos high = helper.absolutePos(highRel);

        RandomSource alwaysHits = new AlwaysZeroRandom();
        BlockEntity floorStored = level.getBlockEntity(floor);
        if (!(floorStored instanceof SpiritHerbBlockEntity herb)) {
            throw new IllegalStateException("the floor herb must carry its block entity");
        }
        BlockEntity highStored = level.getBlockEntity(high);
        if (!(highStored instanceof SpiritHerbBlockEntity highHerb)) {
            throw new IllegalStateException("the high herb must carry its block entity");
        }
        Item herbItem = ForgeRegistries.ITEMS.getValue(
                new ResourceLocation(DragonMineZCultivation.MOD_ID, "spirit_zenkai_lotus"));
        if (herbItem == null) {
            throw new IllegalStateException("the zenkai_lotus spirit item must be registered");
        }

        // The stock random tick reads light >= 9 first: the glowstones
        // supply it, but the light engine settles off the server thread,
        // so the growth phase polls the plots before asserting the value.
        Runnable phase = () -> {
            requireGrowthLight(level, plain, "unstamped control");
            requireGrowthLight(level, floor, "floor herb");
            requireGrowthLight(level, high, "high herb");

            // A54.5: an immature stamped crop drops nothing at all.
            List<ItemStack> immature = level.getBlockState(floor).getDrops(
                    lootAt(level, floor, herb, ItemStack.EMPTY));
            if (!immature.isEmpty()) {
                throw new IllegalStateException("an immature stamped crop must drop nothing,"
                        + " got " + immature);
            }

            // A54.1: the high herb swallows its first fourteen attempts...
            for (int attempt = 1; attempt <= 14; attempt++) {
                level.getBlockState(high).randomTick(level, high, alwaysHits);
                if (crop.getAge(level.getBlockState(high)) != 0) {
                    throw new IllegalStateException("the realm-9 / grade-9 herb must swallow"
                            + " its first fourteen attempts, advanced at attempt " + attempt);
                }
            }
            // ...and matures on the fifteenth. growthAttempts 0 in the
            // diagnostics means the window opened (the block refused the
            // growth), 15 means the gate itself never opened.
            level.getBlockState(high).randomTick(level, high, alwaysHits);
            if (crop.getAge(level.getBlockState(high)) != 1) {
                throw new IllegalStateException("the fifteenth attempt must mature the high"
                        + " herb (light=" + level.getRawBrightness(high, 0)
                        + ", growthAttempts=" + highHerb.growthAttempts() + ")");
            }

            // A54.5: grown is not mature - a stamped herb below the max
            // age still drops nothing.
            List<ItemStack> grown = level.getBlockState(high).getDrops(
                    lootAt(level, high, highHerb, ItemStack.EMPTY));
            if (!grown.isEmpty()) {
                throw new IllegalStateException("a stamped herb below max age must drop"
                        + " nothing, got " + grown);
            }

            // A54.5: bonemeal rides the same gate - the high herb's window
            // just reopened on the fifteenth attempt, so the jump is
            // swallowed exactly like a random attempt.
            crop.performBonemeal(level, alwaysHits, high, level.getBlockState(high));
            if (crop.getAge(level.getBlockState(high)) != 1) {
                throw new IllegalStateException("bonemeal on a gated herb must not jump"
                        + " the age");
            }

            // The unstamped control keeps stock growth: one attempt lands.
            level.getBlockState(plain).randomTick(level, plain, alwaysHits);
            if (crop.getAge(level.getBlockState(plain)) != 1) {
                throw new IllegalStateException("an unstamped crop must keep stock growth");
            }

            // The floor herb's window is always open (interval one):
            // bonemeal lands there, and the stock attempts then walk it
            // to max age.
            crop.performBonemeal(level, alwaysHits, floor, level.getBlockState(floor));
            if (crop.getAge(level.getBlockState(floor)) < 1) {
                throw new IllegalStateException("bonemeal on an ungated herb must jump"
                        + " the age");
            }
            for (int attempt = 0; attempt < 20
                    && !crop.isMaxAge(level.getBlockState(floor)); attempt++) {
                level.getBlockState(floor).randomTick(level, floor, alwaysHits);
            }
            if (!crop.isMaxAge(level.getBlockState(floor))) {
                throw new IllegalStateException("the floor herb must reach max age at the"
                        + " stock speed");
            }

            // A54.5: only the max age yields - the mature floor herb drops
            // exactly its stamped spirit item (still realm 1 / grade 1).
            List<ItemStack> mature = level.getBlockState(floor).getDrops(
                    lootAt(level, floor, herb, ItemStack.EMPTY));
            if (mature.size() != 1 || !mature.get(0).is(herbItem)
                    || mature.get(0).getTag() == null
                    || mature.get(0).getTag().getInt("grade") != 1
                    || mature.get(0).getTag().getInt("realm_stage") != 1) {
                throw new IllegalStateException("a mature stamped crop must drop its stamped"
                        + " spirit item, got " + mature);
            }

            // A54.2's accrual: dead readings bank nothing, one whole step
            // fills one grade inside the realm, halves bank toward the next.
            if (herb.accrue(0.0D) != 0 || herb.roll().grade() != 1) {
                throw new IllegalStateException("a dead ley read must bank nothing");
            }
            if (herb.accrue(1.0D) != 1 || herb.roll().grade() != 2
                    || herb.roll().realmStage() != 1) {
                throw new IllegalStateException("one whole step must fill one grade inside"
                        + " the realm, got " + herb.roll());
            }
            if (herb.accrue(0.5D) != 0
                    || Float.compare(herb.accrualProgress(), 0.5F) != 0) {
                throw new IllegalStateException("a fractional step must bank toward the"
                        + " next rung, got progress " + herb.accrualProgress());
            }
            if (herb.accrue(0.5D) != 1 || herb.roll().grade() != 3) {
                throw new IllegalStateException("the banked halves must land the next grade");
            }

            // The cadence: the ticker stops at its interval, so the first
            // call never reads the field and never banks.
            herb.serverTick(level, floor, level.getBlockState(floor));
            if (Float.compare(herb.accrualProgress(), 0.0F) != 0) {
                throw new IllegalStateException("the first ticker call must stop at the"
                        + " cadence");
            }

            // The cap: one absurd bank walks the whole ladder and stops there.
            int realmCap = RealmLadderManager.INSTANCE.ladder(Track.ENERGY)
                    .map(ladder -> ladder.tiers().size()).orElse(12);
            herb.accrue(100000.0D);
            if (herb.roll().realmStage() != realmCap
                    || herb.roll().grade() != SpiritRoll.MAX_GRADE
                    || Float.compare(herb.accrualProgress(), 0.0F) != 0) {
                throw new IllegalStateException("the bank must stop at the ladder cap, got "
                        + herb.roll() + " progress " + herb.accrualProgress());
            }

            // A54.2's plant stamp: a player planting a spirit seed starts
            // at realm 1 / grade 1 (real item-use path). The plot is
            // carved from the terrain first or the seed refuses to place.
            BlockPos soilRel = new BlockPos(26, 0, 0);
            BlockPos plantedRel = new BlockPos(26, 1, 0);
            helper.setBlock(soilRel, Blocks.FARMLAND);
            helper.setBlock(plantedRel, Blocks.AIR);
            Item seed = ForgeRegistries.ITEMS.getValue(
                    new ResourceLocation("dragonminez", "senzu_bean_seeds_blue"));
            Block senzu = ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation("dragonminez", "senzu_blue_crop"));
            if (seed == null || senzu == null) {
                throw new IllegalStateException("DMZ's senzu beans and seeds must be"
                        + " registered");
            }
            BlockPos soil = helper.absolutePos(soilRel);
            BlockPos planted = helper.absolutePos(plantedRel);
            FakePlayer planter = spiritPlayer(helper, "herb-planter");
            planter.setPos(soil.getX() + 0.5D, soil.getY(), soil.getZ() + 0.5D);
            ItemStack seedStack = new ItemStack(seed);
            BlockHitResult hit = new BlockHitResult(
                    Vec3.atBottomCenterOf(soil), Direction.UP, soil, false);
            seedStack.useOn(new UseOnContext(
                    level, planter, InteractionHand.MAIN_HAND, seedStack, hit));
            helper.assertBlockPresent(senzu, plantedRel);
            BlockEntity plantedEntity = level.getBlockEntity(planted);
            if (!(plantedEntity instanceof SpiritHerbBlockEntity plantedHerb)
                    || !plantedHerb.isStamped()
                    || plantedHerb.roll().realmStage() != 1
                    || plantedHerb.roll().grade() != 1) {
                throw new IllegalStateException("a player-planted spirit crop must start"
                        + " at realm 1 / grade 1, got " + plantedEntity);
            }
            helper.succeed();
        };
        awaitGrowthLight(helper, level, new BlockPos[] {plain, floor, high}, 0, phase);
    }

    /**
     * Waits for the glowstones' light to settle before the growth phase
     * runs: the threaded light engine applies light off the server
     * thread (its runLightUpdates throws if driven from here), so each
     * wait re-reads the plots and only a fully lit set starts the phase.
     * The cap fails through the named precondition instead of hanging.
     *
     * @param helper the running test
     * @param level the test level
     * @param plots the crop positions that must read light 9 or above
     * @param attempt how many waits have already passed
     * @param phase the growth phase to run once the plots are lit
     */
    private static void awaitGrowthLight(GameTestHelper helper, ServerLevel level,
            BlockPos[] plots, int attempt, Runnable phase) {
        helper.runAfterDelay(attempt == 0 ? 20L : 10L, () -> {
            for (BlockPos plot : plots) {
                if (level.getRawBrightness(plot, 0) >= 9) {
                    continue;
                }
                if (attempt >= 50) {
                    requireGrowthLight(level, plot, "growth plot");
                    return;
                }
                awaitGrowthLight(helper, level, plots, attempt + 1, phase);
                return;
            }
            phase.run();
        });
    }

    /**
     * Names the stock random tick's light precondition (canon A54.5's
     * diagnostics): the vanilla path returns before any growth work
     * below light 9, so a dark plot must say so instead of failing as a
     * growth-gate problem - and the message reports whether the plot's
     * own glowstone survived, which separates a vanished light source
     * from a light engine that has not settled yet.
     *
     * @param level the test level
     * @param pos the crop about to be grown
     * @param what the crop's role in the test
     */
    private static void requireGrowthLight(ServerLevel level, BlockPos pos, String what) {
        int light = level.getRawBrightness(pos, 0);
        if (light < 9) {
            boolean glowstone = level.getBlockState(pos.relative(Direction.SOUTH))
                    .is(Blocks.GLOWSTONE);
            throw new IllegalStateException("the " + what + " needs light >= 9 for the"
                    + " stock random tick, got " + light + " at " + pos
                    + " (own glowstone present: " + glowstone + ")");
        }
    }

    /**
     * A random source that always rolls zero, so every stock growth chance
     * hits and the throttle's own accounting is what delays a maturing
     * herb. Never forked by the paths under test.
     */
    private static final class AlwaysZeroRandom implements RandomSource {
        @Override
        public RandomSource fork() {
            return this;
        }

        @Override
        public PositionalRandomFactory forkPositional() {
            throw new UnsupportedOperationException("the tests never fork the source");
        }

        @Override
        public void setSeed(long seed) {
        }

        @Override
        public int nextInt() {
            return 0;
        }

        @Override
        public int nextInt(int bound) {
            return 0;
        }

        @Override
        public long nextLong() {
            return 0L;
        }

        @Override
        public boolean nextBoolean() {
            return false;
        }

        @Override
        public float nextFloat() {
            return 0.0F;
        }

        @Override
        public double nextDouble() {
            return 0.0D;
        }

        @Override
        public double nextGaussian() {
            return 0.0D;
        }
    }

    /**
     * Canon A31: an attribute reward (every quest's ATTRIBUTES entry and
     * every attributes wish) pays AP only - its share plus the TP half
     * converted by the derived function - and never moves training points.
     * The pin is A31.2's parity claim: on the receiver's own cost curve
     * the conversion returns the point count that half was designed to
     * buy, so a reward of N pays exactly N AP at every magnitude in the
     * observed quest distribution (10 / median 74 / 100 / 340), where the
     * old flat 1/16 ratio paid 15 / 363 / 612 / 4552 at the same base.
     */
    @GameTest(template = "empty")
    public static void quest_reward_pays_ap_not_tp(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
        double tpBefore = stats.getResources().getTrainingPointsExact();
        int pendingBefore = stats.getResources().getPendingAttributePoints();
        int cumulative = 0;
        int lastGain = 0;
        for (int amount : new int[] {10, 74, 100, 340}) {
            double tp = stats.estimateAttributeRewardTp(amount);
            if (tp <= 0.0D) {
                throw new IllegalStateException("the TP half must anchor the"
                        + " conversion at amount " + amount + ", got " + tp);
            }
            int designed = TpApConversion.attributeRewardAp(stats, amount);
            if (designed != amount) {
                throw new IllegalStateException("the derived function must pay"
                        + " the designed attribute value: amount " + amount
                        + " -> " + designed + " AP");
            }

            stats.grantAttributeReward(amount);

            int gain = stats.getResources().getPendingAttributePoints()
                    - pendingBefore - cumulative;
            if (gain != amount) {
                throw new IllegalStateException("expected " + amount + " AP from"
                        + " the conversion, got " + gain);
            }
            if (gain <= lastGain) {
                throw new IllegalStateException("a bigger reward must pay more"
                        + " AP: " + lastGain + " then " + gain);
            }
            cumulative += gain;
            lastGain = gain;
        }
        if (stats.getResources().getTrainingPointsExact() != tpBefore) {
            throw new IllegalStateException("quests must not pay TP: " + tpBefore
                    + " -> " + stats.getResources().getTrainingPointsExact());
        }
        helper.succeed();
    }

    /**
     * Canon A31: raw TPS-typed rewards and wishes convert through the
     * derived function - AP granted, training points untouched. The pins
     * are the function's key points on the reference curve (DMZ's shipped
     * stat cost: the first points floor at 16 TP, the discount reaches
     * 140 points, then 16 + 1.25 x stats): 16 TP -&gt; 1 AP (the
     * calibration anchor), 100 -&gt; 6, 1000 -&gt; 62, 5000 -&gt; 115 and
     * the legacy 81200 magnitude -&gt; 360. Strictly increasing across
     * them, never above the old flat 1/16 count (every stat point costs
     * at least 16 TP), and the reward line quotes the number the grant
     * actually pays.
     */
    @GameTest(template = "empty")
    public static void tps_reward_and_wish_convert_to_ap(GameTestHelper helper) {
        FakePlayer player = spiritPlayer(helper, "tp-ap-convert");
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
        double tpBefore = stats.getResources().getTrainingPointsExact();
        int pendingBefore = stats.getResources().getPendingAttributePoints();

        int[] magnitudes = {16, 100, 1000, 5000, 81200};
        int[] expected = {1, 6, 62, 115, 360};
        int previous = 0;
        for (int i = 0; i < magnitudes.length; i++) {
            int ap = TpApConversion.toAp(magnitudes[i]);
            if (ap != expected[i]) {
                throw new IllegalStateException(magnitudes[i] + " TP must convert"
                        + " to " + expected[i] + " AP on the reference curve,"
                        + " got " + ap);
            }
            if (ap <= previous) {
                throw new IllegalStateException("the conversion must be strictly"
                        + " increasing: " + previous + " then " + ap);
            }
            if (ap > magnitudes[i] / 16) {
                throw new IllegalStateException("the derived count can never"
                        + " exceed the old flat 1/16 ratio: " + ap + " AP from "
                        + magnitudes[i] + " TP");
            }
            previous = ap;
        }

        new TPSReward(100).giveReward(player);
        int rewardDelta = stats.getResources().getPendingAttributePoints()
                - pendingBefore;
        if (rewardDelta != 6) {
            throw new IllegalStateException("a 100 TP reward must convert to"
                    + " 6 AP, got " + rewardDelta);
        }

        // The quest line previews the very number the grant pays.
        Component description = new TPSReward(100).getDescription();
        if (!(description.getContents() instanceof TranslatableContents line)
                || !"dragonminez_cultivation.reward.tps_ap".equals(line.getKey())
                || line.getArgs().length == 0
                || !(line.getArgs()[0] instanceof Number)
                || ((Number) line.getArgs()[0]).intValue() != rewardDelta) {
            throw new IllegalStateException("the reward line must quote the"
                    + " converted AP the grant pays (" + rewardDelta + "), got "
                    + description);
        }

        new TPSWish("wish.test.tps", "wish.test.tps.desc", 5000).grant(player);
        int wishDelta = stats.getResources().getPendingAttributePoints()
                - pendingBefore - rewardDelta;
        if (wishDelta != 115) {
            throw new IllegalStateException("a 5000 TP wish must convert to"
                    + " 115 AP, got " + wishDelta);
        }
        if (stats.getResources().getTrainingPointsExact() != tpBefore) {
            throw new IllegalStateException("TP conversions must never pay training points");
        }
        helper.succeed();
    }

    /**
     * Canon A31.3: the realm bands ship as canon (Shenron 1-5, Porunga
     * and Porunga Daima 6-9), invalid pairs clamp instead of crashing,
     * and every stamped wish stack lands inside its dragon's band.
     */
    @GameTest(template = "empty")
    public static void wish_material_stamps_stay_in_realms(GameTestHelper helper) {
        assertBand(DragonWishRealms.forDragon("shenron"), 1, 5, "shenron");
        assertBand(DragonWishRealms.forDragon("porunga"), 6, 9, "porunga");
        assertBand(DragonWishRealms.forDragon("porunga_daima"), 6, 9, "porunga_daima");

        DragonWishRealms.RealmRange wide = DragonWishRealms.clamped(0, 99);
        if (wide.min() != 1 || wide.max() != 12) {
            throw new IllegalStateException("an out-of-ladder pair must clamp to 1..12,"
                    + " got " + wide);
        }
        DragonWishRealms.RealmRange reversed = DragonWishRealms.clamped(9, 3);
        if (reversed.min() != 9 || reversed.max() != 9) {
            throw new IllegalStateException("a reversed pair must collapse to its min,"
                    + " got " + reversed);
        }

        Random random = new Random(42L);
        for (String dragon : DragonWishInjector.DRAGONS) {
            DragonWishRealms.RealmRange band = DragonWishRealms.forDragon(dragon);
            for (RealmMaterialWish.Kind kind : RealmMaterialWish.Kind.values()) {
                for (int i = 0; i < 64; i++) {
                    assertWishStamp(RealmMaterialWish.stampedStack(dragon, kind, random),
                            band, kind, dragon);
                }
            }
        }
        helper.succeed();
    }

    /**
     * Canon A31.3 seam: both load paths funnel through the injector, so
     * every dragon list carries exactly one herb and one core wish - a
     * second load must not duplicate them.
     */
    @GameTest(template = "empty")
    public static void material_wishes_register_on_every_dragon(GameTestHelper helper) {
        WishManager.loadWishes(helper.getLevel().getServer());
        for (String dragon : DragonWishInjector.DRAGONS) {
            int[] counts = materialWishCounts(dragon);
            if (counts[0] != 1 || counts[1] != 1) {
                throw new IllegalStateException(dragon + " must carry exactly one material"
                        + " wish of each kind, got herbs=" + counts[0]
                        + " cores=" + counts[1]);
            }
        }

        WishManager.loadWishes(helper.getLevel().getServer());
        for (String dragon : DragonWishInjector.DRAGONS) {
            int[] counts = materialWishCounts(dragon);
            if (counts[0] != 1 || counts[1] != 1) {
                throw new IllegalStateException("a reload must not duplicate " + dragon
                        + "'s material wishes, got herbs=" + counts[0]
                        + " cores=" + counts[1]);
            }
        }

        // Canon A31.1: DMZ's TP-naming wish keys read back as our AP keys
        // (the rewrite runs on freshly built wishes too, not just loaded ones).
        AttributesWish powerBoost = new AttributesWish(
                "wish.shenron.attributes.name", "wish.shenron.attributes.desc", 100);
        if (!"wish.dragonminez_cultivation.power_boost_shenron.desc"
                .equals(powerBoost.getDescription())) {
            throw new IllegalStateException("the Power Boost description must rewrite"
                    + " to AP text, got " + powerBoost.getDescription());
        }
        TPSWish trainingPoints = new TPSWish(
                "wish.shenron.tps.name", "wish.shenron.tps.desc", 5000);
        if (!"wish.dragonminez_cultivation.training_points.name"
                .equals(trainingPoints.getName())
                || !"wish.dragonminez_cultivation.training_points_shenron.desc"
                        .equals(trainingPoints.getDescription())) {
            throw new IllegalStateException("the Training Points wish must read as AP,"
                    + " got name=" + trainingPoints.getName()
                    + " desc=" + trainingPoints.getDescription());
        }
        helper.succeed();
    }

    /**
     * @param band the band a dragon ships
     * @param min the canon default lower bound
     * @param max the canon default upper bound
     * @param dragon the dragon the defaults name
     */
    private static void assertBand(DragonWishRealms.RealmRange band,
                                   int min, int max, String dragon) {
        if (band.min() != min || band.max() != max) {
            throw new IllegalStateException(dragon + " must default to realms "
                    + min + "-" + max + ", got " + band);
        }
    }

    /**
     * @param stack one stamped wish stack
     * @param band the granting dragon's band
     * @param kind what the wish grants
     * @param dragon the granting dragon
     */
    private static void assertWishStamp(ItemStack stack, DragonWishRealms.RealmRange band,
                                        RealmMaterialWish.Kind kind, String dragon) {
        CompoundTag tag = stack.getTag();
        if (tag == null || stack.getCount() != 16) {
            throw new IllegalStateException(dragon + " " + kind + " wish must hand a stamped"
                    + " 16-stack, got " + stack);
        }
        int realm = tag.getInt(SpiritStamps.REALM_STAGE);
        if (realm < band.min() || realm > band.max()) {
            throw new IllegalStateException(dragon + " " + kind + " realm " + realm
                    + " must sit inside " + band);
        }
        if (tag.getInt(SpiritStamps.GRADE) != RealmMaterialWish.WISH_GRADE) {
            throw new IllegalStateException("wish stacks must stamp grade "
                    + RealmMaterialWish.WISH_GRADE + ", got " + tag);
        }
        if (!SpiritRoll.BLOODLINE_CLASSES.contains(tag.getString(SpiritStamps.BLOODLINE_CLASS))) {
            throw new IllegalStateException("wish stacks must roll a bloodline class,"
                    + " got " + tag);
        }
        String species = tag.getString(SpiritStamps.SOURCE_SPECIES);
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        boolean spiritHerb = itemId.getPath().startsWith("spirit_");
        if (kind == RealmMaterialWish.Kind.HERB ? species.isEmpty() || !spiritHerb
                : !species.isEmpty() || !itemId.getPath().equals("beast_core")) {
            throw new IllegalStateException(dragon + " " + kind + " wish must stamp its own"
                    + " carrier, got " + itemId + " " + tag);
        }
    }

    /**
     * @param dragon the dragon whose list is counted
     * @return {herb wishes, core wishes} present in that dragon's list
     */
    private static int[] materialWishCounts(String dragon) {
        List<Wish> wishes = WishManager.getAllWishes().get(dragon);
        if (wishes == null) {
            throw new IllegalStateException(dragon + " must have a wish list");
        }
        int herbs = 0;
        int cores = 0;
        for (Wish wish : wishes) {
            if (DragonWishInjector.HERB_NAME_KEY.equals(wish.getName())) {
                herbs++;
            }
            if (DragonWishInjector.CORE_NAME_KEY.equals(wish.getName())) {
                cores++;
            }
            if (wish instanceof RealmMaterialWish material
                    && !dragon.equals(material.dragonId())) {
                throw new IllegalStateException("material wishes must carry their dragon,"
                        + " got " + material.dragonId() + " under " + dragon);
            }
        }
        return new int[] {herbs, cores};
    }

    /**
     * Swallowing a pill (canon A11, A30, A41): exactly one pill leaves
     * the stack, the taker gains a boost of the path the SINGLE pill
     * item's {@code pill_path} stamp names - body, ki and spirit each
     * land their own path off the one registry item - the path's mob
     * effect carries the dose duration as its HUD timer, the display
     * name composes from the same stamp (A25), and the use is refused
     * only when the pills config is off or the path stamp is missing.
     */
    @GameTest(template = "empty")
    public static void pill_consume_grants_matching_boost(GameTestHelper helper) {
        // A25/A41: the name composes from the stamp; the plain row
        // keeps the base "Meditation Pill".
        if (!"Meditation Pill (§cBody§r)".equals(
                pathPill(Track.PHYSICAL).getHoverName().getString())
                || !"Meditation Pill (§bKi§r)".equals(
                pathPill(Track.ENERGY).getHoverName().getString())
                || !"Meditation Pill".equals(
                new ItemStack(Items.PILL.get()).getHoverName().getString())) {
            throw new IllegalStateException("pill names must compose from"
                    + " pill_path");
        }
        // A53/A53.1: the type axis is semantic family data, outside
        // the model chain - its ordinal resolves the four families
        // (0-3), defaults to meditation unstamped; path feeds texture.
        if (PillItem.typeOf(new ItemStack(Items.PILL.get())) != null
                || PillItem.typeOrdinal(new ItemStack(Items.PILL.get())) != 0
                || PillItem.typeOrdinal(
                        typePill(PillItem.TYPE_NOURISHMENT)) != 1
                || PillItem.typeOrdinal(typePill(PillItem.TYPE_SENZU)) != 2
                || PillItem.typeOrdinal(
                        typePill(PillItem.TYPE_TEMPORARY_BUFF)) != 3
                || PillItem.typeOf(typePill(PillItem.TYPE_SENZU)) == null) {
            throw new IllegalStateException("pill_type must resolve the"
                    + " texture ordinal with a meditation default");
        }
        // A56: the pairing table - each (path, type) pair resolves its
        // own effect, an absent type defaults to meditation, and the
        // senzu pair and a null path stay inert (M6).
        for (Track path : Track.values()) {
            Object meditation = Effects.pillEffect(
                    path, PillItem.TYPE_MEDITATION);
            Object nourishment = Effects.pillEffect(
                    path, PillItem.TYPE_NOURISHMENT);
            Object temporary = Effects.pillEffect(
                    path, PillItem.TYPE_TEMPORARY_BUFF);
            if (meditation == null || nourishment == null
                    || temporary == null || meditation == nourishment
                    || meditation == temporary || nourishment == temporary
                    || Effects.pillEffect(path, PillItem.TYPE_SENZU) != null
                    || Effects.pillEffect(path, null) != meditation) {
                throw new IllegalStateException("the (path, type) pairing"
                        + " table must resolve one effect per pair with a"
                        + " meditation default, got " + path);
            }
        }
        if (Effects.pillEffect(null, PillItem.TYPE_MEDITATION) != null) {
            throw new IllegalStateException(
                    "a null path must stay inert (canon A56)");
        }
        // A49 + A56: a stamped pill lists its PAIRED effect the way a
        // vanilla potion does - the same (path, type) pair the consume
        // applies, built from the same dose - and unstamped lists none.
        List<Component> effectLines = new ArrayList<>();
        ItemStack stampedKi = pathPill(Track.ENERGY);
        stampedKi.getItem().appendHoverText(stampedKi, helper.getLevel(),
                effectLines, TooltipFlag.NORMAL);
        boolean effectListed = false;
        for (Component line : effectLines) {
            effectListed |= treeHasKey(line, Effects.pillEffect(
                    Track.ENERGY, PillItem.TYPE_MEDITATION)
                    .get().getDescriptionId());
        }
        if (!effectListed) {
            throw new IllegalStateException("a stamped pill must list its"
                    + " effect like a vanilla potion, got " + effectLines);
        }
        // A56: the pair swaps with the type stamp - a ki nourishment
        // pill lists pill_nourishment_ki, never the meditation pair.
        effectLines.clear();
        ItemStack nourishment = pathPill(Track.ENERGY);
        nourishment.getOrCreateTag().putString(PillItem.TAG_PILL_TYPE,
                PillItem.TYPE_NOURISHMENT);
        nourishment.getItem().appendHoverText(nourishment, helper.getLevel(),
                effectLines, TooltipFlag.NORMAL);
        boolean pairedListed = false;
        for (Component line : effectLines) {
            pairedListed |= treeHasKey(line, Effects.pillEffect(
                    Track.ENERGY, PillItem.TYPE_NOURISHMENT)
                    .get().getDescriptionId());
        }
        if (!pairedListed) {
            throw new IllegalStateException("a nourishment pill must list its"
                    + " paired effect, got " + effectLines);
        }
        effectLines.clear();
        ItemStack unstampedPill = new ItemStack(Items.PILL.get());
        unstampedPill.getItem().appendHoverText(unstampedPill,
                helper.getLevel(), effectLines, TooltipFlag.NORMAL);
        if (!effectLines.isEmpty()) {
            throw new IllegalStateException("an unstamped pill must list"
                    + " nothing (A24), got " + effectLines);
        }
        assertConsume(helper, Track.PHYSICAL, PillItem.TYPE_MEDITATION);
        assertConsume(helper, Track.ENERGY, PillItem.TYPE_MEDITATION);
        assertConsume(helper, Track.SPIRITUAL, PillItem.TYPE_MEDITATION);
        // A56: a nourishment-stamped pill applies ITS pair, not the
        // meditation one - same dose math, different effect identity.
        assertConsume(helper, Track.ENERGY, PillItem.TYPE_NOURISHMENT);
        // A second pill replaces both the boost and the HUD line: the
        // superseded path's effect must not linger (canon A30).
        Player switcher = helper.makeMockPlayer();
        CultivationData switchData = switcher
                .getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
        ItemStack bodyPill = pathPill(Track.PHYSICAL);
        switcher.setItemInHand(InteractionHand.MAIN_HAND, bodyPill);
        bodyPill.getItem().use(helper.getLevel(), switcher,
                InteractionHand.MAIN_HAND);
        ItemStack kiPill = pathPill(Track.ENERGY);
        switcher.setItemInHand(InteractionHand.MAIN_HAND, kiPill);
        kiPill.getItem().use(helper.getLevel(), switcher,
                InteractionHand.MAIN_HAND);
        if (switcher.getEffect(Effects.pillEffect(Track.PHYSICAL,
                        PillItem.TYPE_MEDITATION).get()) != null
                || switcher.getEffect(Effects.pillEffect(Track.ENERGY,
                        PillItem.TYPE_MEDITATION).get()) == null) {
            throw new IllegalStateException("the ki pill must replace the body"
                    + " pill's HUD line");
        }
        CultivationData.PillBoost switched = switchData.pillBoost(
                helper.getLevel().getGameTime());
        if (switched == null || switched.path() != Track.ENERGY) {
            throw new IllegalStateException("the ki pill must replace the boost,"
                    + " got " + switched);
        }
        // A41: without a path stamp there is nothing to quicken - the
        // plain registry row passes through untouched and stays held.
        Player bare = helper.makeMockPlayer();
        ItemStack plain = new ItemStack(Items.PILL.get());
        plain.setCount(2);
        bare.setItemInHand(InteractionHand.MAIN_HAND, plain);
        InteractionResultHolder<ItemStack> refused = plain.getItem().use(
                helper.getLevel(), bare, InteractionHand.MAIN_HAND);
        if (refused.getResult() == InteractionResult.SUCCESS
                || bare.getItemInHand(InteractionHand.MAIN_HAND).getCount()
                        != 2) {
            throw new IllegalStateException("an unstamped pill must pass"
                    + " through unclaimed, got " + refused.getResult());
        }
        helper.succeed();
    }

    /**
     * The AP purchase channel (owner ruling 3 + ruling 4's scale):
     * pending attribute points spend onto the purity attributes
     * through their ONE composition point - the gain is the points'
     * span in divisor units (0 points = neutral 1.0, the anchor's
     * points = the full 10.0 ceiling), the anchor caps the stat, the
     * ledger records the write so the death rebuild reproduces it,
     * and a non-purity key or a dead click spends nothing.
     */
    @GameTest(template = "empty")
    public static void purity_ap_purchase(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        Resources resources = stats(player).getResources();
        int anchor = CultivationConfig.purityStatAnchor();
        if (anchor != 10000) {
            throw new IllegalStateException(
                    "the anchor ships at the ruled 10000, got " + anchor);
        }
        if (CultivationAttributes.statValue(player, "ki_purity") != 0
                || CultivationAttributes.purityValue(player,
                        "ki_purity") != 1.0D) {
            throw new IllegalStateException(
                    "the stat must start neutral at 0 points");
        }

        // A normal click: 10 AP in, 10 points (and the matching
        // divisor gain) out, the pool down by the same amount.
        resources.addPendingAttributePoints(10);
        int before = resources.getPendingAttributePoints();
        int spent = PurityPurchase.buy(player, "ki_purity", 10);
        double expected = 1.0D + 10.0D
                * CultivationAttributes.DIVISOR_SPAN / anchor;
        if (spent != 10 || resources.getPendingAttributePoints()
                != before - 10) {
            throw new IllegalStateException(
                    "a click must spend its AP exactly once");
        }
        if (CultivationAttributes.statValue(player, "ki_purity") != 10
                || Math.abs(CultivationAttributes.purityValue(player,
                        "ki_purity") - expected) > 1.0E-9D) {
            throw new IllegalStateException(
                    "10 AP must buy exactly 10 points of divisor");
        }
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
        if (Math.abs(data.focusGain("ki_purity")
                - (expected - 1.0D)) > 1.0E-9D) {
            throw new IllegalStateException(
                    "the purchase must ledger like a focus payout"
                            + " (death rebuild reads the ledger)");
        }

        // The anchor is the cap (ruling 4: anchor points = full
        // 10.0): the rest of the pool buys up to it, then stops.
        resources.addPendingAttributePoints(anchor);
        int rest = PurityPurchase.buy(player, "ki_purity",
                Integer.MAX_VALUE);
        if (rest != anchor - 10 || CultivationAttributes.statValue(
                player, "ki_purity") != anchor) {
            throw new IllegalStateException(
                    "the pool must cap at the anchor, spent " + rest);
        }
        if (Math.abs(CultivationAttributes.purityValue(player,
                "ki_purity") - 10.0D) > 1.0E-9D) {
            throw new IllegalStateException(
                    "the anchor's points must be the full 10.0 benefit");
        }
        if (PurityPurchase.buy(player, "ki_purity", 10) != 0) {
            throw new IllegalStateException(
                    "a capped stat must refuse further purchases");
        }

        // The whitelist (ruling 3): only the two purity stats, only
        // positive clicks - a DMZ main stat never moves here.
        if (PurityPurchase.buy(player, "str", 10) != 0
                || PurityPurchase.buy(player, "ki_purity", 0) != 0
                || PurityPurchase.buy(player, "ki_purity", -5) != 0) {
            throw new IllegalStateException(
                    "only positive clicks on purity stats may spend AP");
        }

        // BPR rides the same channel.
        resources.addPendingAttributePoints(7);
        if (PurityPurchase.buy(player, "blood_purity", 7) != 7
                || CultivationAttributes.statValue(player,
                        "blood_purity") != 7) {
            throw new IllegalStateException(
                    "blood Purity must be purchasable like ki Purity");
        }
        helper.succeed();
    }

    /**
     * The A38 base cost scale: DMZ's raw ki and stamina costs
     * multiply by {@code costs.baseScale} (default 10.0) at the
     * funnels the purity divisors divide - the ki and stamina
     * funnels run here for real (the common mixin array applies on
     * this server), asserting the default x10, the Blood Purity
     * divisor composing multiplicatively on top, and the knob
     * overriding the default. The HP funnels share the same
     * expression but sit in private call paths a GameTest cannot
     * reach; their composition is javap-verified instead.
     */
    @GameTest(template = "empty")
    public static void cost_base_scale_composition(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        Resources resources = stats(player).getResources();

        // A38's default ships at 10.0.
        if (CultivationConfig.baseCostScale() != 10.0D) {
            throw new IllegalStateException(
                    "costs.baseScale must default to 10.0, got "
                            + CultivationConfig.baseCostScale());
        }

        // Ki funnel: raw x baseScale x kiCostMultiplier, neutral KPR
        // and no surge on a mock holder (raw 0.5 keeps every spend
        // inside the mock's small pools - they clamp at the max).
        resources.addEnergy(1000.0F);
        float energyBefore = resources.getCurrentEnergy();
        resources.removeEnergy(0.5F);
        double spentKi = energyBefore - resources.getCurrentEnergy();
        double expectedKi = 0.5D * CultivationConfig.baseCostScale()
                * CultivationConfig.kiCostMultiplier();
        if (Math.abs(spentKi - expectedKi) > 1.0E-3D) {
            throw new IllegalStateException(
                    "ki spend must be raw x baseScale x multiplier, got "
                            + spentKi + " expected " + expectedKi);
        }

        // Stamina funnel at neutral Blood Purity, then with the
        // divisor at 2.0: the purity factor must divide the scaled
        // cost exactly once (raw x baseScale x multiplier / 2).
        resources.addStamina(1000.0F);
        float staminaBefore = resources.getCurrentStamina();
        resources.removeStamina(0.5F);
        double spentNeutral = staminaBefore - resources.getCurrentStamina();
        double expectedNeutral = 0.5D * CultivationConfig.baseCostScale()
                * CultivationConfig.staminaCostMultiplier();
        if (Math.abs(spentNeutral - expectedNeutral) > 1.0E-3D) {
            throw new IllegalStateException(
                    "stamina spend must be raw x baseScale x multiplier, got "
                            + spentNeutral + " expected " + expectedNeutral);
        }
        Attribute blood = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation(DragonMineZCultivation.MOD_ID,
                        "blood_purity"));
        if (blood == null) {
            throw new IllegalStateException(
                    "blood_purity attribute must register");
        }
        AttributeInstance bloodInstance = player.getAttribute(blood);
        if (bloodInstance == null) {
            throw new IllegalStateException(
                    "players must carry blood_purity");
        }
        AttributeWrites.addGain(bloodInstance, AspectCatalog.SOURCE, 1.0D);
        if (CultivationAttributes.purityValue(player,
                "blood_purity") != 2.0D) {
            throw new IllegalStateException(
                    "blood Purity must read 2.0 for the division check");
        }
        resources.addStamina(1000.0F);
        float dividedBefore = resources.getCurrentStamina();
        resources.removeStamina(0.5F);
        double spentDivided = dividedBefore - resources.getCurrentStamina();
        double expectedDivided = expectedNeutral / 2.0D;
        if (Math.abs(spentDivided - expectedDivided) > 1.0E-3D) {
            throw new IllegalStateException(
                    "purity must divide the scaled cost once, got "
                            + spentDivided + " expected " + expectedDivided);
        }

        // The knob overrides the default across the whole
        // composition (set through the spec, reset in finally).
        java.lang.reflect.Field knob;
        ForgeConfigSpec.DoubleValue baseScale;
        try {
            knob = CultivationConfig.class.getDeclaredField(
                    "BASE_COST_SCALE");
            knob.setAccessible(true);
            baseScale = (ForgeConfigSpec.DoubleValue) knob.get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                    "the costs.baseScale knob must stay reachable", e);
        }
        try {
            baseScale.set(20.0D);
            resources.addEnergy(1000.0F);
            float knobBefore = resources.getCurrentEnergy();
            resources.removeEnergy(0.5F);
            double spentKnob = knobBefore - resources.getCurrentEnergy();
            double expectedKnob = 0.5D * 20.0D
                    * CultivationConfig.kiCostMultiplier();
            if (Math.abs(spentKnob - expectedKnob) > 1.0E-3D) {
                throw new IllegalStateException(
                        "the costs.baseScale knob must drive the funnel, got "
                                + spentKnob + " expected " + expectedKnob);
            }
        } finally {
            baseScale.set(10.0D);
        }
        helper.succeed();
    }

    /**
     * Path match (canon A11): the boost scales only a focus on ITS
     * path - every other path's focus pays the unscaled yield - and
     * research, form and held-item spirit foci belong to the spirit
     * path alone.
     */
    @GameTest(template = "empty")
    public static void pill_boost_path_match(GameTestHelper helper) {
        CultivationData data = pillData(helper);
        long now = helper.getLevel().getGameTime();
        double base = 4.0D;
        data.applyPillBoost(Track.PHYSICAL, 2.0D, now + 6000L);
        assertBoosted(data, base, "realm:physical", 8.0D, now);
        assertBoosted(data, base, "aspect:str", 8.0D, now);
        assertBoosted(data, base, "realm:energy", 4.0D, now);
        assertBoosted(data, base, "aspect:ene", 4.0D, now);
        assertBoosted(data, base, "research:pills", 4.0D, now);
        assertBoosted(data, base, "form", 4.0D, now);
        data.applyPillBoost(Track.ENERGY, 1.5D, now + 6000L);
        assertBoosted(data, base, "realm:energy", 6.0D, now);
        assertBoosted(data, base, "aspect:ki_purity", 6.0D, now);
        assertBoosted(data, base, "realm:physical", 4.0D, now);
        assertBoosted(data, base, "research:pills", 4.0D, now);
        data.applyPillBoost(Track.SPIRITUAL, 3.0D, now + 6000L);
        assertBoosted(data, base, "realm:spiritual", 12.0D, now);
        assertBoosted(data, base, "research:pills", 12.0D, now);
        assertBoosted(data, base, "form", 12.0D, now);
        assertBoosted(data, base, "realm:energy", 4.0D, now);
        assertBoosted(data, base, "aspect:vit", 4.0D, now);
        helper.succeed();
    }

    /**
     * Expiry (canon A11): the boost pays right up to its expiry game
     * time, reads as none at it, and the cleanup is owed - while an
     * unexpired boost survives the save/load round trip and one that
     * expired while offline pays nothing on the way back in.
     */
    @GameTest(template = "empty")
    public static void pill_boost_expiry(GameTestHelper helper) {
        CultivationData data = pillData(helper);
        MeditationYield.Focus ki = MeditationYield.parseFocus("realm:energy");
        data.applyPillBoost(Track.ENERGY, 2.0D, 1000L);
        data.clearDirty();
        if (Math.abs(PillBoosts.boosted(4.0D, data, ki, 999L) - 8.0D) > 1.0E-9D) {
            throw new IllegalStateException("the boost must pay before its expiry");
        }
        if (Math.abs(PillBoosts.boosted(4.0D, data, ki, 1000L) - 4.0D) > 1.0E-9D) {
            throw new IllegalStateException("an expired boost must not scale the yield");
        }
        if (data.pillBoost(1000L) != null || !data.pillPathId().isEmpty()
                || !data.isDirty()) {
            throw new IllegalStateException("the expired boost must be cleared and"
                    + " owed a sync");
        }
        data.applyPillBoost(Track.PHYSICAL, 1.5D, 5000L);
        CultivationData rejoined = new CultivationData();
        rejoined.load(data.save());
        CultivationData.PillBoost restored = rejoined.pillBoost(4999L);
        if (restored == null || restored.path() != Track.PHYSICAL
                || Math.abs(restored.multiplier() - 1.5D) > 1.0E-9D) {
            throw new IllegalStateException("an unexpired boost must survive the"
                    + " NBT round trip, got " + restored);
        }
        if (rejoined.pillBoost(5000L) != null || !rejoined.pillPathId().isEmpty()) {
            throw new IllegalStateException("a boost that expired while offline"
                    + " must read as none");
        }
        helper.succeed();
    }

    /**
     * Scaling bounds (canon A11): an unstamped pill reads exactly the
     * base duration and neutral-purity potency, both curves rise with
     * their stamps, and every stamp clamps inside the config caps.
     */
    @GameTest(template = "empty")
    public static void pill_scaling_bounds(GameTestHelper helper) {
        long baseTicks = Math.round(
                CultivationConfig.pillsBaseDurationSeconds() * 20.0D);
        PillBoosts.Dose plain = PillBoosts.dose(new ItemStack(Items.PILL.get()));
        if (plain.durationTicks() != baseTicks) {
            throw new IllegalStateException("an unstamped pill must last exactly"
                    + " the base duration, got " + plain.durationTicks());
        }
        double neutral = 1.0D + CultivationConfig.pillsBasePotency();
        if (Math.abs(plain.multiplier() - neutral) > 1.0E-9D) {
            throw new IllegalStateException("an unstamped pill must carry the"
                    + " neutral-purity potency, got " + plain.multiplier());
        }
        PillBoosts.Dose realmOne = PillBoosts.dose(
                stampedInt(Items.PILL.get(), PillBoosts.TAG_PILL_REALM, 1));
        PillBoosts.Dose realmHigh = PillBoosts.dose(
                stampedInt(Items.PILL.get(), PillBoosts.TAG_PILL_REALM, 1000));
        if (realmOne.durationTicks() <= plain.durationTicks()
                || realmHigh.durationTicks() < realmOne.durationTicks()) {
            throw new IllegalStateException("duration must rise with the realm stamp");
        }
        if (realmHigh.durationTicks() > Math.round(
                CultivationConfig.pillsMaxDurationSeconds() * 20.0D)) {
            throw new IllegalStateException("duration must respect the ceiling, got "
                    + realmHigh.durationTicks());
        }
        PillBoosts.Dose gradeOne = PillBoosts.dose(
                stampedInt(Items.PILL.get(), PillBoosts.TAG_GRADE, 1));
        PillBoosts.Dose gradeHigh = PillBoosts.dose(
                stampedInt(Items.PILL.get(), PillBoosts.TAG_GRADE, 1000));
        PillBoosts.Dose pure = PillBoosts.dose(
                stampedFloat(Items.PILL.get(), PillBoosts.TAG_PURITY, 5.0F));
        PillBoosts.Dose foul = PillBoosts.dose(
                stampedFloat(Items.PILL.get(), PillBoosts.TAG_PURITY, -1.0F));
        if (gradeOne.multiplier() <= plain.multiplier()
                || gradeHigh.multiplier() < gradeOne.multiplier()
                || pure.multiplier() <= foul.multiplier()) {
            throw new IllegalStateException("potency must rise with grade and purity");
        }
        if (plain.multiplier() < 1.0D
                || gradeHigh.multiplier()
                        > CultivationConfig.pillsMaxPotencyMultiplier()) {
            throw new IllegalStateException("potency must stay inside 1 and the"
                    + " configured ceiling, got " + gradeHigh.multiplier());
        }
        helper.succeed();
    }

    /**
     * One meditation pill stamped with its path (canon A41): the
     * single pill item takes its identity from {@code pill_path}.
     *
     * @param path the path the pill must quicken
     * @return a stamped pill stack
     */
    private static ItemStack pathPill(Track path) {
        ItemStack stack = new ItemStack(Items.PILL.get());
        stack.getOrCreateTag().putString(PillItem.TAG_PILL_PATH,
                PillItem.pathId(path));
        return stack;
    }

    /**
     * One pill stamped with its family type (canons A53/A53.1): the
     * semantic family data, independent of the path.
     *
     * @param type the {@code pill_type} value
     * @return a stamped pill stack
     */
    private static ItemStack typePill(String type) {
        ItemStack stack = new ItemStack(Items.PILL.get());
        stack.getOrCreateTag().putString(PillItem.TAG_PILL_TYPE, type);
        return stack;
    }

    /**
     * One swallow: the pill applies its paired boost and that (path,
     * pill_type) pair's mob effect for the dose's duration, eats
     * exactly one item off the stack, and the result is never a
     * pass-through (canons A41 + A56).
     *
     * @param helper the running test
     * @param expected the path that pill must boost
     * @param type the pill family the pair resolves through
     */
    private static void assertConsume(GameTestHelper helper, Track expected,
                                      String type) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        if (data.pillBoost(helper.getLevel().getGameTime()) != null) {
            throw new IllegalStateException("a fresh state carries no pill boost");
        }
        ItemStack held = pathPill(expected);
        held.getOrCreateTag().putString(PillItem.TAG_PILL_TYPE, type);
        held.setCount(3);
        PillBoosts.Dose dose = PillBoosts.dose(held);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        InteractionResultHolder<ItemStack> result = held.getItem().use(
                helper.getLevel(), player, InteractionHand.MAIN_HAND);
        if (result.getResult() != InteractionResult.SUCCESS) {
            throw new IllegalStateException("a pill use must succeed, got "
                    + result.getResult());
        }
        ItemStack after = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (after.getCount() != 2) {
            throw new IllegalStateException("one pill must be swallowed, got "
                    + after.getCount());
        }
        CultivationData.PillBoost boost = data.pillBoost(
                helper.getLevel().getGameTime());
        if (boost == null || boost.path() != expected) {
            throw new IllegalStateException("the pill must boost " + expected
                    + ", got " + boost);
        }
        if (boost.multiplier() < 1.0D
                || boost.expiresAt() <= helper.getLevel().getGameTime()) {
            throw new IllegalStateException("the boost must carry a live dose, got "
                    + boost);
        }
        // Canons A30 + A56: the mob effect is the player-facing line -
        // its identity is the (path, type) pair, duration = the dose.
        MobEffect applied = Effects.pillEffect(expected, type).get();
        MobEffectInstance effect = player.getEffect(applied);
        if (effect == null || effect.getAmplifier() != 0
                || effect.getDuration() != dose.durationTicks()) {
            throw new IllegalStateException("the pill must apply its paired"
                    + " effect for the dose duration, got " + effect);
        }
        // One dose, one HUD line across the whole pairing table: no
        // other pair (path x type) may linger on the taker.
        for (Track other : Track.values()) {
            for (String otherType : new String[] { PillItem.TYPE_MEDITATION,
                    PillItem.TYPE_NOURISHMENT,
                    PillItem.TYPE_TEMPORARY_BUFF }) {
                MobEffect pair = Effects.pillEffect(other, otherType).get();
                if (pair != applied && player.getEffect(pair) != null) {
                    throw new IllegalStateException("only the swallowed"
                            + " pair's effect may be active, "
                            + other + "/" + otherType + " leaked");
                }
            }
        }
    }

    /**
     * Canon A29's path state setters: realm writes the ladder tier (the
     * one-based command index), grade writes completed grades as layer
     * progress and progress writes layers outright, each through the
     * CultivationData mutators that owe a sync; out-of-bounds values
     * reject without touching the state and the packet round-trips what
     * the setters wrote.
     */
    @GameTest(template = "empty")
    public static void path_set_command_writes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CommandDispatcher<CommandSourceStack> dispatcher =
                level.getServer().getCommands().getDispatcher();
        FakePlayer player = spiritPlayer(helper, "path-setter");
        CommandSourceStack source = spiritSource(player, helper);
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));

        runCommand(dispatcher, source, "cultivation set energy realm 5");
        if (data.tier(Track.ENERGY) != 4 || !data.isDirty()) {
            throw new IllegalStateException("set realm must write tier 4 and owe a sync,"
                    + " got tier " + data.tier(Track.ENERGY));
        }
        data.clearDirty();

        runCommand(dispatcher, source, "cultivation set energy grade 3");
        if (data.layerProgress(Track.ENERGY) != 3.0D || !data.isDirty()) {
            throw new IllegalStateException("set grade must write completed layers and"
                    + " owe a sync, got " + data.layerProgress(Track.ENERGY));
        }
        data.clearDirty();

        runCommand(dispatcher, source, "cultivation set energy progress 4.5");
        if (Math.abs(data.layerProgress(Track.ENERGY) - 4.5D) > 1.0E-9D
                || !data.isDirty()) {
            throw new IllegalStateException("set progress must write the layers and owe"
                    + " a sync, got " + data.layerProgress(Track.ENERGY));
        }

        // The trailing selector addresses a named holder instead of the source.
        runCommand(dispatcher, source, "cultivation set spiritual realm 3 @s");
        if (data.tier(Track.SPIRITUAL) != 2) {
            throw new IllegalStateException("the targets argument must write the"
                    + " addressed player, got tier " + data.tier(Track.SPIRITUAL));
        }

        // Above the ladder: rejected with a failure, state untouched.
        if (rejectingExecute(dispatcher, source,
                "cultivation set energy realm 99") != 0
                || data.tier(Track.ENERGY) != 4) {
            throw new IllegalStateException("realm 99 must be rejected untouched");
        }
        // Grade and progress above the current realm's layers: same rule.
        if (rejectingExecute(dispatcher, source,
                "cultivation set energy grade 999") != 0
                || rejectingExecute(dispatcher, source,
                        "cultivation set energy progress 999.0") != 0
                || Math.abs(data.layerProgress(Track.ENERGY) - 4.5D) > 1.0E-9D) {
            throw new IllegalStateException("grade and progress must reject above the"
                    + " realm's layers without writing");
        }
        // An unknown path fails through the exception channel.
        try {
            dispatcher.execute("cultivation set mind realm 1", source);
            throw new IllegalStateException("an unknown path must be rejected");
        } catch (CommandSyntaxException expected) {
            // the exception is the rejection channel here, not the failure.
        }

        // Sync smoke: the setters' state round-trips into a client copy.
        CultivationSyncS2C packet = CultivationSyncS2C.from(data);
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        CultivationSyncS2C.encode(packet, buffer);
        CultivationSyncS2C decoded = CultivationSyncS2C.decode(buffer);
        CultivationData clientCopy = new CultivationData();
        clientCopy.applySync(decoded.tiers(), decoded.progress(), decoded.divinity(),
                decoded.focus(), decoded.research(), decoded.meditationStage(),
                decoded.focusGains());
        if (clientCopy.tier(Track.ENERGY) != 4
                || clientCopy.tier(Track.SPIRITUAL) != 2
                || Math.abs(clientCopy.layerProgress(Track.ENERGY) - 4.5D) > 1.0E-9D
                || clientCopy.isDirty()) {
            throw new IllegalStateException("the setter state must round-trip through"
                    + " the sync packet");
        }
        helper.succeed();
    }

    /**
     * M3a recipe removals (canon A4.3 + A3.2, A42/A42.1): the senzu bag
     * and bean recipe ids are absent from the loaded RecipeManager
     * because our {@code forge:false} override shadows DMZ's file -
     * while DMZ's data is demonstrably present, proven by the kept seed
     * recipes and the bean-consuming hermit_fern recipe still loading
     * (selective removal, not a missing namespace).
     */
    @GameTest(template = "empty")
    public static void senzu_recipes_removed(GameTestHelper helper) {
        RecipeManager manager = helper.getLevel().getServer().getRecipeManager();
        String[] removed = {
            "senzu_bean_bag",
            "senzu_bean_from_colors"
        };
        for (String id : removed) {
            if (manager.byKey(new ResourceLocation("dragonminez", id)).isPresent()) {
                throw new IllegalStateException("stock senzu recipe must be removed: " + id);
            }
        }
        // Canon A42.1: the seed recipes stay loaded.
        String[] kept = {
            "senzu_bean_seeds_blue",
            "senzu_bean_seeds_red",
            "senzu_bean_seeds_yellow"
        };
        for (String id : kept) {
            if (manager.byKey(new ResourceLocation("dragonminez", id)).isEmpty()) {
                throw new IllegalStateException("senzu seed recipe must stay loaded: " + id);
            }
        }
        if (manager.byKey(new ResourceLocation("dragonminez", "hermit_fern")).isEmpty()) {
            throw new IllegalStateException("DMZ's bean-consuming recipes must stay loaded"
                    + " (hermit_fern absent - is DMZ's datapack present at all?)");
        }
        helper.succeed();
    }

    /**
     * Canon A29's autocomplete: the setter's path and value domains, the
     * grade and count bands on the spirit-variant commands, and the
     * vanilla entity selector all resolve through the live dispatcher.
     */
    @GameTest(template = "empty")
    public static void command_suggestions_resolve(GameTestHelper helper) {
        CommandDispatcher<CommandSourceStack> dispatcher =
                helper.getLevel().getServer().getCommands().getDispatcher();
        CommandSourceStack source = spiritSource(
                spiritPlayer(helper, "suggester"), helper);
        RealmLadder energy = RealmLadderManager.INSTANCE.requireLadder(Track.ENERGY);

        expectSuggestions(suggestions(dispatcher, source, "cultivation set "),
                "cultivation set", "physical", "energy", "spiritual");
        expectSuggestions(suggestions(dispatcher, source,
                        "cultivation set energy realm "),
                "set energy realm", "1", Integer.toString(energy.tiers().size()));
        expectSuggestions(suggestions(dispatcher, source,
                        "cultivation set energy grade "),
                "set energy grade", "0",
                Integer.toString(energy.tier(0).layers()));
        expectSuggestions(suggestions(dispatcher, source,
                        "cultivation set energy progress "),
                "set energy progress", "0",
                Integer.toString(energy.tier(0).layers()));

        // The spirit-variant slice: the grade band after a parsed target...
        expectSuggestions(suggestions(dispatcher, source,
                        "cultivation beast convert @s "),
                "beast convert grade", "1",
                Integer.toString(SpiritRoll.MAX_GRADE));
        // ...the count band with the species names as its siblings...
        List<String> give = suggestions(dispatcher, source,
                "cultivation herb give @s ");
        expectSuggestions(give, "herb give count", "1", "64");
        expectSuggestions(give, "herb give species", SpiritSpecies.IDS.get(0));
        // ...and the vanilla selector set on the entity argument itself.
        expectSuggestions(suggestions(dispatcher, source,
                        "cultivation beast convert @"),
                "beast convert selectors", "@a", "@s");
        helper.succeed();
    }

    /**
     * Canon A52: promotion stamps the syncable spirit_realm attribute
     * the client aura reads - the channel the vanilla tag and the
     * persistent NBT never travel on - and an unpromoted mob stays 0.
     *
     * @param helper the test harness
     */
    @GameTest(template = "empty")
    public static void spirit_beast_stamps_realm_attribute(
            GameTestHelper helper) {
        AttributeSupplier cowSupplier =
                DefaultAttributes.getSupplier(EntityType.COW);
        helper.assertTrue(cowSupplier != null,
                "the cow type has a supplier at all");
        helper.assertTrue(
                cowSupplier.hasAttribute(CultivationAttributes.SPIRIT_REALM.get()),
                "the cow supplier carries spirit_realm from the"
                        + " attribute-modification event");
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        Sheep sheep = helper.spawn(EntityType.SHEEP, new BlockPos(3, 1, 1));
        SpiritRoll.Roll roll = SpiritRoll.roll(4, "spirit");
        SpiritBeast.promote(cow, roll);
        helper.assertTrue(cow.getAttributeValue(
                        CultivationAttributes.SPIRIT_REALM.get())
                        == roll.realmStage(),
                "the promoted beast carries its realm stage");
        helper.assertTrue(sheep.getAttributeValue(
                        CultivationAttributes.SPIRIT_REALM.get()) == 0.0D,
                "an unpromoted mob stays unstamped");
        helper.succeed();
    }

    /**
     * Issue #2's low band (grades under the threshold): the finished
     * eat applies Herb Surge for exactly the grade/realm-derived
     * duration and amplifier, and pays no permanent gain at all.
     */
    @GameTest(template = "empty")
    public static void herb_eating_low_grade_buffs(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
        int grade = 2;
        int realm = 2;
        ItemStack herb = herbStack("aura_lily", grade, realm);
        herb.getItem().finishUsingItem(herb, helper.getLevel(), player);
        MobEffectInstance effect = player.getEffect(Effects.HERB_SURGE.get());
        helper.assertTrue(effect != null,
                "a grade-2 herb must apply the Herb Surge buff");
        double seconds = (CultivationConfig.herbTempBaseSeconds()
                + CultivationConfig.herbTempSecondsPerGrade() * (grade - 1))
                * (1.0D + CultivationConfig.herbTempRealmStep() * (realm - 1));
        int expectedTicks = Mth.clamp((int) Math.round(seconds * 20.0D), 1,
                Integer.MAX_VALUE);
        helper.assertTrue(effect.getDuration() == expectedTicks,
                "the buff must last exactly " + expectedTicks + " ticks, got "
                        + effect.getDuration());
        int expectedAmplifier = Mth.clamp((int) Math.floor(
                (grade - 1) * CultivationConfig.herbTempAmplifierPerGrade()
                        + (realm - 1)
                                * CultivationConfig.herbTempAmplifierPerRealm()),
                0, CultivationConfig.herbTempAmplifierCap());
        helper.assertTrue(effect.getAmplifier() == expectedAmplifier,
                "the buff must sit at amplifier " + expectedAmplifier + ", got "
                        + effect.getAmplifier());
        helper.assertTrue(data.herbGrants() == 0
                        && data.herbGrantTotal() == 0.0D,
                "the low band must pay no permanent gain");
        helper.succeed();
    }

    /**
     * Issue #2's high band: a threshold-grade herb pays its species'
     * aspect once, clearly smaller than the same herb's pill dose pays
     * over a full-duration sit, shrinking with every grant and stopping
     * dead at the lifetime cap; the temporary buff never fires here.
     */
    @GameTest(template = "empty")
    public static void herb_eating_high_grade_pays_under_cap(
            GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
        String aspect = "str";
        int grade = 9;
        int realm = 9;
        ItemStack first = herbStack("oozaru_root", grade, realm);
        double before = data.focusGain(aspect);
        first.getItem().finishUsingItem(first, helper.getLevel(), player);
        double firstGain = data.focusGain(aspect) - before;
        helper.assertTrue(firstGain > 0.0D,
                "a grade-9 herb must pay the species' aspect");
        helper.assertTrue(player.getEffect(Effects.HERB_SURGE.get()) == null,
                "the high band must not fire the temporary buff");
        double granted = CultivationConfig.herbPermanentBaseGain()
                * (1.0D + CultivationConfig.herbPermanentGradeStep()
                        * (grade - CultivationConfig.herbHighGradeThreshold()));
        helper.assertTrue(firstGain <= granted + 1.0E-9D,
                "one herb may grant at most " + granted + " points, got "
                        + firstGain);

        // The same herb refined: a pill stamped with its grade and realm
        // pays the matching path's yield across the whole dose.
        ItemStack pill = stampedInt(Items.PILL.get(),
                PillBoosts.TAG_PILL_REALM, realm);
        pill.getOrCreateTag().putInt(PillBoosts.TAG_GRADE, grade);
        PillBoosts.Dose dose = PillBoosts.dose(pill);
        double sitCycles = dose.durationTicks() / 100.0D;
        double pillExtra = (dose.multiplier() - 1.0D)
                * CultivationConfig.focusAspectYield(aspect) * sitCycles;
        helper.assertTrue(pillExtra > 0.0D && firstGain * 4.0D < pillExtra,
                "one raw herb must stay well under its pill's extra yield (ate "
                        + firstGain + ", the pill pays " + pillExtra + ")");

        // Diminishing returns: the second herb grants less than the first.
        double afterFirst = data.focusGain(aspect);
        ItemStack second = herbStack("oozaru_root", grade, realm);
        second.getItem().finishUsingItem(second, helper.getLevel(), player);
        double secondGain = data.focusGain(aspect) - afterFirst;
        helper.assertTrue(secondGain > 0.0D && secondGain < firstGain,
                "the second grant must shrink (got " + secondGain + " vs "
                        + firstGain + ")");

        // The lifetime cap: herbs keep landing until the granted ledger
        // fills, then further herbs change nothing at all.
        double cap = CultivationConfig.herbPermanentTotalCap();
        int guard = 0;
        while (data.herbGrantTotal() < cap - 1.0E-9D && guard < 200) {
            ItemStack herb = herbStack("oozaru_root", grade, realm);
            herb.getItem().finishUsingItem(herb, helper.getLevel(), player);
            guard++;
        }
        helper.assertTrue(Math.abs(data.herbGrantTotal() - cap) < 1.0E-6D,
                "the grants must fill exactly the lifetime cap, got "
                        + data.herbGrantTotal());
        helper.assertTrue(data.focusGain(aspect) <= cap + 1.0E-9D,
                "the landed gain must sit under the cap, got "
                        + data.focusGain(aspect));
        double lockedTotal = data.herbGrantTotal();
        int lockedCount = data.herbGrants();
        double lockedFocus = data.focusGain(aspect);
        ItemStack over = herbStack("oozaru_root", grade, realm);
        over.getItem().finishUsingItem(over, helper.getLevel(), player);
        helper.assertTrue(data.herbGrantTotal() == lockedTotal
                        && data.herbGrants() == lockedCount
                        && data.focusGain(aspect) == lockedFocus,
                "an eat past the cap must change nothing");
        helper.succeed();
    }

    /**
     * Issue #2's A51 flag: the datapack list drives the wild
     * scatter's pick list - a valid file replaces it, unknown and
     * seed ids log and skip, a malformed file and foreign namespaces
     * leave the standing list alone, and the code default is every
     * crop species.
     */
    @GameTest(template = "empty")
    public static void spirit_eligible_species_drives_worldgen(
            GameTestHelper helper) {
        try {
            helper.assertTrue(SpiritEligibility.INSTANCE.eligible()
                            .equals(SpiritSpecies.crops()),
                    "without a readable file every crop species is eligible");
            SpiritEligibility.INSTANCE.apply(Map.of(eligibleSpeciesId(),
                    speciesFile("aura_lily")));
            List<SpiritSpecies.Entry> wild = SpiritHerbFeature.wildSpecies();
            helper.assertTrue(wild.size() == 1
                            && wild.get(0).id().equals("aura_lily"),
                    "a datapack list must replace the scatter's pick list, got "
                            + wild);
            SpiritEligibility.INSTANCE.apply(Map.of(eligibleSpeciesId(),
                    speciesFile("zenkai_lotus", "not_a_species",
                            "senzu_bean_seeds_blue")));
            wild = SpiritHerbFeature.wildSpecies();
            helper.assertTrue(wild.size() == 1
                            && wild.get(0).id().equals("zenkai_lotus"),
                    "unknown and seed ids must log and skip, got " + wild);
            SpiritEligibility.INSTANCE.apply(Map.of(eligibleSpeciesId(),
                    malformedSpeciesFile()));
            wild = SpiritEligibility.INSTANCE.eligible();
            helper.assertTrue(wild.size() == 1
                            && wild.get(0).id().equals("zenkai_lotus"),
                    "a malformed file must be skipped whole, got " + wild);
            SpiritEligibility.INSTANCE.apply(Map.of(
                    new ResourceLocation("minecraft",
                            SpiritEligibility.FILE_PATH),
                    speciesFile("aura_lily")));
            wild = SpiritEligibility.INSTANCE.eligible();
            helper.assertTrue(wild.size() == 1
                            && wild.get(0).id().equals("zenkai_lotus"),
                    "foreign namespaces must be ignored, got " + wild);
            SpiritEligibility.INSTANCE.apply(Map.of(eligibleSpeciesId(),
                    speciesFile()));
            helper.assertTrue(SpiritHerbFeature.wildSpecies().isEmpty(),
                    "an empty list must leave the scatter nothing to pick");
        } finally {
            SpiritEligibility.INSTANCE.clear();
        }
        helper.succeed();
    }

    /**
     * One stamped spirit herb stack, carrying the grades the eat path
     * reads.
     *
     * @param speciesId the herb species
     * @param grade the rolled grade (1-9)
     * @param realm the stamped realm stage (1-9)
     * @return the one-count stack
     */
    private static ItemStack herbStack(String speciesId, int grade, int realm) {
        Item item = Items.spiritItem(speciesId).orElseThrow(
                () -> new IllegalStateException(
                        "unknown herb species " + speciesId));
        ItemStack stack = new ItemStack(item);
        stack.setTag(SpiritStamps.withSpecies(
                SpiritRoll.roll(grade, "mortal"), speciesId));
        stack.getOrCreateTag().putInt(SpiritStamps.REALM_STAGE, realm);
        return stack;
    }

    /**
     * @param ids the species ids to list
     * @return a well-formed eligible-species file
     */
    private static JsonObject speciesFile(String... ids) {
        JsonObject file = new JsonObject();
        JsonArray species = new JsonArray();
        for (String id : ids) {
            species.add(id);
        }
        file.add("species", species);
        return file;
    }

    /**
     * @return the file shape the manager must reject outright
     */
    private static JsonObject malformedSpeciesFile() {
        JsonObject file = new JsonObject();
        file.addProperty("species", "zenkai_lotus");
        return file;
    }

    /**
     * @return the canonical eligible-species file id
     */
    private static ResourceLocation eligibleSpeciesId() {
        return new ResourceLocation(DragonMineZCultivation.MOD_ID,
                SpiritEligibility.FILE_PATH);
    }

    /**
     * Issue #2's age box: two beasts of one grade diverge with age - the
     * older one's DMZ battle power (what ki sense reads) and its health
     * climb while the grade stamp stays exactly where it was.
     *
     * @param helper the test harness
     */
    @GameTest(template = "empty")
    public static void beast_age_splits_same_grade_power(
            GameTestHelper helper) {
        Cow fresh = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        Cow aged = helper.spawn(EntityType.COW, new BlockPos(3, 1, 1));
        SpiritRoll.Roll roll = SpiritRoll.roll(3, "spirit");
        SpiritBeast.promote(fresh, roll);
        SpiritBeast.promote(aged, roll);
        SpiritBeastGrowth.accrue(aged, 40000);

        helper.assertTrue(SpiritBeastGrowth.ageTicks(aged) == 40000L,
                "the aged beast must bank every tick it aged");
        helper.assertTrue(SpiritBeastGrowth.ageTicks(fresh) == 0L,
                "the fresh beast must start at zero");
        helper.assertTrue(beastGrade(aged) == 3 && beastGrade(fresh) == 3,
                "age alone must not tip the grade (grade 3 costs 54000)");
        int freshPower = MobBattlePowerHelper.calculate(fresh);
        int agedPower = MobBattlePowerHelper.calculate(aged);
        helper.assertTrue(agedPower > freshPower,
                "the older same-grade beast must read stronger ("
                        + freshPower + " then " + agedPower + ")");
        helper.assertTrue(aged.getAttributeValue(Attributes.MAX_HEALTH)
                        > fresh.getAttributeValue(Attributes.MAX_HEALTH),
                "its health must grow with the age");
        helper.succeed();
    }

    /**
     * Issue #2's grade-growth box: the step lands exactly at the
     * configured threshold, the realm mirror and the syncable realm
     * attribute the client aura reads follow it, and battle power rises
     * with the re-derived stats.
     *
     * @param helper the test harness
     */
    @GameTest(template = "empty")
    public static void beast_grade_up_at_threshold_raises_stats(
            GameTestHelper helper) {
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        SpiritBeast.promote(cow, SpiritRoll.roll(1, "mortal"));
        int before = MobBattlePowerHelper.calculate(cow);
        double threshold = GrowthMath.gradeUpTicks(
                CultivationConfig.beastGradeUpTicks(),
                CultivationConfig.beastGradeUpScale(), 1);
        SpiritBeastGrowth.accrue(cow, (int) threshold - 20);
        helper.assertTrue(beastGrade(cow) == 1,
                "just short of the threshold must hold grade 1");
        SpiritBeastGrowth.accrue(cow, 40);
        helper.assertTrue(beastGrade(cow) == 2,
                "crossing the threshold must promote to grade 2");

        CompoundTag data = cow.getPersistentData()
                .getCompound(DragonMineZCultivation.MOD_ID);
        helper.assertTrue(data.getInt(SpiritStamps.REALM_STAGE) == 2,
                "the realm stage must mirror the new grade");
        helper.assertTrue(cow.getAttributeValue(
                        CultivationAttributes.SPIRIT_REALM.get()) == 2.0D,
                "the syncable realm attribute must follow for the aura");
        helper.assertTrue(SpiritBeastGrowth.progress(cow) < 1.0F,
                "the fill must be consumed, not banked");
        int after = MobBattlePowerHelper.calculate(cow);
        helper.assertTrue(after > before,
                "the grade step must raise battle power (" + before
                        + " then " + after + ")");
        helper.succeed();
    }

    /**
     * Issue #2's predation box: a spirit beast's kill banks growth, a
     * stronger victim banks more than a weaker one, a death no beast
     * caused banks nothing, and enough kills tip the grade.
     *
     * @param helper the test harness
     */
    @GameTest(template = "empty")
    public static void beast_predator_kills_feed_the_grade(
            GameTestHelper helper) {
        Cow killer = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        SpiritBeast.promote(killer, SpiritRoll.roll(1, "mortal"));
        Cow weak = helper.spawn(EntityType.COW, new BlockPos(3, 1, 1));
        Cow strong = helper.spawn(EntityType.COW, new BlockPos(5, 1, 1));
        strong.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0D);

        SpiritBeastGrowth.onLivingDeath(new LivingDeathEvent(weak,
                helper.getLevel().damageSources().mobAttack(killer)));
        float weakGain = SpiritBeastGrowth.progress(killer);
        helper.assertTrue(weakGain > 0.0F, "a kill must bank growth");

        SpiritBeastGrowth.onLivingDeath(new LivingDeathEvent(strong,
                helper.getLevel().damageSources().mobAttack(killer)));
        float strongGain = SpiritBeastGrowth.progress(killer) - weakGain;
        helper.assertTrue(strongGain > weakGain,
                "the stronger victim must pay more than the weaker one");

        float beforeStranger = SpiritBeastGrowth.progress(killer);
        SpiritBeastGrowth.onLivingDeath(new LivingDeathEvent(strong,
                helper.getLevel().damageSources().generic()));
        helper.assertTrue(SpiritBeastGrowth.progress(killer) == beforeStranger,
                "a death no spirit beast caused must bank nothing");

        int kills = 0;
        while (beastGrade(killer) == SpiritRoll.MIN_GRADE && kills < 60) {
            SpiritBeastGrowth.onLivingDeath(new LivingDeathEvent(weak,
                    helper.getLevel().damageSources().mobAttack(killer)));
            kills++;
        }
        helper.assertTrue(beastGrade(killer) > SpiritRoll.MIN_GRADE,
                "predation must climb the grade (kills so far: " + kills + ")");
        helper.succeed();
    }

    /**
     * Issue #2's core box: the natural drop exists (a real kill pays a
     * core), both beasts keep their grade, and the one that lived longer
     * yields the richer core of the same grade.
     *
     * @param helper the test harness
     */
    @GameTest(template = "empty")
    public static void beast_core_drop_riches_with_age(
            GameTestHelper helper) {
        ForgeConfigSpec.ConfigValue<List<? extends Double>> chances =
                spawnListKnob("BEAST_CORE_CHANCES");
        List<? extends Double> wasChances = chances.get();
        try {
            chances.set(List.of(1.0D, 1.0D, 1.0D, 1.0D, 1.0D));
            Cow fresh = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
            Cow old = helper.spawn(EntityType.COW, new BlockPos(3, 1, 1));
            Cow plain = helper.spawn(EntityType.COW, new BlockPos(5, 1, 1));
            SpiritRoll.Roll roll = SpiritRoll.roll(3, "mortal");
            SpiritBeast.promote(fresh, roll);
            SpiritBeast.promote(old, roll);
            SpiritBeastGrowth.accrue(old, 40000);

            CompoundTag freshStamp = onlyCoreDrop(helper, fresh);
            CompoundTag oldStamp = onlyCoreDrop(helper, old);
            helper.assertTrue(freshStamp.getInt(SpiritStamps.GRADE) == 3
                            && oldStamp.getInt(SpiritStamps.GRADE) == 3,
                    "both cores keep the grade the beast died at");
            helper.assertTrue(oldStamp.getFloat(SpiritStamps.ENERGY_AMOUNT)
                            > freshStamp.getFloat(SpiritStamps.ENERGY_AMOUNT),
                    "the old beast's core must carry more energy");
            helper.assertTrue(oldStamp.getFloat(SpiritStamps.ENERGY_DENSITY)
                            > freshStamp.getFloat(SpiritStamps.ENERGY_DENSITY),
                    "the old beast's core must be denser");

            ArrayList<ItemEntity> plainDrops = new ArrayList<>();
            SpiritCoreDrops.onLivingDrops(new LivingDropsEvent(plain,
                    helper.getLevel().damageSources().generic(), plainDrops,
                    0, false));
            helper.assertTrue(plainDrops.isEmpty(),
                    "an unpromoted animal must drop no core");

            chances.set(List.of(0.0D, 0.0D, 0.0D, 0.0D, 0.0D));
            ArrayList<ItemEntity> denied = new ArrayList<>();
            SpiritCoreDrops.onLivingDrops(new LivingDropsEvent(fresh,
                    helper.getLevel().damageSources().generic(), denied,
                    0, false));
            helper.assertTrue(denied.isEmpty(),
                    "a zero chance must drop nothing");

            chances.set(List.of(1.0D, 1.0D, 1.0D, 1.0D, 1.0D));
            Cow hunted = helper.spawn(EntityType.COW, new BlockPos(7, 1, 1));
            SpiritBeast.promote(hunted, roll);
            hunted.hurt(helper.getLevel().damageSources().generic(), 1000.0F);
            AABB box = new AABB(hunted.position().add(4.0D, 4.0D, 4.0D),
                    hunted.position().subtract(4.0D, 4.0D, 4.0D));
            boolean natural = false;
            for (ItemEntity entity : helper.getLevel()
                    .getEntitiesOfClass(ItemEntity.class, box)) {
                if (entity.getItem().is(Items.BEAST_CORE.get())) {
                    natural = true;
                }
            }
            helper.assertTrue(natural,
                    "a real kill must pay a core through the loot path");
        } finally {
            chances.set(wasChances);
        }
        helper.succeed();
    }

    /**
     * @param helper the test harness
     * @param mob the beast dying
     * @return the stamps of the one core the drop seam produced
     */
    private static CompoundTag onlyCoreDrop(GameTestHelper helper, Mob mob) {
        ArrayList<ItemEntity> drops = new ArrayList<>();
        SpiritCoreDrops.onLivingDrops(new LivingDropsEvent(mob,
                helper.getLevel().damageSources().generic(), drops, 0, false));
        if (drops.size() != 1 || drops.get(0).getItem().getTag() == null) {
            throw new IllegalStateException(
                    "expected exactly one stamped core, got " + drops.size());
        }
        return drops.get(0).getItem().getTag();
    }

    /**
     * @param mob the beast to read
     * @return its stamped grade from the persistent data
     */
    private static int beastGrade(Mob mob) {
        return mob.getPersistentData()
                .getCompound(DragonMineZCultivation.MOD_ID)
                .getInt(SpiritStamps.GRADE);
    }

    /**
     * Resolves the suggestions for a partial command line.
     *
     * @param dispatcher the server's dispatcher
     * @param source the source to complete for
     * @param input the partial command without the leading slash
     * @return the suggestion texts
     */
    private static List<String> suggestions(
            CommandDispatcher<CommandSourceStack> dispatcher,
            CommandSourceStack source, String input) {
        return dispatcher.getCompletionSuggestions(dispatcher.parse(input, source))
                .join()
                .getList()
                .stream()
                .map(suggestion -> suggestion.getText())
                .toList();
    }

    /**
     * Asserts that a suggestion set carries every required value.
     *
     * @param actual the resolved suggestions
     * @param where which command line produced them
     * @param required the values that must be present
     */
    private static void expectSuggestions(List<String> actual, String where,
                                          String... required) {
        for (String value : required) {
            if (!actual.contains(value)) {
                throw new IllegalStateException("suggestions for " + where
                        + " must contain " + value + ", got " + actual);
            }
        }
    }

    /**
     * Asserts one focus's yield at the pill seam.
     *
     * @param data the sitter's state (carries the boost)
     * @param base the unscaled yield
     * @param focusId the focus the cycle pays
     * @param expected the yield that must be paid
     * @param now the current game time
     */
    private static void assertBoosted(CultivationData data, double base,
                                      String focusId, double expected, long now) {
        double got = PillBoosts.boosted(base, data,
                MeditationYield.parseFocus(focusId), now);
        if (Math.abs(got - expected) > 1.0E-9D) {
            throw new IllegalStateException("focus '" + focusId + "' must pay "
                    + expected + ", got " + got);
        }
    }

    /**
     * Runs one command that must reject with a failure result, never an
     * exception, and returns its result code.
     *
     * @param dispatcher the server's dispatcher
     * @param source the source to run it as
     * @param command the command text without the leading slash
     * @return the command's result, 0 when it rejected
     */
    private static int rejectingExecute(CommandDispatcher<CommandSourceStack> dispatcher,
                                        CommandSourceStack source, String command) {
        try {
            return dispatcher.execute(command, source);
        } catch (CommandSyntaxException exception) {
            throw new IllegalStateException(command + " must reject through the failure"
                    + " channel, got an exception: " + exception.getMessage(), exception);
        }
    }

    /**
     * @param helper the running test
     * @return the mock player's cultivation state
     */
    private static CultivationData pillData(GameTestHelper helper) {
        return helper.makeMockPlayer().getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
    }

    /**
     * @param item the pill item
     * @param key the int stamp key
     * @param value the stamped value
     * @return a one-count stack carrying that stamp
     */
    private static ItemStack stampedInt(Item item, String key, int value) {
        ItemStack stack = new ItemStack(item);
        stack.getOrCreateTag().putInt(key, value);
        return stack;
    }

    /**
     * @param item the pill item
     * @param key the float stamp key
     * @param value the stamped value
     * @return a one-count stack carrying that stamp
     */
    private static ItemStack stampedFloat(Item item, String key, float value) {
        ItemStack stack = new ItemStack(item);
        stack.getOrCreateTag().putFloat(key, value);
        return stack;
    }

    /**
     * Canon A21/A39: the Spatial Storage Backpack is our own item and
     * still runs on Sophisticated Backpacks' storage system - the item
     * registers only while SBP is loaded, a fresh stack carries their
     * wrapper capability (attached through the ItemStack capability
     * event), and the input/output handler answers through it.
     */
    @GameTest(template = "empty")
    public static void spatial_backpack_carries_wrapper(GameTestHelper helper) {
        ItemStack stack = new ItemStack(spatialBackpackItem());
        IBackpackWrapper wrapper = backpackWrapper(stack);
        if (wrapper.getWrappedStorageStack() != stack) {
            throw new IllegalStateException("the wrapper must wrap our stack");
        }
        if (!stack.getCapability(ForgeCapabilities.ITEM_HANDLER)
                .resolve().isPresent()) {
            throw new IllegalStateException(
                    "the spatial backpack must expose SBP's item handler parity");
        }
        helper.succeed();
    }

    /**
     * Canon A39: the stamp IS the size - raising {@code max_storage}
     * grows the live handler with contents preserved and the applied
     * size persisted in Sophisticated Backpacks' own tag, and the
     * config ceiling clamps a stamp that outruns it.
     */
    @GameTest(template = "empty")
    public static void spatial_backpack_grows_on_stamp_raise(
            GameTestHelper helper) {
        ItemStack bag = new ItemStack(spatialBackpackItem());
        bag.getOrCreateTag().putInt(BackpackTags.MAX_STORAGE, 10);
        IBackpackWrapper wrapper = backpackWrapper(bag);
        InventoryHandler inventory = wrapper.getInventoryHandler();
        if (inventory.getSlots() != 10) {
            throw new IllegalStateException(
                    "the stamp must drive the handler size, got "
                    + inventory.getSlots());
        }
        ItemStack stone = new ItemStack(net.minecraft.world.item.Items.STONE);
        if (!inventory.insertItemOnlyToSlot(9, stone.copy(), false).isEmpty()) {
            throw new IllegalStateException("the stamped slot must accept items");
        }
        bag.getOrCreateTag().putInt(BackpackTags.MAX_STORAGE, 20);
        InventoryHandler grown = wrapper.getInventoryHandler();
        if (grown.getSlots() != 20) {
            throw new IllegalStateException(
                    "the bag must grow to the raised stamp, got "
                    + grown.getSlots());
        }
        if (grown.getStackInSlot(9).isEmpty()) {
            throw new IllegalStateException("growth must preserve contents");
        }
        if (!grown.insertItemOnlyToSlot(19, stone.copy(), false).isEmpty()) {
            throw new IllegalStateException("a grown slot must accept items");
        }
        if (bag.getTag().getInt("inventorySlots") != 20) {
            throw new IllegalStateException(
                    "the applied size must persist in inventorySlots");
        }
        ItemStack capped = new ItemStack(spatialBackpackItem());
        capped.getOrCreateTag().putInt(BackpackTags.MAX_STORAGE, 9999);
        InventoryHandler clamped =
                backpackWrapper(capped).getInventoryHandler();
        if (clamped.getSlots() != CultivationConfig.backpackMaxStorage()) {
            throw new IllegalStateException(
                    "the config ceiling must clamp the stamp, got "
                    + clamped.getSlots());
        }
        helper.succeed();
    }

    /**
     * Canon A39's shrink rule: lowering the stamp only shrinks once the
     * overflow slots are empty - stored items never vanish, and
     * unrelated tag updates never shrink anything on their own.
     */
    @GameTest(template = "empty")
    public static void spatial_backpack_shrink_waits_for_empty(
            GameTestHelper helper) {
        ItemStack bag = new ItemStack(spatialBackpackItem());
        bag.getOrCreateTag().putInt(BackpackTags.MAX_STORAGE, 20);
        IBackpackWrapper wrapper = backpackWrapper(bag);
        InventoryHandler inventory = wrapper.getInventoryHandler();
        ItemStack stone = new ItemStack(net.minecraft.world.item.Items.STONE);
        if (!inventory.insertItemOnlyToSlot(15, stone.copy(), false).isEmpty()) {
            throw new IllegalStateException("slot 15 must accept items");
        }
        bag.getOrCreateTag().putInt(BackpackTags.MAX_STORAGE, 10);
        if (wrapper.getInventoryHandler().getSlots() != 20) {
            throw new IllegalStateException(
                    "a shrink with occupied overflow must defer");
        }
        if (wrapper.getInventoryHandler().getStackInSlot(15).isEmpty()) {
            throw new IllegalStateException("the deferred item must survive");
        }
        bag.getOrCreateTag().putInt(BackpackTags.GROWTH_XP, 5);
        if (wrapper.getInventoryHandler().getSlots() != 20) {
            throw new IllegalStateException(
                    "an unrelated update must never shrink the bag");
        }
        if (inventory.extractItem(15, 64, false).isEmpty()) {
            throw new IllegalStateException("extraction must stay open");
        }
        InventoryHandler shrunk = wrapper.getInventoryHandler();
        if (shrunk.getSlots() != 10
                || bag.getTag().getInt("inventorySlots") != 10) {
            throw new IllegalStateException(
                    "an emptied bag must shrink to the new ceiling, got "
                    + shrunk.getSlots());
        }
        helper.succeed();
    }

    /**
     * Canon A39 for upgrade slots: {@code max_upgrade_slots} drives the
     * count the same way - growth preserves installed upgrades, a
     * shrink waits for the overflow slot to empty.
     */
    @GameTest(template = "empty")
    public static void spatial_backpack_upgrade_slots_resize(
            GameTestHelper helper) {
        ItemStack bag = new ItemStack(spatialBackpackItem());
        bag.getOrCreateTag().putInt(BackpackTags.MAX_STORAGE, 27);
        bag.getOrCreateTag().putInt(BackpackTags.MAX_UPGRADE_SLOTS, 2);
        bag.getOrCreateTag().putUUID(BackpackWrapper.CONTENTS_UUID_TAG,
                UUID.randomUUID());
        IBackpackWrapper wrapper = backpackWrapper(bag);
        UpgradeHandler upgrades = wrapper.getUpgradeHandler();
        if (upgrades.getSlots() != 2) {
            throw new IllegalStateException(
                    "the stamp must drive the upgrade count, got "
                    + upgrades.getSlots());
        }
        Item pickup = ForgeRegistries.ITEMS.getValue(
                new ResourceLocation("sophisticatedbackpacks", "pickup_upgrade"));
        if (pickup == null) {
            throw new IllegalStateException(
                    "the Pickup Upgrade must resolve with SBP loaded");
        }
        if (!upgrades.insertItem(1, new ItemStack(pickup), false).isEmpty()) {
            throw new IllegalStateException(
                    "upgrade slot 1 must accept an upgrade");
        }
        bag.getOrCreateTag().putInt(BackpackTags.MAX_UPGRADE_SLOTS, 3);
        UpgradeHandler grown = wrapper.getUpgradeHandler();
        if (grown.getSlots() != 3 || grown.getStackInSlot(1).isEmpty()) {
            throw new IllegalStateException(
                    "growth must rebuild at 3 and keep installed upgrades, got "
                    + grown.getSlots());
        }
        bag.getOrCreateTag().putInt(BackpackTags.MAX_UPGRADE_SLOTS, 1);
        if (wrapper.getUpgradeHandler().getSlots() != 3) {
            throw new IllegalStateException(
                    "a shrink with an installed upgrade must defer");
        }
        if (wrapper.getUpgradeHandler().extractItem(1, 1, false).isEmpty()) {
            throw new IllegalStateException("the upgrade must be removable");
        }
        if (wrapper.getUpgradeHandler().getSlots() != 1) {
            throw new IllegalStateException(
                    "an emptied bag must shrink to the new upgrade count");
        }
        helper.succeed();
    }

    /**
     * Canon line 12/26: a stamped bag refuses nested storage - pouches
     * (bundle subclasses), our own spatial backpack - while an
     * unstamped bag keeps vanilla behaviour, and the Inception Upgrade
     * (the nesting loophole) is refused outright on a stamped bag.
     */
    @GameTest(template = "empty")
    public static void spatial_backpack_nesting_ban(GameTestHelper helper) {
        ItemStack stamped = new ItemStack(spatialBackpackItem());
        stamped.getOrCreateTag().putInt(BackpackTags.MAX_STORAGE, 27);
        stamped.getOrCreateTag().putInt(BackpackTags.MAX_UPGRADE_SLOTS, 1);
        stamped.getOrCreateTag().putUUID(BackpackWrapper.CONTENTS_UUID_TAG,
                UUID.randomUUID());
        InventoryHandler inventory =
                backpackWrapper(stamped).getInventoryHandler();
        ItemStack pouch = new ItemStack(Items.POUCH_PILL.get());
        if (inventory.isItemValid(0, pouch)) {
            throw new IllegalStateException(
                    "GUI validity must refuse a pouch on a stamped bag");
        }
        if (inventory.insertItemOnlyToSlot(0, pouch, false).isEmpty()) {
            throw new IllegalStateException(
                    "a stamped bag must refuse a pouch on the insert path,"
                    + " slot0=" + inventory.getStackInSlot(0));
        }
        if (inventory.insertItemOnlyToSlot(0,
                new ItemStack(spatialBackpackItem()), false).isEmpty()) {
            throw new IllegalStateException(
                    "a stamped bag must refuse a spatial backpack");
        }
        ItemStack vanilla = new ItemStack(spatialBackpackItem());
        InventoryHandler plain = backpackWrapper(vanilla).getInventoryHandler();
        if (!plain.isItemValid(0, pouch)) {
            throw new IllegalStateException(
                    "an unstamped bag must keep vanilla nesting rules");
        }
        if (!plain.insertItemOnlyToSlot(0, pouch.copy(), false).isEmpty()) {
            throw new IllegalStateException(
                    "an unstamped bag must keep vanilla nesting");
        }
        Item inception = ForgeRegistries.ITEMS.getValue(
                new ResourceLocation("sophisticatedbackpacks",
                        "inception_upgrade"));
        if (inception == null) {
            throw new IllegalStateException(
                    "the Inception Upgrade must resolve with SBP loaded");
        }
        UpgradeHandler upgrades = backpackWrapper(stamped).getUpgradeHandler();
        if (upgrades.isItemValid(0, new ItemStack(inception))) {
            throw new IllegalStateException(
                    "a stamped bag must refuse the Inception Upgrade");
        }
        if (upgrades.insertItem(0, new ItemStack(inception), false).isEmpty()) {
            throw new IllegalStateException(
                    "the Inception Upgrade insert must return the stack untouched");
        }
        helper.succeed();
    }

    /**
     * Canon A15/A21: the owner's colour sync drives OUR item's wrapper
     * - stamped {@code pouch_grade} and {@code infusion_type} land in
     * Sophisticated Backpacks' wrapper colours exactly as the tint
     * helper reads them for the two-layer model.
     */
    @GameTest(template = "empty")
    public static void spatial_backpack_color_sync(GameTestHelper helper) {
        ItemStack bag = new ItemStack(spatialBackpackItem());
        bag.getOrCreateTag().putInt(AlchemyTintHelper.TAG_POUCH_GRADE, 3);
        bag.getOrCreateTag().putString(AlchemyTintHelper.TAG_INFUSION_TYPE,
                AlchemyTintHelper.INFUSION_DEMONIC);
        IBackpackWrapper wrapper = backpackWrapper(bag);
        SpatialBackpackColorSync.sync(bag);
        if (wrapper.getMainColor() != AlchemyTintHelper.getPouchTint(bag, 0)
                || wrapper.getAccentColor()
                        != AlchemyTintHelper.getPouchTint(bag, 1)) {
            throw new IllegalStateException(
                    "the sync must push the stamped pouch palette into the wrapper");
        }
        helper.succeed();
    }

    /**
     * Canon A43: no loaded loot table carries a Sophisticated
     * Backpacks tier - their chest inject table is stripped at load,
     * while its non-backpack loot (upgrades) survives and vanilla
     * tables still load untouched.
     */
        @GameTest(template = "empty")
    public static void spatial_backpack_absent_from_loot_tables(
            GameTestHelper helper) {
        LootTable inject = helper.getLevel().getServer().getLootData()
                .getElement(new LootDataId<>(LootDataType.TABLE,
                        new ResourceLocation("sophisticatedbackpacks",
                                "inject/chests/simple_dungeon")));
        if (inject == null) {
            throw new IllegalStateException(
                    "SBP's chest inject table must be in the registry");
        }
        if (SbpLootStrip.containsTier(inject)) {
            throw new IllegalStateException(
                    "backpack tiers must be stripped from loot at load");
        }
        if (!SbpLootStrip.containsItem(inject,
                "sophisticatedbackpacks:pickup_upgrade")) {
            throw new IllegalStateException(
                    "non-backpack loot must survive the strip");
        }
        LootTable vanilla = helper.getLevel().getServer().getLootData()
                .getElement(new LootDataId<>(LootDataType.TABLE,
                        new ResourceLocation("minecraft",
                                "chests/simple_dungeon")));
        if (vanilla == null || SbpLootStrip.containsTier(vanilla)) {
            throw new IllegalStateException(
                    "vanilla tables must load clean and tier-free");
        }
        helper.succeed();
    }

    /**
     * Canon A43: mobs never spawn wearing an SBP backpack - their
     * FinalizeSpawn listener funnels into the mixin-cancelled choke
     * point, so a synthetic spawn event equips nothing.
     */
        @GameTest(template = "empty")
    public static void spatial_backpack_mobs_never_spawn_with_backpacks(
            GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Monster zombie = EntityType.ZOMBIE.create(level);
        if (zombie == null) {
            throw new IllegalStateException("a zombie must be creatable");
        }
        BlockPos pos = helper.absolutePos(new BlockPos(3, 1, 3));
        zombie.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        MinecraftForge.EVENT_BUS.post(new MobSpawnEvent.FinalizeSpawn(
                zombie, level, zombie.getX(), zombie.getY(), zombie.getZ(),
                level.getCurrentDifficultyAt(pos), MobSpawnType.NATURAL,
                null, null, null));
        if (!zombie.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) {
            throw new IllegalStateException(
                    "mobs must never spawn wearing an SBP backpack");
        }
        helper.succeed();
    }

    /**
     * @return the spatial backpack item (registered only with SBP
     *         loaded, so its absence fails this suite loudly)
     */
    private static Item spatialBackpackItem() {
        return Items.SPATIAL_BACKPACK.orElseThrow(
                () -> new IllegalStateException(
                        "the spatial backpack must register with SBP loaded"))
                .get();
    }

    /**
     * @param stack a spatial backpack stack
     * @return the Sophisticated Backpacks wrapper the stack carries
     */
    private static IBackpackWrapper backpackWrapper(ItemStack stack) {
        return stack.getCapability(CapabilityBackpackWrapper.getCapabilityInstance())
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "the spatial backpack must carry SBP's wrapper capability"));
    }

    /**
     * Runs one command string through the live dispatcher, turning a parse
     * failure into a failure that names the command.
     *
     * @param dispatcher the server's dispatcher
     * @param source the source to run it as
     * @param command the command text without the leading slash
     */
    private static void runCommand(CommandDispatcher<CommandSourceStack> dispatcher,
                                   CommandSourceStack source, String command) {
        try {
            dispatcher.execute(command, source);
        } catch (CommandSyntaxException exception) {
            throw new IllegalStateException(command + " failed: " + exception.getMessage(),
                    exception);
        }
    }

    /**
     * A block loot context over the position, built the way a drop path
     * builds one: origin and tool are the block set's required parameters.
     *
     * @param level the test level
     * @param pos the dropped block's position
     * @param entity the block entity the context carries
     * @param tool the harvesting tool
     * @return the builder, ready for the state's getDrops
     */
    private static LootParams.Builder lootAt(ServerLevel level, BlockPos pos,
            BlockEntity entity, ItemStack tool) {
        return new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .withParameter(LootContextParams.TOOL, tool)
                .withOptionalParameter(LootContextParams.BLOCK_ENTITY, entity);
    }

    /**
     * A fake player standing in the test level for the command to run as.
     *
     * @param helper the running test
     * @param name the profile name to give it
     * @return the player
     */
    private static FakePlayer spiritPlayer(GameTestHelper helper, String name) {
        return new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), name));
    }

    /**
     * An op-level source over that player, so the permission-2 root passes.
     *
     * @param player the fake player to speak as
     * @param helper the running test
     * @return the command source
     */
    private static CommandSourceStack spiritSource(FakePlayer player, GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        return new CommandSourceStack(player, player.position(), player.getRotationVector(),
                level, 4, player.getName().getString(), player.getDisplayName(),
                level.getServer(), player);
    }

    /**
     * Absolute command coordinates for a test position.
     *
     * @param pos the absolute position
     * @return the three coordinates as text
     */
    private static String coords(BlockPos pos) {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }

    /**
     * Collects one item's stacks from an inventory: the total must match, no
     * stack may pass the issue #2 cap of 16, and every stack carries a stamp
     * tag - they all read the same, so the last one is returned.
     *
     * @param player the receiver
     * @param item the handed-out item
     * @param expectedTotal how many items were handed out in total
     * @return the stamp tag the stacks carry
     */
    private static CompoundTag stampedStacks(Player player, Item item, int expectedTotal) {
        int total = 0;
        int largest = 0;
        CompoundTag stamp = null;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.isEmpty() || !stack.is(item)) {
                continue;
            }
            total += stack.getCount();
            largest = Math.max(largest, stack.getCount());
            stamp = stack.getTag();
        }
        if (total != expectedTotal || largest > 16) {
            throw new IllegalStateException("expected " + expectedTotal + " items capped at 16,"
                    + " got total " + total + " largest " + largest);
        }
        if (stamp == null) {
            throw new IllegalStateException("handed-out stacks must carry stamps");
        }
        return stamp;
    }

    /**
     * The shared realm-factor line (canon A65): every row's
     * cultivation line on both panels routes through
     * {@link RealmGradeMultiplier#realmLine}, whose text is
     * byte-for-byte the Bonus section's entry wording -
     * {@code Body Realm: x1.015} with the third decimal (A50.3) -
     * printed whole when the factor is whole, and absent when no
     * realm scales the track. Row-level identity is client-only, so
     * the pin sits on the one builder every emitter calls.
     */
    @GameTest(template = "empty")
    public static void realm_line_standard(GameTestHelper helper) {
        // The names both the Bonus entries and the line share.
        if (!"Body_Realm".equals(RealmGradeMultiplier.bonusName(
                        Track.PHYSICAL))
                || !"Ki_Realm".equals(RealmGradeMultiplier.bonusName(
                        Track.ENERGY))
                || !"Spirit_Realm".equals(RealmGradeMultiplier.bonusName(
                        Track.SPIRITUAL))) {
            throw new IllegalStateException(
                    "the path realm names must stay Body/Ki/Spirit");
        }
        // The stat-key route feeds the same single home.
        if (!"Body_Realm".equals(RealmGradeMultiplier.bonusName("STR"))
                || !"Ki_Realm".equals(RealmGradeMultiplier.bonusName(
                        "ENE"))) {
            throw new IllegalStateException(
                    "bonusName(statKey) must route through the track"
                            + " names");
        }

        // The standard wording, ASCII x, third decimal.
        String line = RealmGradeMultiplier.realmLine(
                Track.PHYSICAL, 1.015D);
        if (!"Body Realm: x1.015".equals(line)) {
            throw new IllegalStateException(
                    "the standard line must read 'Body Realm:"
                            + " x1.015', got '" + line + "'");
        }
        // Whole factors keep DMZ's whole-number look (the entry's
        // formatter, BonusValueFormat.flat).
        if (!"Ki Realm: x2".equals(RealmGradeMultiplier.realmLine(
                Track.ENERGY, 2.0D))) {
            throw new IllegalStateException(
                    "a whole factor must print whole on both panels");
        }
        // A neutral factor (or no track) emits no line at all.
        if (RealmGradeMultiplier.realmLine(Track.PHYSICAL, 1.0D) != null
                || RealmGradeMultiplier.realmLine(null, 1.5D) != null) {
            throw new IllegalStateException(
                    "no realm factor, no cultivation line");
        }
        helper.succeed();
    }

    /**
     * Canon A69 (dynamic KPR/BPR growth): a realm breakthrough pays
     * its path's purity through the normal aspect payout - physical
     * to blood Purity, energy to ki Purity, spiritual to nothing -
     * at the configured gain, no-cap curved and ledgered like any
     * focus payout. The default ships at the flagged 0.10.
     */
    @GameTest(template = "empty")
    public static void breakthrough_purity_grant_pays(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        if (Math.abs(CultivationConfig.purityBreakthroughGain() - 0.10D)
                > 1.0E-12D) {
            throw new IllegalStateException(
                    "purity.breakthroughGain must default to the flagged"
                            + " 0.10, got "
                            + CultivationConfig.purityBreakthroughGain());
        }
        double kiBefore = CultivationAttributes.purityValue(player,
                AspectCatalog.KI_PURITY);
        double bloodBefore = CultivationAttributes.purityValue(player,
                AspectCatalog.BLOOD_PURITY);
        double kiExpected = NoCapCurve.apply(0.10D, kiBefore,
                CultivationConfig.curveExponent(), CultivationConfig.curveKnee());

        // Energy: ki Purity takes the curved step; blood Purity stays put.
        data.addProgress(Track.ENERGY, 1000.0D);
        if (!data.tryBreakthrough(player, Track.ENERGY)) {
            throw new IllegalStateException(
                    "a filled energy tier must break through");
        }
        expectNear(CultivationAttributes.purityValue(player,
                AspectCatalog.KI_PURITY), kiBefore + kiExpected,
                "the energy breakthrough's ki Purity grant");
        expectNear(CultivationAttributes.purityValue(player,
                AspectCatalog.BLOOD_PURITY), bloodBefore,
                "the energy breakthrough must not touch blood Purity");
        expectNear(data.focusGain(AspectCatalog.KI_PURITY), kiExpected,
                "the grant must ledger like a focus payout");
        expectNear(AttributeWrites.gainAmount(
                player.getAttribute(purityAttribute(AspectCatalog.KI_PURITY)),
                AspectCatalog.SOURCE), kiExpected,
                "the grant must land in the one SOURCE modifier");

        // Physical: blood Purity, ledgered the same way; ki untouched.
        double kiAfterEnergy = CultivationAttributes.purityValue(player,
                AspectCatalog.KI_PURITY);
        double bloodExpected = NoCapCurve.apply(0.10D, bloodBefore,
                CultivationConfig.curveExponent(), CultivationConfig.curveKnee());
        data.addProgress(Track.PHYSICAL, 1000.0D);
        if (!data.tryBreakthrough(player, Track.PHYSICAL)) {
            throw new IllegalStateException(
                    "a filled physical tier must break through");
        }
        expectNear(CultivationAttributes.purityValue(player,
                AspectCatalog.BLOOD_PURITY), bloodBefore + bloodExpected,
                "the physical breakthrough's blood Purity grant");
        expectNear(CultivationAttributes.purityValue(player,
                AspectCatalog.KI_PURITY), kiAfterEnergy,
                "the physical breakthrough must not touch ki Purity");
        expectNear(data.focusGain(AspectCatalog.BLOOD_PURITY), bloodExpected,
                "the blood grant must ledger");

        // Spiritual: no purity aspect exists - neither moves.
        data.addProgress(Track.SPIRITUAL, 1000.0D);
        if (!data.tryBreakthrough(player, Track.SPIRITUAL)) {
            throw new IllegalStateException(
                    "a filled spiritual tier must break through");
        }
        expectNear(CultivationAttributes.purityValue(player,
                AspectCatalog.KI_PURITY), kiAfterEnergy,
                "a spiritual breakthrough must not touch ki Purity");
        expectNear(CultivationAttributes.purityValue(player,
                AspectCatalog.BLOOD_PURITY), bloodBefore + bloodExpected,
                "a spiritual breakthrough must not touch blood Purity");
        helper.succeed();
    }

    /**
     * Canon A69's curve: the second breakthrough's grant is smaller
     * than the first (the no-cap curve decays with the value it
     * feeds) yet still positive - bounded but never capped. The knee
     * drops to 1.0 for the loud part and is restored after.
     */
    @GameTest(template = "empty")
    public static void breakthrough_purity_no_cap_decay(GameTestHelper helper) {
        ForgeConfigSpec.DoubleValue knee = doubleKnob("CURVE_KNEE");
        double wasKnee = CultivationConfig.curveKnee();
        try {
            knee.set(1.0D);
            Player player = helper.makeMockPlayer();
            CultivationData data = player.getCapability(CultivationData.INSTANCE)
                    .resolve()
                    .orElseThrow(() -> new IllegalStateException(
                            "CultivationData missing"));
            data.addProgress(Track.ENERGY, 1000.0D);
            if (!data.tryBreakthrough(player, Track.ENERGY)) {
                throw new IllegalStateException(
                        "the first energy breakthrough must land");
            }
            double first = data.focusGain(AspectCatalog.KI_PURITY);
            double valueAfterFirst = CultivationAttributes.purityValue(player,
                    AspectCatalog.KI_PURITY);
            expectNear(first, NoCapCurve.apply(0.10D, 1.0D,
                    CultivationConfig.curveExponent(), 1.0D),
                    "the first grant must run through the no-cap curve");

            data.addProgress(Track.ENERGY, 1000.0D);
            if (!data.tryBreakthrough(player, Track.ENERGY)) {
                throw new IllegalStateException(
                        "the second energy breakthrough must land");
            }
            double second = data.focusGain(AspectCatalog.KI_PURITY) - first;
            expectNear(second, NoCapCurve.apply(0.10D, valueAfterFirst,
                    CultivationConfig.curveExponent(), 1.0D),
                    "the second grant must curve against the grown value");
            if (!(second < first)) {
                throw new IllegalStateException(
                        "the no-cap curve must decay the second grant ("
                                + first + " -> " + second + ")");
            }
            if (!(CultivationAttributes.purityValue(player,
                    AspectCatalog.KI_PURITY) > valueAfterFirst)) {
                throw new IllegalStateException(
                        "decaying must never cap: the value must keep rising");
            }
        } finally {
            knee.set(wasKnee);
        }
        helper.succeed();
    }

    /**
     * The octagon's chart values (canon A68.1): slots 0..5 read the
     * six raw stat bases - the stock {@code StatsTexts.base}
     * replication, pinning the slot-to-getter mapping - and slots
     * 6/7 the purity stats in POINTS (an AP purchase moves the
     * chart value), so all eight values enter the stock renderer's
     * one shared reference and 262 KPR fills on the same scale as a
     * 50-base stock stat.
     */
    @GameTest(template = "empty")
    public static void octagon_slot_values(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        StatsData data = stats(player);

        // Slots 0..5 replicate stock's base() exactly (CFR
        // StatsTexts.java:210-220: STR, SKP, RES, VIT, PWR, and
        // energy through the default branch at slot 5).
        if (PurityOctagonGeometry.slotValue(data, 0)
                        != data.getStats().getStrength()
                || PurityOctagonGeometry.slotValue(data, 1)
                        != data.getStats().getStrikePower()
                || PurityOctagonGeometry.slotValue(data, 2)
                        != data.getStats().getResistance()
                || PurityOctagonGeometry.slotValue(data, 3)
                        != data.getStats().getVitality()
                || PurityOctagonGeometry.slotValue(data, 4)
                        != data.getStats().getKiPower()
                || PurityOctagonGeometry.slotValue(data, 5)
                        != data.getStats().getEnergy()) {
            throw new IllegalStateException(
                    "the stock six slots must read their raw bases"
                            + " exactly like StatsTexts.base");
        }

        // Slots 6/7 are POINTS: an AP purchase moves the value.
        data.getResources().addPendingAttributePoints(17);
        if (PurityPurchase.buy(player, "ki_purity", 10) != 10
                || PurityOctagonGeometry.slotValue(data, 6) != 10) {
            throw new IllegalStateException(
                    "KPR's chart value must be its points (10 after"
                            + " a 10-AP buy), got "
                            + PurityOctagonGeometry.slotValue(data, 6));
        }
        if (PurityPurchase.buy(player, "blood_purity", 7) != 7
                || PurityOctagonGeometry.slotValue(data, 7) != 7) {
            throw new IllegalStateException(
                    "BPR's chart value must be its points (7 after"
                            + " a 7-AP buy), got "
                            + PurityOctagonGeometry.slotValue(data, 7));
        }
        helper.succeed();
    }

    /**
     * Canon A69's config-off: purity.breakthroughGain at 0 silences
     * the dynamic channel (the breakthrough itself still advances the
     * ladder) while the AP purchase channel keeps working - the knob
     * gates only the new grant.
     */
    @GameTest(template = "empty")
    public static void breakthrough_grant_config_off(GameTestHelper helper) {
        ForgeConfigSpec.DoubleValue gain = doubleKnob(
                "PURITY_BREAKTHROUGH_GAIN");
        double wasGain = CultivationConfig.purityBreakthroughGain();
        try {
            gain.set(0.0D);
            Player player = helper.makeMockPlayer();
            CultivationData data = player.getCapability(CultivationData.INSTANCE)
                    .resolve()
                    .orElseThrow(() -> new IllegalStateException(
                            "CultivationData missing"));
            data.addProgress(Track.ENERGY, 1000.0D);
            if (!data.tryBreakthrough(player, Track.ENERGY)) {
                throw new IllegalStateException(
                        "the breakthrough must still advance the ladder");
            }
            if (CultivationAttributes.purityValue(player,
                    AspectCatalog.KI_PURITY) != 1.0D
                    || data.focusGain(AspectCatalog.KI_PURITY) != 0.0D) {
                throw new IllegalStateException(
                        "a zero gain must grant no dynamic growth, got divisor "
                                + CultivationAttributes.purityValue(player,
                                        AspectCatalog.KI_PURITY)
                                + " ledger "
                                + data.focusGain(AspectCatalog.KI_PURITY));
            }
            // The AP channel is independent of the knob.
            stats(player).getResources().addPendingAttributePoints(3);
            if (PurityPurchase.buy(player, AspectCatalog.KI_PURITY, 3) != 3) {
                throw new IllegalStateException(
                        "the AP purchase must keep working with the dynamic"
                                + " channel off");
            }
        } finally {
            gain.set(wasGain);
        }
        helper.succeed();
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
     * Canon A69's composition point: a meditation aspect payout, an
     * AP purchase and a breakthrough grant all land in ONE SOURCE
     * modifier and ONE focusGains entry - the sum of the three - so
     * the channels compose without ever double-counting, and the row's
     * points read that same sum in anchor units.
     */
    @GameTest(template = "empty")
    public static void purity_growth_channels_one_ledger(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));

        // Channel 1: the meditation aspect payout. The yield stays
        // small - a 10.0 yield alone fills the 10.0 divisor ceiling
        // and leaves the AP purchase no room (ruling 4's anchor cap).
        if (!FocusWriters.pay(player, data,
                MeditationYield.parseFocus("aspect:" + AspectCatalog.KI_PURITY),
                0.5D)) {
            throw new IllegalStateException(
                    "the meditation aspect channel must pay");
        }
        double meditationGain = data.focusGain(AspectCatalog.KI_PURITY);

        // Channel 2: the AP purchase.
        stats(player).getResources().addPendingAttributePoints(5);
        if (PurityPurchase.buy(player, AspectCatalog.KI_PURITY, 5) != 5) {
            throw new IllegalStateException("the AP channel must pay");
        }
        double apGain = data.focusGain(AspectCatalog.KI_PURITY)
                - meditationGain;

        // Channel 3: the A69 breakthrough grant.
        data.addProgress(Track.ENERGY, 1000.0D);
        if (!data.tryBreakthrough(player, Track.ENERGY)) {
            throw new IllegalStateException(
                    "the breakthrough channel must run");
        }
        double breakthroughGain = data.focusGain(AspectCatalog.KI_PURITY)
                - meditationGain - apGain;
        if (!(meditationGain > 0.0D && apGain > 0.0D
                && breakthroughGain > 0.0D)) {
            throw new IllegalStateException(
                    "all three channels must land positive gains ("
                            + meditationGain + " / " + apGain + " / "
                            + breakthroughGain + ")");
        }

        // ONE modifier carries the ledger's sum, and it is the only
        // modifier our source ever wrote.
        double total = data.focusGain(AspectCatalog.KI_PURITY);
        AttributeInstance instance = player.getAttribute(
                purityAttribute(AspectCatalog.KI_PURITY));
        expectNear(AttributeWrites.gainAmount(instance, AspectCatalog.SOURCE),
                total, "the single modifier must equal the ledger total");
        int ours = 0;
        for (net.minecraft.world.entity.ai.attributes.AttributeModifier
                modifier : instance.getModifiers()) {
            if (AspectCatalog.SOURCE.equals(modifier.getName())) {
                ours++;
            }
        }
        if (ours != 1) {
            throw new IllegalStateException(
                    "the three channels must share one modifier, found "
                            + ours);
        }
        // The row's points read the same sum (raw attribute - the A72
        // spirit factor never leaks into the purchasable reading).
        int expectedPoints = (int) Math.round(total
                * CultivationConfig.purityStatAnchor()
                / CultivationAttributes.DIVISOR_SPAN);
        if (CultivationAttributes.statValue(player,
                AspectCatalog.KI_PURITY) != expectedPoints) {
            throw new IllegalStateException(
                    "the row must read the ledgered sum in anchor units,"
                            + " expected " + expectedPoints + ", got "
                            + CultivationAttributes.statValue(player,
                                    AspectCatalog.KI_PURITY));
        }
        helper.succeed();
    }

    /**
     * Canon A72: spiritual-path cultivation boosts all 8 stats -
     * every DMZ stat key receives the spiritual factor on top of its
     * own track factor (half the physical/energy per-grade step at
     * the 0.5 default), and both purity divisors pick the same factor
     * up at their cost funnels.
     */
    @GameTest(template = "empty")
    public static void spiritual_path_boosts_all_eight_stats(
            GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
        StatsData dmz = stats(player);
        double perGrade = CultivationConfig.realmMultiplierPerGrade();
        if (Math.abs(CultivationConfig.realmSpiritualScale() - 0.5D)
                > 1.0E-12D) {
            throw new IllegalStateException(
                    "realm.spiritualScale must default to the flagged 0.5,"
                            + " got " + CultivationConfig.realmSpiritualScale());
        }
        data.addProgress(Track.PHYSICAL, 1000.0D);
        data.addProgress(Track.SPIRITUAL, 1000.0D);
        double physical = 1.0D + perGrade * 9.0D;
        double spirit = 1.0D + perGrade * 0.5D * 9.0D;

        // The six main rows' keys: STR/SKP/VIT/DEF/STM carry the
        // physical factor, PWR/ENE their energy one, and RES (no
        // track claims it) rides the spirit factor alone.
        expectNear(dmz.getTotalMultiplier("STR"), physical * spirit,
                "STR must carry physical x spirit");
        expectNear(dmz.getTotalMultiplier("SKP"), physical * spirit,
                "SKP must carry physical x spirit");
        expectNear(dmz.getTotalMultiplier("VIT"), physical * spirit,
                "VIT must carry physical x spirit");
        expectNear(dmz.getTotalMultiplier("DEF"), physical * spirit,
                "DEF must carry physical x spirit");
        expectNear(dmz.getTotalMultiplier("STM"), physical * spirit,
                "STM must carry physical x spirit");
        expectNear(dmz.getTotalMultiplier("RES"), spirit,
                "RES must carry the spirit factor");
        expectNear(dmz.getTotalMultiplier("PWR"), spirit,
                "PWR must carry energy(1.0) x spirit");
        expectNear(dmz.getTotalMultiplier("ENE"), spirit,
                "ENE must carry energy(1.0) x spirit");

        // KPR/BPR: the same factor, multiplied once at the funnel.
        for (String purity : new String[]{AspectCatalog.KI_PURITY,
                AspectCatalog.BLOOD_PURITY}) {
            expectNear(CultivationAttributes.effectiveDivisor(player, purity),
                    CultivationAttributes.purityValue(player, purity) * spirit,
                    purity + " must read raw x spirit at its funnel");
            if (!(CultivationAttributes.effectiveDivisor(player, purity)
                    > CultivationAttributes.purityValue(player, purity))) {
                throw new IllegalStateException(
                        purity + " must be boosted by the spirit path");
            }
        }
        helper.succeed();
    }

    /**
     * Canon A72's config-off: realm.spiritualScale at 0 restores the
     * pre-A72 numbers byte for byte - own-track factors only, RES
     * still unscaled, and the purity funnels reading the raw
     * divisor.
     */
    @GameTest(template = "empty")
    public static void spiritual_boost_config_off_neutral(
            GameTestHelper helper) {
        ForgeConfigSpec.DoubleValue scale = doubleKnob(
                "REALM_SPIRITUAL_SCALE");
        double wasScale = CultivationConfig.realmSpiritualScale();
        try {
            Player player = helper.makeMockPlayer();
            CultivationData data = player.getCapability(CultivationData.INSTANCE)
                    .resolve()
                    .orElseThrow(() -> new IllegalStateException(
                            "CultivationData missing"));
            StatsData dmz = stats(player);
            double perGrade = CultivationConfig.realmMultiplierPerGrade();
            data.addProgress(Track.PHYSICAL, 1000.0D);
            data.addProgress(Track.SPIRITUAL, 1000.0D);

            double strDefault = dmz.getTotalMultiplier("STR");
            scale.set(0.0D);
            double knobRead = CultivationConfig.realmSpiritualScale();
            double strOff = dmz.getTotalMultiplier("STR");
            expectNear(strOff, 1.0D + perGrade * 9.0D,
                    "with the scale off, STR must read own-track only"
                            + " (defaultRead=" + strDefault + ", knobRead="
                            + knobRead + ", knobGet=" + scale.get()
                            + ", loaded=" + CultivationConfig.SPEC.isLoaded()
                            + ")");
            expectNear(dmz.getTotalMultiplier("RES"), 1.0D,
                    "with the scale off, RES must stay unscaled (pre-A72)");
            expectNear(dmz.getTotalMultiplier("PWR"), 1.0D,
                    "with the scale off, PWR must stay at its energy factor");
            expectNear(CultivationAttributes.effectiveDivisor(player,
                    AspectCatalog.KI_PURITY),
                    CultivationAttributes.purityValue(player,
                            AspectCatalog.KI_PURITY),
                    "with the scale off, the funnel must read the raw divisor");
            expectNear(CultivationAttributes.effectiveDivisor(player,
                    AspectCatalog.BLOOD_PURITY),
                    CultivationAttributes.purityValue(player,
                            AspectCatalog.BLOOD_PURITY),
                    "with the scale off, the funnel must read the raw divisor");
        } finally {
            scale.set(wasScale);
        }
        helper.succeed();
    }

    /**
     * Canon A72 x A69 x AP composition: the three raw channels stack
     * in the attribute/ledger (one modifier, one sum), the spirit
     * factor multiplies that raw divisor exactly ONCE at the funnel,
     * the purchasable row points stay raw (AP contract untouched by
     * the spirit factor), and the row's realm line keeps reading the
     * own-track factor alone.
     */
    @GameTest(template = "empty")
    public static void spiritual_purity_composition_single_multiply(
            GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
        data.addProgress(Track.SPIRITUAL, 1000.0D);
        double perGrade = CultivationConfig.realmMultiplierPerGrade();
        double spirit = 1.0D + perGrade * CultivationConfig.realmSpiritualScale()
                * 9.0D;

        // Three raw channels onto blood Purity: meditation, AP, A69.
        // The meditation yield stays small so the divisor keeps room
        // under the anchor cap for the AP click that follows.
        if (!FocusWriters.pay(player, data, MeditationYield.parseFocus(
                "aspect:" + AspectCatalog.BLOOD_PURITY), 0.5D)) {
            throw new IllegalStateException("the meditation channel must pay");
        }
        stats(player).getResources().addPendingAttributePoints(4);
        if (PurityPurchase.buy(player, AspectCatalog.BLOOD_PURITY, 4) != 4) {
            throw new IllegalStateException("the AP channel must pay");
        }
        data.addProgress(Track.PHYSICAL, 1000.0D);
        if (!data.tryBreakthrough(player, Track.PHYSICAL)) {
            throw new IllegalStateException("the breakthrough must run");
        }
        double raw = CultivationAttributes.purityValue(player,
                AspectCatalog.BLOOD_PURITY);
        double total = data.focusGain(AspectCatalog.BLOOD_PURITY);
        expectNear(raw, 1.0D + total,
                "the raw divisor must be exactly 1 + the ledger sum");
        expectNear(AttributeWrites.gainAmount(player.getAttribute(
                        purityAttribute(AspectCatalog.BLOOD_PURITY)),
                        AspectCatalog.SOURCE), total,
                "the one modifier must carry the ledger sum");

        // The spirit factor multiplies ONCE, at the funnel only.
        expectNear(CultivationAttributes.effectiveDivisor(player,
                AspectCatalog.BLOOD_PURITY), raw * spirit,
                "the funnel must read raw x spirit exactly once");

        // The purchasable row stays raw: the spirit factor never
        // inflates the AP contract or the displayed points.
        int expectedPoints = (int) Math.round(total
                * CultivationConfig.purityStatAnchor()
                / CultivationAttributes.DIVISOR_SPAN);
        if (CultivationAttributes.statValue(player,
                AspectCatalog.BLOOD_PURITY) != expectedPoints) {
            throw new IllegalStateException(
                    "the row points must stay raw (AP contract), expected "
                            + expectedPoints + ", got "
                            + CultivationAttributes.statValue(player,
                                    AspectCatalog.BLOOD_PURITY));
        }

        // The row's realm line keeps reading the own-track factor -
        // the spirit factor never leaks into a "Body Realm" line.
        expectNear(RealmGradeMultiplier.factor(Track.PHYSICAL, data),
                1.0D + perGrade * 9.0D,
                "the row line's realm factor must stay own-track only");
        helper.succeed();
    }

    /**
     * Canon A72's boundaries: the physical/energy scales themselves
     * are untouched (the own-track row-line reads and the speed seam
     * stay pre-A72), the spiritual factor reaches only the injected
     * total, and the shipped per-grade step keeps its default.
     */
    @GameTest(template = "empty")
    public static void physical_energy_scale_unchanged_by_spirit(
            GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
        StatsData dmz = stats(player);
        if (Math.abs(CultivationConfig.realmMultiplierPerGrade() - 0.005D)
                > 1.0E-12D) {
            throw new IllegalStateException(
                    "multiplierPerGrade must keep its 0.005 default, got "
                            + CultivationConfig.realmMultiplierPerGrade());
        }
        double speedBefore = dmz.getSpeed();
        double ownBefore = RealmGradeMultiplier.factorForStat("VIT", dmz);

        data.addProgress(Track.SPIRITUAL, 1000.0D);

        // The own-track reads (row lines, speed) never absorb the
        // spirit factor - speed is physical-only (flagged).
        expectNear(RealmGradeMultiplier.factorForStat("VIT", dmz), ownBefore,
                "the row-line factor must stay own-track only");
        expectNear(RealmGradeMultiplier.factorForSpeed(dmz), ownBefore,
                "the speed seam must stay physical-only (flagged)");
        expectNear(dmz.getSpeed(), speedBefore,
                "spiritual grades must not move speed");
        if (!(dmz.getTotalMultiplier("VIT")
                > RealmGradeMultiplier.factorForStat("VIT", dmz))) {
            throw new IllegalStateException(
                    "the spirit factor must reach the injected total");
        }
        if (!(RealmGradeMultiplier.totalFactorForStat("VIT", dmz)
                > RealmGradeMultiplier.factorForStat("VIT", dmz))) {
            throw new IllegalStateException(
                    "the spirit factor must reach the injected total");
        }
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
            allow.set(false);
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
            allow.set(true);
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
            allow.set(false);
            double blocked = sitQuiet(helper, dispatcher, player);
            if (blocked > 0.0D) {
                throw new IllegalStateException(
                        "with the block restored a training-zone sit must"
                                + " pay nothing, paid " + blocked);
            }

            // Knob on: the same zone pays a full yield (A75).
            allow.set(true);
            double paid = sitOnce(helper, dispatcher, player);
            if (!(paid > 0.0D)) {
                throw new IllegalStateException(
                        "with the block removed the zone's sit must pay");
            }
        } finally {
            allow.set(true);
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
     * The purity attribute under our namespace (every A69/A72
     * assertion reads the same registered instance).
     *
     * @param name the attribute name ({@code ki_purity} /
     *     {@code blood_purity})
     * @return the registered attribute
     */
    private static Attribute purityAttribute(String name) {
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation(DragonMineZCultivation.MOD_ID, name));
        if (attribute == null) {
            throw new IllegalStateException(
                    name + " attribute must register");
        }
        return attribute;
    }

    /**
     * Asserts two figures agree to the suite's tolerance.
     *
     * @param actual the measured figure
     * @param expected the figure the rules demand
     * @param what the assertion's subject
     */
    private static void expectNear(double actual, double expected,
                                   String what) {
        if (Math.abs(actual - expected) > 1.0E-9D) {
            throw new IllegalStateException(what + ": expected " + expected
                    + ", got " + actual);
        }
    }

    /**
     * Reflects one of the suite's double config knobs (the established
     * baseScale pattern).
     *
     * @param name the field name on {@link CultivationConfig}
     * @return the knob
     */
    private static ForgeConfigSpec.DoubleValue doubleKnob(String name) {
        try {
            java.lang.reflect.Field field =
                    CultivationConfig.class.getDeclaredField(name);
            field.setAccessible(true);
            return (ForgeConfigSpec.DoubleValue) field.get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                    "the " + name + " knob must stay reachable", e);
        }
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

    /**
     * The mock player's DMZ stats (the bonus-bucket lookup's owner).
     *
     * @param player the test player
     * @return their stats
     */
    private static StatsData stats(Player player) {
        return player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData missing"));
    }

    // ===== Canon A67: the three alchemy refining machines =====

    /**
     * All three machines register, keep the furnace facing/lit state
     * (so the inherited placement, particles and lit blockstate work),
     * host their own block entity type behind the AlchemyMachine seam,
     * expose the GUI overlay id and wire a server ticker - the ticker is
     * the seam vanilla's type check would otherwise close.
     *
     * @param helper the game test helper
     */
    @GameTest(template = "empty")
    public static void alchemy_machines_registered(GameTestHelper helper) {
        BlockPos pos = new BlockPos(0, 0, 0);
        String[] paths = {"alchemy_furnace", "alchemy_blast_furnace",
                "alchemy_smoker"};
        for (String path : paths) {
            Block block = alchemyBlock(path);
            helper.setBlock(pos, block);
            BlockState state = helper.getBlockState(pos);
            if (!state.hasProperty(AbstractFurnaceBlock.FACING)
                    || !state.hasProperty(AbstractFurnaceBlock.LIT)) {
                throw new IllegalStateException(path
                        + " lost the furnace facing/lit state properties");
            }
            BlockEntity entity = helper.getBlockEntity(pos);
            if (!(entity instanceof AlchemyMachine machine)) {
                throw new IllegalStateException(path
                        + " does not host an AlchemyMachine block entity");
            }
            if (entity.getType() != alchemyType(path)) {
                throw new IllegalStateException(path + " hosts block entity "
                        + entity.getType() + " instead of its own type");
            }
            if (!machine.guiTexture().getPath().contains(path)) {
                throw new IllegalStateException(path + " GUI overlay is "
                        + machine.guiTexture());
            }
            if (((EntityBlock) block).getTicker(helper.getLevel(), state,
                    alchemyType(path)) == null) {
                throw new IllegalStateException(path + " has no server ticker");
            }
        }
        helper.succeed();
    }

    /**
     * The furnace input gate (A67/A62/A62.1): every non-senzu spirit
     * herb passes and everything else - the three senzu crops, their
     * seed mirrors, fuel, oils and our own non-herb items - is refused,
     * both through the machine seam and through the canPlaceItem path
     * the GUI slot and hoppers read.
     *
     * @param helper the game test helper
     */
    @GameTest(template = "empty")
    public static void alchemy_furnace_gates_input(GameTestHelper helper) {
        BlockPos pos = new BlockPos(0, 0, 0);
        helper.setBlock(pos, alchemyBlock("alchemy_furnace"));
        AlchemyFurnaceBlockEntity furnace =
                (AlchemyFurnaceBlockEntity) helper.getBlockEntity(pos);
        for (SpiritSpecies.Entry entry : SpiritSpecies.ALL) {
            boolean herb = !entry.id().startsWith("senzu");
            expectRefines(furnace, spiritStack(entry.id()), herb,
                    "furnace input " + entry.id());
        }
        expectRefines(furnace,
                new ItemStack(net.minecraft.world.item.Items.COAL),
                false, "furnace fuel as input");
        expectRefines(furnace, new ItemStack(Items.OIL_KI.get()),
                false, "furnace oil as input");
        expectRefines(furnace, new ItemStack(Items.BEAST_CORE.get()),
                false, "furnace beast core as input");
        ResourceLocation oreId = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "spirit_ore");
        Item spiritOre = ForgeRegistries.ITEMS.containsKey(oreId)
                ? ForgeRegistries.ITEMS.getValue(oreId) : null;
        if (spiritOre != null) {
            // Membership gate: the spirit materials share the prefix,
            // so the furnace must refuse them even once they exist.
            expectRefines(furnace, new ItemStack(spiritOre), false,
                    "furnace spirit ore");
        }
        helper.succeed();
    }

    /**
     * The blast furnace input gate (A67): herbs and fuel are refused;
     * the spirit ore is accepted exactly when the parallel branch's item
     * exists (FLAG dependency on feature/liquid-essence - absent here,
     * the meaningful assertion is that nothing else slips in).
     *
     * @param helper the game test helper
     */
    @GameTest(template = "empty")
    public static void alchemy_blast_furnace_gates_input(GameTestHelper helper) {
        BlockPos pos = new BlockPos(0, 0, 0);
        helper.setBlock(pos, alchemyBlock("alchemy_blast_furnace"));
        AlchemyBlastFurnaceBlockEntity blast =
                (AlchemyBlastFurnaceBlockEntity) helper.getBlockEntity(pos);
        expectRefines(blast, spiritStack("zenkai_lotus"), false, "blast herb");
        expectRefines(blast, spiritStack("senzu_blue"), false, "blast senzu");
        expectRefines(blast,
                new ItemStack(net.minecraft.world.item.Items.COAL),
                false, "blast fuel as input");
        ResourceLocation oreId = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "spirit_ore");
        Item spiritOre = ForgeRegistries.ITEMS.containsKey(oreId)
                ? ForgeRegistries.ITEMS.getValue(oreId) : null;
        if (spiritOre != null) {
            expectRefines(blast, new ItemStack(spiritOre), true,
                    "blast spirit ore");
        }
        helper.succeed();
    }

    /**
     * The smoker input gate (A67 FLAG: herb refining is the proposal -
     * the canon leaves the smoker's purpose open): herbs pass, senzu
     * crops and their seeds stay excluded, and the spirit ore never
     * enters (it belongs to the blast furnace even when the parallel
     * branch's item exists).
     *
     * @param helper the game test helper
     */
    @GameTest(template = "empty")
    public static void alchemy_smoker_gates_input(GameTestHelper helper) {
        BlockPos pos = new BlockPos(0, 0, 0);
        helper.setBlock(pos, alchemyBlock("alchemy_smoker"));
        AlchemySmokerBlockEntity smoker =
                (AlchemySmokerBlockEntity) helper.getBlockEntity(pos);
        expectRefines(smoker, spiritStack("zenkai_lotus"), true,
                "smoker herb (proposal)");
        expectRefines(smoker, spiritStack("senzu_blue"), false,
                "smoker senzu crop");
        expectRefines(smoker, spiritStack("senzu_bean_seeds_blue"), false,
                "smoker senzu seed");
        ResourceLocation oreId = new ResourceLocation(
                DragonMineZCultivation.MOD_ID, "spirit_ore");
        Item spiritOre = ForgeRegistries.ITEMS.containsKey(oreId)
                ? ForgeRegistries.ITEMS.getValue(oreId) : null;
        if (spiritOre != null) {
            expectRefines(smoker, new ItemStack(spiritOre), false,
                    "smoker spirit ore");
        }
        helper.succeed();
    }

    /**
     * The A62/A67 stamping proof: the test-only smelting recipe
     * (gametest resources, so this branch needs no production recipe)
     * runs in the alchemy furnace and the output carries the input's
     * realm stage, grade and source species - the burn/canBurn
     * redirects fire on our block entity only. Since alpha.94 the
     * production herb-to-essence recipe (200t) competes for the same
     * input in the same furnace, so the wait covers BOTH cooking times
     * and either winner proves the stamp: whichever recipe the manager
     * picks, the redirect stamps slot 0 onto its result.
     *
     * @param helper the game test helper
     */
    @GameTest(template = "empty", timeoutTicks = 280)
    public static void alchemy_furnace_stamps_output(GameTestHelper helper) {
        BlockPos pos = new BlockPos(0, 0, 0);
        helper.setBlock(pos, alchemyBlock("alchemy_furnace"));
        AlchemyFurnaceBlockEntity furnace =
                (AlchemyFurnaceBlockEntity) helper.getBlockEntity(pos);
        furnace.setItem(0, stampedHerb(5, 7));
        furnace.setItem(1,
                new ItemStack(net.minecraft.world.item.Items.COAL));
        helper.runAfterDelay(240L, () -> {
            ItemStack output = furnace.getItem(2);
            if (output.isEmpty()) {
                throw new IllegalStateException(
                        "neither competing recipe produced an output");
            }
            boolean bread = output.getItem()
                    == net.minecraft.world.item.Items.BREAD;
            boolean essence = output.getItem()
                    == org.bitwisemadness.dragonminezcultivation.registry
                            .Items.LIQUID_ESSENCE.get();
            if (!bread && !essence) {
                throw new IllegalStateException(
                        "expected the test recipe's bread or the"
                                + " essence refine output, got " + output);
            }
            CompoundTag tag = output.getTag();
            if (tag == null || !tag.contains(SpiritStamps.REALM_STAGE)
                    || !tag.contains(SpiritStamps.GRADE)
                    || !tag.contains(SpiritStamps.SOURCE_SPECIES)) {
                throw new IllegalStateException(
                        "refined output lost its stamps: " + tag);
            }
            if (tag.getInt(SpiritStamps.REALM_STAGE) != 5
                    || tag.getInt(SpiritStamps.GRADE) != 7
                    || !"zenkai_lotus".equals(
                            tag.getString(SpiritStamps.SOURCE_SPECIES))) {
                throw new IllegalStateException(
                        "refined output carries the wrong stamps: " + tag);
            }
            helper.succeed();
        });
    }

    /**
     * The A62/A67 merge guard: an already-stamped output in slot 2 with
     * a DIFFERENT realm than the incoming burn must block the burn
     * outright (the tag-strict canBurn comparison), so the input is
     * never consumed and the stacks never merge - vanilla's item-only
     * comparison would grow the output to two mixed-stamp items, which
     * is exactly what this fails on.
     *
     * @param helper the game test helper
     */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void alchemy_furnace_never_merges_stamps(
            GameTestHelper helper) {
        BlockPos pos = new BlockPos(0, 0, 0);
        helper.setBlock(pos, alchemyBlock("alchemy_furnace"));
        AlchemyFurnaceBlockEntity furnace =
                (AlchemyFurnaceBlockEntity) helper.getBlockEntity(pos);
        ItemStack seeded = new ItemStack(
                net.minecraft.world.item.Items.BREAD);
        CompoundTag seedTag = new CompoundTag();
        seedTag.putInt(SpiritStamps.REALM_STAGE, 2);
        seeded.setTag(seedTag);
        furnace.setItem(2, seeded);
        furnace.setItem(0, stampedHerb(5, 7));
        furnace.setItem(1,
                new ItemStack(net.minecraft.world.item.Items.COAL));
        helper.runAfterDelay(60L, () -> {
            ItemStack input = furnace.getItem(0);
            ItemStack output = furnace.getItem(2);
            if (input.isEmpty()) {
                throw new IllegalStateException(
                        "the mismatched output must block the burn");
            }
            if (output.getCount() != 1) {
                throw new IllegalStateException(
                        "different-stamped results merged: " + output);
            }
            CompoundTag tag = output.getTag();
            if (tag == null
                    || tag.getInt(SpiritStamps.REALM_STAGE) != 2) {
                throw new IllegalStateException(
                        "the seeded output changed: " + tag);
            }
            helper.succeed();
        });
    }

    /**
     * @param path the block registry path
     * @return the registered alchemy block, never null (fails the test)
     */
    private static Block alchemyBlock(String path) {
        Block block = ForgeRegistries.BLOCKS.getValue(
                new ResourceLocation(DragonMineZCultivation.MOD_ID, path));
        if (block == null) {
            throw new IllegalStateException("missing alchemy block " + path);
        }
        return block;
    }

    /**
     * @param path the block registry path
     * @return that machine's registered block entity type
     */
    private static BlockEntityType<? extends BlockEntity> alchemyType(
            String path) {
        return switch (path) {
            case "alchemy_furnace" -> BlockEntities.ALCHEMY_FURNACE.get();
            case "alchemy_blast_furnace" ->
                    BlockEntities.ALCHEMY_BLAST_FURNACE.get();
            default -> BlockEntities.ALCHEMY_SMOKER.get();
        };
    }

    /**
     * @param speciesId the spirit species id
     * @return that species' spirit item stack (fails the test if the
     *     species has no registered item)
     */
    private static ItemStack spiritStack(String speciesId) {
        return new ItemStack(Items.spiritItem(speciesId)
                .orElseThrow(() -> new IllegalStateException(
                        "missing spirit item " + speciesId)));
    }

    /**
     * @param realmStage the realm stage stamp to carry
     * @param grade the grade stamp to carry
     * @return a zenkai lotus stack carrying exactly those stamps
     */
    private static ItemStack stampedHerb(int realmStage, int grade) {
        ItemStack stack = spiritStack("zenkai_lotus");
        CompoundTag tag = new CompoundTag();
        tag.putInt(SpiritStamps.REALM_STAGE, realmStage);
        tag.putInt(SpiritStamps.GRADE, grade);
        tag.putString(SpiritStamps.SOURCE_SPECIES, "zenkai_lotus");
        stack.setTag(tag);
        return stack;
    }

    /**
     * @param machine the alchemy machine block entity
     * @param stack the candidate input
     * @param expected the verdict both gates must return
     * @param what the assertion label for failures
     */
    private static void expectRefines(BlockEntity machine, ItemStack stack,
            boolean expected, String what) {
        boolean refines = ((AlchemyMachine) machine).refines(stack);
        boolean placeable =
                ((AbstractFurnaceBlockEntity) machine).canPlaceItem(0, stack);
        if (refines != expected || placeable != expected) {
            throw new IllegalStateException(what + ": refines=" + refines
                    + " canPlaceItem=" + placeable + " expected " + expected);
        }
    }
}
//?}
