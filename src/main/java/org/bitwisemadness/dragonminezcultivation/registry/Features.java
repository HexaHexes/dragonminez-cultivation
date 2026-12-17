//? if forge {
package org.bitwisemadness.dragonminezcultivation.registry;

import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.worldgen.SpiritHerbFeature;

/**
 * The feature registry: the one scatter feature the biome modifier runs,
 * its config carried by datapack JSON while the knobs stay in the server
 * config (canon A51).
 */
public final class Features {

    /** The shared feature registry; later content adds entries here. */
    public static final DeferredRegister<Feature<?>> REGISTER =
            DeferredRegister.create(ForgeRegistries.FEATURES,
                    DragonMineZCultivation.MOD_ID);

    /** The ley-scaled spirit herb scatter. */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>>
            SPIRIT_HERBS = REGISTER.register("spirit_herbs",
            () -> new SpiritHerbFeature(NoneFeatureConfiguration.CODEC));

    private Features() {
    }
}
//?}
