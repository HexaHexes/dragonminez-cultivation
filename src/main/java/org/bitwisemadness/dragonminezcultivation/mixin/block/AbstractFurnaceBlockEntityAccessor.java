//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.block;

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * A99's accounting seam. Javap-cited, vanilla 1.20.1's furnace XP model
 * is NOT a float accumulator: {@code recipesUsed} is a
 * {@code Object2IntOpenHashMap<ResourceLocation>} of per-recipe counts,
 * incremented through the public {@code setRecipeUsed} on every completed
 * smelt and read+cleared by {@code awardUsedRecipesAndPopExperience}
 * (called from {@code FurnaceResultSlot} when a player extracts the
 * result - hoppers never call it, so counts keep building exactly as
 * vanilla does). That award method is public and virtual, so our block
 * entities override it directly; this read-only accessor only exposes
 * the private map the override sums from.
 */
@Mixin(AbstractFurnaceBlockEntity.class)
public interface AbstractFurnaceBlockEntityAccessor {

    /**
     * @return the live per-recipe smelt counts (mutable - the award
     *         path clears it after paying out, mirroring vanilla's pop)
     */
    @Accessor("recipesUsed")
    Object2IntOpenHashMap<ResourceLocation> getRecipesUsed();
}
//?}
