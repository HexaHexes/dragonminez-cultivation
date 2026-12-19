//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.client.gui.character.TechniqueDraft;
import com.dragonminez.client.gui.character.TechniqueStyleScreen;
import com.dragonminez.common.stats.techniques.TechniqueType;
import java.text.NumberFormat;
import net.minecraft.network.chat.MutableComponent;
import org.bitwisemadness.dragonminezcultivation.client.MeridianLineText;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.techniques.TechniqueCultivationCost;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The technique style screen's TP figures speak meridians (canons
 * A77.2 + A102.3 + A109): the panel's cost number converts through
 * the one
 * {@link TechniqueCultivationCost#meridianLine} (identified by
 * re-formatting {@code draft.getTpCost()} with the screen's own
 * formatter - no parsing) and the "TP Cost:" label swaps with it,
 * both only while the config prices with cultivation; disabled keeps
 * every stock string. Ordinals are javap-verified against DMZ 2.2.1
 * ({@code renderPanel}: txt 0=cast time, 1=TP cost; tr 5="TP
 * Cost:"); {@code @ModifyArgs} avoided per the house Args$N
 * precedent.
 *
 * <p>Client array: the screen never loads on a dedicated server, so
 * per docs/mixin-rules.md this is verified with one {@code runClient}
 * boot, not the gametest.</p>
 */
@Mixin(value = TechniqueStyleScreen.class, remap = false)
public final class TechniqueStyleMeridianCostMixin {

    @Shadow
    @Final
    private TechniqueDraft draft;

    @Shadow
    @Final
    private static NumberFormat COST_FORMAT;

    private TechniqueStyleMeridianCostMixin() {
    }

    // The panel's TP cost number (txt ordinal 1: cast time first).
    @Redirect(method = "renderPanel", remap = false, at = @At(
            value = "INVOKE", ordinal = 1,
            target = "Lcom/dragonminez/client/gui/character/TechniqueStyleScreen;txt(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent cultivation$meridianCostNumber(
            TechniqueStyleScreen screen, String text) {
        String out = text;
        if (CultivationConfig.enabled() && text != null
                && text.equals(COST_FORMAT.format((double) draft.getTpCost()))) {
            // A109.1: the draft is the ki-attack family (the A77.3
            // mapping's own precedent) - the figure's path token is
            // the Ki Path; the panel label carries "Cost:".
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

    // The panel's "TP Cost:" label (tr ordinal 5) swaps with the
    // number it labels while cultivation prices creation.
    @Redirect(method = "renderPanel", remap = false, at = @At(
            value = "INVOKE", ordinal = 5,
            target = "Lcom/dragonminez/client/gui/character/TechniqueStyleScreen;tr(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent cultivation$meridianCostLabel(
            TechniqueStyleScreen screen, String key, Object[] args) {
        if (CultivationConfig.enabled()
                && "gui.dragonminez.skills.creator.tp_cost_label".equals(key)) {
            return screen.tr("gui.dragonminez_cultivation.creator"
                    + ".meridian_cost_label");
        }
        return screen.tr(key, args);
    }
}
//?}
