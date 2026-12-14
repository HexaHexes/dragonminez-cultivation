package org.bitwisemadness.dragonminezcultivation.alchemy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

/**
 * One alchemy family's research ladder - the five craft families of
 * cultivation#1's alchemy focus track (pills, equipment improvements,
 * potions, charms, growing equipment), each with its own tier ladder.
 *
 * <p>File shape ({@code data/<ns>/alchemy/<family>.json}):
 * {@code {"id": ..., "order": n, "tiers": [...]}} - the id must match
 * the file name, {@code order} fixes the pane's display order,
 * {@code tiers} the ladder. The family's display name lives in lang
 * ({@code gui.dragonminez_cultivation.alchemy.<id>}) so packs can
 * localize it.</p>
 *
 * @param id stable datapack id (snake_case; also the focus target
 *     token - {@code research:<id>})
 * @param order display order in the alchemy pane (lower first)
 * @param tiers ordered research tiers, lowest first (never empty - the
 *     loader rejects empty ladders)
 */
public record AlchemyFamily(String id, int order, List<AlchemyTier> tiers) {

    /** Families without an explicit order sort after the ordered ones. */
    public static final int DEFAULT_ORDER = 999;

    /** Codec for one family file. */
    public static final Codec<AlchemyFamily> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.STRING.fieldOf("id").forGetter(AlchemyFamily::id),
                    Codec.INT.optionalFieldOf("order", DEFAULT_ORDER)
                            .forGetter(AlchemyFamily::order),
                    AlchemyTier.CODEC.listOf().fieldOf("tiers")
                            .forGetter(AlchemyFamily::tiers)
            ).apply(instance, AlchemyFamily::new));

    /**
     * @param tierIndex the zero-based research tier index
     * @return the tier at that index
     * @throws IndexOutOfBoundsException when the index is past the ladder
     */
    public AlchemyTier tier(int tierIndex) {
        return tiers.get(tierIndex);
    }

    /** @return the index of the last tier (the research ceiling rung) */
    public int lastIndex() {
        return tiers.size() - 1;
    }
}
