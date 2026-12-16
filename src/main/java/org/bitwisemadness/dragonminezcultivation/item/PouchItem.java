//? if forge {
package org.bitwisemadness.dragonminezcultivation.item;

import net.minecraft.world.item.BundleItem;

/**
 * The storage pouches (canon A3.3): pouch items SUBCLASS vanilla's
 * {@link BundleItem}, so click-insert, right-click extract, scroll
 * selection and the bundle tooltip are vanilla behavior, not a
 * reimplementation.
 *
 * <p>This slice ships plain bundle behavior on purpose: category
 * filtering and the stamped {@code current_capacity} limits arrive with
 * the capacity milestone. One shared class backs the pouch trio
 * ({@code pouch_pill}, {@code pouch_materials}, {@code pouch_gem}) so
 * the per-category overrides land in one place later.</p>
 */
public class PouchItem extends BundleItem {

    /**
     * A pouch with vanilla bundle behavior.
     *
     * @param properties the item properties (pouches stack to 1)
     */
    public PouchItem(Properties properties) {
        super(properties);
    }
}
//?}
