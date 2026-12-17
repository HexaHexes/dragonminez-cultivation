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
 * The one block entity every spirit-stamped crop carries (issue #2): blocks
 * cannot carry NBT, so the grade roll lives here from convert or place time
 * until the harvest drop reads it back - one roll, one source of truth.
 *
 * <p>Unstamped crops - every crop the mixin hosts by default - serialize no
 * roll at all, which is what keeps the per-position chunk cost down.</p>
 */
public class SpiritHerbBlockEntity extends BlockEntity {

    /** Banked growth attempts toward the next age step (canon A54.1). */
    private static final String GROWTH_ATTEMPTS = "growth_attempts";
    /** Banked ley steps toward the next ladder rung (canon A54.2). */
    private static final String ACCRUAL_PROGRESS = "accrual_progress";

    private boolean stamped;
    private int grade = SpiritRoll.MIN_GRADE;
    private String bloodlineClass = SpiritRoll.BLOODLINE_CLASSES.get(0);
    private int realmStage = SpiritRoll.MIN_GRADE;
    private float energyAmount;
    private float energyDensity;
    private int growthAttempts;
    private int accrualTicks;
    private float accrualProgress;

    public SpiritHerbBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntities.SPIRIT_HERB.get(), pos, state);
    }

    /**
     * Stores the roll the convert or place command made for this plant.
     *
     * @param roll the resolved grade and class
     */
    public void stamp(SpiritRoll.Roll roll) {
        stamped = true;
        grade = roll.grade();
        bloodlineClass = roll.bloodlineClass();
        realmStage = roll.realmStage();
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
     * @return the stored roll, exactly as it was stamped
     */
    public SpiritRoll.Roll roll() {
        return new SpiritRoll.Roll(grade, bloodlineClass, realmStage,
                energyAmount, energyDensity);
    }

    /**
     * One eligible growth attempt (canon A54.1): the herb swallows
     * attempts until its realm-and-grade interval has passed, then lets
     * exactly one through to vanilla's own growth path - the stock light
     * check, chance roll and Forge grow events run untouched underneath,
     * so a higher realm or grade simply matures slower. This is the one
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
     * realm and grade from the local ley field on its own cadence, the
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
     * Banks accrued ley steps into the joint realm/grade ladder (canon
     * A54.2): whole rungs move the carrier one step - grades fill first,
     * then the realm steps up - and a carrier at both ceilings banks
     * nothing, so accrual is monotonic and never climbs past the ladder's
     * cap. The placeholder energy stamps re-derive from the new grade so
     * the harvest item and the presence layer keep reading one truth.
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
            HerbAccrualMath.Ladder next = HerbAccrualMath.step(
                    realmStage, grade, realmCap(), SpiritRoll.MAX_GRADE);
            if (next.realm() == realmStage && next.grade() == grade) {
                accrualProgress = 0.0F;
                break;
            }
            accrualProgress -= 1.0F;
            realmStage = next.realm();
            grade = next.grade();
            SpiritRoll.Roll derived = SpiritRoll.deriveAt(
                    realmStage, grade, bloodlineClass);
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
        if (!tag.contains(SpiritStamps.GRADE)) {
            return;
        }
        stamped = true;
        grade = tag.getInt(SpiritStamps.GRADE);
        bloodlineClass = tag.getString(SpiritStamps.BLOODLINE_CLASS);
        realmStage = tag.getInt(SpiritStamps.REALM_STAGE);
        energyAmount = tag.getFloat(SpiritStamps.ENERGY_AMOUNT);
        energyDensity = tag.getFloat(SpiritStamps.ENERGY_DENSITY);
        growthAttempts = Math.max(0, tag.getInt(GROWTH_ATTEMPTS));
        accrualProgress = Math.max(0.0F, tag.getFloat(ACCRUAL_PROGRESS));
        if (!SpiritRoll.isGrade(grade)) {
            grade = SpiritRoll.MIN_GRADE;
        }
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
        tag.putInt(SpiritStamps.GRADE, grade);
        tag.putString(SpiritStamps.BLOODLINE_CLASS, bloodlineClass);
        tag.putInt(SpiritStamps.REALM_STAGE, realmStage);
        tag.putFloat(SpiritStamps.ENERGY_AMOUNT, energyAmount);
        tag.putFloat(SpiritStamps.ENERGY_DENSITY, energyDensity);
        tag.putInt(GROWTH_ATTEMPTS, growthAttempts);
        tag.putFloat(ACCRUAL_PROGRESS, accrualProgress);
    }

    /**
     * The realm ceiling the accrual climbs to: the loaded energy ladder's
     * tier count (canon A20's twelve realms), falling back to the pure
     * math's constant while no ladder has loaded.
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
     *         this herb's realm and grade (canon A54.1's curve)
     */
    private int growthInterval() {
        return HerbGrowthMath.interval(realmStage, grade,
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
