//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import com.dragonminez.client.systems.kisense.KiSenseState;
import com.dragonminez.client.util.KeyBinds;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.ley.LeyVisionMode;
import org.bitwisemadness.dragonminezcultivation.network.CultivationNetwork;
import org.bitwisemadness.dragonminezcultivation.network.LeyVisionModeC2S;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

/**
 * The client half of the ki-sense ley visualisation (canon A28): the
 * shift-chord on DMZ's own Ki Sense key cycles the mode, the mode's
 * request travels to the server, and the geometry it syncs back draws
 * in-world while Ki Sense is active.
 *
 * <p>Mode semantics after canon A28.1: {@code OFF} draws nothing,
 * {@code BOTH} is Sky's own Ley Vision (the server grants and renews
 * it; Sky's styles and colours are its own), and {@code LINES} /
 * {@code NEXUS} are our gap draw for the halves Sky's options cannot
 * split today. The draw below mirrors DMZ's sense aura
 * ({@code KiSenseAuraRenderer}): the same late level stage, frustum
 * culling per object, depth testing with depth writes off so terrain
 * occludes the marks exactly like it occludes a sensed entity's aura,
 * and a distance fade over the last quarter of the configured window.
 * The mode lives here for the whole game session (an in-memory client
 * setting - it is never written to disk), and the geometry clears on
 * logout or a dimension change.</p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZCultivation.MOD_ID,
        value = Dist.CLIENT)
public final class KiSenseLeyClient {

    /** Ley line colour: the house KI cyan (the oil/pouch accent). */
    private static final int LINE_COLOR = 0x70ECFF;

    /** Nexus colour: the house Earth/Core gold, distinct from the line. */
    private static final int NEXUS_COLOR = 0xE0A938;

    /** Half-width of one drawn ley ribbon, in blocks. */
    private static final double LINE_HALF_WIDTH = 0.45D;

    /** Half-width of one nexus column arm, in blocks. */
    private static final double NEXUS_HALF_WIDTH = 0.6D;

    /** Height of one nexus column, in blocks. */
    private static final double NEXUS_HEIGHT = 14.0D;

    /** Share of the render window the fade ramps over. */
    private static final double FADE_SPAN_SHARE = 0.25D;

    /** Peak alpha of a ley ribbon. */
    private static final double LINE_ALPHA = 0.8D;

    /** Peak alpha of a nexus column's base. */
    private static final double NEXUS_ALPHA = 0.85D;

    /** The cycled mode; persists for the whole client session. */
    private static LeyVisionMode mode = LeyVisionMode.OFF;

    /** Rising-edge latch for the Ki Sense key. */
    private static boolean keyWasDown;

    /** Rising/falling-edge latch for Ki Sense's own active state. */
    private static boolean wasSenseActive;

    /** Set whenever the server may be holding a stale mode. */
    private static boolean serverKnowsMode;

    /** Set when the server should hear the current mode again. */
    private static boolean syncPending = true;

    /** The synced Ki Sense level, refreshed once per client tick. */
    private static int kiSenseLevel;

    /** The synced geometry: runs of {@code x0,z0,x1,z1}. */
    private static double[] segments = new double[0];

    /** The synced geometry: pairs of {@code x,z}. */
    private static double[] nexuses = new double[0];

    /** The dimension the geometry belongs to (null before the first). */
    private static ResourceKey<Level> dimension;

    private KiSenseLeyClient() {
    }

    /**
     * The chord: on the Ki Sense key's rising edge with Shift held the
     * mode cycles (a level below the config knob changes nothing - the
     * canon's gate), and every pending mode is pushed to the server,
     * which re-validates the level before it syncs anything back.
     *
     * @param event the client tick
     */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            keyWasDown = false;
            return;
        }
        if (dimension != null && dimension != mc.level.dimension()) {
            segments = new double[0];
            nexuses = new double[0];
            syncPending = true;
        }
        dimension = mc.level.dimension();
        kiSenseLevel = kiSenseLevel(mc);
        boolean held = mc.screen == null && KeyBinds.KI_SENSE.isDown();
        boolean pressed = held && !keyWasDown;
        keyWasDown = held;
        if (pressed && Screen.hasShiftDown()) {
            cycleMode();
        }
        boolean senseActive = KiSenseState.isActive();
        if (senseActive != wasSenseActive) {
            // The server re-grants or revokes Sky's vision on the
            // sense's own edge instead of waiting out a cadence.
            wasSenseActive = senseActive;
            syncPending = true;
        }
        if (syncPending) {
            syncPending = false;
            if (mode != LeyVisionMode.OFF || serverKnowsMode) {
                CultivationNetwork.CHANNEL.send(
                        PacketDistributor.SERVER.with(() -> null),
                        new LeyVisionModeC2S(mode.ordinal()));
                serverKnowsMode = mode != LeyVisionMode.OFF;
            }
        }
    }

    /**
     * Advances the mode one step (OFF - LINES - NEXUS - BOTH - OFF);
     * below the configured Ki Sense level the chord does nothing.
     */
    private static void cycleMode() {
        if (kiSenseLevel < CultivationConfig.kiSenseLeyVisualizationLevel()) {
            return;
        }
        mode = mode.next();
        syncPending = true;
    }

    /**
     * The world draw for the gap modes (LINES/NEXUS) only: BOTH is
     * skipped because Sky's own vision draws that mode (A28.1), and
     * OFF draws nothing - otherwise only while Ki Sense is actually
     * active, the level gate holds and the ley feature is on. The
     * server's gate decides what geometry may exist at all; this is
     * the client's half of the same rule.
     *
     * @param event the level render stage
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES
                || mode == LeyVisionMode.OFF
                || mode == LeyVisionMode.BOTH || !KiSenseState.isActive()) {
            return;
        }
        if (kiSenseLevel < CultivationConfig.kiSenseLeyVisualizationLevel()
                || !CultivationConfig.leyEnabled()) {
            return;
        }
        boolean drawLines = mode == LeyVisionMode.LINES
                || mode == LeyVisionMode.BOTH;
        boolean drawNexuses = mode == LeyVisionMode.NEXUS
                || mode == LeyVisionMode.BOTH;
        if ((!drawLines || segments.length == 0)
                && (!drawNexuses || nexuses.length == 0)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        Frustum frustum = event.getFrustum();
        Vec3 camera = event.getCamera().getPosition();
        double radius = CultivationConfig.kiSenseLeyRenderDistance();
        Matrix4f pose = event.getPoseStack().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        if (drawLines) {
            drawSegments(buffer, pose, camera, frustum, radius);
        }
        if (drawNexuses) {
            drawNexuses(buffer, pose, camera, frustum, radius, mc);
        }
        Tesselator.getInstance().end();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
    }

    /**
     * Drops the synced geometry when the session ends; the mode itself
     * is the session-persisted setting and survives.
     *
     * @param event the logout
     */
    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        segments = new double[0];
        nexuses = new double[0];
        dimension = null;
        keyWasDown = false;
        wasSenseActive = false;
        serverKnowsMode = false;
        syncPending = true;
    }

    /**
     * Stores the geometry the server synced (the packet's client half).
     *
     * @param syncedSegments the line runs
     * @param syncedNexuses the nexus points
     */
    public static void applyVision(double[] syncedSegments,
                                   double[] syncedNexuses) {
        segments = syncedSegments == null ? new double[0] : syncedSegments;
        nexuses = syncedNexuses == null ? new double[0] : syncedNexuses;
    }

    /**
     * Draws the ley ribbons: each run becomes a ground-hugging quad on
     * the surface heightmap, culled per-run against the frustum and
     * faded by camera distance.
     *
     * @param buffer the open quad buffer
     * @param pose the level's pose
     * @param camera the camera position
     * @param frustum the culling frustum (may be null)
     * @param radius the configured window
     */
    private static void drawSegments(BufferBuilder buffer, Matrix4f pose,
                                     Vec3 camera, Frustum frustum,
                                     double radius) {
        for (int i = 0; i + 3 < segments.length; i += 4) {
            double x0 = segments[i];
            double z0 = segments[i + 1];
            double x1 = segments[i + 2];
            double z1 = segments[i + 3];
            double y0 = surfaceY(Minecraft.getInstance().level, x0, z0);
            double y1 = surfaceY(Minecraft.getInstance().level, x1, z1);
            if (Double.isNaN(y0) || Double.isNaN(y1)) {
                continue;
            }
            double alpha0 = LINE_ALPHA * fade(camera, x0, y0, z0, radius);
            double alpha1 = LINE_ALPHA * fade(camera, x1, y1, z1, radius);
            if (alpha0 <= 0.0D && alpha1 <= 0.0D) {
                continue;
            }
            AABB bounds = new AABB(Math.min(x0, x1) - 1.0D,
                    Math.min(y0, y1) - 1.0D, Math.min(z0, z1) - 1.0D,
                    Math.max(x0, x1) + 1.0D, Math.max(y0, y1) + 1.0D,
                    Math.max(z0, z1) + 1.0D);
            if (frustum != null && !frustum.isVisible(bounds)) {
                continue;
            }
            double dirX = x1 - x0;
            double dirZ = z1 - z0;
            double length = Math.hypot(dirX, dirZ);
            if (length < 1.0E-3D) {
                continue;
            }
            double sideX = -dirZ / length * LINE_HALF_WIDTH;
            double sideZ = dirX / length * LINE_HALF_WIDTH;
            quad(buffer, pose, camera,
                    x0 + sideX, y0, z0 + sideZ, x0 - sideX, y0, z0 - sideZ,
                    x1 - sideX, y1, z1 - sideZ, x1 + sideX, y1, z1 + sideZ,
                    LINE_COLOR, alpha0, alpha1);
        }
    }

    /**
     * Draws the nexus markers: two crossed camera-agnostic columns per
     * nexus, standing from the surface and fading to nothing at the top.
     *
     * @param buffer the open quad buffer
     * @param pose the level's pose
     * @param camera the camera position
     * @param frustum the culling frustum (may be null)
     * @param radius the configured window
     * @param mc the client (its level carries the heightmaps)
     */
    private static void drawNexuses(BufferBuilder buffer, Matrix4f pose,
                                    Vec3 camera, Frustum frustum,
                                    double radius, Minecraft mc) {
        for (int i = 0; i + 1 < nexuses.length; i += 2) {
            double x = nexuses[i];
            double z = nexuses[i + 1];
            double y = surfaceY(mc.level, x, z);
            if (Double.isNaN(y)) {
                continue;
            }
            double alpha = NEXUS_ALPHA * fade(camera,
                    x, y + NEXUS_HEIGHT * 0.5D, z, radius);
            if (alpha <= 0.0D) {
                continue;
            }
            AABB bounds = new AABB(x - 1.0D, y, z - 1.0D,
                    x + 1.0D, y + NEXUS_HEIGHT, z + 1.0D);
            if (frustum != null && !frustum.isVisible(bounds)) {
                continue;
            }
            column(buffer, pose, camera, x - NEXUS_HALF_WIDTH, z,
                    x + NEXUS_HALF_WIDTH, z, y, alpha);
            column(buffer, pose, camera, x, z - NEXUS_HALF_WIDTH,
                    x, z + NEXUS_HALF_WIDTH, y, alpha);
        }
    }

    /**
     * One column arm: a quad from the surface up, its base at the
     * nexus alpha and its top fully faded.
     *
     * @param buffer the open quad buffer
     * @param pose the level's pose
     * @param camera the camera position
     * @param x0 the arm's start x
     * @param z0 the arm's start z
     * @param x1 the arm's end x
     * @param z1 the arm's end z
     * @param base the arm's base y
     * @param alpha the base alpha (distance-faded already)
     */
    private static void column(BufferBuilder buffer, Matrix4f pose,
                               Vec3 camera, double x0, double z0,
                               double x1, double z1, double base,
                               double alpha) {
        quad(buffer, pose, camera,
                x0, base, z0, x1, base, z1,
                x1, base + NEXUS_HEIGHT, z1,
                x0, base + NEXUS_HEIGHT, z0,
                NEXUS_COLOR, alpha, 0.0D);
    }

    /**
     * Emits one camera-relative quad with a colour and a per-endpoint
     * alpha (the second half fades toward zero on the columns).
     *
     * @param buffer the open quad buffer
     * @param pose the level's pose
     * @param camera the camera position
     * @param ax first corner x
     * @param ay first corner y
     * @param az first corner z
     * @param bx second corner x
     * @param by second corner y
     * @param bz second corner z
     * @param cx third corner x
     * @param cy third corner y
     * @param cz third corner z
     * @param dx fourth corner x
     * @param dy fourth corner y
     * @param dz fourth corner z
     * @param rgb the packed line or nexus colour
     * @param alphaA alpha of the first edge
     * @param alphaB alpha of the second edge
     */
    private static void quad(BufferBuilder buffer, Matrix4f pose,
                             Vec3 camera, double ax, double ay, double az,
                             double bx, double by, double bz,
                             double cx, double cy, double cz,
                             double dx, double dy, double dz,
                             int rgb, double alphaA, double alphaB) {
        vertex(buffer, pose, camera, ax, ay, az, rgb, alphaA);
        vertex(buffer, pose, camera, bx, by, bz, rgb, alphaA);
        vertex(buffer, pose, camera, cx, cy, cz, rgb, alphaB);
        vertex(buffer, pose, camera, dx, dy, dz, rgb, alphaB);
    }

    /**
     * One vertex: camera-relative (a world-space float would lose
     * sub-block precision far from origin) with the packed colour's
     * channels and the given alpha.
     *
     * @param buffer the open quad buffer
     * @param pose the level's pose
     * @param camera the camera position
     * @param x the world x
     * @param y the world y
     * @param z the world z
     * @param rgb the packed colour
     * @param alpha the vertex alpha (0..1)
     */
    private static void vertex(BufferBuilder buffer, Matrix4f pose,
                               Vec3 camera, double x, double y, double z,
                               int rgb, double alpha) {
        buffer.vertex(pose,
                        (float) (x - camera.x),
                        (float) (y - camera.y),
                        (float) (z - camera.z))
                .color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF,
                        (int) (Mth.clamp(alpha, 0.0D, 1.0D) * 255.0D))
                .endVertex();
    }

    /**
     * The distance fade: full inside three quarters of the window and
     * ramping to nothing at the edge, so marks never pop out.
     *
     * @param camera the camera position
     * @param x the world x
     * @param y the world y
     * @param z the world z
     * @param radius the configured window
     * @return the 0..1 distance factor
     */
    private static double fade(Vec3 camera, double x, double y, double z,
                               double radius) {
        double dx = x - camera.x;
        double dy = y - camera.y;
        double dz = z - camera.z;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double span = radius * FADE_SPAN_SHARE;
        return Mth.clamp((radius - distance) / span, 0.0D, 1.0D);
    }

    /**
     * The surface height at one point from the client's own loaded
     * chunks (the same non-loading read Sky's vision makes); an
     * unloaded chunk answers NaN and its mark is skipped.
     *
     * @param level the client level
     * @param x the world x
     * @param z the world z
     * @return the surface y, or NaN when no chunk carries it
     */
    private static double surfaceY(Level level, double x, double z) {
        int blockX = Mth.floor(x);
        int blockZ = Mth.floor(z);
        ChunkAccess chunk = level.getChunkSource().getChunk(
                blockX >> 4, blockZ >> 4, ChunkStatus.FULL, false);
        if (chunk == null) {
            return Double.NaN;
        }
        return chunk.getHeight(Heightmap.Types.WORLD_SURFACE,
                blockX & 15, blockZ & 15);
    }

    /**
     * The local Ki Sense level from DMZ's synced capability (0 when the
     * copy has not arrived - the gate then reads as unmet).
     *
     * @param mc the client
     * @return the skill level the chord and the draw are gated on
     */
    private static int kiSenseLevel(Minecraft mc) {
        StatsData data = mc.player.getCapability(StatsCapability.INSTANCE)
                .resolve().orElse(null);
        return data == null ? 0 : data.getSkills().getSkillLevel("kisense");
    }
}
//?}
