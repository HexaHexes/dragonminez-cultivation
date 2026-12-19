//? if forge {
package org.bitwisemadness.dragonminezcultivation.item;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.bitwisemadness.dragonminezcultivation.storage.PouchTags;
import org.bitwisemadness.dragonminezcultivation.storage.SpatialBackpackMenu;

/**
 * The spatial backpack's item (canon A21; A82 tooltip; A101.6 use):
 * a plain single-stack item whose storage lives on Sophisticated
 * Backpacks' wrapper capability - it exists only while SBP is loaded
 * (the registry seam gates it through {@code SbpGate}), so this class
 * never references a foreign type: the screen open runs through the
 * {@link SpatialBackpackMenu} guard seam.
 *
 * <p>The tooltip carries the A82 infusion-path line through the same
 * stamped helper the pouches use (A101.4 added the realm/grade line);
 * the right-click opens SBP's inventory (A101.6 - the plain
 * {@code Item.use} answered PASS and nothing happened).</p>
 */
public class SpatialBackpackItem extends Item {

    public SpatialBackpackItem(Properties properties) {
        super(properties);
    }

    /**
     * A101.6: the right-click that must open the backpack inventory -
     * a plain {@code Item.use} answered PASS, which is the owner's
     * repro. Server side the guard seam runs SBP's open path (javap
     * mirror of {@code BackpackItem.use}); every other path answers
     * the SUCCESS shape SBP itself returns, with PASS only as the
     * defensive never-happens fallthrough (the item cannot exist
     * without SBP).
     *
     * @param level the level
     * @param player the clicking player
     * @param hand the holding hand
     * @return SUCCESS when the open path runs (or the client predicts
     *     it), PASS only when the server-side seam refuses
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player,
                                                  InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && !SpatialBackpackMenu.open(player, hand)) {
            return InteractionResultHolder.pass(stack);
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        // A101.4: the stamps ride a plain Item (A21), so the realm/
        // grade line is appended explicitly on the infusion ladder
        // (A89) - the helper pouches use; blanks skip it silently.
        StampedItem.appendRealmGrade(stack, PouchTags.infusionPath(stack),
                tooltip);
        StampedItem.appendInfusionPath(stack, tooltip);
    }
}
//?}
