//? if forge {
package org.bitwisemadness.dragonminezcultivation.block;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.ley.LeyInterop;
import org.bitwisemadness.dragonminezcultivation.registry.BlockEntities;
import org.bitwisemadness.dragonminezcultivation.registry.Items;
import org.bitwisemadness.dragonminezcultivation.registry.SpiritSpecies;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadderManager;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.spirit.HerbAccrualMath;
import org.bitwisemadness.dragonminezcultivation.spirit.HerbGrowthMath;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritRoll;
import org.bitwisemadness.dragonminezcultivation.spirit.SpiritStamps;

/**
 * The one block entity every spirit-stamped crop carries (issue #2 +
 * A97): blocks cannot carry NBT, so the carrier's ladder position
 * lives here from convert or place time until the harvest drop reads
 * it back - one position, one source of truth. A97 removed the grade
 * dimension: the stored position is a single RUNG on the realm-only
 * nine-rungs-per-realm walk ({@code realm = rung / 9 + 1}), and the
 * harvest item stamps the realm only.
 *
 * <p>Unstamped crops - every crop the mixin hosts by default - serialize no
 * position at all, which is what keeps the per-position chunk cost down.
 * Legacy saves carrying {@code realm_stage} + {@code grade} migrate on
 * load by their REALM half alone: the retired grade key is never
 * consulted (canon A41.2), so a migrated herb starts at its realm's
 * floor rung (FLAG: up to eight rungs of pre-migration sub-realm credit
 * are dropped with the grade axis).</p>
 */
public class SpiritHerbBlockEntity extends BlockEntity {

    /** Banked growth attempts toward the next age step (canon A54.1). */
    private static final String GROWTH_ATTEMPTS = "growth_attempts";
    /** Banked ley steps toward the next ladder rung (canon A54.2). */
    private static final String ACCRUAL_PROGRESS = "accrual_progress";
    /** The carrier's realm-only ladder position: {@code realm = rung / 9 + 1} (A97). */
    private static final String RUNG = "rung";

    private boolean stamped;
    private int rung;
    private String bloodlineClass = SpiritRoll.BLOODLINE_CLASSES.get(0);
    private float energyAmount;
    private float energyDensity;
    private int growthAttempts;
    private int accrualTicks;
    private float accrualProgress;

