//? if forge {
package org.bitwisemadness.dragonminezcultivation.pills;

import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.level.Level;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.item.StampedItem;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.registry.Effects;

/**
 * The meditation pill (canon A11, A30, A41): ONE registry item whose
 * {@code pill_path} stamp ({@code body}/{@code ki}/{@code spirit} -
 * the vocabulary of the three effect ids {@code pill_body}/{@code
 * pill_ki}/{@code pill_spirit} the path still encodes) picks the
 * cultivation path. Right-click use swallows exactly one pill - stack
 * size respected, creative exempt - stamps a temporary boost of the
 * stamped path on the taker's {@link CultivationData}, and applies that
 * path's mob effect for the same tick duration: the vanilla effect HUD
 * (icon + timer) is the player-facing line, no chat. No food bar, no
 * nutrition.
 *
 * <p>The display name follows canon A25's core pattern: a stamped pill
 * prefixes its path ("Body Meditation Pill"), an unstamped stack keeps
 * the plain "Meditation Pill". The model predicate
 * ({@code PillModelProperties}) reads the same stamp to pick among the
 * three art pairs.</p>
 *
 * <p>With {@code pills.enabled = false} the use passes through untouched
 * and the pill is never consumed. The feedback is stock: an eating
 * sound and a glow puff.</p>
 */
public final class PillItem extends Item {

    /** The path stamp: {@code body}, {@code ki} or {@code spirit}. */
    public static final String TAG_PILL_PATH = "pill_path";
    /** Body path stamp value (effect id {@code pill_body}). */
    public static final String PATH_BODY = "body";
    /** Ki path stamp value (effect id {@code pill_ki}). */
    public static final String PATH_KI = "ki";
    /** Spirit path stamp value (effect id {@code pill_spirit}). */
    public static final String PATH_SPIRIT = "spirit";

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
     * The model-predicate value for a pill stack: 0 = body, 1 = ki,
     * 2 = spirit, defaulting to 0 (body art) exactly like the beast
     * core's missing-stamp default (canon A14/A41).
     *
     * @param stack the pill stack (may be null)
     * @return the ordinal of the stamped path, 0 when unstamped
     */
    public static int pathOrdinal(ItemStack stack) {
        Track path = pathOf(stack);
        return path == null ? 0 : path.ordinal();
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
     * The pill names itself by its stamped path (canon A25's core
     * pattern): "Body Meditation Pill" / "Ki Meditation Pill" /
     * "Spirit Meditation Pill", composed from the stamp over the base
     * lang name; an unknown or missing stamp keeps the plain name.
     *
     * @param stack the stack being named
     * @return the composed display name
     */
    @Override
    public Component getName(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        String path = tag != null ? tag.getString(TAG_PILL_PATH) : "";
        if (PATH_BODY.equals(path) || PATH_KI.equals(path)
                || PATH_SPIRIT.equals(path)) {
            return Component.literal(Character.toUpperCase(path.charAt(0))
                    + path.substring(1) + " ").append(super.getName(stack));
        }
        return super.getName(stack);
    }

    /**
     * The one effect instance a dose of this pill applies and its
     * tooltip lists (canon A49): the consume and the hover text both
     * build it from the same stamped path + {@link PillBoosts#dose},
     * so tooltip and applied effect can never disagree.
     *
     * @param path the stamped path the pill quickens
     * @param dose the dose the stack carries
     * @return the effect instance for the dose's duration
     */
    private static MobEffectInstance hudEffect(Track path, PillBoosts.Dose dose) {
        return new MobEffectInstance(Effects.pillFor(path).get(),
                (int) Math.min(dose.durationTicks(), Integer.MAX_VALUE));
    }

    /**
     * The pill lists its effect the way a vanilla potion does (canon
     * A49): effect name (+ amplifier if any) + duration, rendered by
     * the vanilla {@code PotionUtils.addPotionTooltip(List, List,
     * float)} list overload for identical styling - chosen over the
     * ItemStack overload because that one reads potion NBT ({@code
     * Potion}/{@code CustomPotionEffects}) our pill never carries.
     * An unstamped stack lists nothing (A24's silent-unstamped rule);
     * the senzu pill lists nothing until its restore effect lands (M6).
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
        PotionUtils.addPotionTooltip(
                List.of(hudEffect(path, PillBoosts.dose(stack))), tooltip, 1.0F);
    }

    /**
     * The stamped realm + grade lines (canons A24, A46.1, A47): this
     * pill's own path ladder renders them - every stamped pill row
     * shows {@code Realm: <name> (<n>)} plus the grade, an unstamped
     * stack stays silent.
     *
     * @param stack the stack being named
     * @param level the level
     * @param tooltip the tooltip being built
     * @param flag the tooltip flag
     */
    @Override
    public void appendHoverText(ItemStack stack, Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        StampedItem.appendRealmGrade(stack, path, tooltip);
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
        data.applyPillBoost(path, dose.multiplier(),
                level.getGameTime() + dose.durationTicks());
        // One dose, one HUD line: a previous path's pill effect dies
        // with the boost it was displaying (canon A30).
        for (Track other : Track.values()) {
            if (other != path) {
                player.removeEffect(Effects.pillFor(other).get());
            }
        }
        // Same tick value as the boost's expiry: the HUD timer and the
        // paid duration run down together (A30's display rule). The
        // config-bounded dose always fits an int effect duration.
        player.addEffect(hudEffect(path, dose));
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
