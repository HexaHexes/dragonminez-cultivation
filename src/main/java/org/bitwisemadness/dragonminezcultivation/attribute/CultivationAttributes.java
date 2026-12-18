//? if forge {
package org.bitwisemadness.dragonminezcultivation.attribute;

import com.dragonminez.common.stats.StatsData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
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
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.realm.RealmGradeMultiplier;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * Cultivation's own attributes: the <b>ki Purity</b> sub-stat (the
 * paused rename folded into the stat-feeding rework - the xianxia name
 * is Ki Purity, its job is discounting ki prices, which no DMZ main
 * stat does) and, from the 7th/8th-stat ruling, <b>blood Purity</b> -
 * the same shape applied to stamina and health costs.
 *
 * <p>Each is a divisor on its cost family: 1.0 is neutral, anything
 * above discounts. The attribute still stores ruling 4's span (1.0
 * -&gt; 10.0), but since canon A79.4.6 every funnel divides by the
 * ONE shared formula {@code 1 + statPoints x purity.discountScale}
 * - the same shape and value the A79 curve's accrual uses - so the
 * anchor's points ({@code purity.statAnchor}, 10000 by default) are
 * the full-value stat at a 30% discount (0.6998). Focus payouts
 * compose as an additive modifier, so both attributes are
 * registered through forge's attribute-modification event (mod bus)
 * like DMZ's own main stats - players carry them from day one, mock
 * players included.</p>
 *
 * <p><b>Composition point (ruling 4 + A79.4.6).</b> The attribute
 * is the ONE place a purity stat composes: the stat's
 * displayed/purchasable value is this attribute's span read in the
 * configured anchor's units, both channels that grow the stat -
 * focus payouts and AP purchases - write this one attribute, and
 * {@link #effectiveDivisor} turns its points into the divisor every
 * cost seam ({@code KiCostPurityMixin}, {@code FormDrainPurityMixin},
 * the stamina/health funnels) divides by exactly once per cost,
 * with the spiritual realm factor multiplying that divisor once
 * (A72). The configurable cost multipliers live at their resource's
 * funnel, a separate factor on a separate path. Nothing scales a
 * cost twice.</p>
 */
public final class CultivationAttributes {

    /** Deferred registration under our namespace. */
    public static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(ForgeRegistries.ATTRIBUTES,
                    DragonMineZCultivation.MOD_ID);

    /**
     * The divisor's ceiling - the attributes' registered max (and
     * what the anchor's points must reach: 10.0, ruling 4). The
     * purchases guard against it directly, so the stat's raw
     * divisor can never leave the registered range.
     */
    public static final double DIVISOR_MAX = 10.0D;

    /** Ki Purity - divisor on every ki price, 1.0 neutral. */
    public static final RegistryObject<Attribute> KI_PURITY =
            register("ki_purity", 1.0D, 1.0D, DIVISOR_MAX);

    /** Blood Purity - divisor on stamina and health costs, 1.0 neutral. */
    public static final RegistryObject<Attribute> BLOOD_PURITY =
            register("blood_purity", 1.0D, 1.0D, DIVISOR_MAX);

    /**
     * Spirit-beast cultivation realm (canon A52): 0 = not a promoted
     * beast, 1-12 = the energy-ladder stage. Syncable, so the value a
     * promotion writes server-side reaches the tracking client - the
     * only channel the inner aura can read (vanilla tags and
     * persistent NBT never travel).
     */
    public static final RegistryObject<Attribute> SPIRIT_REALM =
            register("spirit_realm", 0.0D, 0.0D, 12.0D);

    /**
     * Spirit-beast cultivation grade (canon A52.1): 0 = not a promoted
     * beast, 1-9 = the grade the aura's brightness ramp reads. The
     * twin of {@link #SPIRIT_REALM} on the same sync channel - A52's
     * ring was realm-hued and BP-scaled only, and the ruling wants the
     * literal "aura brightens with grade" ramp, which needs the grade
     * to reach the tracking client.
     */
    public static final RegistryObject<Attribute> SPIRIT_GRADE =
            register("spirit_grade", 0.0D, 0.0D, 9.0D);

    /**
     * The divisor's span: 1.0 is neutral, 10.0 is the ceiling, so the
     * stat scale walks this many units from 0 points to the anchor.
     */
    public static final double DIVISOR_SPAN = 9.0D;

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
     * The ki divisor the cost mixins divide by - the shared A79.4.6
     * formula ({@code 1 + statPoints x purity.discountScale} x the
     * spiritual factor) read through
     * {@link #effectiveCostDivisor(StatsData)}, or 1.0 when the
     * holder has no usable one, so stock costs stand.
     *
     * @param data the payer's stats (null reads as stock)
     * @return the divisor to discount the raw price by
     */
    public static double costDivisor(StatsData data) {
        return effectiveCostDivisor(data);
    }

    /**
     * Canon A79.4.6: the divisor every resource-cost funnel divides
     * by - ONE formula and value across the whole board: the ki,
     * stamina and health funnels (and the A79 curve's accrual, which
     * uses the same {@code purity.discountScale}) all read
     * {@code 1 + statPoints x purity.discountScale} - the stat's full
     * value at the anchor's points - multiplied once by the holder's
     * spiritual realm factor (canon A72's composition, unchanged).
     * This is the purity half's composition point: AP purchase and
     * the breakthrough/focus gains all land additively in the
     * attribute, the spirit path multiplies the result once here, so
     * the three channels can never count the same growth twice. The
     * raw {@link #purityValue} stays the storage/display/purchase
     * reading (row values, the AP cap, the tooltip) - only the
     * funnels see this number.
     *
     * @param player the cost payer (null reads stock)
     * @param name the attribute name ({@code ki_purity} /
     *     {@code blood_purity})
     * @return the effective divisor (never below the neutral 1.0)
     */
    public static double effectiveDivisor(Player player, String name) {
        double points = Math.max(0.0D, statPoints(player, name));
        double discount = 1.0D
                + points * CultivationConfig.purityDiscountScale();
        return discount * RealmGradeMultiplier.spiritualFactor(player);
    }

    /**
     * The ki half of {@link #effectiveDivisor(Player, String)} for the
     * funnels that hold a {@link StatsData} instead of a player.
     *
     * @param data the payer's stats (null reads stock)
     * @return the effective ki divisor
     */
    public static double effectiveCostDivisor(StatsData data) {
        return effectiveDivisor(data == null ? null : data.getPlayer(),
                "ki_purity");
    }

    /**
     * One purity attribute's live value on its holder: the divisor it
     * states (Ki Purity divides ki prices, Blood Purity divides
     * stamina and health costs), or 1.0 when the holder has no usable
     * one - the neutral divisor, so stock costs stand.
     *
     * @param player the holder (null reads as stock)
     * @param name the attribute name under our namespace
     *     ({@code ki_purity} / {@code blood_purity})
     * @return the value, never below the neutral 1.0 fallback
     */
    public static double purityValue(Player player, String name) {
        if (player == null) {
            return 1.0D;
        }
        // Registry read, never RegistryObject.get(): an unregistered
        // attribute must discount nothing instead of throwing.
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation(DragonMineZCultivation.MOD_ID, name));
        AttributeInstance instance = attribute == null
                ? null : player.getAttribute(attribute);
        if (instance == null) {
            return 1.0D;
        }
        double value = instance.getValue();
        return Double.isFinite(value) && value > 0.0D ? value : 1.0D;
    }

    /**
     * The holder's purity stat in points: the divisor's span (1.0 -
     *&gt; 10.0) read in the configured anchor's units, so 0 points is
     * the neutral 1.0 and {@code purity.statAnchor} points is the
     * full 10.0 ceiling (ruling 4's smooth scale from neutral).
     *
     * @param player the holder (null reads as 0 points)
     * @param name the attribute name under our namespace
     * @return the raw points, never negative
     */
    public static double statPoints(Player player, String name) {
        double divisor = purityValue(player, name);
        double points = (divisor - 1.0D)
                * CultivationConfig.purityStatAnchor() / DIVISOR_SPAN;
        return Math.max(0.0D, points);
    }

    /**
     * The holder's purity stat as whole points - the number the stat
     * rows print (ruling 5: row values are whole numbers) and the
     * number an AP purchase caps against. Rounded, so the display and
     * the purchase cap always agree.
     *
     * @param player the holder (null reads as 0 points)
     * @param name the attribute name under our namespace
     * @return the whole points, never negative
     */
    public static int statValue(Player player, String name) {
        return (int) Math.round(statPoints(player, name));
    }

    /**
     * Canon A79's purity stat for the experience curve: the path's
     * purity in stat points - ki Purity on the energy path, blood
     * Purity on the physical path - and 0 on the spiritual path,
     * which has no purity stat, so its grades take no discount. The
     * same track mapping the breakthrough grant
     * ({@code CultivationData.grantBreakthroughPurity}) and the
     * focus picker's track lists use.
     *
     * @param player the cultivator (null reads as no purity)
     * @param track the path being paid
     * @return the purity points (never negative)
     */
    public static double xpPurityPoints(Player player, Track track) {
        if (track == null) {
            return 0.0D;
        }
        return switch (track) {
            case PHYSICAL -> statPoints(player, "blood_purity");
            case ENERGY -> statPoints(player, "ki_purity");
            case SPIRITUAL -> 0.0D;
        };
    }

    private static void onEntityAttributeModification(
            EntityAttributeModificationEvent event) {
        event.add(EntityType.PLAYER, KI_PURITY.get());
        event.add(EntityType.PLAYER, BLOOD_PURITY.get());
        // A52: every other supplied type carries the realm slot - the
        // event offers no class accessor (EntityType.getBaseClass
        // always answers Entity.class), so the filter is "not player".
        for (EntityType<? extends LivingEntity> type : event.getTypes()) {
            if (type != EntityType.PLAYER) {
                event.add(type, SPIRIT_REALM.get());
                // A52.1: the grade rides the same non-player slot, so
                // the brightness ramp reads the same flush.
                event.add(type, SPIRIT_GRADE.get());
            }
        }
    }

    /**
     * Registers one attribute under our namespace. {@code
     * setSyncable(true)} is
     * load-bearing (owner bug report: "KPR and BPR are not updated
     * when increased through the stats menu"): {@code AttributeMap}
     * only puts instances whose attribute carries that flag into its
     * dirty set, and {@code ServerEntity}'s flush (sendChanges -&gt;
     * {@code ClientboundUpdateAttributesPacket}) is the only path a
     * server-side purity write reaches the client rows, the octagon
     * and the tooltip - without it a purchase lands server-side and
     * the row never moves.
     *
     * @param name the attribute name under our namespace
     * @param default_ the neutral base (1.0)
     * @param min the floor (1.0 - can only ever discount)
     * @param max the ceiling (10.0 - the anchor's full benefit)
     * @return the deferred registration
     */
    private static RegistryObject<Attribute> register(String name,
                                                      double default_,
                                                      double min, double max) {
        return ATTRIBUTES.register(name, () -> new RangedAttribute(
                "attribute.dragonminez_cultivation." + name,
                default_, min, max).setSyncable(true));
    }
}
//?}
