//? if forge {
package org.bitwisemadness.dragonminezcultivation.item;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSources;

/**
 * Spirit ore and spirit ingot (canon A76): the stamped pair whose
 * display name is the COUNTERPART'S exact string - "Raw Iron", "Iron
 * Ingot", "Raw Bauxite", "Aluminium Ingot" - carried verbatim in our
 * own lang keys ({@code item.dragonminez_cultivation.spirit_ore.<source>}
 * / {@code ...spirit_ingot.<source>}), never a "Spirit" prefix and
 * never composed. The NBT stamps (realm/grade/source) are the only
 * distinction between two stacks of the family, exactly as ruled.
 *
 * <p>An unstamped stack (never obtainable - A24 keeps it out of the
 * tabs) falls back to the item's plain lang key. Realm/grade tooltip
 * lines and realm rarity still come from {@link StampedItem}; A76's
 * no-tint ruling lives in the client color registration (these two
 * families simply never register one, so they render with their
 * counterpart's native colors).</p>
 */
public class SpiritMaterialItem extends StampedItem {

    /**
     * @param properties the item properties
     */
    public SpiritMaterialItem(Properties properties) {
        super(properties, Track.ENERGY);
    }

    /**
     * The counterpart's verbatim name off the {@code source} stamp
     * (canon A76).
     *
     * @param stack the stack being named
     * @return the counterpart's exact string, or the plain item name
     *     when the stack carries no known source
     */
    @Override
    public Component getName(ItemStack stack) {
        String source = stack.hasTag()
                ? stack.getTag().getString(SpiritSources.STAMP) : "";
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(this);
        if (!source.isEmpty() && id != null
                && SpiritSources.byId(source).isPresent()) {
            return Component.translatable("item." + id.getNamespace()
                    + "." + id.getPath() + "." + source);
        }
        return super.getName(stack);
    }
}
//?}
