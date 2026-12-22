//? if forge {
package org.bitwisemadness.dragonminezcultivation.gametest;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraft.world.entity.player.Player;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.charslots.CharacterSlotProbe;
import org.bitwisemadness.dragonminezcultivation.charslots.CharacterSlotsInterop;
import org.bitwisemadness.dragonminezcultivation.charslots.CharacterSwitchReaction;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.meditation.SitGain;

/**
 * Character Slots interop (canon A117): the switch reaction's teardown,
 * the seen-character decision seam, and a live call against the real
 * {@code CharacterSlotService} (the mod is runtime-staged in the
 * GameTest graph, exactly as the pack runs it).
 *
 * <p>The ServerPlayer-bound half of the reaction (the forced sync push)
 * needs a connected client - the repo's runClient protocol proves it
 * live; these tests cover the state machine that must hold before any
 * client is involved. Keep the {@code expectedTests} count in
 * {@code build.forge.gradle} in sync with the total {@code @GameTest}
 * methods in this package, or the harness fails.</p>
 */
@GameTestHolder(DragonMineZCultivation.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CharacterSlotsGameTests {

    private CharacterSlotsGameTests() {
    }

    /**
     * The seen-character decision seam (canon A117): a first sighting
     * reacts, an unchanged sighting does not, and any character change
     * (empty -> id, id -> other id) reacts again - this is exactly the
     * shape the NameFormat-driven detector needs, including the fresh
     * account that creates its first character.
     */
    @GameTest(template = "empty")
    public static void charslots_note_character_detects_changes(
            GameTestHelper helper) {
        UUID account = UUID.randomUUID();
        Optional<UUID> none = Optional.empty();
        Optional<UUID> first = Optional.of(UUID.randomUUID());
        Optional<UUID> second = Optional.of(UUID.randomUUID());

        if (!CharacterSlotsInterop.noteCharacter(account, none)) {
            helper.fail("first sighting (no character) must react - it covers"
                    + " the listener-order case after a login restore");
        }
        if (CharacterSlotsInterop.noteCharacter(account, none)) {
            helper.fail("an unchanged no-character sighting must not react");
        }
        if (!CharacterSlotsInterop.noteCharacter(account, first)) {
            helper.fail("empty -> character must react (first character"
                    + " creation)");
        }
        if (CharacterSlotsInterop.noteCharacter(account, first)) {
            helper.fail("an unchanged character sighting must not react");
        }
        if (!CharacterSlotsInterop.noteCharacter(account, second)) {
            helper.fail("character -> other character must react (the switch"
                    + " itself)");
        }
        helper.succeed();
    }

    /**
     * The switch reaction's teardown (canon A117): the per-sit harvest
     * bank drops and the transient meditation stage resets - the two
     * pieces of state that would otherwise ride the same capability
     * instance across a character swap (the restored NBT never carries
     * a stage, and the sit bank is account-keyed).
     */
    @GameTest(template = "empty")
    public static void charslots_switch_teardown_resets_state(
            GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException(
                        "CultivationData missing"));
        UUID account = player.getUUID();

        SitGain.record(account, 12.5D);
        data.setMeditationStage(3);
        if (SitGain.of(account) <= 0.0D || data.meditationStage() != 3) {
            helper.fail("seed state must be visible before the teardown");
        }

        CharacterSwitchReaction.teardown(player);

        if (SitGain.of(account) != 0.0D) {
            helper.fail("the old character's sit bank must not survive the"
                    + " switch");
        }
        if (data.meditationStage() != -1) {
            helper.fail("the stale meditation stage must reset to none"
                    + " (-1)");
        }
        helper.succeed();
    }

    /**
     * Live API proof (canon A117): the real {@code CharacterSlotService}
     * is callable headless (the mod is runtime-staged, exactly as the
     * pack ships it) and a fresh account - one that never created a
     * character - resolves to no active character. A missing mod graph
     * or an unloadable API fails this test through the probe's own
     * classload, which the guard never hides.
     */
    @GameTest(template = "empty")
    public static void charslots_live_api_resolves_fresh_account(
            GameTestHelper helper) {
        UUID fresh = UUID.randomUUID();
        Optional<UUID> active = CharacterSlotProbe.activeCharacter(fresh,
                helper.getLevel().getServer());
        if (active.isPresent()) {
            helper.fail("a fresh account must resolve to no active"
                    + " character, got " + active.get());
        }
        helper.succeed();
    }
}
//?}
