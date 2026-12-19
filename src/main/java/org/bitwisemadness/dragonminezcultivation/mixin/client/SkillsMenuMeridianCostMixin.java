//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.client.gui.character.SkillsMenuScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.bitwisemadness.dragonminezcultivation.client.MeridianLineText;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.techniques.TechniqueCultivationCost;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The SkillsMenuScreen's TP readouts speak meridians (canons A77.2
 * + A102.3 + A109): the detail panel's "%d TPS" line and the
 * forms-tree's "%s TPs." cost row both convert through the one
 * {@link TechniqueCultivationCost#meridianLine} - the A109 shape
 * {@code Cost: X <Path> meridians} with the owning path from the
 * selection's id (forms resolve the Spirit Path), half-up, minimum
 * 1 meridian, "free" at ratio 0, stock text with the config
 * disabled - so every price line and the import statuses agree on
 * cultivation units. Format-string identified (no ordinals) on the
 * detail line; the forms row is the method's only
 * {@code Component.translatable(String, Object...)} call - and being
 * a VANILLA member it redirects with remap on (the AP writes the
 * refmap entry; a raw {@code remap=false} SRG name found 0 targets
 * on the mojmap dev runtime and crashed the boot, paid for
 * 2026-12-19). Anything
 * else in the methods formats as stock, and the material-price
 * redirect in {@code MastersSkillsMaterialCostMixin} composes (its
 * replacement text carries no " TPS", so this line passes it
 * through).
 *
 * <p>Client array: the screen never loads on a dedicated server, so
 * per docs/mixin-rules.md this is verified with one {@code runClient}
 * boot, not the gametest.</p>
 */
@Mixin(value = SkillsMenuScreen.class, remap = false)
public final class SkillsMenuMeridianCostMixin {

    /**
     * The selection's learn-flow key: the id
     * {@link TechniqueCultivationCost#trackForTechniqueId} maps to
     * the cost's owning path (canon A109) - a non-technique id
     * resolves null and keeps the plain line.
     */
    @Shadow
    private String selectedSkill;

    private SkillsMenuMeridianCostMixin() {
    }

    // A102.3 + A109.1: the detail panel's price line reaches the
    // screen through txt - only the cost line carries " TPS", so
    // every other txt call passes straight through.
    @Redirect(method = "renderSkillDetails", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/client/gui/character/SkillsMenuScreen;txt(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent cultivation$meridianCostLine(
            SkillsMenuScreen screen, String text) {
        if (text != null && text.endsWith(" TPS")) {
            String head = text.substring(0, text.length() - 4).trim();
            int tp;
            try {
                tp = Integer.parseInt(head);
            } catch (NumberFormatException notPlainDigits) {
                return screen.txt(text);
            }
            MutableComponent line = MeridianLineText.costLine(tp,
                    TechniqueCultivationCost.trackForTechniqueId(
                            selectedSkill));
            if (line != null) {
                return line;
            }
        }
        return screen.txt(text);
    }

    // A102.3 + A109.1: the forms-tree cost row ("%s TPs.") converts
    // too; forms are the spirit family, so the line carries "Spirit
    // Path". VANILLA target: remap = true on redirect AND At.
    @Redirect(method = "renderFormsTree", remap = true, at = @At(
            value = "INVOKE", remap = true,
            target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent cultivation$meridianFormCost(String key,
                                                          Object[] args) {
        if ("gui.dragonminez.quests.rewards.tps".equals(key) && args != null
                && args.length > 0 && args[0] instanceof Number tp) {
            MutableComponent line = MeridianLineText.costLine(
                    tp.intValue(), Track.SPIRITUAL);
            if (line != null) {
                return line;
            }
        }
        return Component.translatable(key, args);
    }
}
//?}
