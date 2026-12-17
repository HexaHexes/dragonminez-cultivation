//? if forge {
package org.bitwisemadness.dragonminezcultivation.pills;

import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.RegistryObject;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.item.StampedItem;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.registry.Effects;

/**
 * The meditation pill (canon A11, A30, A41): ONE registry item whose
 * {@code pill_path} stamp ({@code body}/{@code ki}/{@code spirit} -
 * the path SEGMENT of the uniform effect ids {@code
 * pill_<type>_body}/{@code pill_<type>_ki}/{@code pill_<type>_spirit}
 * under canon A58) picks the cultivation path. Right-click use swallows exactly one pill - stack
 * size respected, creative exempt - stamps a temporary boost of the
 * stamped path on the taker's {@link CultivationData}, and applies that
 * path's mob effect for the same tick duration: the vanilla effect HUD
 * (icon + timer) is the player-facing line, no chat. No food bar, no
 * nutrition.
 *
 * <p>The display name follows canon A60 (DMZ senzu-bean style, the
 * exact bytes of {@code Senzu Bean (§cHealth§r)}): a stamped pill
 * appends a colored parenthetical path - "Meditation Pill
 * (§cBody§r)" / "(§bKi§r)" / "(§eSpirit§r)" - an unstamped stack
 * keeps the plain "Meditation Pill". Canons A53/A53.1 split the axes: the
 * {@code pill_path} stamp drives the texture (the model predicate),
 * the color ladder (tint), the effects and the names, while the
 * {@code pill_type} stamp is semantic family data (meditation /
 * nourishment / senzu / temporary_buff) kept out of the model chain -
 * the three families share the path-keyed art. Canon A56 pairs that
 * type with the path for the effect: {@link Effects#pillEffect} is
 * the single source the consume, the HUD line and the tooltip read.</p>
 *
 * <p>With {@code pills.enabled = false} the use passes through untouched
 * and the pill is never consumed. The feedback is stock: an eating
 * sound and a glow puff.</p>
 */
public final class PillItem extends Item {

    /** The path stamp: {@code body}, {@code ki} or {@code spirit}. */
    public static final String TAG_PILL_PATH = "pill_path";
    /** Body path stamp value - the path segment of {@code pill_*_body}. */
    public static final String PATH_BODY = "body";
    /** Ki path stamp value - the path segment of {@code pill_*_ki}. */
    public static final String PATH_KI = "ki";
    /** Spirit path stamp value - the path segment of {@code pill_*_spirit}. */
    public static final String PATH_SPIRIT = "spirit";

    /**
     * The type stamp (canon A53 + A53.1): the pill FAMILY as
     * semantic data for names/effects - deliberately OUT of the
     * model chain, since the families share the path-keyed art.
     * Values flagged for the owner ({@code temporary_buff} spelled
     * in full; the canon draft reads {@code temp_buff}).
     */
    public static final String TAG_PILL_TYPE = "pill_type";
    /** Meditation family stamp value - shares ONE art, tinted by path. */
    public static final String TYPE_MEDITATION = "meditation";
    /** Nourishment family stamp value - placeholder art (flagged). */
    public static final String TYPE_NOURISHMENT = "nourishment";
    /** Senzu family stamp value (its sub-variant rides {@code senzu_type}). */
    public static final String TYPE_SENZU = "senzu";
    /** Temporary-buff family stamp value - placeholder art (flagged). */
    public static final String TYPE_TEMPORARY_BUFF = "temporary_buff";

    public PillItem() {
        super(new Item.Properties().stacksTo(64));
    }

    /**
     * The stamped path a pill quickens (canon A41): read from the
     * stack's {@code pill_path} NBT instead of registration time.
     *
     * @param stack the pill stack (may be null)
     * @return the stamped path, or null when the stamp is missing or
     *         unknown (an unstamped pill has no path to quicken)
     */
    public static Track pathOf(ItemStack stack) {
        CompoundTag tag = stack == null ? null : stack.getTag();
        String path = tag == null ? "" : tag.getString(TAG_PILL_PATH);
        return switch (path) {
            case PATH_BODY -> Track.PHYSICAL;
            case PATH_KI -> Track.ENERGY;
            case PATH_SPIRIT -> Track.SPIRITUAL;
            default -> null;
        };
    }

