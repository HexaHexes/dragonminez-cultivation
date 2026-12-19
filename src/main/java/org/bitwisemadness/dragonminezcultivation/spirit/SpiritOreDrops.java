//? if forge {
package org.bitwisemadness.dragonminezcultivation.spirit;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.ley.LeyInterop;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadderManager;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.registry.Items;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSources;

/**
 * The A66 spirit-ore mining drop: breaking a SOURCE ore block as a
 * player may drop a spirit ore stamped with the realm the ley read at
 * the mining spot derives - the SAME rule spirit herbs start from
 * ({@link HerbAccrualMath#startLadder} over the same accrual curves),
 * so one shape serves both carriers. A97 retired the grade half of
 * the stamp: the drop is realm-only.
 *
 * <p><b>Seam (researched, cited):</b> Forge 1.20.1 has NO
 * harvest-drops event - javap shows {@code BlockEvent.BreakEvent}
 * carries only {@code getPlayer}/{@code getExpToDrop} and the event
 * class offers no drops list ({@code HarvestDropsEvent} does not exist
 * on this version; it predates it), so "mutate the drops list" is not
 * available here. {@code BreakEvent} is the seam instead: it fires on
 * the SERVER thread from {@code ServerPlayerGameMode.destroyBlock}
 * with the exact block, position and player the drop is about - the
 * position is what the ley read needs - and we SPAWN our own
 * {@link ItemEntity} instead of touching anyone else's loot, which
 * composes with every other mod's ore drops (we only ever add one
 * entity). The listener runs at {@link EventPriority#LOWEST} and
 * refuses a cancelled break, so a mod that vetoed the break never
 * yields a spirit ore. No mixin - the precedent mixin
 * ({@code SpiritHarvestDropsMixin}) injects into OUR stamped crop's
 * {@code getDrops} path, which foreign ore blocks never reach.</p>
 *
 * <p>Rules (canon A66 + A66.1 + A97): players only (creative breaks
 * never drop - the herb harvest's own creative parity), silk touch
 * keeps the block pickup and no spirit drop (the herb mixin's
 * carve-out), a wrong tool drops nothing (vanilla's own harvest gate),
 * ley ABSENT or DEAD (quantity 0) drops nothing - A51's zero
 * principle, FLAG: a random fallback was the alternative - and the
 * chance ships at 0.01 (A66.1) under {@code spiritOres.dropChance}.
 * The drop stamps REALM ONLY: A97 retired A66's grade stamp (absent,
 * never 0), and the energy amount reads 100 x realm clamped at the
 * ladder's top (A97.3). The ley-derived rung still decodes through
 * the full 107-rung ladder - the grade half of that decode is simply
 * not stamped anymore.</p>
 */
public final class SpiritOreDrops {

    private SpiritOreDrops() {
    }

