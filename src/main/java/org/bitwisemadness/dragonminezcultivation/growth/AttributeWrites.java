//? if forge {
package org.bitwisemadness.dragonminezcultivation.growth;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The write primitive behind focus gains (written for overhaul#1 WP3,
 * moved here by the focus re-home): every gain lands as an
 * accumulating additive modifier with a stable identity - the
 * modifier's UUID derives from the source label plus the attribute's
 * registry name, so re-applying the same source <i>accumulates</i>
 * into one modifier instead of stacking duplicates or throwing on a
 * repeated UUID.
 *
 * <p>Composition overwrites: DMZ derives health from battle power and
 * lore recalibrates the same values, so a gain adds to whatever
 * already exists and never replaces a base another system owns.
 * {@link #removeGain} takes a source back off - the death-clone path
 * rebuilds ki Purity with it, idempotent because it removes first.
 * DMZ's main stats are read base-only, so cultivation never writes
 * them here at all: realm/grade multiplies them through
 * {@code getTotalMultiplier} and focus feeding lands in BonusStats.</p>
 */
public final class AttributeWrites {

    private AttributeWrites() {
    }

    /**
     * Adds a gain to an attribute as an accumulating additive modifier.
     *
     * @param instance the attribute to write (null = nothing to do)
     * @param source the stable source label (e.g. our focus id)
     * @param amount the amount to add this time
     */
    public static void addGain(AttributeInstance instance, String source,
                               double amount) {
        if (instance == null || amount == 0.0D || source == null) {
            return;
        }
        UUID id = modifierId(instance, source);
        AttributeModifier existing = instance.getModifier(id);
        double total = amount + (existing == null ? 0.0D : existing.getAmount());
        if (existing != null) {
            instance.removeModifier(id);
        }
        instance.addPermanentModifier(new AttributeModifier(id, source, total,
                AttributeModifier.Operation.ADDITION));
    }

    /**
     * Writes one source's whole contribution in a single modifier, any
     * operation: removes first, then adds the given amount (0 clears the
     * source). Unlike {@link #addGain} this never accumulates, so a
     * re-derived total lands exactly where the formula says.
     *
     * @param instance the attribute to write (null = nothing to do)
     * @param source the stable source label
     * @param amount the total amount this source contributes
     * @param operation how the amount composes with the base value
     */
    public static void setGain(AttributeInstance instance, String source,
                               double amount,
                               AttributeModifier.Operation operation) {
        if (instance == null || source == null || operation == null) {
            return;
        }
        UUID id = modifierId(instance, source);
        instance.removeModifier(id);
        if (amount == 0.0D) {
            return;
        }
        instance.addPermanentModifier(
                new AttributeModifier(id, source, amount, operation));
    }

    /**
     * Removes everything one source has written to an attribute -
     * the same stable UUID {@link #addGain} derives, so the pair is
     * idempotent: remove first, then re-add a known total.
     *
     * @param instance the attribute to clean (null = nothing to do)
     * @param source the source label the gain was written with
     */
    public static void removeGain(AttributeInstance instance, String source) {
        if (instance == null || source == null) {
            return;
        }
        instance.removeModifier(modifierId(instance, source));
    }

    /**
     * @param instance the attribute to read (null = no gain)
     * @param source the same label the gain was written with
     * @return the accumulated amount this source has written (0 when none)
     */
    public static double gainAmount(AttributeInstance instance, String source) {
        if (instance == null || source == null) {
            return 0.0D;
        }
        AttributeModifier existing = instance.getModifier(
                modifierId(instance, source));
        return existing == null ? 0.0D : existing.getAmount();
    }

    /**
     * The stable modifier UUID: source label + attribute registry
     * name, so one source owns exactly one modifier per attribute.
     *
     * @param instance the attribute the modifier sits on
     * @param source the stable source label
     * @return the derived UUID
     */
    private static UUID modifierId(AttributeInstance instance, String source) {
        String registryName = String.valueOf(
                ForgeRegistries.ATTRIBUTES.getKey(instance.getAttribute()));
        return UUID.nameUUIDFromBytes(
                (source + '|' + registryName).getBytes(StandardCharsets.UTF_8));
    }
}
//?}