    /**
     * The model-predicate value for a pill stack (canons A41 + A53.1):
     * 0 = body, 1 = ki, 2 = spirit, defaulting to 0 (body art) exactly
     * like the beast core's missing-stamp default (A14) - the three
     * pill families share this path-keyed art.
     *
     * @param stack the pill stack (may be null)
     * @return the ordinal of the stamped path, 0 when unstamped
     */
    public static int pathOrdinal(ItemStack stack) {
        Track path = pathOf(stack);
        return path == null ? 0 : path.ordinal();
    }

    /**
     * The stamped pill family (canon A53): read from the stack's
     * {@code pill_type} NBT. Semantic data only (A53.1) - the path,
     * not the type, feeds the model predicate.
     *
     * @param stack the pill stack (may be null)
     * @return the stamped type, or null when missing/unknown (an
     *         unstamped pill reads as the meditation default)
     */
    public static String typeOf(ItemStack stack) {
        CompoundTag tag = stack == null ? null : stack.getTag();
        String type = tag == null ? "" : tag.getString(TAG_PILL_TYPE);
        return switch (type) {
            case TYPE_MEDITATION, TYPE_NOURISHMENT, TYPE_SENZU,
                    TYPE_TEMPORARY_BUFF -> type;
            default -> null;
        };
    }

    /**
     * The family ordinal for a pill stack (canon A53): 0 =
     * meditation, 1 = nourishment, 2 = senzu, 3 = temporary_buff,
     * defaulting to 0 when unstamped. Kept as NBT data (A53.1) -
     * out of the model chain; available for names/effects and tests.
     *
     * @param stack the pill stack (may be null)
     * @return the ordinal of the stamped type, 0 when unstamped
     */
    public static int typeOrdinal(ItemStack stack) {
        String type = typeOf(stack);
        if (type == null) {
            return 0;
        }
        return switch (type) {
            case TYPE_NOURISHMENT -> 1;
            case TYPE_SENZU -> 2;
            case TYPE_TEMPORARY_BUFF -> 3;
            default -> 0;
        };
    }

    /**
     * The stamp value for one path - the inverse of {@link #pathOf},
     * for producers (tests, the M1 creative matrix).
     *
     * @param path the cultivation path
     * @return the {@code pill_path} value, or empty for null
     */
    public static String pathId(Track path) {
        if (path == null) {
            return "";
        }
        return switch (path) {
            case PHYSICAL -> PATH_BODY;
            case ENERGY -> PATH_KI;
            case SPIRITUAL -> PATH_SPIRIT;
        };
    }

    /**
     * The pill names itself by its stamped path (canon A60, DMZ
     * senzu-bean style): "Meditation Pill (§cBody§r)" / "(§bKi§r)" /
     * "(§eSpirit§r)" - the exact byte shape of DMZ's
     * {@code Senzu Bean (§cHealth§r)}, composed over the base lang
     * name; an unknown or missing stamp keeps the plain name.
     * Colors mirror DMZ's beans for the analogous variants
     * (health→body §c, ki→ki §b, stamina→spirit §e - FLAGGED: §e
     * yellow inherits from bean Stamina while our spiritual ladder
     * is violet).
     *
     * @param stack the stack being named
     * @return the composed display name
     */
    @Override
    public Component getName(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        String path = tag != null ? tag.getString(TAG_PILL_PATH) : "";
        String color = switch (path) {
            case PATH_BODY -> "§c";
            case PATH_KI -> "§b";
            case PATH_SPIRIT -> "§e";
            default -> null;
        };
        if (color == null) {
            return super.getName(stack);
        }
        return Component.empty().append(super.getName(stack))
                .append(Component.literal(
                        " (" + color + Character.toUpperCase(path.charAt(0))
                        + path.substring(1) + "§r)"));
    }

