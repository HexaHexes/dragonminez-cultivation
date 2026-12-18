//? if forge {
package org.bitwisemadness.dragonminezcultivation.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.coordinates.Coordinates;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.block.SpiritHerbBlockEntity;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.realm.CultivationXpCurve;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadder;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadderManager;
import org.bitwisemadness.dragonminezcultivation.realm.Tier;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.registry.Items;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritBeast;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritRoll;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritStamps;

/**
 * The {@code /cultivation} command tree: the spirit-variant slice of issue
 * #2 - beast promotion, spirit herb conversion and the stamped materials
 * every later consumer reads - plus the path state setters (canon A29) and
 * the path reset (canon A80) with a suggestion on every argument. Cheat
 * surface, so the root requires permission level 2.
 */
public final class CultivationCommands {

    /** Lang prefix for every success and error line this tree sends. */
    private static final String MESSAGE = "message.dragonminez_cultivation.command.";

    private static final SimpleCommandExceptionType NOT_PLAYER =
            new SimpleCommandExceptionType(Component.translatable(MESSAGE + "needs_player"));
    private static final SimpleCommandExceptionType NO_PLANT_IN_REACH =
            new SimpleCommandExceptionType(
                    Component.translatable(MESSAGE + "no_plant_in_reach"));
    private static final DynamicCommandExceptionType UNKNOWN_SPECIES =
            new DynamicCommandExceptionType(arg ->
                    Component.translatable(MESSAGE + "unknown_species", arg));
    private static final DynamicCommandExceptionType UNKNOWN_ENTITY =
            new DynamicCommandExceptionType(arg ->
                    Component.translatable(MESSAGE + "unknown_entity", arg));
    private static final DynamicCommandExceptionType UNKNOWN_CLASS =
            new DynamicCommandExceptionType(arg ->
                    Component.translatable(MESSAGE + "unknown_class", arg));
    private static final DynamicCommandExceptionType NOT_A_PLANT =
            new DynamicCommandExceptionType(arg ->
                    Component.translatable(MESSAGE + "not_a_plant", arg));
    private static final DynamicCommandExceptionType UNKNOWN_PATH =
            new DynamicCommandExceptionType(arg ->
                    Component.translatable(MESSAGE + "unknown_path", arg));
    private static final DynamicCommandExceptionType LADDER_MISSING =
            new DynamicCommandExceptionType(arg ->
                    Component.translatable(MESSAGE + "ladder_missing", arg));
    private static final SimpleCommandExceptionType NO_TARGET =
            new SimpleCommandExceptionType(
                    Component.translatable(MESSAGE + "no_target"));

    /** The give commands' count ceiling, suggested as a value band. */
    private static final int MAX_COUNT = 64;

    private static final List<String> PATH_IDS = Arrays.stream(Track.values())
            .map(Track::id)
            .toList();

    /** The reset branch's {@code all} keyword (canon A80 part 2). */
    private static final String RESET_ALL = "all";

    private static final List<String> RESET_PATH_IDS =
            Stream.concat(PATH_IDS.stream(), Stream.of(RESET_ALL))
                    .toList();

