//? if forge {
package org.bitwisemadness.dragonminezcultivation.pills;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.registry.Effects;

/**
 * A meditation pill (canon A11, A30): right-click use swallows exactly
 * one pill - stack size respected, creative exempt - stamps a
 * temporary boost of this pill's path on the taker's {@link
 * CultivationData}, and applies that path's mob effect for the same
 * tick duration: the vanilla effect HUD (icon + timer) is the
 * player-facing line, no chat. No food bar, no nutrition.
 *
 * <p>With {@code pills.enabled = false} the use passes through untouched
 * and the pill is never consumed. The feedback is stock: an eating
 * sound and a glow puff.</p>
 */
public final class PillItem extends Item {

    private final Track path;

    /**
     * @param path the cultivation path this pill quickens
     */
    public PillItem(Track path) {
        super(new Item.Properties().stacksTo(64));
        this.path = path;
    }

    /**
     * @return the cultivation path this pill quickens
     */
    public Track path() {
        return path;
    }

    /** One swallow: apply the dose and the HUD effect, then eat. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player,
                                                  InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!CultivationConfig.pillsEnabled()) {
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
        player.addEffect(new MobEffectInstance(Effects.pillFor(path).get(),
                (int) Math.min(dose.durationTicks(), Integer.MAX_VALUE)));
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
