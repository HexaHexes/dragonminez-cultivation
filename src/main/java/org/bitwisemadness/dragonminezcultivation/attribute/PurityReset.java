//? if forge {
package org.bitwisemadness.dragonminezcultivation.attribute;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.focus.AspectCatalog;
import org.bitwisemadness.dragonminezcultivation.growth.AttributeWrites;

/**
 * Canon A80 part 1: DMZ's stat-reset surfaces take the 7th/8th stat
 * with them. Every surface (the {@code /dmzstats reset} and {@code
 * /dmzstats relocate} commands, Dende's "Reset Stats" dialogue and
 * the {@code relocatestats} wish) funnels into exactly two {@link
 * StatsData} methods, so one hook each covers them all - this class
 * is what those hooks run.
 *
 * <p><b>Wipe ({@code resetPlayerProgress}).</b> Both purity
 * divisors return to the neutral 1.0 (the SOURCE modifier and the
 * {@code focusGains} entry that rebuilds it are cleared together, so
 * a death clone or a login reconcile can never resurrect them), and
 * the AP-spent record scales with DMZ's {@code keepPercentage}
 * exactly like DMZ scales its own stats. The paths never move: under
 * canon A88.2 an AP purchase trickles nothing, so there is no
 * meridian to debit back, and the trickle a focus payout did bank
 * belongs to the path and survives a stat reset by design. Unconditional:
 * the two attributes exist whenever the mod is loaded, so a config
 * toggle can never strand purchased points behind a live reset.</p>
 *
 * <p><b>Relocate ({@code relocateStats}).</b> The same wipe plus
 * the DMZ contract - AP equal to every stat point spent - paid for
 * the AP-funded share only. Cultivation-derived purity (focus
 * payouts, A69 breakthrough grants) converts to nothing, which is
 * what keeps the cycle "buy purity -&gt; relocate -&gt; rebuy" from
 * minting AP.</p>
 */
public final class PurityReset {

    /** The two purity aspects DMZ's resets must now cover. */
    private static final List<String> ASPECTS = List.of(
            AspectCatalog.KI_PURITY, AspectCatalog.BLOOD_PURITY);

    private PurityReset() {
    }

    /**
     * The wipe half: every purity stat scales to the kept fraction
     * (null {@code keepPercentage} = full wipe), its ledger entry
     * mirrors the modifier, and its AP record scales along.
     *
     * @param player the reset's holder (null = nothing to do)
     * @param keepPercentage DMZ's 0..100 keep slice, or null to wipe
     */
    public static void reset(ServerPlayer player, Integer keepPercentage) {
        if (player == null) {
            return;
        }
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
        if (data == null) {
            return;
        }
        double keep = keepPercentage == null ? 0.0D
                : Math.max(0, Math.min(100, keepPercentage)) / 100.0D;
        for (String aspect : ASPECTS) {
            scaleAspect(player, data, aspect, keep);
        }
        data.markDirty();
    }

    /**
     * The relocate half: the wipe, plus the AP refund for the points
     * this player actually bought the purities with (capped by what
     * the stats still hold).
     *
     * @param player the relocating holder (null = 0)
     * @return the AP added back to the pending pool
     */
    public static int relocate(ServerPlayer player) {
        if (player == null) {
            return 0;
        }
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
        if (data == null) {
            return 0;
        }
        int refund = 0;
        for (String aspect : ASPECTS) {
            int spent = data.purityApSpent(aspect);
            int points = CultivationAttributes.statValue(player, aspect);
            refund += Math.min(spent, Math.max(0, points));
        }
        reset(player, null);
        if (refund > 0) {
            StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                    .resolve().orElse(null);
            if (stats != null) {
                stats.getResources().addPendingAttributePoints(refund);
            }
        }
        return refund;
    }

    /**
     * Scales one purity aspect to the kept fraction: the modifier,
     * the ledger entry that rebuilds it and the AP record all move
     * together, so no channel can read a state the others disagree
     * about.
     *
     * @param player the aspect's holder
     * @param data their cultivation state (ledger and record)
     * @param aspect the purity aspect id
     * @param keep the kept fraction (0 = wipe, 1 = untouched)
     */
    private static void scaleAspect(ServerPlayer player, CultivationData data,
                                    String aspect, double keep) {
        AttributeInstance instance = instance(player, aspect);
        double gain = instance == null ? 0.0D
                : AttributeWrites.gainAmount(instance, AspectCatalog.SOURCE);
        double kept = gain * keep;
        AttributeWrites.setGain(instance, AspectCatalog.SOURCE, kept,
                AttributeModifier.Operation.ADDITION);
        data.setFocusGain(aspect, kept);

        int recordBefore = data.purityApSpent(aspect);
        int recordKept = (int) Math.floor(recordBefore * keep);
        data.setPurityApSpent(aspect, recordKept);
    }

    /**
     * One purity attribute's live instance on its holder.
     *
     * @param player the holder
     * @param aspect the aspect id under our namespace
     * @return the instance, or null when unregistered
     */
    private static AttributeInstance instance(ServerPlayer player, String aspect) {
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation(DragonMineZCultivation.MOD_ID, aspect));
        return attribute == null ? null : player.getAttribute(attribute);
    }
}
//?}
