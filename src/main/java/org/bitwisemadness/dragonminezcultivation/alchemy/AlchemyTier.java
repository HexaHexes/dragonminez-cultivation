package org.bitwisemadness.dragonminezcultivation.alchemy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * One research tier of an alchemy family's ladder (e.g. "Adept Tonic").
 *
 * <p>The ladder is datapack data (decision 9) - the same shape the realm
 * tiers use, without the progression gates: research unlocks are M4
 * content, this record only carries what the menu presents.</p>
 *
 * @param id stable datapack id (snake_case, used in saves)
 * @param name display name shown to players
 */
public record AlchemyTier(String id, String name) {

    /** Codec for one research tier. */
    public static final Codec<AlchemyTier> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.STRING.fieldOf("id").forGetter(AlchemyTier::id),
                    Codec.STRING.fieldOf("name").forGetter(AlchemyTier::name)
            ).apply(instance, AlchemyTier::new));
}
