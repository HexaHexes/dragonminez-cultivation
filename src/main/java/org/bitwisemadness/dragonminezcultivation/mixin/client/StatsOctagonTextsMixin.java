//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.common.stats.StatsData;
import java.util.List;
import net.minecraft.network.chat.Component;
import org.bitwisemadness.dragonminezcultivation.client.PurityRows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The octagon's purity corners (owner ruling 6): {@code statKey}
 * feeds both the corner label loop and {@code hexCorner}'s title, and
 * its array is length 6 - slots 6/7 would AIOOBE - so the two keys
 * are answered here. {@code hexCorner(6/7)} then runs the stock ENE
 * body (safe: that exact body already runs for the ENE corner) and
 * builds one {@code Tip}; its three content arguments are swapped
 * for the corner's own content before the record is created - no
 * record type of theirs is ever referenced, the slot travels through
 * a private static field (one render thread builds one tooltip at a
 * time).
 *
 * <p>Three {@code @ModifyArg}s, not one {@code @ModifyArgs}: the
 * Args helper needs a synthetic {@code Args$N} class this pack's
 * ModLauncher chain fails to serve at first use (paid for at runtime
 * - {@code NoClassDefFoundError} in {@code StatsPage.refresh}), and
 * the per-index form is the shape this repo already ships on the
 * same constructor ({@code StatsCultivationBonusMixin}).</p>
 */
@Mixin(targets = "com.yami.dmzsparking.client.menu.frame.StatsTexts",
        remap = false)
public final class StatsOctagonTextsMixin {

    /** The corner whose tooltip is under construction. */
    private static int cultivation$corner = -1;

    private StatsOctagonTextsMixin() {
    }

    /**
     * The purity stat keys (anything else falls through to stock).
     *
     * @param stat the stat slot
     * @param cir the injection callback (returns the key, or leaves
     *     stock to answer)
     */
    @Inject(method = "statKey(I)Ljava/lang/String;", at = @At("HEAD"),
            cancellable = true)
    private static void cultivation$purityKey(int stat,
            CallbackInfoReturnable<String> cir) {
        if (stat == PurityRows.KPR) {
            cir.setReturnValue("gui.dragonminez_cultivation.stats.kpr");
        } else if (stat == PurityRows.BPR) {
            cir.setReturnValue("gui.dragonminez_cultivation.stats.bpr");
        }
    }

    /**
     * Notes which corner's tooltip is under construction before its
     * content reaches the {@code Tip} record.
     *
     * @param data the viewed stats
     * @param stat the corner's stat (6 = KPR, 7 = BPR)
     * @param cir the injection callback (the target returns a Tip, so
     *     Mixin demands the returnable form even though we ignore it)
     */
    @Inject(method = "hexCorner(Lcom/dragonminez/common/stats/StatsData;I)"
            + "Lcom/yami/dmzsparking/client/menu/frame/StatsTexts$Tip;",
            at = @At("HEAD"))
    private static void cultivation$noteCorner(StatsData data, int stat,
            CallbackInfoReturnable<?> cir) {
        cultivation$corner = stat;
    }

    /**
     * The purity corners' title: the full attribute name, bold
     * (ruling 2's two-key split - the label keeps the abbreviation).
     * The stock body left ENE's title in place (its tableswitch
     * default), which is junk for a cost divisor.
     *
     * @param title the stock title (replaced for slots 6/7)
     * @return the corner's own title, stock otherwise
     */
    @ModifyArg(method = "hexCorner(Lcom/dragonminez/common/stats/StatsData;I)"
            + "Lcom/yami/dmzsparking/client/menu/frame/StatsTexts$Tip;",
            at = @At(value = "INVOKE",
                    target = "Lcom/yami/dmzsparking/client/menu/frame"
                            + "/StatsTexts$Tip;<init>(Lnet/minecraft/network"
                            + "/chat/Component;Ljava/util/List;Ljava/util/"
                            + "List;I)V"),
            index = 0)
    private static Component cultivation$cornerTitle(Component title) {
        int stat = cultivation$corner;
        if (stat != PurityRows.KPR && stat != PurityRows.BPR) {
            return title;
        }
        return PurityRows.title(stat);
    }

    /**
     * The purity corners' description: the divisor semantics (the
     * stock body left ENE's two lines in place).
     *
     * @param desc the stock description (replaced for slots 6/7)
     * @return the corner's own description, stock otherwise
     */
    @ModifyArg(method = "hexCorner(Lcom/dragonminez/common/stats/StatsData;I)"
            + "Lcom/yami/dmzsparking/client/menu/frame/StatsTexts$Tip;",
            at = @At(value = "INVOKE",
                    target = "Lcom/yami/dmzsparking/client/menu/frame"
                            + "/StatsTexts$Tip;<init>(Lnet/minecraft/network"
                            + "/chat/Component;Ljava/util/List;Ljava/util/"
                            + "List;I)V"),
            index = 1)
    private static List<Component> cultivation$cornerDesc(List<Component> desc) {
        int stat = cultivation$corner;
        if (stat != PurityRows.KPR && stat != PurityRows.BPR) {
            return desc;
        }
        return PurityRows.desc(stat);
    }

    /**
     * The purity corners' extras: the row's cultivation line (the
     * stock body left ENE's value lines in place).
     *
     * @param extras the stock extras (replaced for slots 6/7)
     * @return the corner's own extras, stock otherwise
     */
    @ModifyArg(method = "hexCorner(Lcom/dragonminez/common/stats/StatsData;I)"
            + "Lcom/yami/dmzsparking/client/menu/frame/StatsTexts$Tip;",
            at = @At(value = "INVOKE",
                    target = "Lcom/yami/dmzsparking/client/menu/frame"
                            + "/StatsTexts$Tip;<init>(Lnet/minecraft/network"
                            + "/chat/Component;Ljava/util/List;Ljava/util/"
                            + "List;I)V"),
            index = 2)
    private static List<Component> cultivation$cornerExtras(
            List<Component> extras) {
        int stat = cultivation$corner;
        if (stat != PurityRows.KPR && stat != PurityRows.BPR) {
            return extras;
        }
        return PurityRows.cornerExtras(stat);
    }
}
//?}
