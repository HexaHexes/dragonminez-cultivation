package org.bitwisemadness.dragonminezcultivation.realm;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;

/**
 * One realm tier of a ladder (e.g. "Golden Core").
 *
 * @param id stable datapack id (snake_case, used in gating and saves)
 * @param display name shown to players
 * @param layers grades inside this tier (canon A77.4: a realm-focus
 *     sit fills raw XP toward the tier's curve total, and
 *     {@code layers} stays the GRADE COUNT - nine by default); the
 *     tier's last grade gates the breakthrough (owner reviews the
 *     default count)
 * @param tribulation fires a tribulation when crossed (the top three
 *     tiers of every ladder per the plan)
 * @param crossGate optional soft cross-gate (data shape now, enforcement
 *     in M3): crossing requires another track to reach a tier
 * @param divine the divine band: entering this tier requires divinity
 *     (divine ki enhancement or a god form - DMZ/Sparking), otherwise
 *     breakthrough stalls at the mortal cap
 */
public record Tier(String id, String name, int layers, boolean tribulation,
                   Optional<CrossGate> crossGate, boolean divine) {

    /** Default layers per tier while owners retune per-tier values. */
    public static final int DEFAULT_LAYERS = 9;

    /** Codec for one tier; {@code layers} defaults to {@link #DEFAULT_LAYERS}. */
    public static final Codec<Tier> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.STRING.fieldOf("id").forGetter(Tier::id),
                    Codec.STRING.fieldOf("name").forGetter(Tier::name),
                    Codec.INT.optionalFieldOf("layers", DEFAULT_LAYERS).forGetter(Tier::layers),
                    Codec.BOOL.optionalFieldOf("tribulation", false).forGetter(Tier::tribulation),
                    CrossGate.CODEC.optionalFieldOf("crossGate").forGetter(Tier::crossGate),
                    Codec.BOOL.optionalFieldOf("divine", false).forGetter(Tier::divine)
            ).apply(instance, Tier::new));

    /**
     * A soft cross-gate on a tribulation tier.
     *
     * @param track the other track that must reach {@code tier} first
     * @param tier the required tier id on that track
     */
    public record CrossGate(String track, String tier) {

        /** Codec for a cross-gate row. */
        public static final Codec<CrossGate> CODEC = RecordCodecBuilder.create(instance ->
                instance.group(
                        Codec.STRING.fieldOf("track").forGetter(CrossGate::track),
                        Codec.STRING.fieldOf("tier").forGetter(CrossGate::tier)
                ).apply(instance, CrossGate::new));
    }
}
