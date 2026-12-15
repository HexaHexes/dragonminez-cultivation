//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.common.stats.StatsData;
import com.yami.dmzsparking.client.menu.MenuPaint;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.focus.AspectCatalog;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The statistics rows' cultivation bonus line (owner rulings: "each
 * line's tooltip should include the various bonus values gained from
 * cultivation - stat multipliers where applicable and bonus stats
 * (addition) where applicable", and the bonus belongs "under the
 * advanced tooltips section shown when hovering a statistic with
 * shift pressed").
 *
 * <p>Each row appends one line to its advanced section: the
 * accumulated focus gains that land on that row's stats as additions
 * (the figures the cultivation menu's left plate used to carry,
 * moved here by the same ruling), plus, where an aspect multiplies
 * the number instead, its live factor - ki density and ki purity
 * read straight off the player's attributes, which cultivation is
 * the only writer of. The statistics list and the left plate's six
 * attribute rows both take the line (the attribute rows only ever
 * carry additions - the multipliers belong to the ki sub-stats,
 * which no attribute row shows), rows with nothing gained show no
 * line, and the line exists only while shift is held - the section
 * it joins is built exactly that way (their {@code advancedHint}
 * carries the "press SHIFT" note otherwise; on rows where the
 * advanced content is only ours, this mixin offers that same note
 * itself, never twice).</p>
 *
 * <p>{@code StatsTexts} is package-private, hence the string
 * {@code @Mixin} form and the fully-disambiguated {@code statistic}
 * descriptor (its one-argument overload resolves otherwise). The row
 * travels through a private static field - one render thread builds
 * one tooltip at a time - and the line joins the {@code extras}
 * list before the {@code Tip} is built, so no record type of theirs
 * is referenced.</p>
 */
@Mixin(targets = "com.yami.dmzsparking.client.menu.frame.StatsTexts",
        remap = false)
public final class StatsCultivationBonusMixin {

    /** Translation keys (their {@code P} prefix, our suffixes). */
    private static final String PREFIX =
            "gui.dragonminez_cultivation.stats.";
    private static final String CULTIVATION_KEY = PREFIX + "cultivation";
    private static final String ADD_KEY = PREFIX + "add";
    private static final String MULTIPLY_KEY = PREFIX + "multiply";
    private static final String BONUS_KEY = PREFIX + "bonus.";

    /**
     * Their own "press SHIFT" note ({@code StatsTexts.advancedHint}),
     * offered on rows whose only advanced content is ours.
     */
    private static final String HINT_KEY =
            "gui.dragonminez.character_stats.shift_hint";

    /** The row whose tooltip is being built (client render thread). */
    private static int cultivation$row = -1;

    /** The attribute row (left plate) whose tooltip is building. */
    private static int cultivation$attrRow = -1;

    /**
     * The statistics rows in order (their {@code STATISTICS}): the
     * aspects whose accumulated focus gain is an addition on that row.
     */
    private static final String[][] ROW_ADDS = {
        {"damage"}, {}, {"stamina", "stamina_regen"}, {"defense"},
        {"hp", "hp_regen"}, {"ki_damage"}, {"ki", "ki_regen"}, {"speed"}
    };

    /**
     * The aspects whose live attribute multiplies that row's number:
     * purity hardens ki damage and, with density, fills the ki pool;
     * density also refills it (the overhaul's ki sub-stats).
     */
    private static final String[][] ROW_MULTIPLIES = {
        {}, {}, {}, {}, {}, {"ki_purity"}, {"ki_density", "ki_purity"}, {}
    };

    /**
     * The left plate's six attribute rows (their {@code STATS} order):
     * the aspect that grows that attribute through cultivation - STR
     * and SKP take no cultivation write, so those rows carry nothing.
     */
    private static final String[][] ATTR_ADDS = {
        {}, {}, {"stamina_regen"}, {"hp_regen"}, {"ki_damage"}, {"ki_regen"}
    };

