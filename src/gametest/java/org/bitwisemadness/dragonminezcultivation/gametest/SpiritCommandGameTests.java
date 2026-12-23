//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.bitwisemadness.dragonminezcultivation.network.CultivationSyncS2C;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadder;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadderManager;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.block.SpiritHerbBlockEntity;
import org.bitwisemadness.dragonminezcultivation.registry.BlockEntities;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritRoll;

/**
 * Spirit commands: the command slice, path setters, autocomplete
 * suggestions and the herb-maturity growth slice.
 *
 * <p>Keep the {@code expectedTests} count in
 * {@code build.forge.gradle} in sync with the total number of
 * {@code @GameTest} methods in this package, or the harness fails.
 * </p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SpiritCommandGameTests {

    private SpiritCommandGameTests() {
    }

    /**
     * The spirit-variant command slice (issue #2): the tree registers, beast
     * convert tags and stamps a spawned mob, herb convert stamps a planted
     * DMZ crop in place - block unchanged, roll in the block entity - by
     * position and by the look raycast, herb place plants the source crop
     * stamped, the harvest seam proves the stamped drop and the silk-touch
     * carve-out, and both give commands hand out stacks capped at 16
     * carrying the stamps the arguments asked for - omitted arguments roll
     * stamps inside the 1-9 realm and five-class bands, with no grade
     * key on any stack (A97).
     */
    @GameTest(template = "empty")
    public static void spirit_commands_slice(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CommandDispatcher<CommandSourceStack> dispatcher =
                level.getServer().getCommands().getDispatcher();
        CommandSourceStack source = spiritSource(GameTestUtil.spiritPlayer(helper, "spirit-convert"), helper);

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
        if (stamps.contains("grade")
                || !"demon".equals(stamps.getString("bloodline_class"))
                || stamps.getInt("realm_stage") != 7) {
            throw new IllegalStateException("the convert stamps must carry the arguments"
                    + " and no grade key (A97), got " + stamps);
        }
        runCommand(dispatcher, source, "cultivation beast convert @e[type=minecraft:cow]");
        stamps = beast.getPersistentData().getCompound(DragonMineZCultivation.MOD_ID);
        int rolledRealm = stamps.getInt("realm_stage");
        if (rolledRealm < SpiritRoll.MIN_REALM || rolledRealm > SpiritRoll.MAX_REALM
                || stamps.contains("grade")
                || !SpiritRoll.BLOODLINE_CLASSES.contains(stamps.getString("bloodline_class"))) {
            throw new IllegalStateException("an omitted roll must land inside the bands,"
                    + " got " + stamps);
        }

        // beast spawn: an explicit species and grade at the default position,
        // which is the executor's own spot - so stand the source on the test.
        FakePlayer spawnPlayer = GameTestUtil.spiritPlayer(helper, "spirit-spawn");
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
            if (pigStamps.contains("grade")
                    || pigStamps.getInt("realm_stage") != 4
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
                || stampedDrops.get(0).getTag().contains("grade")
                || stampedDrops.get(0).getTag().getInt("realm_stage") != 6
                || !"holy".equals(stampedDrops.get(0).getTag().getString("bloodline_class"))) {
            throw new IllegalStateException("a stamped crop must drop its stamped spirit"
                    + " item with no grade key (A97), got " + stampedDrops);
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
        FakePlayer looker = GameTestUtil.spiritPlayer(helper, "spirit-looker");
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
        FakePlayer herbGiver = GameTestUtil.spiritPlayer(helper, "spirit-herb-giver");
        runCommand(dispatcher, spiritSource(herbGiver, helper),
                "cultivation herb give @s zenkai_lotus 20 5 holy");
        CompoundTag herbStamp = stampedStacks(herbGiver, herbItem, 20);
        if (herbStamp.contains("grade")
                || herbStamp.getInt("realm_stage") != 5
                || !"holy".equals(herbStamp.getString("bloodline_class"))
                || !"zenkai_lotus".equals(herbStamp.getString("source_species"))) {
            throw new IllegalStateException("herb give must stamp the arguments"
                    + " with no grade key (A97), got " + herbStamp);
        }

        // The omitted species rolls a registered one, stamps in band.
        FakePlayer randomGiver = GameTestUtil.spiritPlayer(helper, "spirit-random-giver");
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
        int randomRealm = randomStamp.getInt("realm_stage");
        String randomSpecies = randomStamp.getString("source_species");
        if (randomRealm < SpiritRoll.MIN_REALM || randomRealm > SpiritRoll.MAX_REALM
                || randomStamp.contains("grade")
                || !SpiritRoll.BLOODLINE_CLASSES
                        .contains(randomStamp.getString("bloodline_class"))
                || !randomItemId.getPath().equals("spirit_" + randomSpecies)) {
            throw new IllegalStateException("an omitted herb roll must land in band, name"
                    + " its species and carry no grade (A97), got " + randomStamp);
        }

        // core give: twenty cores split the same way, no species key.
        Item core = ForgeRegistries.ITEMS.getValue(
                new ResourceLocation(DragonMineZCultivation.MOD_ID, "beast_core"));
        if (core == null) {
            throw new IllegalStateException("the beast_core item must be registered");
        }
        FakePlayer coreGiver = GameTestUtil.spiritPlayer(helper, "spirit-core-giver");
        runCommand(dispatcher, spiritSource(coreGiver, helper),
                "cultivation core give @s 20 8 divine");
        CompoundTag coreStamp = stampedStacks(coreGiver, core, 20);
        if (coreStamp.contains("grade")
                || !"divine".equals(coreStamp.getString("bloodline_class"))
                || coreStamp.getInt("realm_stage") != 8
                || !coreStamp.getString("source_species").isEmpty()) {
            throw new IllegalStateException("core give must stamp the arguments"
                    + " with no grade key (A97), got " + coreStamp);
        }
        FakePlayer bareGiver = GameTestUtil.spiritPlayer(helper, "spirit-bare-giver");
        runCommand(dispatcher, spiritSource(bareGiver, helper),
                "cultivation core give @s 2");
        CompoundTag bareStamp = stampedStacks(bareGiver, core, 2);
        int bareRealm = bareStamp.getInt("realm_stage");
        if (bareRealm < SpiritRoll.MIN_REALM || bareRealm > SpiritRoll.MAX_REALM
                || bareStamp.contains("grade")
                || !SpiritRoll.BLOODLINE_CLASSES
                        .contains(bareStamp.getString("bloodline_class"))) {
            throw new IllegalStateException("an omitted core roll must land inside the bands"
                    + " with no grade key (A97), got " + bareStamp);
        }
        helper.succeed();
    }

    /**
     * Canon A54 (+ A54.5 + A97): a stamped spirit herb's age advance
     * waits for its realm interval (the retired grade dimension folded
     * in as its mean factor) while unstamped crops keep stock
     * growth (A54.1, driven through the real random-tick path with a
     * roll-always-hits source), bonemeal rides the same gate and only
     * the vanilla max age yields the stamped drop (A54.5), a
     * player-planted spirit crop starts at realm 1 (A54.2,
     * through the real item-use -> place-event path), and ley accrual
     * walks the realm-only ladder to its cap without ever banking on the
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
                GameTestUtil.spiritPlayer(helper, "herb-maturity"), helper);

        // Three crops on farmland, two blocks apart so no neighbour's
        // survival check uproots a sibling, with a glowstone holding the
        // light level the stock random tick demands whatever the sky does.

        // PLACEMENT: the 1x1x1 gameteststructures/empty.snbt puts tests
        // 5 apart, each owning x,z in -2..+2 - the old x=20..26 plots
        // raced fengshui's grotto in the neighbouring cell and lost.
        helper.setBlock(new BlockPos(-2, 0, 0), Blocks.FARMLAND);
        helper.setBlock(new BlockPos(0, 0, 0), Blocks.FARMLAND);
        helper.setBlock(new BlockPos(2, 0, 0), Blocks.FARMLAND);
        helper.setBlock(new BlockPos(-2, 1, 1), Blocks.GLOWSTONE);
        helper.setBlock(new BlockPos(0, 1, 1), Blocks.GLOWSTONE);
        helper.setBlock(new BlockPos(2, 1, 1), Blocks.GLOWSTONE);

        // The control: an unstamped crop keeps stock growth.
        BlockPos plainRel = new BlockPos(-2, 1, 0);
        helper.setBlock(plainRel, crop.defaultBlockState());
        BlockPos plain = helper.absolutePos(plainRel);

        // The floor herb: realm 1 costs two attempts per age step under
        // the shipped knobs (1 x 1 x (1 + 0.25 x 4) = 2, A97's mean
        // fold - the old realm-1 mean across grades).
        BlockPos floorRel = new BlockPos(0, 1, 0);
        runCommand(dispatcher, source, "cultivation herb place zenkai_lotus 1 mortal "
                + coords(helper.absolutePos(floorRel)));
        helper.assertBlockPresent(crop, floorRel);
        BlockPos floor = helper.absolutePos(floorRel);

        // The high herb: realm 9 costs ten attempts under the shipped
        // knobs (1 x (1 + 0.5 x 8) x (1 + 0.25 x 4) = 10 - exactly the
        // mean of the old grade-spanned cells, which summed to 90/9).
        BlockPos highRel = new BlockPos(2, 1, 0);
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

            // A54.1 + A97: the high herb swallows its first nine
            // attempts...
            for (int attempt = 1; attempt <= 9; attempt++) {
                level.getBlockState(high).randomTick(level, high, alwaysHits);
                if (crop.getAge(level.getBlockState(high)) != 0) {
                    throw new IllegalStateException("the realm-9 herb must swallow"
                            + " its first nine attempts, advanced at attempt " + attempt);
                }
            }
            // ...and matures on the tenth. growthAttempts 0 in the
            // diagnostics means the window opened (the block refused the
            // growth), 10 means the gate itself never opened.
            level.getBlockState(high).randomTick(level, high, alwaysHits);
            if (crop.getAge(level.getBlockState(high)) != 1) {
                throw new IllegalStateException("the tenth attempt must mature the high"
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
            // just reopened on the tenth attempt, so the jump is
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

            // The floor herb's window opens every second attempt (the
            // mean-folded interval is 2 at realm 1): the first bonemeal
            // is swallowed, the second lands, then stock walks to max.
            crop.performBonemeal(level, alwaysHits, floor, level.getBlockState(floor));
            if (crop.getAge(level.getBlockState(floor)) != 0) {
                throw new IllegalStateException("the first bonemeal on the"
                        + " realm-1 herb must be swallowed (interval 2), age="
                        + crop.getAge(level.getBlockState(floor)));
            }
            crop.performBonemeal(level, alwaysHits, floor, level.getBlockState(floor));
            if (crop.getAge(level.getBlockState(floor)) < 1) {
                throw new IllegalStateException("bonemeal on an open window must jump"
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
                    || mature.get(0).getTag().contains("grade")
                    || mature.get(0).getTag().getInt("realm_stage") != 1) {
                throw new IllegalStateException("a mature stamped crop must drop its"
                        + " stamped spirit item with no grade key (A97), got "
                        + mature);
            }

            // A54.2 + A97's accrual: dead readings bank nothing, one
            // whole step climbs one rung inside the realm (roll()'s
            // grade half is the rung decode), halves bank to the next.
            if (herb.accrue(0.0D) != 0 || herb.roll().grade() != 1) {
                throw new IllegalStateException("a dead ley read must bank nothing");
            }
            if (herb.accrue(1.0D) != 1 || herb.roll().grade() != 2
                    || herb.roll().realmStage() != 1) {
                throw new IllegalStateException("one whole step must climb one rung"
                        + " inside the realm, got " + herb.roll());
            }
            if (herb.accrue(0.5D) != 0
                    || Float.compare(herb.accrualProgress(), 0.5F) != 0) {
                throw new IllegalStateException("a fractional step must bank toward the"
                        + " next rung, got progress " + herb.accrualProgress());
            }
            if (herb.accrue(0.5D) != 1 || herb.roll().grade() != 3) {
                throw new IllegalStateException("the banked halves must land the next rung");
            }

            // The cadence: the ticker stops at its interval, so the first
            // call never reads the field and never banks.
            herb.serverTick(level, floor, level.getBlockState(floor));
            if (Float.compare(herb.accrualProgress(), 0.0F) != 0) {
                throw new IllegalStateException("the first ticker call must stop at the"
                        + " cadence");
            }

            // The cap: one absurd bank walks the whole ladder and stops
            // at the mortal top (A103.1: 81 rungs, realm 9).
            herb.accrue(100000.0D);
            if (herb.roll().realmStage() != SpiritRoll.MAX_REALM
                    || herb.roll().grade() != SpiritRoll.MAX_GRADE
                    || Float.compare(herb.accrualProgress(), 0.0F) != 0) {
                throw new IllegalStateException("the bank must stop at the ladder cap, got "
                        + herb.roll() + " progress " + herb.accrualProgress());
            }

            // A54.2's plant stamp: a player planting a spirit seed starts
            // at realm 1 / grade 1 (real item-use path). The plot is
            // carved from the terrain first or the seed refuses to place.

            // The +z row of this test's own footprint: two blocks clear
            // of every crop, so the plant update touches no sibling.
            BlockPos soilRel = new BlockPos(0, 0, 2);
            BlockPos plantedRel = new BlockPos(0, 1, 2);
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
            FakePlayer planter = GameTestUtil.spiritPlayer(helper, "herb-planter");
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
        FakePlayer player = GameTestUtil.spiritPlayer(helper, "path-setter");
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
        if (data.completedGrades(Track.ENERGY) != 3 || !data.isDirty()) {
            throw new IllegalStateException("set grade must write three completed"
                    + " grades' curve XP and owe a sync, got "
                    + data.completedGrades(Track.ENERGY));
        }
        data.clearDirty();

        runCommand(dispatcher, source, "cultivation set energy progress 4.5");
        if (Math.abs(data.layerProgress(Track.ENERGY) - 4.5D) > 1.0E-9D
                || !data.isDirty()) {
            throw new IllegalStateException("set progress must write the XP and owe"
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
        // Grade and progress above the current realm's ceiling: same rule.
        if (rejectingExecute(dispatcher, source,
                "cultivation set energy grade 999") != 0
                || rejectingExecute(dispatcher, source,
                        "cultivation set energy progress 999999.0") != 0
                || Math.abs(data.layerProgress(Track.ENERGY) - 4.5D) > 1.0E-9D) {
            throw new IllegalStateException("grade and progress must reject above the"
                    + " realm's bounds without writing");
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
     * Canon A29's autocomplete: the setter's path and value domains, the
     * grade and count bands on the spirit-variant commands, and the
     * vanilla entity selector all resolve through the live dispatcher.
     */
    @GameTest(template = "empty")
    public static void command_suggestions_resolve(GameTestHelper helper) {
        CommandDispatcher<CommandSourceStack> dispatcher =
                helper.getLevel().getServer().getCommands().getDispatcher();
        CommandSourceStack source = spiritSource(
                GameTestUtil.spiritPlayer(helper, "suggester"), helper);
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

        // The spirit-variant slice: the realm band after a parsed target...
        expectSuggestions(suggestions(dispatcher, source,
                        "cultivation beast convert @s "),
                "beast convert realm", "1",
                Integer.toString(SpiritRoll.MAX_REALM));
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
}
//?}
