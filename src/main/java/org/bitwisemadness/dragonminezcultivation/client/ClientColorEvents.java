//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import java.util.Optional;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.LoaderAccess;
import org.bitwisemadness.dragonminezcultivation.client.color.AlchemyTintHelper;
import org.bitwisemadness.dragonminezcultivation.client.color.BeastCoreTintHelper;
import org.bitwisemadness.dragonminezcultivation.item.PouchKind;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.registry.Items;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;

/**
 * Item color handlers for the alchemy slice (canon A7): the three
 * pills share {@code getPillTint}, each oil tints by its demonic flag,
 * the pouch trio shares {@code getPouchTint}, and the spirit herbs
 * recolour their plant texture with the shared realm colour (A26).
 * Items are referenced through the {@link Items} suppliers; no incense
 * entry (A7 dropped it). The gem pouch registers only while Apotheosis
 * is loaded (A9.1), so its tint registers behind the same guard -
 * otherwise the unregistered {@code RegistryObject} would throw here.
 */
@Mod.EventBusSubscriber(modid = DragonMineZCultivation.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientColorEvents {

    private ClientColorEvents() {
    }

    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        // Pills (A36): layer0 = their stamped path's palette (body =
        // physical, ki = energy, spirit = spiritual) at grade intensity.
        event.register(
            (stack, tintIndex) -> AlchemyTintHelper.getPillTint(
                stack, tintIndex, Track.PHYSICAL),
            Items.PILL_BODY.get()
        );
        event.register(
            (stack, tintIndex) -> AlchemyTintHelper.getPillTint(
                stack, tintIndex, Track.ENERGY),
            Items.PILL_KI.get()
        );
        event.register(
            (stack, tintIndex) -> AlchemyTintHelper.getPillTint(
                stack, tintIndex, Track.SPIRITUAL),
            Items.PILL_SPIRIT.get()
        );

        event.register(
            (stack, tintIndex) -> AlchemyTintHelper.getOilTint(stack, tintIndex, false),
            Items.OIL_KI.get()
        );

        event.register(
            (stack, tintIndex) -> AlchemyTintHelper.getOilTint(stack, tintIndex, true),
            Items.OIL_DEMONIC.get()
        );

        event.register(
            AlchemyTintHelper::getPouchTint,
            Items.POUCH_PILL.get(),
            Items.POUCH_MATERIALS.get()
        );

        // Beast core (beast-core-art slice): layer0 takes the shared realm
        // colour (A26), layer1 the bloodline hue; the bloodline comes off
        // the stack's bloodline_class stamp (missing/unknown -> MORTAL).
        event.register(
            (stack, tintIndex) -> BeastCoreTintHelper.getTint(
                stack, tintIndex, BeastCoreTintHelper.bloodlineFromNbt(stack)),
            Items.BEAST_CORE.get()
        );

        // Spirit herbs (canon A26, distinct region): layer0 recolours the
        // DMZ plant texture with the stamped realm's shared colour - the
        // herb's glow; unstamped stacks read blank white.
        event.register(
            AlchemyTintHelper::getHerbTint,
            herbItems()
        );

        if (PouchKind.registers(PouchKind.GEM, LoaderAccess::isLoaded)) {
            event.register(AlchemyTintHelper::getPouchTint, Items.POUCH_GEM.get());
        }
    }

    /**
     * @return every registered spirit herb item, for the herb tint (A26)
     */
    private static Item[] herbItems() {
        return SpiritSpecies.ALL.stream()
                .map(entry -> Items.spiritItem(entry.id()))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .toArray(Item[]::new);
    }
}
//?}