    private static final SuggestionProvider<CommandSourceStack> SPECIES =
            (ctx, builder) -> SharedSuggestionProvider.suggest(SpiritSpecies.IDS, builder);
    private static final SuggestionProvider<CommandSourceStack> BLOODLINES =
            (ctx, builder) -> SharedSuggestionProvider.suggest(
                    SpiritRoll.BLOODLINE_CLASSES, builder);
    private static final SuggestionProvider<CommandSourceStack> ENTITY_TYPES =
            (ctx, builder) -> SharedSuggestionProvider.suggestResource(
                    BuiltInRegistries.ENTITY_TYPE.keySet(), builder);
    private static final SuggestionProvider<CommandSourceStack> SPIRIT_REALM_VALUES =
            (ctx, builder) -> SharedSuggestionProvider.suggest(
                    numberRange(SpiritRoll.MIN_REALM, SpiritRoll.MAX_REALM), builder);
    private static final SuggestionProvider<CommandSourceStack> COUNT_VALUES =
            (ctx, builder) -> SharedSuggestionProvider.suggest(
                    numberRange(1, MAX_COUNT), builder);
    private static final SuggestionProvider<CommandSourceStack> PATHS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(PATH_IDS, builder);
    private static final SuggestionProvider<CommandSourceStack> RESET_PATHS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(
                    RESET_PATH_IDS, builder);
    private static final SuggestionProvider<CommandSourceStack> REALM_VALUES =
            (ctx, builder) -> {
                RealmLadder ladder = ladderFor(ctx);
                return ladder == null ? builder.buildFuture()
                        : SharedSuggestionProvider.suggest(
                                numberRange(1, ladder.tiers().size()), builder);
            };
    private static final SuggestionProvider<CommandSourceStack> LAYER_VALUES =
            (ctx, builder) -> {
                int ceiling = layerCeiling(ctx);
                return ceiling < 0 ? builder.buildFuture()
                        : SharedSuggestionProvider.suggest(
                                numberRange(0, ceiling), builder);
            };

    private CultivationCommands() {
    }

