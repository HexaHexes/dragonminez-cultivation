//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.LoaderAccess;
import org.bitwisemadness.dragonminezcultivation.client.color.AlchemyTintHelper;
import org.bitwisemadness.dragonminezcultivation.client.color.BeastCoreTintHelper;
import org.bitwisemadness.dragonminezcultivation.item.PouchKind;
import org.bitwisemadness.dragonminezcultivation.pills.PillItem;
import org.bitwisemadness.dragonminezcultivation.pills.SenzuPillItem;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.registry.Items;

/**
 * Item color handlers for the alchemy slice (canon A7, layer split
 * A50.1): the consolidated pills - meditation ({@link Items#PILL})
 * and senzu ({@link Items#PILL_SENZU}) - share {@code getPillTint}
 * with the path read off the stack's NBT (A41), each oil tints by
 * its demonic flag, the pouch trio shares {@code getPouchTint}, and
 * the beast core takes the shared realm/grade colours - layer0 the
 * realm palette at that path's grade, layer1 the path's own grade
 * colour (A83). The spirit herbs' A26 plant
 * tint is TEMPORARILY unregistered (A50.4b, pending reinstatement).
 * Items are referenced through the {@link Items} suppliers; no
 * incense entry (A7 dropped it). The gem pouch registers only while
 * Apotheosis is loaded (A9.1), so its tint registers behind the same
 * guard - otherwise the unregistered {@code RegistryObject} would
 * throw here.
 */
@Mod.EventBusSubscriber(modid = DragonMineZCultivation.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientColorEvents {

    private ClientColorEvents() {
    }

    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        // Pills (A36/A41): ONE registration per family - layer0 = the
        // stamped path's palette at that path's grade (A83), the path
        // read off pill_path NBT (unstamped defaults to body art).
        event.register(
            (stack, tintIndex) -> AlchemyTintHelper.getPillTint(
                stack, tintIndex, pillPath(stack)),
            Items.PILL.get()
        );
        // Senzu pills (A41.1/A7): same tint, variant mapped onto the
        // path axis (health = physical, ki = energy, stamina =
        // spiritual - FLAG for owner), unstamped defaults to physical.
        event.register(
            (stack, tintIndex) -> AlchemyTintHelper.getPillTint(
                stack, tintIndex, senzuPath(stack)),
            Items.PILL_SENZU.get()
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

        // Spatial backpack (canon A21/A15): our two-layer art takes the
        // pouch palette - layer0 pouch realm at that path's grade, layer1
        // the path's own grade colour (A83).
        Items.SPATIAL_BACKPACK.ifPresent(object -> event.register(
            AlchemyTintHelper::getPouchTint,
            object.get()
        ));

        // Beast core (beast-core-art slice): layer0 takes the shared realm
        // colour (A26) at the energy path's grade, layer1 that path's own
        // grade colour (A50.1 + A83); the bloodline rides the stamp.
        event.register(
            BeastCoreTintHelper::getTint,
            Items.BEAST_CORE.get()
        );

        // Liquid essence (A62) takes the standard material tint via
        // the shared RealmTints bucket; spirit ore/ingot register NO
        // colour handler - A76 keeps their native colors.
        event.register(
            AlchemyTintHelper::getSpiritTint,
            Items.LIQUID_ESSENCE.get()
        );

        // Spirit herbs (A50.4b): the A26 layer0 plant tint is
        // unregistered TEMPORARILY - pending reinstatement on the
        // owner's word; the herb's tooltip lines still apply (A50.3).

        if (PouchKind.registers(PouchKind.GEM, LoaderAccess::isLoaded)) {
            event.register(AlchemyTintHelper::getPouchTint, Items.POUCH_GEM.get());
        }
    }

    /**
     * The path a meditation pill's stamp names (canon A41), or the
     * physical default for an unstamped stack.
     *
     * @param stack the pill stack
     * @return the path whose realm palette layer0 takes
     */
    private static Track pillPath(ItemStack stack) {
        Track path = PillItem.pathOf(stack);
        return path != null ? path : Track.PHYSICAL;
    }

    /**
     * The senzu variant mapped onto the path axis (canon A41.1):
     * health = physical, ki = energy, stamina = spiritual; unstamped
     * defaults to physical. FLAG: owner to confirm the mapping.
     *
     * @param stack the senzu pill stack
     * @return the path whose realm palette layer0 takes
     */
    private static Track senzuPath(ItemStack stack) {
        return Track.values()[SenzuPillItem.typeOrdinal(stack)];
    }

}
//?}