    /**
     * The break seam: decided from the event, stamped from the ley
     * read at the break position, spawned as one item entity.
     *
     * @param event the block being broken
     */
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        // LOWEST priority: an earlier listener cancelling the break wins.
        if (event.isCanceled()) {
            return;
        }
        if (!(event.getPlayer() instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player = (ServerPlayer) event.getPlayer();
        if (player.getAbilities().instabuild) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockState state = event.getState();
        Optional<SpiritSources.Entry> source = SpiritSources.bySourceBlock(
                ForgeRegistries.BLOCKS.getKey(state.getBlock()));
        if (source.isEmpty()) {
            return;
        }
        // The herb harvest's silk-touch carve-out, and vanilla's own
        // "did this tool actually harvest the ore" gate.
        if (silkTouched(player)) {
            return;
        }
        if (!ForgeHooks.isCorrectToolForDrops(state, player)) {
            return;
        }
        ItemStack drop = rollDrop(CultivationConfig.spiritOreDropChance(),
                LeyInterop.siteAt(level, event.getPos()), source.get(),
                level.getRandom());
        if (drop.isEmpty()) {
            return;
        }
        BlockPos pos = event.getPos();
        ItemEntity entity = new ItemEntity(level,
                pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                drop);
        entity.setDefaultPickUpDelay();
        level.addFreshEntity(entity);
    }

    /**
     * The whole decision, exposed for the gametest to drive with mock
     * ley readings: chance gate, then the herb rule over the site's
     * quantity and purity, then the stamp. A dead (quantity 0) or
     * absent site answers EMPTY before any roll - the ley decides
     * whether there is a drop at all, the chance only how often.
     *
     * @param chance the configured drop chance (0..1)
     * @param site the ley read at the mining spot, empty when unreadable
     * @param source the source the broken ore maps to
     * @param random the level's random
     * @return the stamped spirit ore, empty when nothing drops
     */
    public static ItemStack rollDrop(double chance, Optional<LeyInterop.SiteSample> site,
                                     SpiritSources.Entry source, RandomSource random) {
        if (!(chance > 0.0D) || site.isEmpty()) {
            return ItemStack.EMPTY;
        }
        LeyInterop.SiteSample sample = site.get();
        if (!(sample.quantity() > 0.0D)) {
            return ItemStack.EMPTY;
        }
        if (random.nextFloat() >= chance) {
            return ItemStack.EMPTY;
        }
        HerbAccrualMath.Ladder rung =
                ladderFor(sample.quantity(), sample.purity());
        ItemStack stack = new ItemStack(Items.SPIRIT_ORE.get());
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt(SpiritStamps.REALM_STAGE, rung.realm());
        tag.putString(SpiritSources.STAMP, source.id());
        tag.putFloat(SpiritStamps.ENERGY_DENSITY, 1.0F);
        tag.putFloat(SpiritStamps.ENERGY_AMOUNT,
                Math.min(SpiritRoll.AMOUNT_PER_GRADE * rung.realm(),
                        SpiritRoll.MAX_ENERGY_AMOUNT));
        return stack;
    }

    /**
     * The ley-derived rung: EXACTLY the herb rule - the same
     * {@link HerbAccrualMath#startLadder} shape over the SAME
     * configured accrual curves (canon A66 "same rule as spirit
     * herbs": the herbs.accrual* knobs are reused, one shape one
     * reader - FLAGged choice), capped by the loaded energy ladder.
     *
     * @param quantity the site's energy quantity (0..1)
     * @param purity the site's energy purity (0..1)
     * @return the ladder position the drop's realm reads from (the
     *     grade half of the decode is dropped with the A97 stamp)
     */
    public static HerbAccrualMath.Ladder ladderFor(double quantity, double purity) {
        HerbAccrualMath.Curves curves = new HerbAccrualMath.Curves(
                CultivationConfig.herbAccrualBaseRate(),
                CultivationConfig.herbAccrualQuantityExponent(),
                CultivationConfig.herbAccrualPurityScale());
        return HerbAccrualMath.startLadder(quantity, purity, curves,
                realmCap(), SpiritRoll.MAX_GRADE);
    }

    /**
     * @return the energy ladder's tier count - the same cap the wild
     *     herb start reads ({@code SpiritHerbFeature.realmCap});
     *     A103.1: {@link HerbAccrualMath} clamps it into the mortal
     *     band, so the drop's realm tops out at 9 either way
     */
    private static int realmCap() {
        return RealmLadderManager.INSTANCE.ladder(Track.ENERGY)
                .map(ladder -> ladder.tiers().size())
                .orElse(HerbAccrualMath.FALLBACK_REALM_CAP);
    }

    /**
     * @param player the miner
     * @return whether the held tool carries silk touch (the herb
     *     harvest keeps the block pickup and no spirit produce)
     */
    private static boolean silkTouched(ServerPlayer player) {
        return EnchantmentHelper.getItemEnchantmentLevel(
                Enchantments.SILK_TOUCH, player.getMainHandItem()) > 0;
    }
}
//?}