    public SpiritHerbBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntities.SPIRIT_HERB.get(), pos, state);
    }

    /**
     * Stores the roll the convert or place command made for this plant:
     * its realm+grade stamp decodes to the rung that position named
     * (A97 - the grade half seeds the offset, then lives only as the
     * rung).
     *
     * @param roll the resolved roll
     */
    public void stamp(SpiritRoll.Roll roll) {
        stamped = true;
        rung = HerbAccrualMath.rungOf(roll.realmStage(), roll.grade(),
                realmCap());
        bloodlineClass = roll.bloodlineClass();
        energyAmount = roll.energyAmount();
        energyDensity = roll.energyDensity();
        // A fresh stamp is a fresh plant: no banked growth or ley progress
        // outlives the roll it was stamped with.
        growthAttempts = 0;
        accrualTicks = 0;
        accrualProgress = 0.0F;
        setChanged();
    }

    /**
     * @return true once a convert or place command stamped this plant
     */
    public boolean isStamped() {
        return stamped;
    }

    /**
     * @return the stored roll, decoded from the rung - the realm the
     *     walk stands on, the grade half the position's decode still
     *     resolves (diagnostics and tests; never stamped onto an item)
     */
    public SpiritRoll.Roll roll() {
        int realm = HerbAccrualMath.realmAt(rung, realmCap());
        int grade = rung % HerbAccrualMath.RUNGS_PER_REALM + 1;
        return new SpiritRoll.Roll(grade, bloodlineClass, realm,
                energyAmount, energyDensity);
    }

    /**
     * One eligible growth attempt (canon A54.1 + A97): the herb
     * swallows attempts until its realm interval has passed, then lets
     * exactly one through to vanilla's own growth path - the stock light
     * check, chance roll and Forge grow events run untouched underneath,
     * so a higher realm simply matures slower (the retired grade
     * dimension contributes only its mean factor, folded into the
     * curve as a constant). This is the one
     * gate every growth seam consults: the grow-Pre listener (random
     * ticks) and the {@code growCrops} injection (bonemeal, canon A54.5)
     * both land here, and the config switch resolves with the policy.
     *
     * @return true when this attempt may advance the crop's age
     */
    public boolean growthGate() {
        if (!stamped || !CultivationConfig.herbGrowthEnabled()) {
            return true;
        }
        growthAttempts++;
        setChanged();
        if (growthAttempts < growthInterval()) {
            return false;
        }
        growthAttempts = 0;
        return true;
    }

    /**
     * @return the eligible growth attempts banked since the last window
     *         opened (read-only: the failure diagnostics name it, and a
     *         reading of zero after N attempts means the window opened)
     */
    public int growthAttempts() {
        return growthAttempts;
    }

    /**
     * The block entity ticker (canon A54.2): every stamped herb accrues
     * realm from the local ley field on its own cadence, the
     * site read going through {@link LeyInterop} on the server thread
     * this ticker runs on. Unstamped crops - every crop this block entity
     * hosts by default - return before any work, and an unreadable ley
     * (Sky absent, {@code ley.enabled=false}) pays nothing.
     *
     * @param level the level ticking this herb
     * @param pos this herb's position
     * @param state this herb's block state
     */
    public void serverTick(Level level, BlockPos pos, BlockState state) {
        if (!stamped || !CultivationConfig.herbAccrualEnabled()) {
            return;
        }
        int interval = CultivationConfig.herbAccrualIntervalTicks();
        accrualTicks++;
        if (accrualTicks < interval) {
            return;
        }
        accrualTicks = 0;
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        Optional<LeyInterop.SiteSample> site =
                LeyInterop.siteAt(serverLevel, pos);
        if (site.isEmpty()) {
            return;
        }
        accrue(HerbAccrualMath.rate(site.get().quantity(), site.get().purity(),
                new HerbAccrualMath.Curves(
                        CultivationConfig.herbAccrualBaseRate(),
                        CultivationConfig.herbAccrualQuantityExponent(),
                        CultivationConfig.herbAccrualPurityScale())));
    }

    /**
     * Banks accrued ley steps into the realm-only ladder (canon A54.2
     * + A97.1): whole rungs move the carrier one step up the
     * nine-rungs-per-realm walk - a rung fills inside the realm, nine
     * rungs step the realm up - and a carrier at the ceiling banks
     * nothing, so accrual is monotonic and never climbs past the
     * ladder's cap. The placeholder energy stamps re-derive from the
     * new realm so the harvest item and the presence layer keep
     * reading one truth (100 x realm, clamped at the ladder's top,
     * A97.3).
     *
     * @param rate the steps this read buys (0 or less banks nothing)
     * @return the ladder rungs this bank moved
     */
    public int accrue(double rate) {
        if (!stamped || !(rate > 0.0D) || !Double.isFinite(rate)) {
            return 0;
        }
        accrualProgress += (float) rate;
        int steps = 0;
        while (accrualProgress >= 1.0F) {
            int next = HerbAccrualMath.step(rung, realmCap());
            if (next == rung) {
                accrualProgress = 0.0F;
                break;
            }
            accrualProgress -= 1.0F;
            rung = next;
            SpiritRoll.Roll derived = SpiritRoll.deriveAt(
                    HerbAccrualMath.realmAt(rung, realmCap()),
                    rung % HerbAccrualMath.RUNGS_PER_REALM + 1,
                    bloodlineClass);
            energyAmount = derived.energyAmount();
            energyDensity = derived.energyDensity();
            steps++;
        }
        if (steps > 0) {
            setChanged();
        }
        return steps;
    }

    /**
     * @return the ley steps banked toward the next ladder rung (read-only:
     *         diagnostics, overlays and tests)
     */
    public float accrualProgress() {
        return accrualProgress;
    }

    /**
     * The harvest drop: this plant's spirit item carrying this plant's
     * stored stamps, so the material keeps what the block showed.
     *
     * @return the stamped spirit item, empty when unstamped or foreign
     */
    public ItemStack toItemStack() {
        Optional<String> species = speciesId();
        if (!stamped || species.isEmpty()) {
            return ItemStack.EMPTY;
        }
        Optional<Item> item = Items.spiritItem(species.get());
        if (item.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item.get());
        stack.setTag(SpiritStamps.withSpecies(roll(), species.get()));
        return stack;
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        boolean hasRung = tag.contains(RUNG);
        // Legacy detection reads realm_stage - a key the ladder still
        // owns. The retired GRADE key is never consulted (A41.2).
        boolean legacy = tag.contains(SpiritStamps.REALM_STAGE);
        if (!hasRung && !legacy) {
            return;
        }
        stamped = true;
        if (hasRung) {
            rung = tag.getInt(RUNG);
        } else {
            // A97 migration: the realm half seeds the floor rung of
            // that realm - sub-realm credit lived in the retired grade
            // key and is dropped with it (FLAG, owner-accepted).
            rung = (Math.max(1, tag.getInt(SpiritStamps.REALM_STAGE)) - 1)
                    * HerbAccrualMath.RUNGS_PER_REALM;
        }
        bloodlineClass = tag.getString(SpiritStamps.BLOODLINE_CLASS);
        energyAmount = tag.getFloat(SpiritStamps.ENERGY_AMOUNT);
        energyDensity = tag.getFloat(SpiritStamps.ENERGY_DENSITY);
        growthAttempts = Math.max(0, tag.getInt(GROWTH_ATTEMPTS));
        accrualProgress = Math.max(0.0F, tag.getFloat(ACCRUAL_PROGRESS));
        rung = Math.min(Math.max(0, rung),
                HerbAccrualMath.rungCeiling(realmCap()));
        if (!SpiritRoll.isBloodlineClass(bloodlineClass)) {
            bloodlineClass = SpiritRoll.BLOODLINE_CLASSES.get(0);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        // An unstamped crop writes no roll: the default load state is exactly
        // what it already is, so the fields would only grow every chunk file.
        if (!stamped) {
            return;
        }
        tag.putInt(RUNG, rung);
        tag.putString(SpiritStamps.BLOODLINE_CLASS, bloodlineClass);
        tag.putFloat(SpiritStamps.ENERGY_AMOUNT, energyAmount);
        tag.putFloat(SpiritStamps.ENERGY_DENSITY, energyDensity);
        tag.putInt(GROWTH_ATTEMPTS, growthAttempts);
        tag.putFloat(ACCRUAL_PROGRESS, accrualProgress);
    }

    /**
     * The realm ceiling the accrual climbs to: the loaded energy ladder's
     * tier count (canon A20), falling back to the pure math's constant
     * while no ladder has loaded. A103.1: {@link HerbAccrualMath} clamps
     * whatever this returns into the mortal band, so the walk tops out
     * at realm 9 either way.
     *
     * @return the highest realm a step may reach
     */
    private static int realmCap() {
        return RealmLadderManager.INSTANCE.ladder(Track.ENERGY)
                .map(ladder -> ladder.tiers().size())
                .orElse(HerbAccrualMath.FALLBACK_REALM_CAP);
    }

    /**
     * @return how many eligible growth attempts one age step costs at
     *         this herb's realm (canon A54.1's curve, A97's mean-fold:
     *         the retired grade dimension contributes its mean factor
     *         as a constant)
     */
    private int growthInterval() {
        return HerbGrowthMath.interval(
                HerbAccrualMath.realmAt(rung, realmCap()),
                new HerbGrowthMath.Curves(
                        CultivationConfig.herbGrowthIntervalBase(),
                        CultivationConfig.herbGrowthPerRealm(),
                        CultivationConfig.herbGrowthPerGrade()));
    }

    /**
     * @return the species this crop's spirit form carries, empty when the
     *         block mirrors no registered species
     */
    private Optional<String> speciesId() {
        ResourceLocation blockId = ForgeRegistries.BLOCKS.getKey(getBlockState().getBlock());
        return blockId == null ? Optional.empty()
                : SpiritSpecies.bySourceBlock(blockId).map(SpiritSpecies.Entry::id);
    }
}
//?}
