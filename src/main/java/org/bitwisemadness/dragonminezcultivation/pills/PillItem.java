//? if forge {
package org.bitwisemadness.dragonminezcultivation.pills;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * A meditation pill (canon A11): right-click use swallows exactly one
 * pill - stack size respected, creative exempt - and stamps a
 * temporary boost of this pill's path on the taker's {@link
 * CultivationData}. No food bar, no nutrition: pills are not food.
 *
 * <p>With {@code pills.enabled = false} the use passes through untouched
 * and the pill is never consumed. The feedback is stock: an eating
 * sound, a glow puff and the use message.</p>
 */
public final class PillItem extends Item {

    /** The lang key of the use message. */
    public static final String MESSAGE_KEY =
            "message.dragonminez_cultivation.pill.used";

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

    /** One swallow: apply the dose, then eat the pill. */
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
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        feedback(level, player, dose);
        return InteractionResultHolder.success(stack);
    }

    /**
     * The consumption feedback: stock eating sound, a glow puff, and
     * the use message to players that carry a connection (mock and
     * fake players have none).
     *
     * @param level the server level the pill was swallowed on
     * @param player the taker
     * @param dose the dose that was applied
     */
    private void feedback(Level level, Player player, PillBoosts.Dose dose) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.5F,
                level.random.nextFloat() * 0.1F + 0.95F);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.GLOW, player.getX(),
                    player.getY() + 1.0D, player.getZ(), 12,
                    0.25D, 0.4D, 0.25D, 0.02D);
        }
        if (player instanceof ServerPlayer serverPlayer
                && serverPlayer.connection != null) {
            int percent = (int) Math.round((dose.multiplier() - 1.0D) * 100.0D);
            int seconds = (int) Math.ceil(dose.durationTicks() / 20.0D);
            serverPlayer.sendSystemMessage(Component.translatable(MESSAGE_KEY,
                    Component.translatable(path.labelKey()), percent, seconds));
        }
    }
}
//?}
