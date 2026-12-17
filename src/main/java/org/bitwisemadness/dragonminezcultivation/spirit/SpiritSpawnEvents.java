//? if forge {
package org.bitwisemadness.dragonminezcultivation.spirit;

import java.util.Optional;
import java.util.Random;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.ley.LeyInterop;

/**
 * The natural-spawn promotion roll (canon A51): a natural animal spawn
 * promotes to a spirit beast on a chance the local ley field's quantity
 * and purity scale, reading Sky's Ley Lines through {@link LeyInterop}.
 * Command, spawner and loaded entities never roll, and an already
 * promoted beast is never re-rolled.
 */
public final class SpiritSpawnEvents {

    private SpiritSpawnEvents() {
    }

    /**
     * The finalize-spawn hook: only natural spawns on the server level
     * roll, and the promotion lands before vanilla finishes initializing
     * the mob (the tag and stamps do not touch that path).
     *
     * @param event the spawn being finalized
     */
    public static void onFinalizeSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (event.getSpawnType() != MobSpawnType.NATURAL
                || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Mob mob = event.getEntity();
        if (!(mob instanceof Animal)
                || mob.getTags().contains(SpiritBeast.TAG)) {
            return;
        }
        SpiritSpawnMath.Factors factors = factors(level, mob);
        double chance = SpiritSpawnMath.beastChance(
                CultivationConfig.leySpawnBeastChance(), factors);
        if (!(chance > 0.0D)) {
            return;
        }
        RandomSource random = event.getLevel().getRandom();
        if (random.nextFloat() >= chance) {
            return;
        }
        SpiritBeast.promote(mob,
                SpiritRoll.roll(null, null, new Random(random.nextLong())));
    }

    /**
     * The spawn site's factors: the ley read at the animal's feet, or
     * the configured fallback when ley is unreadable.
     *
     * @param level the level spawning in
     * @param mob the animal about to spawn
     * @return the factors the chance scales by
     */
    private static SpiritSpawnMath.Factors factors(ServerLevel level,
                                                   Mob mob) {
        Optional<LeyInterop.SiteSample> site =
                LeyInterop.siteAt(level, mob.blockPosition());
        SpiritSpawnMath.Curves curves = new SpiritSpawnMath.Curves(
                CultivationConfig.leySpawnQuantityExponent(),
                CultivationConfig.leySpawnPurityScale());
        double quantity = site.map(LeyInterop.SiteSample::quantity)
                .orElse(0.0D);
        double purity = site.map(LeyInterop.SiteSample::purity).orElse(0.0D);
        return SpiritSpawnMath.factors(site.isPresent(), quantity, purity,
                CultivationConfig.leySpawnStockFallback(), curves);
    }
}
//?}
