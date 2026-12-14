//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import com.dragonminez.client.gui.UtilityMenuScreen;
import com.dragonminez.client.gui.radial.AbstractRadialNode;
import com.dragonminez.client.gui.radial.RadialNode;
import com.dragonminez.client.gui.utilitymenu.ButtonInfo;
import com.dragonminez.client.gui.utilitymenu.IUtilityMenuSlot;
import com.dragonminez.common.stats.StatsData;
import com.yami.dmzsparking.client.majin.SparkingRadialSlot;
import com.yami.dmzsparking.client.menu.MenuPaint;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.network.PacketDistributor;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.focus.FocusOptions;
import org.bitwisemadness.dragonminezcultivation.meditation.MeditationYield;
import org.bitwisemadness.dragonminezcultivation.network.CultivationNetwork;
import org.bitwisemadness.dragonminezcultivation.network.FocusC2S;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The meditation focus picker in DMZ's X utility menu (owner ruling):
 * one radial slot called Meditation; hovering it reveals a button per
 * cultivation track, and hovering a track reveals that track's valid
 * focus options - picking one sends {@link FocusC2S}.
 *
 * <p>The slot rides DMZ's public {@code addMenuSlot} API and Sparking's
 * published {@link SparkingRadialSlot} children seam (their mixin on
 * the adapter - the same integration their own absorption slot uses),
 * so no mixin of ours touches the radial menu.</p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZCultivation.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MeditationRadialSlot
        implements IUtilityMenuSlot, SparkingRadialSlot {

    private MeditationRadialSlot() {
    }

    /**
     * Registers the slot once DMZ's client setup runs.
     *
     * @param event the client setup event
     */
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() ->
                UtilityMenuScreen.addMenuSlot(new MeditationRadialSlot()));
    }

    @Override
    public ButtonInfo render(StatsData stats) {
        return new ButtonInfo(
                MenuPaint.tr("gui.dragonminez_cultivation.focus.meditation"),
                MenuPaint.tr("message.dragonminez_cultivation.meditation.focus",
                        MeditationYield.focusLabel(currentFocus())));
    }

    @Override
    public void handle(StatsData stats, boolean rightClick) {
        // The cascade is hover-driven; a select on the root only clicks.
    }

    @Override
    public List<RadialNode> sparkingChildren(StatsData stats) {
        List<RadialNode> tracks = new ArrayList<>();
        for (Track track : Track.values()) {
            tracks.add(new TrackNode(track));
        }
        return List.copyOf(tracks);
    }

    @Override
    public ResourceLocation sparkingIcon(StatsData stats) {
        // Their aura icon marks the slot; the ring tints children only.
        return new ResourceLocation("dragonminez",
                "textures/gui/radial/aura.png");
    }

    /**
     * @return the local player's current focus id (empty without one)
     */
    private static String currentFocus() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return "";
        }
        return minecraft.player.getCapability(CultivationData.INSTANCE)
                .resolve().map(CultivationData::focus).orElse("");
    }

    /**
     * One cultivation track's radial button; hovering it opens the
     * track's focus options (the child band).
     */
    private static final class TrackNode extends AbstractRadialNode {

        private final Track track;

        private TrackNode(Track track) {
            this.track = track;
        }

        @Override
        public Component label(StatsData stats) {
            return MenuPaint.tr("gui.dragonminez_cultivation.focus.track."
                    + track.id());
        }

        @Override
        public ResourceLocation icon(StatsData stats) {
            // The white ki burst - tinted per track below.
            return icon("godforms");
        }

        @Override
        public int iconTint(StatsData stats) {
            return switch (track) {
                case PHYSICAL -> 0xFFFF8A7A;
                case ENERGY -> 0xFF6BD5FF;
                case SPIRITUAL -> 0xFFC99AFF;
                default -> -1;
            };
        }

        @Override
        protected List<RadialNode> buildChildren(StatsData stats) {
            List<RadialNode> options = new ArrayList<>();
            for (FocusOptions.Option option
                    : FocusOptions.optionsFor(track)) {
                options.add(new OptionNode(option.id(), option.labelKey()));
            }
            return List.copyOf(options);
        }

        @Override
        public boolean active(StatsData stats) {
            String current = currentFocus();
            if (current.isEmpty() || "general".equals(current)
                    || "infusion".equals(current)) {
                return false;
            }
            for (FocusOptions.Option option
                    : FocusOptions.optionsFor(track)) {
                if (option.id().equals(current)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public int labelColor(StatsData stats) {
            return active(stats) ? GREEN : 0xFFFFFF;
        }

        @Override
        public void onSelect(StatsData stats) {
            // Expandable: the ring opens the child band on its own.
        }
    }

    /**
     * One pickable focus option; selecting it sends the pick to the
     * server and lights up while it is the active focus.
     */
    private static final class OptionNode extends AbstractRadialNode {

        private final String focusId;
        private final String labelKey;

        private OptionNode(String focusId, String labelKey) {
            this.focusId = focusId;
            this.labelKey = labelKey;
        }

        @Override
        public Component label(StatsData stats) {
            return MenuPaint.tr(labelKey);
        }

        @Override
        public ResourceLocation icon(StatsData stats) {
            return PLACEHOLDER;
        }

        @Override
        public boolean active(StatsData stats) {
            return focusId.equals(currentFocus());
        }

        @Override
        public int labelColor(StatsData stats) {
            return active(stats) ? GREEN : 0xFFFFFF;
        }

        @Override
        public void onSelect(StatsData stats) {
            CultivationNetwork.CHANNEL.send(
                    PacketDistributor.SERVER.with(() -> null),
                    new FocusC2S(focusId));
            playClick();
        }
    }
}
//?}
