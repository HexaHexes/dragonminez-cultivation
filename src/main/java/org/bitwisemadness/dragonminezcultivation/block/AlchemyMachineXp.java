//? if forge {
package org.bitwisemadness.dragonminezcultivation.block;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.mixin.block.AbstractFurnaceBlockEntityAccessor;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * Canon A99: our furnaces keep vanilla's accumulation model (the
 * javap-cited {@code recipesUsed} counts, one per completed smelt) but
 * the payout feeds SPIRITUAL-track cultivation instead of player XP.
 * The seam is vanilla's own public
 * {@code awardUsedRecipesAndPopExperience(ServerPlayer)}, invoked from
 * {@code FurnaceResultSlot} on result extraction - our block entities
 * override it to land here, so the trigger (player takes the result;
 * hoppers keep accumulating) stays byte-identical to vanilla while the
 * currency changes.
 *
 * <p>The payout is 1:1 with the recipe's vanilla {@code experience}
 * field; {@link CultivationData#addProgress} then applies the existing
 * {@code CultivationConfig.progressRateMultiplier} knob, so playtesting
 * has a global scale without a new config. No {@code ExperienceOrb} is
 * ever spawned on this path - our machines must never award player XP.
 * The recipe-book half of vanilla's method ({@code awardRecipes}) is
 * kept; the {@code triggerRecipeCrafted} stat hook is dropped with the
 * recipe book A90 removed from these GUIs (flagged in the report).</p>
 */
public final class AlchemyMachineXp {

    private AlchemyMachineXp() {
    }

    /**
     * Pays one extraction: sums {@code count x experience} over the
     * machine's recorded smelts, awards the recipes to the player's book
     * like vanilla, clears the counts (one award per accumulation), then
     * adds the sum as SPIRITUAL-track cultivation XP.
     *
     * @param machine our furnace-family block entity
     * @param player the player extracting the result
     */
    public static void awardSpiritual(AbstractFurnaceBlockEntity machine,
            ServerPlayer player) {
        if (!(machine instanceof AbstractFurnaceBlockEntityAccessor
                accessor)) {
            // The accessor mixin did not merge (dev error): there is no
            // safe way to read the counts, so pay nothing rather than
            // mis-pay - the game is already broken at that point.
            return;
        }
        Object2IntOpenHashMap<ResourceLocation> used =
                accessor.getRecipesUsed();
        if (used.isEmpty()) {
            return;
        }
        List<Recipe<?>> recipes = new ArrayList<>();
        double total = 0.0D;
        for (Object2IntMap.Entry<ResourceLocation> entry
                : used.object2IntEntrySet()) {
            if (machine.getLevel() == null) {
                continue;
            }
            Optional<?> found = machine.getLevel().getRecipeManager()
                    .byKey(entry.getKey());
            if (!(found.orElse(null) instanceof Recipe<?> recipe)) {
                continue;
            }
            recipes.add(recipe);
            if (recipe instanceof AbstractCookingRecipe cooking) {
                total += (double) entry.getIntValue()
                        * cooking.getExperience();
            }
        }
        used.clear();
        if (!recipes.isEmpty()) {
            player.awardRecipes(recipes);
        }
        if (total <= 0.0D) {
            return;
        }
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
        if (data != null) {
            data.addProgress(Track.SPIRITUAL, total);
        }
    }
}
//?}
