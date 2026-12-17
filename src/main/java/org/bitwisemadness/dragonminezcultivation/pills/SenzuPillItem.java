//? if forge {
package org.bitwisemadness.dragonminezcultivation.pills;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.bitwisemadness.dragonminezcultivation.item.StampedItem;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The senzu pill (canons A5/A6, A41.1): ONE registry item whose
 * {@code senzu_type} stamp ({@code health}/{@code ki}/{@code stamina})
 * picks the restorative variant, mirroring the meditation pill's
 * {@code pill_path} consolidation. The three art pairs ride a model
 * predicate ({@code PillModelProperties}) over the shipped senzu
 * textures.
 *
 * <p>The display name follows canon A60 (DMZ senzu-bean style, the
 * exact bytes of {@code Senzu Bean (§cHealth§r)}): a stamped pill
 * appends a colored parenthetical variant - "Senzu Pill (§cHealth§r)"
 * / "(§bKi§r)" / "(§eStamina§r)", colors copied verbatim from DMZ's
 * beans - an unstamped stack keeps the plain "Senzu Pill".</p>
 *
 * <p>No consume/dose/effect behavior exists yet - the senzu restore
 * lands with the pill branch (stamped craft at the alchemy station,
 * M6-blocked), so a right-click currently does nothing. FLAG for the
 * owner: this item is identity + visuals only until then.</p>
 */
public final class SenzuPillItem extends Item {

    /** The type stamp: {@code health}, {@code ki} or {@code stamina}. */
    public static final String TAG_SENZU_TYPE = "senzu_type";
    /** Health type stamp value. */
    public static final String TYPE_HEALTH = "health";
    /** Ki type stamp value. */
    public static final String TYPE_KI = "ki";
    /** Stamina type stamp value. */
    public static final String TYPE_STAMINA = "stamina";

    public SenzuPillItem() {
        super(new Item.Properties().stacksTo(64));
    }

    /**
     * The stamped senzu type (canon A41.1): read from the stack's
     * {@code senzu_type} NBT instead of registration time.
     *
     * @param stack the pill stack (may be null)
     * @return the stamp, or null when missing or unknown
     */
    public static String typeOf(ItemStack stack) {
        CompoundTag tag = stack == null ? null : stack.getTag();
        String type = tag == null ? "" : tag.getString(TAG_SENZU_TYPE);
        return TYPE_HEALTH.equals(type) || TYPE_KI.equals(type)
                || TYPE_STAMINA.equals(type) ? type : null;
    }

    /**
     * The model-predicate value for a senzu pill stack: 0 = health,
     * 1 = ki, 2 = stamina, defaulting to 0 (health art) exactly like
     * the beast core's missing-stamp default (canon A14/A41.1).
     *
     * @param stack the pill stack (may be null)
     * @return the ordinal of the stamped type, 0 when unstamped
     */
    public static int typeOrdinal(ItemStack stack) {
        String type = typeOf(stack);
        if (TYPE_KI.equals(type)) {
            return 1;
        }
        if (TYPE_STAMINA.equals(type)) {
            return 2;
        }
        return 0;
    }

    /**
     * The stamped realm + grade line (canons A24, A47, A50.3): the
     * type-mapped path ladder renders it exactly like the meditation
     * pill (health = physical, ki = energy, stamina = spiritual); an
     * unstamped stack lists nothing (A24 silent-unstamped) and no
     * effect line until M6.
     *
     * @param stack the stack being hovered
     * @param level the level (may be null)
     * @param tooltip the tooltip lines
     * @param flag the tooltip flag
     */
    @Override
    public void appendHoverText(ItemStack stack, Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        if (typeOf(stack) == null) {
            return;
        }
        StampedItem.appendRealmGrade(stack, Track.values()[typeOrdinal(stack)],
                tooltip);
    }

    /**
     * The pill names itself by its stamped variant (canon A60, DMZ
     * senzu-bean style): "Senzu Pill (§cHealth§r)" / "(§bKi§r)" /
     * "(§eStamina§r)" - the exact bytes and colors of DMZ's
     * {@code Senzu Bean (§cHealth§r)} beans - composed over the base
     * lang name; an unknown or missing stamp keeps the plain name.
     *
     * @param stack the stack being named
     * @return the composed display name
     */
    @Override
    public Component getName(ItemStack stack) {
        String type = typeOf(stack);
        String color = switch (type == null ? "" : type) {
            case TYPE_HEALTH -> "§c";
            case TYPE_KI -> "§b";
            case TYPE_STAMINA -> "§e";
            default -> null;
        };
        if (color == null) {
            return super.getName(stack);
        }
        return Component.empty().append(super.getName(stack))
                .append(Component.literal(
                        " (" + color + Character.toUpperCase(type.charAt(0))
                        + type.substring(1) + "§r)"));
    }
}
//?}