    /** No multiplier aspects (the attribute rows have none). */
    private static final String[] NO_MULTIPLIES = {};

    private StatsCultivationBonusMixin() {
    }

    /**
     * Notes which row's tooltip is under construction before the
     * description list is passed to the {@code Tip} record.
     *
     * @param data the viewed stats
     * @param row the statistics row
     * @param cir the injection callback (the target returns a Tip, so
     *     Mixin demands the returnable form even though we ignore it)
     */
    @Inject(method = "statistic(Lcom/dragonminez/common/stats/StatsData;I)"
            + "Lcom/yami/dmzsparking/client/menu/frame/StatsTexts$Tip;",
            at = @At("HEAD"))
    private static void cultivation$noteRow(StatsData data, int row,
            CallbackInfoReturnable<?> cir) {
        cultivation$row = row;
    }

    /**
     * The left plate's attribute row under construction (its own
     * field: {@code stat} and {@code statistic} never nest).
     *
     * @param data the viewed stats
     * @param row the attribute row (0..5)
     * @param cir the injection callback (the target returns a Tip, so
     *     Mixin demands the returnable form even though we ignore it)
     */
    @Inject(method = "stat(Lcom/dragonminez/common/stats/StatsData;I)"
            + "Lcom/yami/dmzsparking/client/menu/frame/StatsTexts$Tip;",
            at = @At("HEAD"))
    private static void cultivation$noteAttrRow(StatsData data, int row,
            CallbackInfoReturnable<?> cir) {
        cultivation$attrRow = row;
    }

    /**
     * The line joins the row's **advanced** section - the owner
     * ruling: bonus stats from cultivation belong under the
     * descriptions that show when hovering a statistic with shift
     * pressed. Their extras list only carries that section's content
     * while {@link Screen#hasShiftDown()} (otherwise it carries the
     * "press SHIFT" hint), so the line rides shift; without shift the
     * row still offers their hint whenever THIS row's bonus is the
     * reason the section exists (owner ruling: the hint must appear
     * when cultivation has boosted the value) - and never twice, their
     * {@code advancedHint} may already have added it.
     *
     * @param extras the row's advanced-description lines
     * @return the same list, with the line or the offer appended
     */
    @ModifyArg(method = "statistic(Lcom/dragonminez/common/stats/StatsData;I)"
            + "Lcom/yami/dmzsparking/client/menu/frame/StatsTexts$Tip;",
            at = @At(value = "INVOKE",
                    target = "Lcom/yami/dmzsparking/client/menu/frame"
                            + "/StatsTexts$Tip;<init>(Lnet/minecraft/network"
                            + "/chat/Component;Ljava/util/List;Ljava/util/"
                            + "List;I)V"),
            index = 2)
    private static List<Component> cultivation$cultivationBonus(
            List<Component> extras) {
        int row = cultivation$row;
        if (row < 0 || row >= ROW_ADDS.length) {
            return extras;
        }
        cultivation$place(extras,
                cultivation$line(ROW_ADDS[row], ROW_MULTIPLIES[row]));
        return extras;
    }

    /**
     * The same rule for the left plate's attribute rows: the line
     * joins their advanced section, shift-gated and last. Their
     * extras list is the {@code ArrayList} the target built (only
     * their description is a fixed {@code List.of}), so appending in
     * place needs no copy.
     *
     * @param extras the attribute row's advanced-description lines
     * @return the same list, with the line or the offer appended
     */
    @ModifyArg(method = "stat(Lcom/dragonminez/common/stats/StatsData;I)"
            + "Lcom/yami/dmzsparking/client/menu/frame/StatsTexts$Tip;",
            at = @At(value = "INVOKE",
                    target = "Lcom/yami/dmzsparking/client/menu/frame"
                            + "/StatsTexts$Tip;<init>(Lnet/minecraft/network"
                            + "/chat/Component;Ljava/util/List;Ljava/util/"
                            + "List;I)V"),
            index = 2)
    private static List<Component> cultivation$attributeBonus(
            List<Component> extras) {
        int row = cultivation$attrRow;
        if (row < 0 || row >= ATTR_ADDS.length) {
            return extras;
        }
        cultivation$place(extras,
                cultivation$line(ATTR_ADDS[row], NO_MULTIPLIES));
        return extras;
    }

