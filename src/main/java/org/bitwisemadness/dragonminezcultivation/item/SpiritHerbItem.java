//? if forge {
package org.bitwisemadness.dragonminezcultivation.item;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.spirit.HerbEating;

/**
 * A spirit herb crop item (issue #2): food, so the vanilla eat chain
 * runs, and the finish hook is where the grade-banded payout lands -
 * temporary buff below the threshold, permanent capped gain at or above
 * it. Seeds stay plain {@link StampedItem}s.
 */
public final class SpiritHerbItem extends StampedItem {

    public SpiritHerbItem(Properties properties) {
        super(properties, Track.ENERGY);
    }

    /**
     * Applies the stock food outcome first (hunger, saturation, the
     * stack shrink), then this herb's grade-banded payout - server side
     * only, players only.
     *
     * @param stack the eaten stack
     * @param level the level it was eaten in
     * @param entity the eater
     * @return the stack the stock food chain returns
     */
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level,
                                     LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide && entity instanceof Player player) {
            HerbEating.consume(player, stack);
        }
        return result;
    }
}
//?}