    /** Registers the tree on the forge command bus (issue #2's commands). */
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    /**
     * Builds the whole tree; public so a dispatcher can be seeded in tests.
     *
     * @param dispatcher the server's command dispatcher
     */
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("cultivation")
                .requires(source -> source.hasPermission(2))
                .then(beastNode())
                .then(herbNode())
                .then(coreNode())
                .then(setNode())
                .then(resetNode()));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> beastNode() {
        return Commands.literal("beast")
                .then(Commands.literal("convert")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .executes(ctx -> convertBeast(ctx))
                                .then(realmArgument()
                                        .executes(ctx -> convertBeast(ctx))
                                        .then(classArgument()
                                                .executes(ctx -> convertBeast(ctx))))))
                .then(Commands.literal("spawn")
                        .executes(ctx -> spawnBeast(ctx))
                        .then(Commands.argument("species", ResourceLocationArgument.id())
                                .suggests(ENTITY_TYPES)
                                .executes(ctx -> spawnBeast(ctx))
                                .then(realmArgument()
                                        .executes(ctx -> spawnBeast(ctx))
                                        .then(classArgument()
                                                .executes(ctx -> spawnBeast(ctx))
                                                .then(posArgument()
                                                        .executes(ctx -> spawnBeast(ctx))))))
                        .then(posArgument().executes(ctx -> spawnBeast(ctx))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> herbNode() {
        return Commands.literal("herb")
                .then(Commands.literal("convert")
                        .executes(ctx -> convertHerb(ctx))
                        // position leads, so a bare coordinate triple reads as
                        // the position and never as a realm with a class.
                        .then(posArgument().executes(ctx -> convertHerb(ctx)))
                        .then(realmArgument()
                                .executes(ctx -> convertHerb(ctx))
                                .then(classArgument()
                                        .executes(ctx -> convertHerb(ctx))
                                        .then(posArgument()
                                                .executes(ctx -> convertHerb(ctx))))))
                .then(Commands.literal("place")
                        .then(Commands.argument("species", StringArgumentType.word())
                                .suggests(SPECIES)
                                .executes(ctx -> placeHerb(ctx))
                                .then(realmArgument()
                                        .executes(ctx -> placeHerb(ctx))
                                        .then(classArgument()
                                                .executes(ctx -> placeHerb(ctx))
                                                .then(posArgument()
                                                        .executes(ctx -> placeHerb(ctx)))))
                                .then(posArgument().executes(ctx -> placeHerb(ctx)))))
                .then(Commands.literal("give")
                        .then(Commands.argument("targets", EntityArgument.players())
                                // count leads so a bare number reads as the count, not
                                // as a species id; both parses tie on full consumption.
                                .then(countArgument()
                                        .executes(ctx -> giveHerb(ctx))
                                        .then(realmArgument()
                                                .executes(ctx -> giveHerb(ctx))
                                                .then(classArgument()
                                                        .executes(ctx -> giveHerb(ctx)))))
                                .then(Commands.argument("species", StringArgumentType.word())
                                        .suggests(SPECIES)
                                        .executes(ctx -> giveHerb(ctx))
                                        .then(countArgument()
                                                .executes(ctx -> giveHerb(ctx))
                                                .then(realmArgument()
                                                        .executes(ctx -> giveHerb(ctx))
                                                        .then(classArgument()
                                                                .executes(ctx
                                                                        -> giveHerb(ctx))))))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> coreNode() {
        return Commands.literal("core")
                .then(Commands.literal("give")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> giveCore(ctx))
                                .then(countArgument()
                                        .executes(ctx -> giveCore(ctx))
                                        .then(realmArgument()
                                                .executes(ctx -> giveCore(ctx))
                                                .then(classArgument()
                                                        .executes(ctx -> giveCore(ctx)))))));
    }

    /**
     * The path state setters (canon A29): one branch per stat, each with
     * an optional trailing player selector that defaults to the source.
     *
     * @return the {@code set} subtree
     */
    private static LiteralArgumentBuilder<CommandSourceStack> setNode() {
        return Commands.literal("set")
                .then(Commands.argument("path", StringArgumentType.word())
                        .suggests(PATHS)
                        .then(Commands.literal("realm")
                                .then(Commands.argument("value",
                                        IntegerArgumentType.integer(1))
                                        .suggests(REALM_VALUES)
                                        .executes(ctx -> setRealm(ctx))
                                        .then(targetArgument()
                                                .executes(ctx -> setRealm(ctx)))))
                        .then(Commands.literal("grade")
                                .then(Commands.argument("value",
                                        IntegerArgumentType.integer(0))
                                        .suggests(LAYER_VALUES)
                                        .executes(ctx -> setGrade(ctx))
                                        .then(targetArgument()
                                                .executes(ctx -> setGrade(ctx)))))
                        .then(Commands.literal("progress")
                                .then(Commands.argument("value",
                                        DoubleArgumentType.doubleArg(0.0D))
                                        .suggests(LAYER_VALUES)
                                        .executes(ctx -> setProgress(ctx))
                                        .then(targetArgument()
                                                .executes(ctx -> setProgress(ctx))))));
    }

    /**
     * The cultivation reset (canon A80 part 2): one path, or {@code
     * all} three, with the same optional trailing player selector
     * the setters take - the flagged scope is paths only, so stats,
     * AP, purity and the focus ledger stay.
     *
     * @return the {@code reset} subtree
     */
    private static LiteralArgumentBuilder<CommandSourceStack> resetNode() {
        return Commands.literal("reset")
                .then(Commands.argument("path", StringArgumentType.word())
                        .suggests(RESET_PATHS)
                        .executes(ctx -> resetCultivation(ctx))
                        .then(targetArgument()
                                .executes(ctx -> resetCultivation(ctx))));
    }

    /**
     * The spirit carriers' realm argument (A97.3's grade -> realm
     * rename): the same 1-9 band the old grade argument offered,
     * numbers unchanged (FLAG: the material ladder ships 12 realms;
     * this band stays where the grade band was). The A29 player-path
     * {@code set <path> grade} branch is untouched - that grade is the
     * player's cultivation layer, not a material stamp.
     *
     * @return the {@code realm} argument
     */
    private static RequiredArgumentBuilder<CommandSourceStack, Integer> realmArgument() {
        return Commands.argument("realm",
                IntegerArgumentType.integer(SpiritRoll.MIN_REALM, SpiritRoll.MAX_REALM))
                .suggests(SPIRIT_REALM_VALUES);
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> classArgument() {
        return Commands.argument("class", StringArgumentType.word()).suggests(BLOODLINES);
    }

    private static RequiredArgumentBuilder<CommandSourceStack, Integer> countArgument() {
        return Commands.argument("count", IntegerArgumentType.integer(1, MAX_COUNT))
                .suggests(COUNT_VALUES);
    }

    private static RequiredArgumentBuilder<CommandSourceStack, Coordinates> posArgument() {
        return Commands.argument("pos", BlockPosArgument.blockPos());
    }

    private static RequiredArgumentBuilder<CommandSourceStack, EntitySelector> targetArgument() {
        return Commands.argument("targets", EntityArgument.players());
    }

    /**
     * Promotes every targeted mob in place: tag plus stamps, no conversion.
     *
     * @param ctx the parsed command
     * @return how many mobs were promoted
     * @throws CommandSyntaxException when the class argument is not one of five
     */
    private static int convertBeast(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        SpiritRoll.Roll roll = roll(ctx);
        Collection<? extends Entity> targets = EntityArgument.getEntities(ctx, "targets");
        int promoted = 0;
        for (Entity target : targets) {
            if (!(target instanceof Mob mob)) {
                source.sendFailure(Component.translatable(MESSAGE + "beast_convert_not_mob",
                        target.getDisplayName()));
                continue;
            }
            SpiritBeast.promote(mob, roll);
            source.sendSuccess(() -> Component.translatable(MESSAGE + "beast_convert_ok",
                    mob.getDisplayName(), roll.realmStage(), roll.bloodlineClass()), true);
            promoted++;
        }
        return promoted;
    }

    /**
     * Summons the species at the position (config default when omitted) and
     * promotes it the moment it exists.
     *
     * @param ctx the parsed command
     * @return 1 when a mob was summoned and promoted
     * @throws CommandSyntaxException on an unknown species or class
     */
    private static int spawnBeast(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        String species = hasArgument(ctx, "species")
                ? ResourceLocationArgument.getId(ctx, "species").toString()
                : CultivationConfig.spiritVariantsDefaultSpecies();
        EntityType<?> type = EntityType.byString(species)
                .orElseThrow(() -> UNKNOWN_ENTITY.create(species));
        Entity entity = type.create(level);
        if (entity == null) {
            throw UNKNOWN_ENTITY.create(species);
        }
        BlockPos pos = blockPos(ctx, "pos");
        entity.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        level.addFreshEntity(entity);
        if (!(entity instanceof Mob mob)) {
            source.sendFailure(Component.translatable(MESSAGE + "beast_spawn_not_mob",
                    entity.getDisplayName()));
            return 0;
        }
        SpiritRoll.Roll roll = roll(ctx);
        SpiritBeast.promote(mob, roll);
        source.sendSuccess(() -> Component.translatable(MESSAGE + "beast_spawn_ok",
                roll.realmStage(), roll.bloodlineClass()), true);
        return 1;
    }

    /**
     * Stamps the looked-at or addressed crop in place: the block stays the
     * crop it is and its block entity stores the roll (issue #2, Option 1 -
     * no spirit blocks exist to swap to).
     *
     * @param ctx the parsed command
     * @return 1 when the crop was stamped
     * @throws CommandSyntaxException on a miss, a foreign block or a bad class
     */
    private static int convertHerb(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        BlockPos pos = hasArgument(ctx, "pos")
                ? blockPos(ctx, "pos")
                : lookAtPlant(source);
        BlockState state = level.getBlockState(pos);
        ResourceLocation blockId = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        SpiritSpecies.bySourceBlock(blockId)
                .orElseThrow(() -> NOT_A_PLANT.create(blockId));
        if (!state.is(BlockTags.CROPS)) {
            throw NOT_A_PLANT.create(blockId);
        }
        SpiritRoll.Roll roll = roll(ctx);
        BlockEntity entity = level.getBlockEntity(pos);
        if (!(entity instanceof SpiritHerbBlockEntity herb)) {
            throw NOT_A_PLANT.create(blockId);
        }
        herb.stamp(roll);
        source.sendSuccess(() -> Component.translatable(MESSAGE + "herb_convert_ok",
                blockId, roll.realmStage(), roll.bloodlineClass()), true);
        return 1;
    }

    /**
     * Places the species' source crop at the position with a fresh roll and
     * stamps the crop's block entity.
     *
     * @param ctx the parsed command
     * @return 1 when the crop was placed and stamped
     * @throws CommandSyntaxException on an unknown species or class
     */
    private static int placeHerb(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        String species = StringArgumentType.getString(ctx, "species");
        SpiritSpecies.Entry entry = SpiritSpecies.byId(species)
                .orElseThrow(() -> UNKNOWN_SPECIES.create(species));
        SpiritRoll.Roll roll = roll(ctx);
        BlockPos pos = blockPos(ctx, "pos");
        Block block = ForgeRegistries.BLOCKS.getValue(entry.sourceBlock());
        if (block == null) {
            throw UNKNOWN_SPECIES.create(species);
        }
        ServerLevel level = source.getLevel();
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        BlockEntity entity = level.getBlockEntity(pos);
        if (!(entity instanceof SpiritHerbBlockEntity herb)) {
            throw NOT_A_PLANT.create(entry.sourceBlock());
        }
        herb.stamp(roll);
        source.sendSuccess(() -> Component.translatable(MESSAGE + "herb_place_ok",
                roll.realmStage(), roll.bloodlineClass(), species), true);
        return 1;
    }

    /**
     * Hands the spirit herb stacks out, split so no stack passes 16.
     *
     * @param ctx the parsed command
     * @return how many players were served
     * @throws CommandSyntaxException on an unknown species or class
     */
    private static int giveHerb(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        SpiritSpecies.Entry entry;
        if (hasArgument(ctx, "species")) {
            String species = StringArgumentType.getString(ctx, "species");
            entry = SpiritSpecies.byId(species)
                    .orElseThrow(() -> UNKNOWN_SPECIES.create(species));
        } else {
            entry = SpiritSpecies.random();
        }
        Item item = Items.spiritItem(entry.id())
                .orElseThrow(() -> UNKNOWN_SPECIES.create(entry.id()));
        int count = intArgument(ctx, "count", 1);
        SpiritRoll.Roll roll = roll(ctx);
        Collection<? extends ServerPlayer> targets = EntityArgument.getPlayers(ctx, "targets");
        for (ServerPlayer player : targets) {
            give(player, item, count, roll, entry.id());
            source.sendSuccess(() -> Component.translatable(MESSAGE + "herb_give_ok",
                    player.getDisplayName(), count, roll.realmStage(), roll.bloodlineClass(),
                    entry.id()), true);
        }
        return targets.size();
    }

    /**
     * Hands the beast cores out, split so no stack passes 16.
     *
     * @param ctx the parsed command
     * @return how many players were served
     * @throws CommandSyntaxException on a bad class argument
     */
    private static int giveCore(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        int count = intArgument(ctx, "count", 1);
        SpiritRoll.Roll roll = roll(ctx);
        Collection<? extends ServerPlayer> targets = EntityArgument.getPlayers(ctx, "targets");
        for (ServerPlayer player : targets) {
            give(player, Items.BEAST_CORE.get(), count, roll, null);
            source.sendSuccess(() -> Component.translatable(MESSAGE + "core_give_ok",
                    player.getDisplayName(), count, roll.realmStage(), roll.bloodlineClass()), true);
        }
        return targets.size();
    }

    /**
     * Sets one path's realm: the ladder's one-based index, validated
     * against the loaded ladder (canon A29). Writes through
     * {@link CultivationData#setTier}, which owes the client sync.
     *
     * @param ctx the parsed command
     * @return how many players were written, 0 when the realm is out of range
     * @throws CommandSyntaxException on an unknown path, a missing ladder,
     *     a non-player source without targets or a bad selector
     */
    private static int setRealm(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        Track track = track(ctx);
        RealmLadder ladder = ladder(track);
        int value = IntegerArgumentType.getInteger(ctx, "value");
        if (value > ladder.tiers().size()) {
            source.sendFailure(Component.translatable(MESSAGE + "realm_out_of_range",
                    value, Component.translatable(track.labelKey()),
                    ladder.tiers().size()));
            return 0;
        }
        Tier tier = ladder.tier(value - 1);
        int written = 0;
        for (ServerPlayer player : targets(ctx)) {
            cultivation(player).setTier(track, value - 1);
            source.sendSuccess(() -> Component.translatable(MESSAGE + "set_realm_ok",
                    player.getDisplayName(), value, tier.name(),
                    Component.translatable(track.labelKey())), true);
            written++;
        }
        return written;
    }

    /**
     * Sets one path's grade: completed grades inside the current realm
     * (canon A29), written as the raw XP those grades' curve costs
     * total (canon A77.4).
     *
     * @param ctx the parsed command
     * @return how many players were written, 0 when every target rejected
     * @throws CommandSyntaxException on an unknown path, a missing ladder,
     *     a non-player source without targets or a bad selector
     */
    private static int setGrade(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        Track track = track(ctx);
        RealmLadder ladder = ladder(track);
        int value = IntegerArgumentType.getInteger(ctx, "value");
        int written = 0;
        for (ServerPlayer player : targets(ctx)) {
            CultivationData data = cultivation(player);
            int tierIndex = tierIndex(data, track, ladder);
            Tier tier = ladder.tier(tierIndex);
            if (value > tier.layers()) {
                source.sendFailure(Component.translatable(MESSAGE + "grade_out_of_range",
                        value, tier.name(), tier.layers()));
                continue;
            }
            data.setLayerProgress(track, completedXp(tierIndex, value));
            source.sendSuccess(() -> Component.translatable(MESSAGE + "set_grade_ok",
                    player.getDisplayName(), value, tier.layers(), tier.name(),
                    Component.translatable(track.labelKey())), true);
            written++;
        }
        return written;
    }

    /**
     * Sets one path's progress: raw XP (meridians, canon A77.4)
     * inside the current realm - the unit the gain and spend mutators
     * use (canon A29).
     *
     * @param ctx the parsed command
     * @return how many players were written, 0 when every target rejected
     * @throws CommandSyntaxException on an unknown path, a missing ladder,
     *     a non-player source without targets or a bad selector
     */
    private static int setProgress(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        Track track = track(ctx);
        RealmLadder ladder = ladder(track);
        double value = DoubleArgumentType.getDouble(ctx, "value");
        int written = 0;
        for (ServerPlayer player : targets(ctx)) {
            CultivationData data = cultivation(player);
            int tierIndex = tierIndex(data, track, ladder);
            Tier tier = ladder.tier(tierIndex);
            double ceiling = data.realmXpTotal(track);
            if (value > ceiling) {
                source.sendFailure(Component.translatable(
                        MESSAGE + "progress_out_of_range",
                        value, tier.name(), ceiling));
                continue;
            }
            data.setLayerProgress(track, value);
            source.sendSuccess(() -> Component.translatable(MESSAGE + "set_progress_ok",
                    player.getDisplayName(), value, tier.name(),
                    Component.translatable(track.labelKey())), true);
            written++;
        }
        return written;
    }

    /**
     * Resets the chosen path (or all three) back to the first realm
     * with nothing banked - the A80 command half, written through
     * {@link CultivationData#resetTrack} /
     * {@link CultivationData#resetAllTracks}, which owe the client
     * sync.
     *
     * @param ctx the parsed command
     * @return how many players were reset
     * @throws CommandSyntaxException when the path is not a path or
     *     {@code all}, or a non-player source named no targets
     */
    private static int resetCultivation(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        String path = StringArgumentType.getString(ctx, "path");
        boolean all = RESET_ALL.equals(path);
        Track track = all ? null
                : Track.byId(path).orElseThrow(() -> UNKNOWN_PATH.create(path));
        int written = 0;
        for (ServerPlayer player : targets(ctx)) {
            CultivationData data = cultivation(player);
            if (all) {
                data.resetAllTracks();
                source.sendSuccess(() -> Component.translatable(
                        MESSAGE + "reset_all_ok", player.getDisplayName()), true);
            } else {
                data.resetTrack(track);
                source.sendSuccess(() -> Component.translatable(
                        MESSAGE + "reset_ok", player.getDisplayName(),
                        Component.translatable(track.labelKey())), true);
            }
            written++;
        }
        return written;
    }

    /**
     * The raw XP (meridians) that completes {@code grades} grades on
     * one realm - the curve's cumulative threshold (canon A77.4).
     *
     * @param tierIndex the zero-based realm index
     * @param grades the completed grade count to write
     * @return the XP below that grade
     */
    private static double completedXp(int tierIndex, int grades) {
        return CultivationXpCurve.cumulativeXp(tierIndex, grades,
                CultivationConfig.xpBaseXp(), CultivationConfig.xpRealmMultiplier(),
                CultivationConfig.xpGradeStep(), CultivationConfig.xpDivineJump());
    }

    /**
     * Fills one inventory with stamped stacks, each capped at the issue #2
     * stack size of 16.
     *
     * @param player the receiver
     * @param item the item to hand over
     * @param count how many items in total
     * @param roll the stamps every stack carries
     * @param species the source species, null for a carrier without one
     */
    private static void give(ServerPlayer player, Item item, int count,
                             SpiritRoll.Roll roll, String species) {
        int left = count;
        while (left > 0) {
            int size = Math.min(left, Items.STACK_SIZE);
            ItemStack stack = new ItemStack(item, size);
            stack.setTag(species == null ? SpiritStamps.stamps(roll)
                    : SpiritStamps.withSpecies(roll, species));
            player.getInventory().placeItemBackInInventory(stack);
            left -= size;
        }
    }

    /**
     * Resolves the optional realm and class arguments into one roll
     * (A97.3: the material {@code grade} argument is now {@code realm}).
     *
     * @param ctx the parsed command
     * @return the resolved roll
     * @throws CommandSyntaxException when the class is not one of the five
     */
    private static SpiritRoll.Roll roll(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        Integer realm = hasArgument(ctx, "realm")
                ? IntegerArgumentType.getInteger(ctx, "realm") : null;
        String bloodlineClass = hasArgument(ctx, "class") ? bloodlineClass(ctx) : null;
        return SpiritRoll.roll(realm, bloodlineClass);
    }

    private static String bloodlineClass(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        String value = StringArgumentType.getString(ctx, "class");
        if (!SpiritRoll.isBloodlineClass(value)) {
            throw UNKNOWN_CLASS.create(value);
        }
        return value;
    }

    /**
     * Resolves the setter's path argument into its track.
     *
     * @param ctx the parsed command
     * @return the track
     * @throws CommandSyntaxException when the path is not one of three
     */
    private static Track track(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        String path = StringArgumentType.getString(ctx, "path");
        return Track.byId(path).orElseThrow(() -> UNKNOWN_PATH.create(path));
    }

    /**
     * @param track the track
     * @return that track's loaded ladder
     * @throws CommandSyntaxException when no ladder has ever loaded
     */
    private static RealmLadder ladder(Track track) throws CommandSyntaxException {
        return RealmLadderManager.INSTANCE.ladder(track)
                .orElseThrow(() -> LADDER_MISSING.create(track.id()));
    }

    /**
     * The setter's targets: the named players when the trailing selector
     * was given, else the command source's own player.
     *
     * @param ctx the parsed command
     * @return the players to write
     * @throws CommandSyntaxException on a bad selector or a non-player
     *     source that named no targets
     */
    private static Collection<ServerPlayer> targets(
            CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        if (hasArgument(ctx, "targets")) {
            return EntityArgument.getPlayers(ctx, "targets");
        }
        if (ctx.getSource().getEntity() instanceof ServerPlayer player) {
            return List.of(player);
        }
        throw NO_TARGET.create();
    }

    private static CultivationData cultivation(ServerPlayer player) {
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElse(null);
        if (data == null) {
            throw new IllegalStateException("CultivationData missing on a player");
        }
        return data;
    }

    private static int tierIndex(CultivationData data, Track track,
                                 RealmLadder ladder) {
        return Math.min(Math.max(data.tier(track), 0), ladder.lastIndex());
    }

    /**
     * The ladder behind the parsed path, for the value suggestions.
     *
     * @param ctx the suggestion context
     * @return the ladder, or null when the path or ladder is absent
     */
    private static RealmLadder ladderFor(CommandContext<CommandSourceStack> ctx) {
        if (!hasArgument(ctx, "path")) {
            return null;
        }
        return Track.byId(StringArgumentType.getString(ctx, "path"))
                .flatMap(RealmLadderManager.INSTANCE::ladder)
                .orElse(null);
    }

    /**
     * The layer ceiling the grade and progress suggestions count up to:
     * the source's current realm on that path, {@code -1} without a
     * ladder to suggest against.
     *
     * @param ctx the suggestion context
     * @return the ceiling in layers
     */
    private static int layerCeiling(CommandContext<CommandSourceStack> ctx) {
        RealmLadder ladder = ladderFor(ctx);
        if (ladder == null) {
            return -1;
        }
        if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
            return ladder.tier(0).layers();
        }
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElse(null);
        if (data == null) {
            return ladder.tier(0).layers();
        }
        return ladder.tier(tierIndex(data, ladder.track(), ladder)).layers();
    }

    /**
     * Every whole number in the band, as vanilla-style suggestions.
     *
     * @param from the first value, inclusive
     * @param to the last value, inclusive
     * @return the values as text
     */
    private static List<String> numberRange(int from, int to) {
        List<String> values = new ArrayList<>(Math.max(0, to - from + 1));
        for (int value = from; value <= to; value++) {
            values.add(Integer.toString(value));
        }
        return values;
    }

    /**
     * Resolves an optional position argument, defaulting to the executor's
     * own spot - which is {@code ~ ~ ~} for a non-player source.
     *
     * @param ctx the parsed command
     * @param name the argument name
     * @return the resolved, loaded position
     * @throws CommandSyntaxException when the chunk is not loaded
     */
    private static BlockPos blockPos(CommandContext<CommandSourceStack> ctx, String name)
            throws CommandSyntaxException {
        if (hasArgument(ctx, name)) {
            return BlockPosArgument.getLoadedBlockPos(ctx, name);
        }
        Vec3 position = ctx.getSource().getPosition();
        return BlockPos.containing(position.x, position.y, position.z);
    }

    /**
     * The raycast fallback: the addressed plant within eight blocks of the
     * player's look, player sources only.
     *
     * @param source the command source
     * @return the looked-at block position
     * @throws CommandSyntaxException on a non-player source or a miss
     */
    private static BlockPos lookAtPlant(CommandSourceStack source)
            throws CommandSyntaxException {
        Entity entity = source.getEntity();
        if (!(entity instanceof Player)) {
            throw NOT_PLAYER.create();
        }
        HitResult hit = entity.pick(8.0D, 0.0F, false);
        if (hit.getType() != HitResult.Type.BLOCK) {
            throw NO_PLANT_IN_REACH.create();
        }
        return ((BlockHitResult) hit).getBlockPos();
    }

    private static int intArgument(CommandContext<CommandSourceStack> ctx,
                                   String name, int fallback) {
        return hasArgument(ctx, name) ? IntegerArgumentType.getInteger(ctx, name) : fallback;
    }

    private static boolean hasArgument(CommandContext<CommandSourceStack> ctx, String name) {
        for (ParsedCommandNode<CommandSourceStack> node : ctx.getNodes()) {
            if (name.equals(node.getNode().getName())) {
                return true;
            }
        }
        return false;
    }
}
//?}
