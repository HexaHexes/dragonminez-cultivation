//? if forge {
package org.bitwisemadness.dragonminezcultivation.item;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * A nourishing oil (canon A82.1): a stamped item whose infusion is
 * its ITEM identity - oil_ki registers the energy ladder, oil_demonic
 * the body one (A37/A37.1) - so unlike a pouch it reads no
 * {@code infusion_type} NBT. The tooltip's infusion line therefore
 * passes the registered track straight through, the same binding
 * {@code ClientColorEvents} gives {@code getOilTint}'s demonic flag;
 * pills and beast cores stay without the line (A82.1).
 */
public class OilItem extends StampedItem {

    /** The path this oil infuses - its registered ladder. */
    private final Track infusionPath;

    public OilItem(Properties properties, Track infusionPath) {
        super(properties, infusionPath);
        this.infusionPath = infusionPath;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        StampedItem.appendInfusionPath(infusionPath, tooltip);
    }
}
//?}
