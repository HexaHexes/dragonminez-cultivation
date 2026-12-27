//? if forge {
package org.bitwisemadness.dragonminezcultivation.attribute;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;

/**
 * Cultivation's own attributes: the spirit-beast cultivation
 * {@link #SPIRIT_REALM realm} and {@link #SPIRIT_GRADE grade} slots
 * (canon A52/A52.1), which ride the tracking-client sync channel the
 * inner aura reads.
 *
 * <p>The ki/blood Purity sub-stats that used to live here are gone
 * (owner ruling: discard Ki Purity and Blood Purity, along with the
 * ki/HP/stamina cost increase factor - DMZ's costs stand at their
 * stock values). Nothing in this class scales a cost any more.</p>
 */
public final class CultivationAttributes {

    /** Deferred registration under our namespace. */
    public static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(ForgeRegistries.ATTRIBUTES,
                    DragonMineZCultivation.MOD_ID);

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

    private static void onEntityAttributeModification(
            EntityAttributeModificationEvent event) {
        // A52: every supplied type carries the realm slot - the event
        // offers no class accessor (EntityType.getBaseClass always
        // answers Entity.class), so the filter is "not player".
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
     * setSyncable(true)} is load-bearing: {@code AttributeMap} only
     * puts instances whose attribute carries that flag into its dirty
     * set, and {@code ServerEntity}'s flush (sendChanges -&gt;
     * {@code ClientboundUpdateAttributesPacket}) is the only path a
     * server-side write reaches the tracking client.
     *
     * @param name the attribute name under our namespace
     * @param default_ the neutral base
     * @param min the floor
     * @param max the ceiling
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
