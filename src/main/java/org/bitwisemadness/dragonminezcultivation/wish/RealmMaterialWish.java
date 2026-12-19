//? if forge {
package org.bitwisemadness.dragonminezcultivation.wish;

import com.dragonminez.common.util.types.items.GenericItemDTO;
import com.dragonminez.common.wish.wishes.ItemListWish;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.registry.Items;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritRoll;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritStamps;

/**
 * The A31 material wishes: one stack of spirit herbs or beast cores,
 * stamped at a realm inside the granting dragon's configured band.
 *
 * <p>Extends DMZ's {@link ItemListWish} so the wish sync's type dispatch
 * keeps working (the wire type stays {@code item_list_wish}; the client
 * deserializes a plain ItemListWish and only ever reads name/description,
 * while the server keeps this class and its stamped {@link #grant}).</p>
 */
public class RealmMaterialWish extends ItemListWish {

    /** What the wish hands over. */
    public enum Kind {
        /** One stamped stack of a random spirit herb. */
        HERB,
        /** One stamped stack of beast cores. */
        CORE
    }

    private static final Random RANDOM = new Random();

    private final String dragonId;
    private final Kind kind;

    /**
     * @param name the wish's translation key
     * @param description the wish's description translation key
     * @param dragonId the dragon whose realm band stamps the grant
     * @param kind herbs or cores
     */
    public RealmMaterialWish(String name, String description, String dragonId, Kind kind) {
        super(name, description, previewItems(kind));
        this.dragonId = dragonId;
        this.kind = kind;
    }

    /**
     * @return the dragon whose configured band this wish stamps
     */
    public String dragonId() {
        return dragonId;
    }

    /**
     * @return what this wish grants
     */
    public Kind kind() {
        return kind;
    }

    @Override
    public void grant(ServerPlayer player) {
        ItemStack stack = stampedStack(dragonId, kind, RANDOM);
        player.getInventory().add(stack);
        if (!stack.isEmpty()) {
            ItemEntity dropped = player.drop(stack, false);
            if (dropped != null) {
                dropped.setNoPickUpDelay();
            }
        }
    }

    /**
     * Builds one stamped stack: a uniform realm roll inside the dragon's
     * band, a rolled bloodline class and the placeholder energy stamps,
     * exactly like the spirit commands. A97.3 retired the old grade-9
     * stamp: the stack carries REALM ONLY (absent, never 0), and its
     * energy reads 100 x realm clamped at the ladder's top. A103.1
     * clamps the realm into the mortal band - a configurable dragon
     * band reaching into the divine realms tops out at 9 (FLAG: a
     * band set entirely divine stamps realm 9).
     *
     * @param dragonId the dragon whose band stamps the realm
     * @param kind herbs or cores
     * @param random the roll source (injectable for tests)
     * @return a 16-stack carrying the stamps
     */
    public static ItemStack stampedStack(String dragonId, Kind kind, Random random) {
        int realm = Math.min(SpiritRoll.MAX_REALM, Math.max(
                SpiritRoll.MIN_REALM, DragonWishRealms.forDragon(dragonId)
                        .roll(random)));
        SpiritRoll.Roll roll = SpiritRoll.roll(realm, null, random);
        if (kind == Kind.CORE) {
            ItemStack stack = new ItemStack(Items.BEAST_CORE.get(), Items.STACK_SIZE);
            stack.setTag(SpiritStamps.stamps(roll));
            return stack;
        }
        SpiritSpecies.Entry species = SpiritSpecies.ALL
                .get(random.nextInt(SpiritSpecies.ALL.size()));
        ItemStack stack = new ItemStack(
                Items.spiritItem(species.id()).orElseThrow(), Items.STACK_SIZE);
        stack.setTag(SpiritStamps.withSpecies(roll, species.id()));
        return stack;
    }

    /**
     * The preview list the synced client copy carries; the server copy's
     * {@link #grant} overrides the stock behavior entirely.
     *
     * @param kind what the wish grants
     * @return the representative item DTOs
     */
    private static List<GenericItemDTO> previewItems(Kind kind) {
        List<GenericItemDTO> preview = new ArrayList<>();
        if (kind == Kind.CORE) {
            preview.add(new GenericItemDTO(Items.BEAST_CORE.get(), Items.STACK_SIZE));
            return preview;
        }
        for (SpiritSpecies.Entry entry : SpiritSpecies.ALL) {
            preview.add(new GenericItemDTO(new ResourceLocation(
                    DragonMineZCultivation.MOD_ID,
                    SpiritSpecies.spiritPath(entry.id())), Items.STACK_SIZE));
        }
        return preview;
    }
}
//?}
