//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.Item;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.LoaderAccess;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.registry.Items;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import org.bitwisemadness.dragonminezcultivation.client.color.AlchemyTintHelper;
import net.p3pp3rf1y.sophisticatedbackpacks.api.CapabilityBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeHandler;
import org.bitwisemadness.dragonminezcultivation.storage.BackpackTags;
import org.bitwisemadness.dragonminezcultivation.storage.SbpGate;
import org.bitwisemadness.dragonminezcultivation.client.color.SpatialBackpackColorSync;
import org.bitwisemadness.dragonminezcultivation.storage.SbpLootStrip;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.storage.loot.LootDataId;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.MobSpawnEvent;

/**
 * Spatial backpack: wrapper parity, stamp-driven sizing,
 * nesting ban, color sync and loot/spawn absence.
 *
 * <p>Keep the {@code expectedTests} count in
 * {@code build.forge.gradle} in sync with the total number of
 * {@code @GameTest} methods in this package, or the harness fails.
 * </p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BackpackGameTests {

    private BackpackGameTests() {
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
        // A101.2's seam-health pin: under a LIVE ModList the SBP gate
        // must answer true and the item must exist - the head of the
        // registration chain every other seam hangs off.
        if (!LoaderAccess.isLoaded(SbpGate.SBP_NAMESPACE)
                || !SbpGate.sbpPresent(LoaderAccess::isLoaded)
                || !Items.SPATIAL_BACKPACK.isPresent()) {
            throw new IllegalStateException("the SBP gate must open with"
                    + " Sophisticated Backpacks loaded, probe="
                    + LoaderAccess.isLoaded(SbpGate.SBP_NAMESPACE)
                    + " gate=" + SbpGate.sbpPresent(LoaderAccess::isLoaded)
                    + " item=" + Items.SPATIAL_BACKPACK.isPresent());
        }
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
        // A101.6: the right-click opens SBP's inventory - PASS would
        // be the owner's repro. This is the exact use() the
        // UseItemPacket drives; the menu switch is the inventory.
        FakePlayer user = new FakePlayer(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "backpack-open-test"));
        ItemStack held = new ItemStack(spatialBackpackItem());
        user.setItemInHand(InteractionHand.MAIN_HAND, held);
        InteractionResultHolder<ItemStack> used =
                held.use(helper.getLevel(), user, InteractionHand.MAIN_HAND);
        if (used.getResult() == InteractionResult.PASS) {
            throw new IllegalStateException("A101.6: the right-click must not PASS -"
                    + " it opens the backpack inventory");
        }
        if (user.containerMenu == user.inventoryMenu) {
            throw new IllegalStateException("A101.6: the right-click must open SBP's"
                    + " inventory menu, container stayed "
                    + user.containerMenu.getClass().getSimpleName());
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
}
//?}
