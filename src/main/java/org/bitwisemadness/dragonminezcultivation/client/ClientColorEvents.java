//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.LoaderAccess;
import org.bitwisemadness.dragonminezcultivation.client.color.AlchemyTintHelper;
import org.bitwisemadness.dragonminezcultivation.client.color.BeastCoreTintHelper;
import org.bitwisemadness.dragonminezcultivation.item.PouchKind;
import org.bitwisemadness.dragonminezcultivation.registry.Items;

/**
 * Item color handlers for the alchemy slice (canon A7): the three
 * pills share {@code getPillTint}, each oil tints by its demonic flag,
 * and the pouch trio shares {@code getPouchTint}. Items are referenced
 * through the {@link Items} suppliers; no incense entry (A7 dropped
 * it). The gem pouch registers only while Apotheosis is loaded (A9.1),
 * so its tint registers behind the same guard - otherwise the
 * unregistered {@code RegistryObject} would throw here.
 */
@Mod.EventBusSubscriber(modid = DragonMineZCultivation.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientColorEvents {

    private ClientColorEvents() {
    }

    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        event.register(
            AlchemyTintHelper::getPillTint,
            Items.PILL_BODY.get(),
            Items.PILL_KI.get(),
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

        // Beast core (beast-core-art slice): layer0 takes the core-rank
        // color, layer1 the bloodline hue; the bloodline comes off the
        // stack's bloodline_class stamp (missing/unknown -> MORTAL).
        event.register(
            (stack, tintIndex) -> BeastCoreTintHelper.getTint(
                stack, tintIndex, BeastCoreTintHelper.bloodlineFromNbt(stack)),
            Items.BEAST_CORE.get()
        );

        if (PouchKind.registers(PouchKind.GEM, LoaderAccess::isLoaded)) {
            event.register(AlchemyTintHelper::getPouchTint, Items.POUCH_GEM.get());
        }
    }
}
//?}