    /**
     * Places the row's bonus: the line itself while shift is held,
     * their "press SHIFT" hint otherwise (skipped when they already
     * carry it), and nothing when the row has no bonus at all.
     *
     * @param extras the row's advanced-description lines
     * @param line the bonus line, or null when nothing was gained
     */
    private static void cultivation$place(List<Component> extras,
                                          Component line) {
        if (line == null) {
            return;
        }
        if (Screen.hasShiftDown()) {
            extras.add(line);
            return;
        }
        for (Component extra : extras) {
            if (extra.getContents() instanceof TranslatableContents contents
                    && HINT_KEY.equals(contents.getKey())) {
                return;
            }
        }
        extras.add(Component.translatable(HINT_KEY)
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    /**
     * @param adds the aspects whose focus gain is an addition here
     * @param multiplies the aspects whose live attribute multiplies
     * @return the joined cultivation line, or null when nothing applies
     */
    private static Component cultivation$line(String[] adds,
                                              String[] multiplies) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return null;
        }
        CultivationData data = minecraft.player.getCapability(
                CultivationData.INSTANCE).resolve().orElse(null);
        if (data == null) {
            return null;
        }
        StringBuilder entries = new StringBuilder();
        for (String aspect : adds) {
            double gain = data.focusGain(aspect);
            if (gain < 0.005D) {
                continue;
            }
            cultivation$append(entries, ADD_KEY,
                    cultivation$value(gain), cultivation$label(aspect));
        }
        for (String aspect : multiplies) {
            double factor = cultivation$factor(minecraft, aspect);
            if (Math.abs(factor - 1.0D) < 1.0E-4D) {
                continue;
            }
            cultivation$append(entries, MULTIPLY_KEY,
                    String.format(Locale.ROOT, "%.2f", factor),
                    cultivation$label(aspect));
        }
        if (entries.length() == 0) {
            return null;
        }
        return MenuPaint.tr(CULTIVATION_KEY, entries.toString());
    }

    /**
     * Adds one formatted entry to the joined list.
     *
     * @param entries the list built so far
     * @param key the entry's format key ({@code +x name} / {@code x name})
     * @param value the formatted figure
     * @param label the stat's display name
     */
    private static void cultivation$append(StringBuilder entries, String key,
                                           String value, String label) {
        if (entries.length() > 0) {
            entries.append(", ");
        }
        entries.append(Component.translatable(key, value, label).getString());
    }

    /**
     * @param aspect the aspect id
     * @return the stat's display name (the bonus label)
     */
    private static String cultivation$label(String aspect) {
        return Component.translatable(BONUS_KEY + aspect).getString();
    }

    /**
     * @param gain the accumulated focus gain
     * @return whole numbers from one up, two decimals below it
     */
    private static String cultivation$value(double gain) {
        if (gain >= 1.0D) {
            return String.valueOf(Math.round(gain));
        }
        return String.format(Locale.ROOT, "%.2f", gain);
    }

    /**
     * @param minecraft the client
     * @param aspect the aspect id
     * @return the live attribute value behind that aspect (1.0 when
     *     unregistered - the neutral multiplier)
     */
    private static double cultivation$factor(Minecraft minecraft,
                                             String aspect) {
        AspectCatalog.Aspect entry = AspectCatalog.get(aspect);
        if (entry == null) {
            return 1.0D;
        }
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(
                new ResourceLocation(entry.attributeId()));
        if (attribute == null || minecraft.player == null) {
            return 1.0D;
        }
        AttributeInstance instance = minecraft.player.getAttribute(attribute);
        return instance == null ? 1.0D : instance.getValue();
    }
}
//?}
