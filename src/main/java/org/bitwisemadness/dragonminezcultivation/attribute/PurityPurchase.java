//? if forge {
package org.bitwisemadness.dragonminezcultivation.attribute;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.focus.AspectCatalog;
import org.bitwisemadness.dragonminezcultivation.growth.AttributeWrites;

/**
 * <p>The AP purchase half of the 7th/8th stat (owner ruling: KPR and
 * BPR are raisable with pending attribute points like the six stock
 * stats; the minigame and DMZ capsule channels stay excluded). One
 * click spends up to {@code multiplier} pending points - capped by
 * what is left to the anchor - and writes exactly that many points
 * onto the stat's ONE composition point, the attribute: the gain is
 * the points' span in divisor units, so {@code purity.statAnchor}
 * points is the full 10.0 benefit and 0 stays the neutral 1.0
 * (ruling 4). Nothing here scales a cost: the divisors read the
 * attribute once per cost, the configurable cost multipliers live at
 * their resource's funnels, and this only moves the attribute.</p>
 *
 * <p>The write goes through {@link AttributeWrites} with the focus
 * source AND lands in the cultivation ledger, so the death-clone
 * rebuild ({@code restorePurity}) reproduces purchased points exactly
 * the way focus payouts are reproduced.</p>
 */
public final class PurityPurchase {

    private PurityPurchase() {
    }

    /**
     * Spends pending AP on one purity stat. The aspects are
     * whitelisted (ruling 3: only our two stats - never a DMZ main
     * stat or an unknown key), the spend is capped by the anchor
     * (stat value = anchor is the full divisor benefit, so there is
     * nothing left to buy), and the divisor gain is guarded by the
     * attribute's own ceiling.
     *
     * @param player the buyer
     * @param aspect the purity aspect id ({@code ki_purity} /
     *     {@code blood_purity})
     * @param multiplier the click's amount (the page's x1..x1000)
     * @return the whole AP actually spent (0 when nothing could be
     *     bought - rejected aspect, no AP, or stat at its cap)
     */
    public static int buy(Player player, String aspect, int multiplier) {
        if (player == null || multiplier <= 0 || aspect == null) {
            return 0;
        }
        if (!AspectCatalog.KI_PURITY.equals(aspect)
                && !AspectCatalog.BLOOD_PURITY.equals(aspect)) {
            DragonMineZCultivation.LOGGER.info(
                    "[purity-buy] rejected: aspect '{}'", aspect);
            return 0;
        }
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve().orElse(null);
        if (stats == null) {
            DragonMineZCultivation.LOGGER.info(
                    "[purity-buy] rejected: no StatsData");
            return 0;
        }
        int pending = stats.getPendingAttributePoints();
        if (pending <= 0) {
            DragonMineZCultivation.LOGGER.info(
                    "[purity-buy] rejected: pending AP = {}", pending);
            return 0;
        }
        int anchor = CultivationConfig.purityStatAnchor();
        int room = anchor
                - CultivationAttributes.statValue(player, aspect);
        int amount = Math.min(Math.min(pending, multiplier), room);
        if (amount <= 0) {
            DragonMineZCultivation.LOGGER.info(
                    "[purity-buy] rejected: room = {} (pending {}, mult {})",
                    room, pending, multiplier);
            return 0;
        }
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation(DragonMineZCultivation.MOD_ID,
                        aspect));
        AttributeInstance instance = attribute == null
                ? null : player.getAttribute(attribute);
        if (instance == null) {
            DragonMineZCultivation.LOGGER.info(
                    "[purity-buy] rejected: attribute/instance missing ({})",
                    attribute);
            return 0;
        }
        double gain = amount * CultivationAttributes.DIVISOR_SPAN
                / anchor;
        // The attribute ceiling is the hard stop: the rounded
        // points cap above keeps display and purchase agreeing,
        // this keeps the raw divisor inside the registered range.
        gain = Math.min(gain,
                CultivationAttributes.DIVISOR_MAX
                        - CultivationAttributes.purityValue(player,
                                aspect));
        if (!(gain > 0.0D)) {
            DragonMineZCultivation.LOGGER.info(
                    "[purity-buy] rejected: gain {} at divisor {}", gain,
                    CultivationAttributes.purityValue(player, aspect));
            return 0;
        }
        AttributeWrites.addGain(instance, AspectCatalog.SOURCE, gain);
        CultivationData data = player.getCapability(
                CultivationData.INSTANCE).resolve().orElse(null);
        if (data != null) {
            data.addFocusGain(aspect, gain);
            // A88.2: purchases never trickle; A80: the AP-funded
            // share is what a relocate refunds, so cultivation
            // payouts can never convert to AP through a reset.
            data.setPurityApSpent(aspect,
                    data.purityApSpent(aspect) + amount);
            data.markDirty();
        }
        stats.getResources().removePendingAttributePoints(amount);
        return amount;
    }
}
//?}
