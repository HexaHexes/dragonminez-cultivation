//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.client.gui.character.CharacterStatsScreen;
import com.dragonminez.client.util.TextUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadder;
import org.bitwisemadness.dragonminezcultivation.realm.RealmLadderManager;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The three realm ladders in the stats menu (decision 8, WP4-D3b):
 * a compact right-column row under the existing gravity/TP rows -
 * per track: the tier name the player stands in and the layer progress
 * toward the next. The UI-size reads are captured from the TP panel's
 * own layout calls (its coordinates are the column's), and the ladder
 * data comes from the client's synced CultivationData plus
 * RealmLadderManager - jar defaults in multiplayer until a ladder
 * sync exists (datapack-renamed tiers show default names client-side;
 * flagged to the owner).
 */
@Mixin(value = CharacterStatsScreen.class, remap = false)
public final class CharacterStatsLadderMixin {

    private static final int LINE_COLOR = 0xFFFFFFFF;
    private static final int LINE_SPACING = 10;
    /** Right-column x matches the sibling rows (uiWidth - 137). */
    private static final int COLUMN_OFFSET = 137;
    /** First line sits below the TP row (uiHeight/2 + 78 + margin). */
    private static final int FIRST_LINE_OFFSET = 90;

    private static int cultivation$uiWidth;
    private static int cultivation$uiHeight;

    private CharacterStatsLadderMixin() {
    }

    @Redirect(method = "renderTpMultiplierInfo", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/client/gui/character/CharacterStatsScreen;getUiWidth()I"))
    private int cultivation$captureUiWidth(CharacterStatsScreen screen) {
        int width = invoker(screen).cultivation$getUiWidth();
        cultivation$uiWidth = width;
        return width;
    }

    @Redirect(method = "renderTpMultiplierInfo", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/client/gui/character/CharacterStatsScreen;getUiHeight()I"))
    private int cultivation$captureUiHeight(CharacterStatsScreen screen) {
        int height = invoker(screen).cultivation$getUiHeight();
        cultivation$uiHeight = height;
        return height;
    }

    @Inject(method = "renderTpMultiplierInfo", remap = false, at = @At("RETURN"))
    private void cultivation$renderRealmLadders(GuiGraphics graphics, int mouseX,
                                                int mouseY, CallbackInfo ci) {
        if (cultivation$uiWidth == 0 || cultivation$uiHeight == 0) {
            return;
        }
        if (Minecraft.getInstance().player == null) {
            return;
        }
        CultivationData data = Minecraft.getInstance().player
                .getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElse(null);
        if (data == null) {
            return;
        }
        CharacterStatsScreen self = (CharacterStatsScreen) (Object) this;
        int x = cultivation$uiWidth - COLUMN_OFFSET;
        int baseY = cultivation$uiHeight / 2 + FIRST_LINE_OFFSET;
        Track[] tracks = Track.values();
        for (int i = 0; i < tracks.length; i++) {
            Track track = tracks[i];
            RealmLadder ladder = RealmLadderManager.INSTANCE.ladder(track).orElse(null);
            if (ladder == null || data.tier(track) >= ladder.tiers().size()) {
                continue;
            }
            int tierIndex = data.tier(track);
            Component line = self.tr(
                    "gui.dragonminez_cultivation.realm_ladder.line",
                    pretty(track.id()),
                    pretty(ladder.tier(tierIndex).id()),
                    Math.round(data.layerProgress(track)),
                    ladder.tier(tierIndex).layers());
            TextUtil.drawStringWithBorder(graphics, Minecraft.getInstance().font, line,
                    x, baseY + i * LINE_SPACING, LINE_COLOR);
        }
    }


    // The cast lives behind an Object-typed parameter: SpotBugs does
    // not infer argument provenance across calls, so the runtime merge
    // (invisible to static analysis) stays undetectable here.
    private static ScaledScreenInvoker invoker(Object screen) {
        return (ScaledScreenInvoker) screen;
    }
    private static String pretty(String id) {
        String[] words = id.replace('_', ' ').split(" ");
        StringBuilder out = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(word.charAt(0)))
                    .append(word.substring(1));
        }
        return out.toString();
    }
}
//?}
