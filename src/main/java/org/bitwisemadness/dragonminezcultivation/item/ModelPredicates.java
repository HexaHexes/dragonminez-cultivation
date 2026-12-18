//? if forge {
package org.bitwisemadness.dragonminezcultivation.item;

/**
 * The model-predicate ids the datagen'd override lists key on - one
 * neutral home so the client registration ({@code SpiritSourceModelProperties})
 * and the datagen provider ({@code SpiritItemModelsProvider}) can never
 * disagree. Both properties are Forge item-model properties resolved
 * from stack NBT, the beast core's {@code bloodline} pattern (canon
 * A14) generalized to a string stamp (canon A63).
 */
public final class ModelPredicates {

    /**
     * Liquid Essence (canon A62): resolves to the ordinal of the
     * {@code source_species} stamp in the eight textured crops.
     */
    public static final String SPECIES = "species";

    /**
     * Spirit ore / spirit ingot (canon A63): resolves to the ordinal of
     * the {@code source} stamp in {@code SpiritSources.ALL}.
     */
    public static final String SOURCE = "source";

    private ModelPredicates() {
    }
}
//?}
