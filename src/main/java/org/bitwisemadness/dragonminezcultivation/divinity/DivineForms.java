//? if forge {
package org.bitwisemadness.dragonminezcultivation.divinity;

import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.config.FormConfig;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.util.TransformationsHelper;
import com.dragonminez.server.storage.StorageManager;
import java.util.Locale;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.ModList;

/**
 * Canon A93's definition seam: divinity IS having a divine form
 * unlocked (DMZ/Sparking's own form-unlock state), read fresh on
 * every question - the pre-A93 stored flag never decides it.
 *
 * <p>The read walks the holder's race form groups
 * ({@link ConfigManager#getAllFormsForRace}) and asks DMZ's own
 * unlock oracle, {@link TransformationsHelper#getUnlockedForms},
 * for each group whose {@code formType} names the divine band
 * (contains "god" or "divine" - the shipped set is
 * {@code godforms} across every race, plus Sparking's
 * {@code evildivineforms}; see {@link #isDivineFormType}). A non-
 * empty unlocked list means at least one divine form the player can
 * actually transform into - the same list DMZ's radial and skills
 * menus present as "unlocked".</p>
 *
 * <p>The walk is a handful of map lookups and integer skill-level
 * compares (the shipped god groups carry three to five forms with
 * {@code unlockOnSkillLevel >= 1} and no mastery requisite), so it
 * is cheap enough to answer live per read; no cache layer is
 * needed. The one asynchronous corner is DMZ's own login load -
 * while {@link StorageManager#isLoadPending} says the stats are
 * still arriving the answer is "not answerable yet", and the
 * caller falls back to the synced carrier instead of reading a
 * half-loaded skill map as "no divine form".</p>
 *
 * <p>Category boundary FLAGGED for the owner (candidates named in
 * the A93 report): race form groups only - DMZ's own god-form
 * detector ({@code TransformationsHelper.hasGodFormActive}) also
 * consults race groups alone, so the stack forms
 * {@code frostgodforms}/{@code godkienhancement}, the scripted
 * {@code godritual} SSG form (excluded by DMZ itself: scripted
 * types never appear in {@code getUnlockedForms}), the lore-divine
 * {@code ultrainstinct}/{@code ultraego} stack forms and Glind's
 * racial divine ki stay OUT of the definition until the owner rules
 * otherwise.</p>
 */
public final class DivineForms {

    private DivineForms() {
    }

    /**
     * One derivation answer: whether the question could be answered
     * at all ({@code answerable} - false while DMZ's stats are
     * loading, absent or the mod is missing) and the derived
     * divinity when it could. A nullable {@code Boolean} return
     * would trip SpotBugs' {@code NP_BOOLEAN_RETURN_NULL}, so the
     * "cannot answer" state rides the record instead.
     *
     * @param answerable whether DMZ's form state was readable now
     * @param divine the derived divinity (only meaningful when
     *     {@code answerable})
     */
    public record Derivation(boolean answerable, boolean divine) {
    }

    /**
     * Derives the holder's divinity from DMZ's form-unlock state.
     *
     * @param player the player holding the cultivation state
     * @return the derivation; {@code answerable} is false when the
     *     question cannot be answered yet (client side, DMZ absent,
     *     DMZ stats still loading or missing) and the caller then
     *     falls back to the synced carrier
     */
    public static Derivation derive(Player player) {
        if (player == null || player.level().isClientSide
                || !ModList.get().isLoaded("dragonminez")) {
            return new Derivation(false, false);
        }
        if (player instanceof ServerPlayer serverPlayer
                && StorageManager.isLoadPending(serverPlayer)) {
            return new Derivation(false, false);
        }
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElse(null);
        if (stats == null) {
            return new Derivation(false, false);
        }
        String race = stats.getCharacter().getRaceName();
        for (Map.Entry<String, FormConfig> entry
                : ConfigManager.getAllFormsForRace(race).entrySet()) {
            FormConfig group = entry.getValue();
            if (group == null
                    || !DivineForms.isDivineFormType(group.getFormType())) {
                continue;
            }
            if (!TransformationsHelper.getUnlockedForms(
                    stats, race, entry.getKey()).isEmpty()) {
                return new Derivation(true, true);
            }
        }
        return new Derivation(true, false);
    }

    /**
     * The divine category test (the A93 boundary, flagged): a form
     * group counts when its type names the divine band - "god"
     * (the shipped {@code godforms} groups, {@code godritual},
     * Sparking's {@code frostgodforms}/{@code godkienhancement}
     * stack types) or "divine" ({@code evildivineforms}; the
     * namekian group is already {@code godforms}). Matches DMZ's
     * own god-type probe ({@code formType.contains("god")}),
     * widened by the owner's word "divine".
     *
     * @param formType the group's form type
     * @return true when the group belongs to the divine band
     */
    static boolean isDivineFormType(String formType) {
        if (formType == null || formType.isEmpty()) {
            return false;
        }
        String type = formType.toLowerCase(Locale.ROOT);
        return type.contains("god") || type.contains("divine");
    }
}
//?}
