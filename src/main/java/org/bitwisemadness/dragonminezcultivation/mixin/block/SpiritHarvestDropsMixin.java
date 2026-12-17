//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.block;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.bitwisemadness.dragonminezcultivation.block.SpiritHerbBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The harvest seam (issue #2): a stamped crop drops its spirit item with
 * the stored stamps instead of the crop's own loot - the loot table itself
 * cannot read block entities. Every drop path funnels through
 * {@code BlockBehaviour.getDrops} (mining, explosion, right-click harvest,
 * the loot command), so one injection covers them all. Canon A54.5 adds
 * the maturity gate: only the vanilla max age yields.
 *
 * <p>Unstamped crops, foreign block entities and silk-touch tools return
 * without touching the callback, so they drop exactly as they always did.
 * The silk-touch carve-out keeps the crop's own loot semantics: the stamps
 * ride the produce, never the block pickup.</p>
 */
@Mixin(BlockBehaviour.class)
public abstract class SpiritHarvestDropsMixin {

    private SpiritHarvestDropsMixin() {
    }

    /**
     * Replaces the drops only for a stamped crop of ours, and only once
     * that crop has matured (canon A54.5).
     *
     * @param state the state being dropped
     * @param params the loot context the vanilla drop path built
     * @param cir the drop list to short-circuit
     */
    @Inject(method = "getDrops(Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/world/level/storage/loot/LootParams$Builder;)Ljava/util/List;",
            at = @At("HEAD"), cancellable = true)
    private void cultivation$spiritDrops(BlockState state, LootParams.Builder params,
            CallbackInfoReturnable<List<ItemStack>> cir) {
        SpiritHerbBlockEntity herb = cultivation$storedHerb(params);
        if (herb == null || !herb.isStamped() || cultivation$silkTouched(params)) {
            return;
        }
        ItemStack drop = herb.toItemStack();
        if (drop.isEmpty()) {
            return;
        }
        if (!cultivation$isMature(state)) {
            cir.setReturnValue(List.of());
            return;
        }
        cir.setReturnValue(List.of(drop));
    }

    /**
     * Canon A54.5's harvest gate: a stamped crop yields only at the
     * vanilla max age - the same {@code CropBlock.isMaxAge} maturity the
     * growth throttle delays. An immature stamped crop answers an EMPTY
     * drop list, deliberately NOT a fall-through to the crop's own loot:
     * that loot is the plain DMZ plant item, which is wrong output for a
     * spirit herb (flagged choice, owner-preferred). A non-crop host -
     * impossible for our block entity today - reads as mature so any
     * foreign host keeps its stock rules.
     *
     * @param state the state being dropped
     * @return true when the stamped drop may leave the block
     */
    private static boolean cultivation$isMature(BlockState state) {
        return !(state.getBlock() instanceof CropBlock crop) || crop.isMaxAge(state);
    }

    /**
     * @param params the loot context the drop path built
     * @return the stamped plant the context names, else the one at the
     *         origin - some paths carry only the position
     */
    private static SpiritHerbBlockEntity cultivation$storedHerb(LootParams.Builder params) {
        BlockEntity entity = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (entity instanceof SpiritHerbBlockEntity found) {
            return found;
        }
        Vec3 origin = params.getOptionalParameter(LootContextParams.ORIGIN);
        if (origin == null) {
            return null;
        }
        BlockEntity atOrigin = params.getLevel().getBlockEntity(
                BlockPos.containing(origin.x, origin.y, origin.z));
        return atOrigin instanceof SpiritHerbBlockEntity found ? found : null;
    }

    /**
     * @param params the loot context the drop path built
     * @return true when the tool carries silk touch, which keeps the crop's
     *         own block pickup instead of the stamped produce
     */
    private static boolean cultivation$silkTouched(LootParams.Builder params) {
        ItemStack tool = params.getOptionalParameter(LootContextParams.TOOL);
        return tool != null
                && EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, tool) > 0;
    }
}
//?}
