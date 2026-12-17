//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import java.util.Optional;
import net.minecraft.world.item.Item;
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
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;

/**
/**
 * Item color handlers for the alchemy slice (canon A7): the pills -
 * meditation ({@link Items#PILL}) and senzu ({@link Items#PILL_SENZU})
 * - share {@code getPillTint} per registration, with the path now read
 * off the stack's NBT (canon A41's consolidation: layer0 is the
 * stamped path's palette at grade intensity), each oil tints by its
 * demonic flag, the pouch trio shares {@code getPouchTint}, and the
 * spirit herbs recolour their plant texture with the shared realm
 * colour (A26). Items are referenced through the {@link Items}
 * suppliers; no incense entry (A7 dropped it). The gem pouch
 * registers only while Apotheosis is loaded (A9.1), so its tint
 * registers behind the same guard - otherwise the unregistered
 * {@code RegistryObject} would throw here.
 */
@Mod.EventBusSubscriber(modid = DragonMineZCultivation.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientColorEvents {

    private ClientColorEvents() {
    }

    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        // Pills (A36/A41): ONE registration per family - layer0 = the
        // stamped path's palette at grade intensity, the path read off
        // pill_path NBT (unstamped defaults to physical/body art).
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
        // pouch palette - layer0 pouch_grade, layer1 KI/DEMONIC trim.
        Items.SPATIAL_BACKPACK.ifPresent(object -> event.register(
            AlchemyTintHelper::getPouchTint,
            object.get()
        ));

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
