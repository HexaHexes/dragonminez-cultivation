//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import java.util.ArrayList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.bitwisemadness.dragonminezcultivation.pills.PillBoosts;
import org.bitwisemadness.dragonminezcultivation.pills.PillItem;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.registry.Effects;
import org.bitwisemadness.dragonminezcultivation.registry.Items;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.bitwisemadness.dragonminezcultivation.meditation.MeditationYield;

/**
 * Pills: consume boosts, path and expiry matching, and the
 * scaling bounds.
 *
 * <p>Keep the {@code expectedTests} count in
 * {@code build.forge.gradle} in sync with the total number of
 * {@code @GameTest} methods in this package, or the harness fails.
 * </p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PillGameTests {

    private PillGameTests() {
    }

    /**
     * Deep variant for composed lines (canon A49): the vanilla potion
     * tooltip wraps the effect key inside {@code potion.withDuration},
     * so the search walks siblings and translatable args too.
     *
     * @param component the component tree being searched
     * @param key the translation key to look for
     * @return whether the tree carries the key anywhere
     */
    private static boolean treeHasKey(Component component, String key) {
        if (component.getContents() instanceof TranslatableContents contents) {
            if (key.equals(contents.getKey())) {
                return true;
            }
            for (Object arg : contents.getArgs()) {
                if (arg instanceof Component child && treeHasKey(child, key)) {
                    return true;
                }
            }
        }
        for (Component sibling : component.getSiblings()) {
            if (treeHasKey(sibling, key)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Swallowing a pill (canon A11, A30, A41): exactly one pill leaves
     * the stack, the taker gains a boost of the path the SINGLE pill
     * item's {@code pill_path} stamp names - body, ki and spirit each
     * land their own path off the one registry item - the path's mob
     * effect carries the dose duration as its HUD timer, the display
     * name composes from the same stamp (A25), and the use is refused
     * only when the pills config is off or the path stamp is missing.
     */
    @GameTest(template = "empty")
    public static void pill_consume_grants_matching_boost(GameTestHelper helper) {
        // A25/A41: the name composes from the stamp; the plain row
        // keeps the base "Meditation Pill".
        if (!"Meditation Pill (§cBody§r)".equals(
                pathPill(Track.PHYSICAL).getHoverName().getString())
                || !"Meditation Pill (§bKi§r)".equals(
                pathPill(Track.ENERGY).getHoverName().getString())
                || !"Meditation Pill".equals(
                new ItemStack(Items.PILL.get()).getHoverName().getString())) {
            throw new IllegalStateException("pill names must compose from"
                    + " pill_path");
        }
        // A53/A53.1: the type axis is semantic family data, outside
        // the model chain - its ordinal resolves the four families
        // (0-3), defaults to meditation unstamped; path feeds texture.
        if (PillItem.typeOf(new ItemStack(Items.PILL.get())) != null
                || PillItem.typeOrdinal(new ItemStack(Items.PILL.get())) != 0
                || PillItem.typeOrdinal(
                        typePill(PillItem.TYPE_NOURISHMENT)) != 1
                || PillItem.typeOrdinal(typePill(PillItem.TYPE_SENZU)) != 2
                || PillItem.typeOrdinal(
                        typePill(PillItem.TYPE_TEMPORARY_BUFF)) != 3
                || PillItem.typeOf(typePill(PillItem.TYPE_SENZU)) == null) {
            throw new IllegalStateException("pill_type must resolve the"
                    + " texture ordinal with a meditation default");
        }
        // A56: the pairing table - each (path, type) pair resolves its
        // own effect, an absent type defaults to meditation, and the
        // senzu pair and a null path stay inert (M6).
        for (Track path : Track.values()) {
            Object meditation = Effects.pillEffect(
                    path, PillItem.TYPE_MEDITATION);
            Object nourishment = Effects.pillEffect(
                    path, PillItem.TYPE_NOURISHMENT);
            Object temporary = Effects.pillEffect(
                    path, PillItem.TYPE_TEMPORARY_BUFF);
            if (meditation == null || nourishment == null
                    || temporary == null || meditation == nourishment
                    || meditation == temporary || nourishment == temporary
                    || Effects.pillEffect(path, PillItem.TYPE_SENZU) != null
                    || Effects.pillEffect(path, null) != meditation) {
                throw new IllegalStateException("the (path, type) pairing"
                        + " table must resolve one effect per pair with a"
                        + " meditation default, got " + path);
            }
        }
        if (Effects.pillEffect(null, PillItem.TYPE_MEDITATION) != null) {
            throw new IllegalStateException(
                    "a null path must stay inert (canon A56)");
        }
        // A49 + A56: a stamped pill lists its PAIRED effect the way a
        // vanilla potion does - the same (path, type) pair the consume
        // applies, built from the same dose - and unstamped lists none.
        List<Component> effectLines = new ArrayList<>();
        ItemStack stampedKi = pathPill(Track.ENERGY);
        stampedKi.getItem().appendHoverText(stampedKi, helper.getLevel(),
                effectLines, TooltipFlag.NORMAL);
        boolean effectListed = false;
        for (Component line : effectLines) {
            effectListed |= treeHasKey(line, Effects.pillEffect(
                    Track.ENERGY, PillItem.TYPE_MEDITATION)
                    .get().getDescriptionId());
        }
        if (!effectListed) {
            throw new IllegalStateException("a stamped pill must list its"
                    + " effect like a vanilla potion, got " + effectLines);
        }
        // A56: the pair swaps with the type stamp - a ki nourishment
        // pill lists pill_nourishment_ki, never the meditation pair.
        effectLines.clear();
        ItemStack nourishment = pathPill(Track.ENERGY);
        nourishment.getOrCreateTag().putString(PillItem.TAG_PILL_TYPE,
                PillItem.TYPE_NOURISHMENT);
        nourishment.getItem().appendHoverText(nourishment, helper.getLevel(),
                effectLines, TooltipFlag.NORMAL);
        boolean pairedListed = false;
        for (Component line : effectLines) {
            pairedListed |= treeHasKey(line, Effects.pillEffect(
                    Track.ENERGY, PillItem.TYPE_NOURISHMENT)
                    .get().getDescriptionId());
        }
        if (!pairedListed) {
            throw new IllegalStateException("a nourishment pill must list its"
                    + " paired effect, got " + effectLines);
        }
        effectLines.clear();
        ItemStack unstampedPill = new ItemStack(Items.PILL.get());
        unstampedPill.getItem().appendHoverText(unstampedPill,
                helper.getLevel(), effectLines, TooltipFlag.NORMAL);
        if (!effectLines.isEmpty()) {
            throw new IllegalStateException("an unstamped pill must list"
                    + " nothing (A24), got " + effectLines);
        }
        assertConsume(helper, Track.PHYSICAL, PillItem.TYPE_MEDITATION);
        assertConsume(helper, Track.ENERGY, PillItem.TYPE_MEDITATION);
        assertConsume(helper, Track.SPIRITUAL, PillItem.TYPE_MEDITATION);
        // A56: a nourishment-stamped pill applies ITS pair, not the
        // meditation one - same dose math, different effect identity.
        assertConsume(helper, Track.ENERGY, PillItem.TYPE_NOURISHMENT);
        // A second pill replaces both the boost and the HUD line: the
        // superseded path's effect must not linger (canon A30).
        Player switcher = helper.makeMockPlayer();
        CultivationData switchData = switcher
                .getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
        ItemStack bodyPill = pathPill(Track.PHYSICAL);
        switcher.setItemInHand(InteractionHand.MAIN_HAND, bodyPill);
        bodyPill.getItem().use(helper.getLevel(), switcher,
                InteractionHand.MAIN_HAND);
        ItemStack kiPill = pathPill(Track.ENERGY);
        switcher.setItemInHand(InteractionHand.MAIN_HAND, kiPill);
        kiPill.getItem().use(helper.getLevel(), switcher,
                InteractionHand.MAIN_HAND);
        if (switcher.getEffect(Effects.pillEffect(Track.PHYSICAL,
                        PillItem.TYPE_MEDITATION).get()) != null
                || switcher.getEffect(Effects.pillEffect(Track.ENERGY,
                        PillItem.TYPE_MEDITATION).get()) == null) {
            throw new IllegalStateException("the ki pill must replace the body"
                    + " pill's HUD line");
        }
        CultivationData.PillBoost switched = switchData.pillBoost(
                helper.getLevel().getGameTime());
        if (switched == null || switched.path() != Track.ENERGY) {
            throw new IllegalStateException("the ki pill must replace the boost,"
                    + " got " + switched);
        }
        // A41: without a path stamp there is nothing to quicken - the
        // plain registry row passes through untouched and stays held.
        Player bare = helper.makeMockPlayer();
        ItemStack plain = new ItemStack(Items.PILL.get());
        plain.setCount(2);
        bare.setItemInHand(InteractionHand.MAIN_HAND, plain);
        InteractionResultHolder<ItemStack> refused = plain.getItem().use(
                helper.getLevel(), bare, InteractionHand.MAIN_HAND);
        if (refused.getResult() == InteractionResult.SUCCESS
                || bare.getItemInHand(InteractionHand.MAIN_HAND).getCount()
                        != 2) {
            throw new IllegalStateException("an unstamped pill must pass"
                    + " through unclaimed, got " + refused.getResult());
        }
        helper.succeed();
    }

    /**
     * Path match (canon A11): the boost scales only a focus on ITS
     * path - every other path's focus pays the unscaled yield - and
     * research, form and held-item spirit foci belong to the spirit
     * path alone.
     */
    @GameTest(template = "empty")
    public static void pill_boost_path_match(GameTestHelper helper) {
        CultivationData data = pillData(helper);
        long now = helper.getLevel().getGameTime();
        double base = 4.0D;
        data.applyPillBoost(Track.PHYSICAL, 2.0D, now + 6000L);
        assertBoosted(data, base, "realm:physical", 8.0D, now);
        assertBoosted(data, base, "aspect:str", 8.0D, now);
        assertBoosted(data, base, "realm:energy", 4.0D, now);
        assertBoosted(data, base, "aspect:ene", 4.0D, now);
        assertBoosted(data, base, "research:pills", 4.0D, now);
        assertBoosted(data, base, "form", 4.0D, now);
        data.applyPillBoost(Track.ENERGY, 1.5D, now + 6000L);
        assertBoosted(data, base, "realm:energy", 6.0D, now);
        assertBoosted(data, base, "aspect:ki_purity", 6.0D, now);
        assertBoosted(data, base, "realm:physical", 4.0D, now);
        assertBoosted(data, base, "research:pills", 4.0D, now);
        data.applyPillBoost(Track.SPIRITUAL, 3.0D, now + 6000L);
        assertBoosted(data, base, "realm:spiritual", 12.0D, now);
        assertBoosted(data, base, "research:pills", 12.0D, now);
        assertBoosted(data, base, "form", 12.0D, now);
        assertBoosted(data, base, "realm:energy", 4.0D, now);
        assertBoosted(data, base, "aspect:vit", 4.0D, now);
        helper.succeed();
    }

    /**
     * Expiry (canon A11): the boost pays right up to its expiry game
     * time, reads as none at it, and the cleanup is owed - while an
     * unexpired boost survives the save/load round trip and one that
     * expired while offline pays nothing on the way back in.
     */
    @GameTest(template = "empty")
    public static void pill_boost_expiry(GameTestHelper helper) {
        CultivationData data = pillData(helper);
        MeditationYield.Focus ki = MeditationYield.parseFocus("realm:energy");
        data.applyPillBoost(Track.ENERGY, 2.0D, 1000L);
        data.clearDirty();
        if (Math.abs(PillBoosts.boosted(4.0D, data, ki, 999L) - 8.0D) > 1.0E-9D) {
            throw new IllegalStateException("the boost must pay before its expiry");
        }
        if (Math.abs(PillBoosts.boosted(4.0D, data, ki, 1000L) - 4.0D) > 1.0E-9D) {
            throw new IllegalStateException("an expired boost must not scale the yield");
        }
        if (data.pillBoost(1000L) != null || !data.pillPathId().isEmpty()
                || !data.isDirty()) {
            throw new IllegalStateException("the expired boost must be cleared and"
                    + " owed a sync");
        }
        data.applyPillBoost(Track.PHYSICAL, 1.5D, 5000L);
        CultivationData rejoined = new CultivationData();
        rejoined.load(data.save());
        CultivationData.PillBoost restored = rejoined.pillBoost(4999L);
        if (restored == null || restored.path() != Track.PHYSICAL
                || Math.abs(restored.multiplier() - 1.5D) > 1.0E-9D) {
            throw new IllegalStateException("an unexpired boost must survive the"
                    + " NBT round trip, got " + restored);
        }
        if (rejoined.pillBoost(5000L) != null || !rejoined.pillPathId().isEmpty()) {
            throw new IllegalStateException("a boost that expired while offline"
                    + " must read as none");
        }
        helper.succeed();
    }

    /**
     * Scaling bounds (canon A11): an unstamped pill reads exactly the
     * base duration and neutral-purity potency, both curves rise with
     * their stamps, and every stamp clamps inside the config caps.
     */
    @GameTest(template = "empty")
    public static void pill_scaling_bounds(GameTestHelper helper) {
        long baseTicks = Math.round(
                CultivationConfig.pillsBaseDurationSeconds() * 20.0D);
        PillBoosts.Dose plain = PillBoosts.dose(new ItemStack(Items.PILL.get()));
        if (plain.durationTicks() != baseTicks) {
            throw new IllegalStateException("an unstamped pill must last exactly"
                    + " the base duration, got " + plain.durationTicks());
        }
        double neutral = 1.0D + CultivationConfig.pillsBasePotency();
        if (Math.abs(plain.multiplier() - neutral) > 1.0E-9D) {
            throw new IllegalStateException("an unstamped pill must carry the"
                    + " neutral-purity potency, got " + plain.multiplier());
        }
        PillBoosts.Dose realmOne = PillBoosts.dose(
                GameTestUtil.stampedInt(Items.PILL.get(), PillBoosts.TAG_PILL_REALM, 1));
        PillBoosts.Dose realmHigh = PillBoosts.dose(
                GameTestUtil.stampedInt(Items.PILL.get(), PillBoosts.TAG_PILL_REALM, 1000));
        if (realmOne.durationTicks() <= plain.durationTicks()
                || realmHigh.durationTicks() < realmOne.durationTicks()) {
            throw new IllegalStateException("duration must rise with the realm stamp");
        }
        if (realmHigh.durationTicks() > Math.round(
                CultivationConfig.pillsMaxDurationSeconds() * 20.0D)) {
            throw new IllegalStateException("duration must respect the ceiling, got "
                    + realmHigh.durationTicks());
        }
        PillBoosts.Dose gradeOne = PillBoosts.dose(
                GameTestUtil.stampedInt(Items.PILL.get(), PillBoosts.TAG_GRADE, 1));
        PillBoosts.Dose gradeHigh = PillBoosts.dose(
                GameTestUtil.stampedInt(Items.PILL.get(), PillBoosts.TAG_GRADE, 1000));
        PillBoosts.Dose pure = PillBoosts.dose(
                stampedFloat(Items.PILL.get(), PillBoosts.TAG_PURITY, 5.0F));
        PillBoosts.Dose foul = PillBoosts.dose(
                stampedFloat(Items.PILL.get(), PillBoosts.TAG_PURITY, -1.0F));
        if (gradeOne.multiplier() <= plain.multiplier()
                || gradeHigh.multiplier() < gradeOne.multiplier()
                || pure.multiplier() <= foul.multiplier()) {
            throw new IllegalStateException("potency must rise with grade and purity");
        }
        if (plain.multiplier() < 1.0D
                || gradeHigh.multiplier()
                        > CultivationConfig.pillsMaxPotencyMultiplier()) {
            throw new IllegalStateException("potency must stay inside 1 and the"
                    + " configured ceiling, got " + gradeHigh.multiplier());
        }
        helper.succeed();
    }

    /**
     * One meditation pill stamped with its path (canon A41): the
     * single pill item takes its identity from {@code pill_path}.
     *
     * @param path the path the pill must quicken
     * @return a stamped pill stack
     */
    private static ItemStack pathPill(Track path) {
        ItemStack stack = new ItemStack(Items.PILL.get());
        stack.getOrCreateTag().putString(PillItem.TAG_PILL_PATH,
                PillItem.pathId(path));
        return stack;
    }

    /**
     * One pill stamped with its family type (canons A53/A53.1): the
     * semantic family data, independent of the path.
     *
     * @param type the {@code pill_type} value
     * @return a stamped pill stack
     */
    private static ItemStack typePill(String type) {
        ItemStack stack = new ItemStack(Items.PILL.get());
        stack.getOrCreateTag().putString(PillItem.TAG_PILL_TYPE, type);
        return stack;
    }

    /**
     * One swallow: the pill applies its paired boost and that (path,
     * pill_type) pair's mob effect for the dose's duration, eats
     * exactly one item off the stack, and the result is never a
     * pass-through (canons A41 + A56).
     *
     * @param helper the running test
     * @param expected the path that pill must boost
     * @param type the pill family the pair resolves through
     */
    private static void assertConsume(GameTestHelper helper, Track expected,
                                      String type) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
        if (data.pillBoost(helper.getLevel().getGameTime()) != null) {
            throw new IllegalStateException("a fresh state carries no pill boost");
        }
        ItemStack held = pathPill(expected);
        held.getOrCreateTag().putString(PillItem.TAG_PILL_TYPE, type);
        held.setCount(3);
        PillBoosts.Dose dose = PillBoosts.dose(held);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        InteractionResultHolder<ItemStack> result = held.getItem().use(
                helper.getLevel(), player, InteractionHand.MAIN_HAND);
        if (result.getResult() != InteractionResult.SUCCESS) {
            throw new IllegalStateException("a pill use must succeed, got "
                    + result.getResult());
        }
        ItemStack after = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (after.getCount() != 2) {
            throw new IllegalStateException("one pill must be swallowed, got "
                    + after.getCount());
        }
        CultivationData.PillBoost boost = data.pillBoost(
                helper.getLevel().getGameTime());
        if (boost == null || boost.path() != expected) {
            throw new IllegalStateException("the pill must boost " + expected
                    + ", got " + boost);
        }
        if (boost.multiplier() < 1.0D
                || boost.expiresAt() <= helper.getLevel().getGameTime()) {
            throw new IllegalStateException("the boost must carry a live dose, got "
                    + boost);
        }
        // Canons A30 + A56: the mob effect is the player-facing line -
        // its identity is the (path, type) pair, duration = the dose.
        MobEffect applied = Effects.pillEffect(expected, type).get();
        MobEffectInstance effect = player.getEffect(applied);
        if (effect == null || effect.getAmplifier() != 0
                || effect.getDuration() != dose.durationTicks()) {
            throw new IllegalStateException("the pill must apply its paired"
                    + " effect for the dose duration, got " + effect);
        }
        // One dose, one HUD line across the whole pairing table: no
        // other pair (path x type) may linger on the taker.
        for (Track other : Track.values()) {
            for (String otherType : new String[] { PillItem.TYPE_MEDITATION,
                    PillItem.TYPE_NOURISHMENT,
                    PillItem.TYPE_TEMPORARY_BUFF }) {
                MobEffect pair = Effects.pillEffect(other, otherType).get();
                if (pair != applied && player.getEffect(pair) != null) {
                    throw new IllegalStateException("only the swallowed"
                            + " pair's effect may be active, "
                            + other + "/" + otherType + " leaked");
                }
            }
        }
    }

    /**
     * Asserts one focus's yield at the pill seam.
     *
     * @param data the sitter's state (carries the boost)
     * @param base the unscaled yield
     * @param focusId the focus the cycle pays
     * @param expected the yield that must be paid
     * @param now the current game time
     */
    private static void assertBoosted(CultivationData data, double base,
                                      String focusId, double expected, long now) {
        double got = PillBoosts.boosted(base, data,
                MeditationYield.parseFocus(focusId), now);
        if (Math.abs(got - expected) > 1.0E-9D) {
            throw new IllegalStateException("focus '" + focusId + "' must pay "
                    + expected + ", got " + got);
        }
    }

    /**
     * @param helper the running test
     * @return the mock player's cultivation state
     */
    private static CultivationData pillData(GameTestHelper helper) {
        return helper.makeMockPlayer().getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("CultivationData missing"));
    }

    /**
     * @param item the pill item
     * @param key the float stamp key
     * @param value the stamped value
     * @return a one-count stack carrying that stamp
     */
    private static ItemStack stampedFloat(Item item, String key, float value) {
        ItemStack stack = new ItemStack(item);
        stack.getOrCreateTag().putFloat(key, value);
        return stack;
    }
}
//?}
