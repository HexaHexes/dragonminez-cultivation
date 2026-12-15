//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import com.dragonminez.client.gui.UtilityMenuScreen;
import com.dragonminez.client.gui.radial.AbstractRadialNode;
import com.dragonminez.client.gui.radial.RadialNode;
import com.dragonminez.client.gui.radial.nodes.CategoryNode;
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
import org.bitwisemadness.dragonminezcultivation.alchemy.AlchemyFamily;
import org.bitwisemadness.dragonminezcultivation.alchemy.AlchemyManager;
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
 * <p>Shaped after DragonMineZ's own form buttons (owner ruling): the
 * track buttons are {@link CategoryNode}s exactly like the form groups
 * (label, icon, children revealed on hover, plain white label), and the
 * option buttons follow {@code FormSelectNode} - green while they are
 * the pick, red otherwise, a toggle sound on selection, a stable
 * {@code orderKey}. The slot rides DMZ's public {@code addMenuSlot} API
 * and Sparking's published {@link SparkingRadialSlot} children seam
 * (their mixin on the adapter - the same integration their absorption
 * slot uses), so no mixin of ours touches the radial menu.</p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZCultivation.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MeditationRadialSlot
        implements IUtilityMenuSlot, SparkingRadialSlot {

    /** The default focus id - the plain qi sit, before any pick. */
    private static final String DEFAULT_FOCUS = "realm";

    /**
     * The stable track buttons. Sparking's adapter mixin overwrites
     * {@code children()} with a direct {@code sparkingChildren()} call,
     * so every call used to mint fresh {@link TrackNode}s - and DMZ's
     * hover compares nodes by identity ({@code hover.path.contains}),
     * so the render pass never matched the resolve pass: the track
     * buttons never lit and their options never drew (owner report:
     * "the Physical, Energy and Spiritual buttons don't work"). One
     * instance list per slot now, rebuilt only when the alchemy
     * families change (the spiritual track's options read them).
     */
    private List<RadialNode> tracks;
    private List<AlchemyFamily> tracksFamilies;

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
        String focus = currentFocus();
        boolean picked = !focus.isEmpty() && !DEFAULT_FOCUS.equals(focus);
        return new ButtonInfo(
                MenuPaint.tr("gui.dragonminez_cultivation.focus.meditation"),
                MenuPaint.tr("message.dragonminez_cultivation.meditation.focus",
                        MeditationYield.focusLabel(focus)),
                picked);
    }

    @Override
    public void handle(StatsData stats, boolean rightClick) {
        // The cascade is hover-driven; a select on the root only clicks.
    }

    @Override
    public List<RadialNode> sparkingChildren(StatsData stats) {
        List<AlchemyFamily> families = AlchemyManager.INSTANCE.families();
        if (tracks == null || tracksFamilies != families) {
            List<RadialNode> built = new ArrayList<>();
            for (Track track : Track.values()) {
                built.add(new TrackNode(track));
            }
            tracks = List.copyOf(built);
            tracksFamilies = families;
        }
        return tracks;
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
     * One cultivation track's radial button - DMZ's form-group shape
     * ({@link CategoryNode}): label and icon up front, the focus options
     * revealed as child sectors on hover, plain white label like every
     * other category.
     */
    private static final class TrackNode extends CategoryNode {

        private final Track track;
        private final int tint;

        private TrackNode(Track track) {
            super(MenuPaint.tr("gui.dragonminez_cultivation.focus.track."
                    + track.id()), icon("godforms"));
            this.track = track;
            this.tint = switch (track) {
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
                options.add(new OptionNode(option.id(), option.labelKey(),
                        tint));
            }
            return List.copyOf(options);
        }
    }

    /**
     * One pickable focus option - {@code FormSelectNode}'s shape: green
     * while it is the active pick, red otherwise, a toggle sound on
     * selection, and a stable order key.
     */
    private static final class OptionNode extends AbstractRadialNode {

        private final String focusId;
        private final String labelKey;
        private final int tint;

        private OptionNode(String focusId, String labelKey, int tint) {
            this.focusId = focusId;
            this.labelKey = labelKey;
            this.tint = tint;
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
        public int iconTint(StatsData stats) {
            return tint;
        }

        @Override
        public boolean active(StatsData stats) {
            return focusId.equals(currentFocus());
        }

        @Override
        public int labelColor(StatsData stats) {
            return active(stats) ? GREEN : RED;
        }

        @Override
        public String orderKey() {
            return "focus:" + focusId;
        }

        @Override
        public void onSelect(StatsData stats) {
            CultivationNetwork.CHANNEL.send(
                    PacketDistributor.SERVER.with(() -> null),
                    new FocusC2S(focusId));
            playToggle(true);
        }
    }
}
//?}
