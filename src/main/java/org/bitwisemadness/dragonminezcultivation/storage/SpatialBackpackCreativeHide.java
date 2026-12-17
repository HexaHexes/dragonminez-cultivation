//? if forge {
package org.bitwisemadness.dragonminezcultivation.storage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.LoaderAccess;

/**
 * Canon A21's unobtainable half: Sophisticated Backpacks' own backpack
 * tiers stay registered (existing world items keep working, zero
 * registry churn) but leave the creative screen - the event below runs
 * after a tab's display generator filled it, so filtering by item id
 * hides every tier on every tab without touching their registration.
 *
 * <p>TODO (recipe branch): remove the craft recipes with the senzu
 * branch's recipe-removal mechanism once it lands on main. Target ids
 * under {@code sophisticatedbackpacks}: {@code backpack},
 * {@code copper_backpack}, {@code iron_backpack},
 * {@code iron_backpack_from_copper}, {@code gold_backpack},
 * {@code diamond_backpack}, {@code netherite_backpack} - plus
 * {@code backpack_dye} (optional: it only recolours tiers that are
 * already unobtainable). Until then the tiers stay craftable and this
 * class is the only unobtainable enforcement.</p>
 */
public final class SpatialBackpackCreativeHide {

    private static final String SBP_NAMESPACE = "sophisticatedbackpacks";

    /** Every backpack tier, basic included (canon A21). */
    private static final Set<String> UNOBTAINABLE_TIERS = Set.of(
            "backpack", "copper_backpack", "iron_backpack",
            "gold_backpack", "diamond_backpack", "netherite_backpack");

    private SpatialBackpackCreativeHide() {
    }

    /**
     * Drops the unobtainable tiers from the tab being built (no-op
     * without Sophisticated Backpacks; idempotent - the event can fire
     * again on operator/feature-flag changes).
     *
     * @param event the tab-contents build, after the generator ran
     */
    public static void onBuildTabContents(
            BuildCreativeModeTabContentsEvent event) {
        if (!LoaderAccess.isLoaded("sophisticatedbackpacks")) {
            return;
        }
        List<ItemStack> hidden = new ArrayList<>();
        for (Map.Entry<ItemStack, CreativeModeTab.TabVisibility> entry
                : event.getEntries()) {
            ResourceLocation id = ForgeRegistries.ITEMS
                    .getKey(entry.getKey().getItem());
            if (id != null && SBP_NAMESPACE.equals(id.getNamespace())
                    && UNOBTAINABLE_TIERS.contains(id.getPath())) {
                hidden.add(entry.getKey());
            }
        }
        hidden.forEach(event.getEntries()::remove);
    }
}
//?}
