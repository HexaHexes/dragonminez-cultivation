//? if forge {
package org.bitwisemadness.dragonminezcultivation.focus;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.player.Player;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.alchemy.AlchemyFamily;
import org.bitwisemadness.dragonminezcultivation.alchemy.AlchemyManager;
import org.bitwisemadness.dragonminezcultivation.alchemy.DeGatedFamilies;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.meditation.MeditationYield;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The focus writers (cultivation#1's focus system, M2): where the
 * composed sit-yield lands for every target kind the picker offers.
 *
 * <p>The split rules are the plan's: a realm focus advances the
 * dantian's ladder (the yield is meridians paid straight into raw-XP
 * progress at this single write, canon A77.4); an aspect grows one stat
 * through the
 * no-cap curve; a general focus spreads evenly across <i>that track's</i>
 * aspects - or, on the spirit path, across the alchemy families'
 * research (the ruling's de-gated three take no share); a research
 * focus banks points into one family until a tier tips over, held
 * below the spirit-realm ceiling for the gated families; and the form
 * focus polishes the current base and stack forms through DMZ's own
 * {@code Character.gainMastery}, so its rate seam, share split and
 * max-mastery cap all apply unchanged. Groups are gone (owner ruling:
 * the focus re-homes to single aspects) - a stale group id logs once
 * and pays nothing. The infusion focus waits on growing equipment (M4)
 * and pays nothing yet. Anything that cannot land logs once and skips
 * (decision 9).</p>
 */
public final class FocusWriters {

    /** Kinds already reported as unpaid (log once per kind/reason). */
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    private FocusWriters() {
    }

    /**
     * Pays one composed yield to its focus target.
     *
     * @param player the sitting player
     * @param data their cultivation state
     * @param focus the parsed focus
     * @param yield the composed yield this payout pays
     * @return true when the yield actually landed somewhere
     */
    public static boolean pay(Player player, CultivationData data,
                              MeditationYield.Focus focus, double yield) {
        if (player == null || data == null || focus == null || yield <= 0.0D) {
            return false;
        }
        return switch (focus.kind()) {
            case REALM -> realm(player, data, focus, yield);
            case ASPECT -> AspectCatalog.pay(player, focus.target(), yield);
            case GROUP -> group(player, focus.target(), yield);
            case GENERAL -> general(player, data, focus, yield);
            case RESEARCH -> research(data, focus.target(), yield);
            case FORM -> form(player, yield);
            case INFUSION -> {
                warnOnce("infusion",
                        "The infusion focus pays nothing yet - the growing"
                                + " equipment it feeds lands with M4.");
                yield false;
            }
        };
    }

    /**
     * The dantian ladder: the yield is meridians - raw XP under canon
     * A77.4 - paid straight into the realm's progress, with the A79
     * purity discount priced at this accrual and the curve's
     * thresholds deciding where every grade sits, so this single
     * write stays the sit's points seam.
     *
     * @param player the sitting holder (carries the purity stat)
     * @param data the cultivation state
     * @param focus the parsed focus (track never null on a realm id)
     * @param yield the composed meridians
     * @return true when the ladder moved
     */
    private static boolean realm(Player player, CultivationData data,
                                 MeditationYield.Focus focus, double yield) {
        if (focus.track() == null) {
            return false;
        }
        // addProgressPoints returns what it could pay - a full ladder (the
        // breakthrough is due) pays nothing, so the popup stays honest.
        return data.addProgressPoints(player, focus.track(), yield) > 0.0D;
    }

    /**
     * A stale group focus pays nothing (owner ruling: groups are gone,
     * the catalog answers every id with an empty list) - the log line
     * documents the removal for a saved pick.
     *
     * @param player the aspect holder
     * @param groupId the group id
     * @param yield the composed yield
     * @return false while the catalog keeps answering with an empty
     *     member list (always, since groups were removed)
     */
    private static boolean group(Player player, String groupId,
                                 double yield) {
        List<String> members = AspectCatalog.group(groupId);
        if (members == null || members.isEmpty()) {
            warnOnce("group:" + groupId,
                    "Unknown focus group '" + groupId + "' - the payout"
                            + " is skipped.");
            return false;
        }
        double share = yield / members.size();
        boolean paid = false;
        for (String member : members) {
            paid |= AspectCatalog.pay(player, member, share);
        }
        return paid;
    }

    /**
     * A general focus spreads evenly across the chosen track's
     * aspects - or, on the spirit path, across the alchemy families'
     * research (the plan's "all families equally"; the ruling's
     * de-gated three take no share).
     *
     * @param player the sitting player
     * @param data their cultivation state
     * @param focus the parsed focus (its track names the spread)
     * @param yield the composed yield
     * @return true when anything was paid
     */
    private static boolean general(Player player, CultivationData data,
                                   MeditationYield.Focus focus, double yield) {
        Track track = focus.track();
        if (track == null) {
            warnOnce("general",
                    "A general focus needs its track (general:<track>) -"
                            + " the payout is skipped.");
            return false;
        }
        if (track == Track.SPIRITUAL) {
            List<AlchemyFamily> families = AlchemyManager.INSTANCE.families();
            if (families.isEmpty()) {
                return false;
            }
            double share = yield / families.size();
            boolean paid = false;
            for (AlchemyFamily family : families) {
                paid |= research(data, family.id(), share);
            }
            return paid;
        }
        List<String> aspects = AspectCatalog.aspectIds(track);
        if (aspects.isEmpty()) {
            return false;
        }
        double share = yield / aspects.size();
        boolean paid = false;
        for (String aspectId : aspects) {
            paid |= AspectCatalog.pay(player, aspectId, share);
        }
        return paid;
    }

    /**
     * One family's research: points bank until the configured cost
     * tips a tier, held below the spirit-realm ceiling (the alchemy
     * tooltip's rule - the spirit realm caps the research). The
     * ruling's de-gated families (potions, charms, improvements)
     * refuse the payout instead: spirit stops gating them, so a
     * stale research id logs once and pays nothing.
     *
     * @param data the cultivation state
     * @param familyId the alchemy family
     * @param yield the composed points
     * @return true when points landed (banked or tiered)
     */
    private static boolean research(CultivationData data, String familyId,
                                    double yield) {
        AlchemyFamily family = AlchemyManager.INSTANCE.families().stream()
                .filter(candidate -> candidate.id().equals(familyId))
                .findFirst().orElse(null);
        if (family == null) {
            warnOnce("research:" + familyId,
                    "Unknown alchemy family '" + familyId + "' - the"
                            + " payout is skipped.");
            return false;
        }
        if (DeGatedFamilies.contains(familyId)) {
            warnOnce("research:degated:" + familyId,
                    "Spiritual cultivation no longer gates the " + familyId
                            + " family - its research payout is skipped.");
            return false;
        }
        int unlocked = data.researchTier(familyId);
        int ceiling = Math.min(family.tiers().size(),
                data.tier(Track.SPIRITUAL) + 1);
        if (unlocked >= ceiling) {
            warnOnce("ceiling:" + familyId,
                    "The spirit realm holds this family's research at"
                            + " its ceiling - raise the spirit to go on.");
            return false;
        }
        double bank = data.researchProgress(familyId) + yield;
        double cost = CultivationConfig.focusResearchCost();
        int gained = 0;
        while (bank >= cost && unlocked + gained < ceiling) {
            bank -= cost;
            gained++;
        }
        data.setResearchProgress(familyId, bank);
        if (gained > 0) {
            data.setResearch(familyId, unlocked + gained);
        }
        return true;
    }

    /**
     * The form focus: the yield polishes the current base and stack
     * forms through DMZ's own {@code gainMastery} - the rate seam,
     * share split and max-mastery cap stay theirs. The yield splits
     * evenly when both slots are filled.
     *
     * @param player the sitting player
     * @param yield the composed yield
     * @return true when a current form was polished
     */
    private static boolean form(Player player, double yield) {
        StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                .resolve().orElse(null);
        if (stats == null) {
            return false;
        }
        com.dragonminez.common.stats.character.Character character =
                stats.getCharacter();
        String baseGroup = character.getSelectedFormGroup();
        String baseForm = character.getSelectedForm();
        String stackGroup = character.getSelectedStackFormGroup();
        String stackForm = character.getSelectedStackForm();
        boolean hasBase = baseGroup != null && baseForm != null
                && !baseForm.isEmpty();
        boolean hasStack = stackGroup != null && stackForm != null
                && !stackForm.isEmpty();
        if (!hasBase && !hasStack) {
            warnOnce("form",
                    "The form focus needs a selected base or stack form"
                            + " - the payout is skipped.");
            return false;
        }
        double amount = yield * CultivationConfig.focusFormYield();
        double share = hasBase && hasStack ? amount / 2.0D : amount;
        if (hasBase) {
            character.gainMastery(baseGroup, baseForm, share);
        }
        if (hasStack) {
            character.gainMastery(stackGroup, stackForm, share);
        }
        return true;
    }

    /**
     * @param key the once-per-reason key
     * @param message the log line
     */
    private static void warnOnce(String key, String message) {
        if (WARNED.add(key)) {
            DragonMineZCultivation.LOGGER.info("{}", message);
        }
    }
}
//?}
