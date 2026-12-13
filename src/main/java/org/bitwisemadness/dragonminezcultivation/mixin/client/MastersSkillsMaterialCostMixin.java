//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.client.gui.MastersSkillsScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.client.PriceCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The master shop prices teaching in materials, not TP (decision 7,
 * WP4-D3a): the "%d TPS" cost lines become the synced material price
 * ("1x Nether Star"), and the TP-affordability read pretends the
 * player is rich - the purchase button then styles on the form-requisite
 * check alone, which is the only client-visible lock left (the server
 * charges the datapack row since WP4-C). {@code getUpgradeCost} stays
 * stock: its -1/MAX_INT values are the "no button at all" sentinels.
 * Pre-sync, the stock line passes through untouched.
 */
@Mixin(value = MastersSkillsScreen.class, remap = false)
public final class MastersSkillsMaterialCostMixin {

    @Shadow
    private String selectedSkill;

    private MastersSkillsMaterialCostMixin() {
    }

    // The button's affordability branch reads TP; TP no longer decides
    // purchasability, so the branch always sees "enough".
    @Redirect(method = "initPurchaseButton", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/character/Resources;getTrainingPointsExact()D"))
    private double cultivation$pretendTpAvailable(
            com.dragonminez.common.stats.character.Resources resources) {
        return Double.MAX_VALUE;
    }

    // Every "%d TPS" cost line in the screen becomes the material price
    // (format-string identified - no ordinals); anything else formats
    // as stock.
    @Redirect(method = {"renderSkillDetails", "renderLearnedFooter"},
            remap = false, at = @At(
            value = "INVOKE",
            target = "Ljava/lang/String;formatted([Ljava/lang/Object;)Ljava/lang/String;"))
    private String cultivation$materialCostLine(String format, Object[] args) {
        if (format != null && format.contains("TPS")) {
            String line = materialLine(selectedSkill);
            if (line != null) {
                return line;
            }
        }
        return format.formatted(args);
    }

    private static String materialLine(String skillId) {
        PriceCache.TeachingPrice price = PriceCache.teachingFor(skillId);
        if (price == null || price.count() <= 0) {
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(price.item());
        Item item = id == null ? null : ForgeRegistries.ITEMS.getValue(id);
        String name = item == null || item == Items.AIR
                ? price.item() : item.getDescription().getString();
        return price.count() + "x " + name;
    }
}
//?}
