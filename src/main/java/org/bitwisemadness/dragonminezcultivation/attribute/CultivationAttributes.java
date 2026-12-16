//? if forge {
package org.bitwisemadness.dragonminezcultivation.attribute;

import com.dragonminez.common.stats.StatsData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;

/**
 * Cultivation's own attribute: the unified <b>ki Purity</b> sub-stat
 * (the paused rename folded into the stat-feeding rework - the
 * xianxia name is Ki Purity, its job is discounting ki prices, which
 * no DMZ main stat does).
 *
 * <p>It is a divisor on every ki price: 1.0 is neutral, anything above
 * discounts. The base ships at 1.0 (can only ever discount) and focus
 * payouts compose as an additive modifier, so it is registered through
 * forge's attribute-modification event (mod bus) like DMZ's own main
 * stats - players carry it from day one, mock players included.</p>
 */
public final class CultivationAttributes {

    /** Deferred registration under our namespace. */
    public static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(ForgeRegistries.ATTRIBUTES,
                    DragonMineZCultivation.MOD_ID);

    /** Ki Purity - divisor on every ki price, 1.0 neutral. */
    public static final RegistryObject<Attribute> KI_PURITY =
            register("ki_purity", 1.0D, 1.0D, 10.0D);

    private CultivationAttributes() {
    }

    /**
     * Registers the deferred attributes and the player-modification
     * listener (mod bus).
     *
     * @param modBus the mod event bus
     */
    public static void register(IEventBus modBus) {
        ATTRIBUTES.register(modBus);
        modBus.addListener(
                CultivationAttributes::onEntityAttributeModification);
    }

    /**
     * The divisor both cost mixins divide by: the holder's live ki
     * Purity, or 1.0 when the holder has no usable one (no player, no
     * attribute, a non-finite or non-positive value) - the neutral
     * divisor, so stock costs stand.
     *
     * @param data the payer's stats (null reads as stock)
     * @return the divisor to discount the raw price by
     */
    public static double costDivisor(StatsData data) {
        Player player = data == null ? null : data.getPlayer();
        if (player == null) {
            return 1.0D;
        }
        // Registry read, never RegistryObject.get(): an unregistered
        // attribute must discount nothing instead of throwing.
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation(DragonMineZCultivation.MOD_ID,
                        "ki_purity"));
        AttributeInstance instance = attribute == null
                ? null : player.getAttribute(attribute);
        if (instance == null) {
            return 1.0D;
        }
        double value = instance.getValue();
        return Double.isFinite(value) && value > 0.0D ? value : 1.0D;
    }

    private static void onEntityAttributeModification(
            EntityAttributeModificationEvent event) {
        event.add(EntityType.PLAYER, KI_PURITY.get());
    }

    private static RegistryObject<Attribute> register(String name,
                                                      double default_,
                                                      double min, double max) {
        return ATTRIBUTES.register(name, () -> new RangedAttribute(
                "attribute.dragonminez_cultivation." + name,
                default_, min, max));
    }
}
//?}