    /**
     * The one effect instance a dose of this pill applies and its
     * tooltip lists (canons A49 + A56): the consume and the hover
     * text both build it from the same stamped (path, pill_type)
     * pair through {@link Effects#pillEffect} + {@link PillBoosts#
     * dose}, so tooltip and applied effect can never disagree. The
     * pair may be inert (null) - senzu and unpaired stamps - in
     * which case there is no effect to show or apply.
     *
     * @param path the stamped path the pill quickens
     * @param type the stamped {@code pill_type} (null reads as meditation)
     * @param dose the dose the stack carries
     * @return the effect instance for the dose's duration, or null
     *         when the pair is inert
     */
    private static MobEffectInstance hudEffect(Track path, String type,
                                              PillBoosts.Dose dose) {
        RegistryObject<MobEffect> effect = Effects.pillEffect(path, type);
        if (effect == null) {
            return null;
        }
        return new MobEffectInstance(effect.get(),
                (int) Math.min(dose.durationTicks(), Integer.MAX_VALUE));
    }

    /**
     * The stamped pill tooltip: the realm + grade line (canons A24,
     * A46, A47, A50.3 - this pill's own path ladder, coloured by
     * realm and grade) followed by its effect the way a vanilla
     * potion does (canon A49): effect name (+ amplifier) + duration,
     * rendered by the vanilla {@code PotionUtils.addPotionTooltip(List,
     * List, float)} list overload for identical styling - chosen over
     * the ItemStack overload because that one reads potion NBT our pill
     * never carries. An unstamped stack lists nothing (A24 silent-
     * unstamped); the senzu pill lists no effect until M6.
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
        Track path = pathOf(stack);
        if (path == null) {
            return;
        }
        StampedItem.appendRealmGrade(stack, path, tooltip);
        // A49 + A56: the tooltip rides the SAME paired effect the
        // consume applies - one source, Effects.pillEffect.
        MobEffectInstance effect = hudEffect(path, typeOf(stack),
                PillBoosts.dose(stack));
        if (effect == null) {
            return;
        }
        PotionUtils.addPotionTooltip(List.of(effect), tooltip, 1.0F);
    }

    /** One swallow: apply the dose and the HUD effect, then eat. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player,
                                                  InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!CultivationConfig.pillsEnabled()) {
            return InteractionResultHolder.pass(stack);
        }
        Track path = pathOf(stack);
        if (path == null) {
            // No stamped path, no path to quicken (canon A41): the
            // plain registry row is inert and stays in the hand.
            return InteractionResultHolder.pass(stack);
        }
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve().orElse(null);
        if (data == null) {
            return InteractionResultHolder.pass(stack);
        }
        PillBoosts.Dose dose = PillBoosts.dose(stack);
        MobEffectInstance effect = hudEffect(path, typeOf(stack), dose);
        if (effect == null) {
            // A56: an inert pair (senzu stamp on this item) applies
            // no boost and no HUD line - it stays in the hand.
            return InteractionResultHolder.pass(stack);
        }
        data.applyPillBoost(path, dose.multiplier(),
                level.getGameTime() + dose.durationTicks());
        // One dose, one HUD line (canon A30): every OTHER pill pair
        // - any path, any type - dies with the boost it displayed
        // (A56 generalizes the sweep across the pairing table).
        for (RegistryObject<MobEffect> other : Effects.allPillEffects()) {
            if (other.get() != effect.getEffect()) {
                player.removeEffect(other.get());
            }
        }
        // Same tick value as the boost's expiry: the HUD timer and the
        // paid duration run down together (A30's display rule). The
        // config-bounded dose always fits an int effect duration.
        player.addEffect(effect);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        feedback(level, player);
        return InteractionResultHolder.success(stack);
    }

    /**
     * The consumption feedback: stock eating sound and a glow puff.
     * The mob effect above is the player-facing line (canon A30).
     *
     * @param level the server level the pill was swallowed on
     * @param player the taker
     */
    private void feedback(Level level, Player player) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.5F,
                level.random.nextFloat() * 0.1F + 0.95F);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.GLOW, player.getX(),
                    player.getY() + 1.0D, player.getZ(), 12,
                    0.25D, 0.4D, 0.25D, 0.02D);
        }
    }
}
//?}
