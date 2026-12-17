//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;

/**
 * Puts the embedded HD packs (canon A17) into the Resource Packs menu: each
 * zip under {@code optional_resourcepacks/} in this mod jar becomes a pack
 * the player toggles there, so nothing is ever copied into their
 * resourcepacks/ folder.
 *
 * <p>The seam is Forge's {@link AddPackFindersEvent}, posted by
 * {@code ClientModLoader.begin} before the repository's first reload, so the
 * packs list from the very first scan on every launch.</p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZCultivation.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EmbeddedPackSource {

    /** Jar folder FML ignores: only assets/ and data/ load from a mod jar. */
    private static final String EMBEDDED_DIR = "/optional_resourcepacks/";

    /** Embedded zip file name -> the title shown in the menu. */
    private static final Map<String, String> PACKS = Map.of(
            "dragonminez_cultivation-64x.zip", "DragonMine Z: Cultivation 64x",
            "dragonminez_cultivation-128x.zip", "DragonMine Z: Cultivation 128x");

    private EmbeddedPackSource() {
    }

    /**
     * Contributes one repository source per embedded pack, client resources
     * only (the data-side event of the same class must stay empty).
     *
     * @param event the pack finder event
     */
    @SubscribeEvent
    public static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) {
            return;
        }
        PACKS.forEach((file, title) -> event.addRepositorySource(consumer -> {
            Pack pack = Pack.readMetaAndCreate("file/" + file,
                    Component.literal(title),
                    false,
                    packId -> new EmbeddedZipPackResources(packId, EMBEDDED_DIR + file),
                    PackType.CLIENT_RESOURCES,
                    Pack.Position.TOP,
                    PackSource.DEFAULT);
            if (pack == null) {
                DragonMineZCultivation.LOGGER.error(
                        "Embedded HD pack {} has no readable pack.mcmeta", file);
                return;
            }
            consumer.accept(pack);
        }));
    }
}
//?}