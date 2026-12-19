//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.client.gui.character.TechniqueCreatorScreen;
import com.dragonminez.client.gui.character.TechniqueDraft;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.techniques.TechniqueType;
import java.text.NumberFormat;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.bitwisemadness.dragonminezcultivation.client.MeridianLineText;
import org.bitwisemadness.dragonminezcultivation.client.PriceCache;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.techniques.TechniqueCultivationCost;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The technique creator's TP figures speak meridians (canons A77.2
 * + A102.3 + A109): the header cost number converts through the
 * one
 * {@link TechniqueCultivationCost#meridianLine}, the "TP Cost:"
 * label swaps with it (both only while the config prices with
 * cultivation), and the lock tooltip never says TP when enabled -
 * it answers with OUR price messages: the creation progress /
 * resource lines when the synced datapack row is the real blocker
 * (mirroring {@code TechniqueDraftAffordMixin}'s checks), else the
 * meridian sentence against the energy track's total. Disabled keeps
 * every stock string; ratio 0 with no row keeps stock too (flagged
 * - creation is denied server-side on that path anyway).
 *
 * <p>Ordinals are javap-verified against DMZ 2.2.1
 * ({@code renderHeader}: txt 0=ki, 1=cooldown, 2=TP cost,
 * 3=available; tr 6="TP Cost:"; {@code renderLockedTooltip}: tr 0
 * = not_enough_tp). The number is identified by re-formatting
 * {@code draft.getTpCost()} with the screen's own formatter - no
 * parsing, no grouping surprises - and {@code @ModifyArgs} is
 * deliberately avoided (Args$N NoClassDefFoundError, house
 * precedent in {@code StatsOctagonTextsMixin}).</p>
 *
 * <p>FLAGGED: when the lock fires on the datapack row the tooltip
 * names the progress/resource price rather than a meridian number
 * (truthful - that is what blocks); the meridian price itself stays
 * visible in the header line. The "Your TP:" wallet line is a
 * balance, not a cost - left stock, flagged.</p>
 *
 * <p>Client array: the screen never loads on a dedicated server, so
 * per docs/mixin-rules.md this is verified with one {@code runClient}
 * boot, not the gametest.</p>
 */
@Mixin(value = TechniqueCreatorScreen.class, remap = false)
public final class TechniqueCreatorMeridianCostMixin {

    @Shadow
    @Final
    private TechniqueDraft draft;

    @Shadow
    @Final
    private static NumberFormat COST_NUMBER_FORMAT;

    private TechniqueCreatorMeridianCostMixin() {
    }

    // The header's TP cost number (txt ordinal 2: ki, cooldown,
    // cost, available) - converted only when the text is the
    // formatter's own rendering of the draft's TP price.
    @Redirect(method = "renderHeader", remap = false, at = @At(
            value = "INVOKE", ordinal = 2,
            target = "Lcom/dragonminez/client/gui/character/TechniqueCreatorScreen;txt(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent cultivation$meridianCostNumber(
            TechniqueCreatorScreen screen, String text) {
        String out = text;
        if (CultivationConfig.enabled() && text != null && text.equals(
                COST_NUMBER_FORMAT.format((double) draft.getTpCost()))) {
            // A109.1: the creator drafts the ki-attack family (the
            // A77.3 mapping's own precedent) - the figure's path
            // token is the Ki Path; the header label carries "Cost:".
            MutableComponent line = MeridianLineText.figure(
                    Math.round(draft.getTpCost()),
                    TechniqueCultivationCost.trackForTechnique(
                            TechniqueType.KI_ATTACK));
            if (line != null) {
                return line;
            }
        }
        return screen.txt(out);
    }

    // The header's "TP Cost:" label (tr ordinal 6) swaps with the
    // number it labels while cultivation prices creation.
    @Redirect(method = "renderHeader", remap = false, at = @At(
            value = "INVOKE", ordinal = 6,
            target = "Lcom/dragonminez/client/gui/character/TechniqueCreatorScreen;tr(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent cultivation$meridianCostLabel(
            TechniqueCreatorScreen screen, String key, Object[] args) {
        if (CultivationConfig.enabled()
                && "gui.dragonminez.skills.creator.tp_cost_label".equals(key)) {
            return screen.tr("gui.dragonminez_cultivation.creator"
                    + ".meridian_cost_label");
        }
        return screen.tr(key, args);
    }

    // The lock tooltip (tr ordinal 0): never TP when cultivation
    // prices creation - the synced row answers with our creation
    // lines, otherwise the meridian sentence on the energy track.
    @Redirect(method = "renderLockedTooltip", remap = false, at = @At(
            value = "INVOKE", ordinal = 0,
            target = "Lcom/dragonminez/client/gui/character/TechniqueCreatorScreen;tr(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent cultivation$meridianLockLine(
            TechniqueCreatorScreen screen, String key, Object[] args) {
        if (!CultivationConfig.enabled()
                || !"gui.dragonminez.skills.creator.not_enough_tp".equals(key)) {
            return screen.tr(key, args);
        }
        LocalPlayer player = Minecraft.getInstance().player;
        CultivationData data = player == null ? null
                : player.getCapability(CultivationData.INSTANCE)
                        .resolve().orElse(null);
        PriceCache.CreationPrice row = PriceCache.creationFor(draft.typeKey());
        if (row != null && data != null) {
            Track track = Track.byId(row.track()).orElse(null);
            if (track != null && data.layerProgress(track) < row.progress()) {
                return screen.tr("message.dragonminez_cultivation.creation"
                        + ".no_cultivation", Component.translatable(
                                track.labelKey()));
            }
            StatsData stats = player.getCapability(StatsCapability.INSTANCE)
                    .resolve().orElse(null);
            String resource = row.resource().toLowerCase(Locale.ROOT);
            float have = "hp".equals(resource) ? player.getHealth()
                    : stats == null ? 0.0F
                            : stats.getResources().getCurrentEnergy();
            if (have < row.amount()) {
                return screen.tr("message.dragonminez_cultivation.creation"
                        + ".no_resource", resource);
            }
        }
        int ratio = CultivationConfig.techniqueMeridianTpRatio();
        if (ratio <= 0 || data == null) {
            // Ratio 0 with no synced row: stock sentence (flagged -
            // creation is denied server-side on that path anyway).
            return screen.tr(key, args);
        }
        return screen.tr("message.dragonminez_cultivation.creator"
                        + ".no_cultivation_meridians",
                COST_NUMBER_FORMAT.format(
                        (double) data.totalMeridians(Track.ENERGY)),
                COST_NUMBER_FORMAT.format((double) (long)
                        TechniqueCultivationCost.priceFromTp(
                                Math.round(draft.getTpCost()))));
    }
}
//?}
