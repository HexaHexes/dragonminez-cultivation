//? if forge {
package org.bitwisemadness.dragonminezcultivation.item;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.bitwisemadness.dragonminezcultivation.storage.PouchTags;

/**
 * The spatial backpack's item (canon A21; A82 tooltip): a plain
 * single-stack item whose storage lives on Sophisticated Backpacks'
 * wrapper capability - it exists only while SBP is loaded (the
 * registry seam gates it through {@code SbpGate}), so this class
 * never references a foreign type.
 *
 * <p>The tooltip carries the A82 infusion-path line through the same
 * stamped helper the pouches use; realm/grade lines are NOT added
 * here (A23.1's stamps ride the tab rows and M4b's craft - not part
 * of A82, flagged).</p>
 */
public class SpatialBackpackItem extends Item {

    public SpatialBackpackItem(Properties properties) {
        super(properties);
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
