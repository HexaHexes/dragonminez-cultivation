//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.client.gui.MastersSkillsScreen;
import net.minecraft.network.chat.MutableComponent;
import org.bitwisemadness.dragonminezcultivation.client.MeridianLineText;
import org.bitwisemadness.dragonminezcultivation.techniques.TechniqueCultivationCost;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The Master Skill screen's TP cost rows speak meridians (canons
 * A102.3 + A109): both cost lines - the unlearned-skill footer
 * ({@code tpCost + " TPS"}, the skill/technique/form learn price)
 * and the detail panel's {@code "%d TPS"} line - pass through the
 * one {@link TechniqueCultivationCost#meridianLine} converter:
 * {@code Cost: X <Path> meridians} with the owning path from the
 * selection's learn-flow id (plain {@code Cost: X meridians} when
 * the id maps to no technique family), half-up, minimum 1
 * meridian, "free" at ratio 0, stock text with the config
 * disabled. The detail line composes with
 * {@code MastersSkillsMaterialCostMixin}: its material replacement
 * carries no " TPS" suffix, so this redirect passes it through
 * untouched; the parse is plain digits ({@code %d}/concat never
 * group), and non-TP lines never match the suffix.
 *
 * <p>FLAGGED: the underlying figure is the stock next-level TP
 * price - for usage-driven upgrades it is informational only, and
 * the conversion reuses the A77 ratio by the owner's "Master Skill
 * screen still shows ... costs as TP values" ruling.</p>
 *
 * <p>Client array: the screen never loads on a dedicated server, so
 * per docs/mixin-rules.md this is verified with one {@code runClient}
 * boot, not the gametest.</p>
 */
@Mixin(value = MastersSkillsScreen.class, remap = false)
public final class MasterSkillMeridianCostMixin {

    /**
     * The selection's learn-flow key: the id
     * {@link TechniqueCultivationCost#trackForTechniqueId} maps to
     * the cost's owning path (canon A109) - a non-technique id
     * resolves null and keeps the plain line.
     */
    @Shadow
    private String selectedSkill;

    private MasterSkillMeridianCostMixin() {
    }

    // The footer's learn-price line is the method's only txt call.
    @Redirect(method = "renderLearnedFooter", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/client/gui/MastersSkillsScreen;txt(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent cultivation$meridianFooterLine(
            MastersSkillsScreen screen, String text) {
        MutableComponent line = cultivation$converted(text);
        return line != null ? line : screen.txt(text);
    }

    // The detail panel draws name (0), cost (1) and description (2)
    // through txt - only the cost line carries the TPS suffix.
    @Redirect(method = "renderSkillDetails", remap = false, at = @At(
            value = "INVOKE", ordinal = 1,
            target = "Lcom/dragonminez/client/gui/MastersSkillsScreen;txt(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent cultivation$meridianDetailLine(
            MastersSkillsScreen screen, String text) {
        MutableComponent line = cultivation$converted(text);
        return line != null ? line : screen.txt(text);
    }

    /**
     * The "N TPS" suffix swap (canon A109.1): the colored cost line
     * - {@code Cost: X meridians (Path)} with the path token in the
     * path's palette color - or null when the text is not a TP
     * price (or the config wants stock).
     *
     * @param text the line the screen built
     * @return the colored meridian line, or null to keep stock
     */
    private MutableComponent cultivation$converted(String text) {
        if (text == null || !text.endsWith(" TPS")) {
            return null;
        }
        String head = text.substring(0, text.length() - 4).trim();
        int tp;
        try {
            tp = Integer.parseInt(head);
        } catch (NumberFormatException notPlainDigits) {
            return null;
        }
        return MeridianLineText.costLine(tp,
                TechniqueCultivationCost.trackForTechniqueId(
                        selectedSkill));
    }
}
//?}
