//? if forge {
package org.bitwisemadness.dragonminezcultivation.spirit;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.block.SpiritHerbBlockEntity;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;

/**
 * The spirit-herb lifecycle hooks (canon A54): the growth throttle that
 * makes a stamped herb's age advance wait for its realm-and-grade
 * interval, and the plant stamp that starts a player-planted spirit crop
 * at realm 1 / grade 1. The random-tick path rides Forge's own crop
 * grow-Pre event - vanilla {@code CropBlock} and DMZ's
 * {@code StatCropBlock} both funnel their growth attempts through
 * {@code ForgeHooks.onCropsGrowPre}, which honours the Pre event's
 * {@code DENY} (javap-verified on both sides of the seam) - while the
 * bonemeal path rides the {@code growCrops} injection in the crop mixin
 * (canon A54.5). Both land on the one shared gate in
 * {@link SpiritHerbBlockEntity#growthGate()}.
 */
public final class SpiritHerbEvents {

    private SpiritHerbEvents() {
    }

    /**
     * The growth throttle (canon A54.1): a stamped herb swallows growth
     * attempts until its interval has passed, while unstamped crops and
     * every other block fall straight through to stock growth. The gate
     * owns the policy (stamped check, config switch, counting); this
     * listener only resolves it into the event's result. The event still
     * posts on a denied attempt (the Pre event is the seam, not a
     * mixin), so other listeners keep seeing the try.
     *
     * @param event the crop's grow-pre event
     */
    public static void onCropGrowPre(BlockEvent.CropGrowEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockEntity entity = level.getBlockEntity(event.getPos());
        if (entity instanceof SpiritHerbBlockEntity herb && !herb.growthGate()) {
            event.setResult(Event.Result.DENY);
        }
    }

    /**
     * The plant stamp (canon A54.2): a player placing a spirit species'
     * crop at age 0 - a seed planting, while bonemeal always lands the
     * crop above age 0 - starts it at realm 1 / grade 1 unless something
     * already stamped it. Commands, worldgen and the convert path never
     * fire this event, so their explicit stamps stand.
     *
     * @param event the block an entity just placed
     */
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof Player) {
            stampPlaced(event.getLevel(), event.getPos(),
                    event.getPlacedBlock());
        }
    }

    /**
     * The stamp rule itself: a species crop at age 0 with an unstamped
     * block entity gains the floor roll - realm 1, grade 1, class rolled
     * as every other fresh roll rolls it.
     *
     * @param level the level holding the crop
     * @param pos the placed crop's position
     * @param state the placed block state
     */
    public static void stampPlaced(LevelAccessor level, BlockPos pos,
                                   BlockState state) {
        if (!(state.getBlock() instanceof CropBlock crop)
                || crop.getAge(state) != 0) {
            return;
        }
        ResourceLocation blockId = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (blockId == null || SpiritSpecies.bySourceBlock(blockId).isEmpty()) {
            return;
        }
        BlockEntity entity = level.getBlockEntity(pos);
        if (!(entity instanceof SpiritHerbBlockEntity herb)
                || herb.isStamped()) {
            return;
        }
        herb.stamp(SpiritRoll.roll(SpiritRoll.MIN_GRADE, null));
    }
}
//?}
