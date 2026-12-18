//? if forge {
package org.bitwisemadness.dragonminezcultivation.spirit;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.focus.AspectCatalog;
import org.bitwisemadness.dragonminezcultivation.item.StampedItem;
import org.bitwisemadness.dragonminezcultivation.registry.Effects;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;

/**
 * Eating a spirit herb (issue #2's consumption half + A97.3's realm
 * retarget): below the realm threshold the eat applies the temporary
 * {@code herb_surge} buff (HUD icon + timer, amplifier and duration
 * from the herb's realm stamp); at or above it the eat pays a one-time
 * aspect gain on the species' facet - shrinking with every earlier
 * grant and clamped under the lifetime cap, so refining the same herb
 * into a pill always out-earns eating it. The grade dimension is gone
 * (A97): every knob this reads is in REALM units now, so the
 * threshold realm arrives about nine times later than the grade
 * threshold it replaced (owner-accepted, A97.3).
 */
public final class HerbEating {

    private HerbEating() {
    }

    /**
     * One finished eat, server side only. The stack may already be
     * eaten empty (count 0) - its stamps still read.
     *
     * @param player the taker
     * @param stack the herb stack
     */
    public static void consume(Player player, ItemStack stack) {
        if (player == null || stack == null) {
            return;
        }
        int realm = Math.max(SpiritRoll.MIN_GRADE, StampedItem.realmOf(stack));
        if (realm < CultivationConfig.herbHighRealmThreshold()) {
            surge(player, realm);
            return;
        }
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
        if (data != null) {
            grant(player, data, stack, realm);
        }
    }

    /**
     * The low-band buff: a short Herb Surge whose length and amplifier
     * grow with the herb's stamped realm stage (A97.3: the old
     * per-grade duration and amplifier terms moved to realm units - the
     * duration keeps its original shape with the grade term reading
     * realm, and both amplifier keys now scale realm steps).
     *
     * @param player the taker
     * @param realm the herb's stamped realm stage (1-based)
     */
    static void surge(Player player, int realm) {
        double seconds = (CultivationConfig.herbTempBaseSeconds()
                + CultivationConfig.herbTempSecondsPerRealm() * (realm - 1))
                * (1.0D + CultivationConfig.herbTempRealmStep() * (realm - 1));
        int ticks = Mth.clamp((int) Math.round(seconds * 20.0D), 1,
                Integer.MAX_VALUE);
        int amplifier = Mth.clamp((int) Math.floor(
                (realm - 1) * (CultivationConfig.herbTempAmplifierPerGrade()
                        + CultivationConfig.herbTempAmplifierPerRealm())),
                0, CultivationConfig.herbTempAmplifierCap());
        player.addEffect(new MobEffectInstance(Effects.HERB_SURGE.get(),
                ticks, amplifier));
    }

    /**
     * The high-band payoff: the species' aspect grows through the same
     * no-cap curve and ledger the focus writers use, at a granted
     * amount shrunk by the diminishing step and clamped to the
     * lifetime cap (both read before this grant, both recorded after).
     *
     * @param player the taker
     * @param data the taker's cultivation state
     * @param stack the herb stack
     * @param realm the herb's stamped realm (at or above the threshold)
     */
    static void grant(Player player, CultivationData data, ItemStack stack,
                      int realm) {
        String aspect = HerbFacets.aspect(speciesOf(stack));
        if (aspect == null) {
            DragonMineZCultivation.LOGGER.warn(
                    "Skipping herb grant: no aspect facet for stack {}", stack);
            return;
        }
        double raw = CultivationConfig.herbPermanentBaseGain()
                * (1.0D + CultivationConfig.herbPermanentRealmStep()
                        * (realm - CultivationConfig.herbHighRealmThreshold()))
                / (1.0D + CultivationConfig.herbPermanentDiminishStep()
                        * data.herbGrants());
        double remaining = CultivationConfig.herbPermanentTotalCap()
                - data.herbGrantTotal();
        double granted = Math.min(raw, Math.max(0.0D, remaining));
        if (granted <= 0.0D) {
            return;
        }
        double before = data.focusGain(aspect);
        if (!AspectCatalog.pay(player, aspect, granted)) {
            return;
        }
        data.addHerbGrant(granted);
        if (data.focusGain(aspect) <= before) {
            DragonMineZCultivation.LOGGER.warn(
                    "Herb grant of {} aspect points on {} landed nothing",
                    granted, aspect);
        }
    }

    /**
     * The stamped source species, falling back to the item id (a
     * creative-given stack carries no species stamp).
     *
     * @param stack the herb stack
     * @return the species id, null when neither source has one
     */
    static String speciesOf(ItemStack stack) {
        if (stack.getTag() != null
                && stack.getTag().contains(SpiritStamps.SOURCE_SPECIES)) {
            return stack.getTag().getString(SpiritStamps.SOURCE_SPECIES);
        }
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null || !id.getPath().startsWith(SpiritSpecies.SPIRIT_PREFIX)) {
            return null;
        }
        return id.getPath().substring(SpiritSpecies.SPIRIT_PREFIX.length());
    }
}
//?}
