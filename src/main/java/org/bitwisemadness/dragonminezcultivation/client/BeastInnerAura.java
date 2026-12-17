//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import com.dragonminez.client.render.shader.DMZShaders;
import com.dragonminez.client.systems.kisense.KiSenseScan;
import com.dragonminez.client.systems.kisense.KiSenseState;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.bitwisemadness.dragonminezcultivation.attribute.CultivationAttributes;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

/**
 * The spirit-beast inner circle (canon A52): while Ki Sense's search
 * pass draws its normal aura on the sensed entities, a promoted beast
 * among them also wears a smaller camera-facing ring inside that
 * aura, coloured by the beast's cultivation realm on the energy
 * ladder and brightened by its grade (canon A52.1). Called from the
 * mixin on DMZ's aura renderer right after
 * their layers, so it re-checks their own guards (search mode, stats
 * copy, aura shader) and mirrors their setup: frustum cull, depth
 * test with depth writes off, no cull.
 */
public final class BeastInnerAura {

    /** Ring segments (a smooth circle at this radius). */
    private static final int SEGMENTS = 24;

    /** Peak ring alpha, just under DMZ's 0.9 border layer. */
    private static final double RING_ALPHA = 0.85D;

    private BeastInnerAura() {
    }

    /**
     * Draws one ring per promoted beast in DMZ's search set - the
     * same entities their pass just drew an aura on, so a non-beast
     * or an unstamped beast (no realm attribute value) wears nothing
     * extra.
     *
     * @param mc the client
     * @param event the level stage carrying pose, camera and frustum
     */
    public static void render(Minecraft mc, RenderLevelStageEvent event) {
        if (!KiSenseState.isSearch() || DMZShaders.auraShader == null
                || mc.player == null || mc.level == null) {
            return;
        }
        StatsData myData = mc.player.getCapability(StatsCapability.INSTANCE)
                .resolve().orElse(null);
        if (myData == null) {
            return;
        }
        float myBp = KiSenseScan.getMyBP();
        if (myBp <= 0.0F) {
            myBp = Math.max(1.0F, myData.getBattlePower());
        }
        Frustum frustum = event.getFrustum();
        Vec3 camera = event.getCamera().getPosition();
        Quaternionf rotation = event.getCamera().rotation();
        Matrix4f matrix = event.getPoseStack().last().pose();
        float partialTick = event.getPartialTick();
        for (int id : KiSenseScan.getSearchEntities()) {
            if (!(mc.level.getEntity(id) instanceof LivingEntity living)
                    || !living.isAlive()) {
                continue;
            }
            double realm = living.getAttributeValue(
                    CultivationAttributes.SPIRIT_REALM.get());
            if (realm < 1.0D) {
                continue;
            }
            // A52.1: the grade rides the twin syncable attribute, so
            // the ring's brightness follows the beast's growth.
            int grade = (int) Math.round(living.getAttributeValue(
                    CultivationAttributes.SPIRIT_GRADE.get()));
            double ratio = KiSenseScan.getCachedBP(id)
                    / Math.max(1.0F, myBp);
            double radius = BeastAuraStyle.ringRadius(
                    living.getBbWidth(), living.getBbHeight(), ratio);
            double x = Mth.lerp(partialTick, living.xOld, living.getX());
            double y = Mth.lerp(partialTick, living.yOld, living.getY());
            double z = Mth.lerp(partialTick, living.zOld, living.getZ());
            double centerY = y + living.getBbHeight() * 0.5D;
            AABB bounds = new AABB(x - radius, centerY - radius,
                    z - radius, x + radius, centerY + radius,
                    z + radius);
            if (frustum != null && !frustum.isVisible(bounds)) {
                continue;
            }
            ring(matrix, rotation,
                    new Vec3(x - camera.x, centerY - camera.y,
                            z - camera.z),
                    radius, BeastAuraStyle.ringColor(
                            (int) Math.round(realm), grade));
        }
    }

    /**
     * One camera-facing annulus: two rings of quads between the
     * outer radius and the inner edge, vertex positions baked
     * camera-relative through the stage's pose (the same transform
     * DMZ's aura layers use).
     *
     * @param matrix the stage pose
     * @param rotation the camera rotation (the billboard basis)
     * @param centre the ring centre, camera-relative
     * @param radius the outer radius in blocks
     * @param rgb the realm colour
     */
    private static void ring(Matrix4f matrix,
                             Quaternionf rotation, Vec3 centre,
                             double radius, int rgb) {
        Vector3f right = new Vector3f(1.0F, 0.0F, 0.0F).rotate(rotation);
        Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F).rotate(rotation);
        double inner = radius * (1.0D - BeastAuraStyle.RING_THICKNESS);
        double alpha = RING_ALPHA;
        int red = rgb >> 16 & 0xFF;
        int green = rgb >> 8 & 0xFF;
        int blue = rgb & 0xFF;
        int shade = (int) (alpha * 255.0D);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS,
                DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < SEGMENTS; i++) {
            double a0 = i * Math.PI * 2.0D / SEGMENTS;
            double a1 = (i + 1) * Math.PI * 2.0D / SEGMENTS;
            corner(buffer, matrix, centre, right, up,
                    Math.cos(a0) * radius, Math.sin(a0) * radius,
                    red, green, blue, shade);
            corner(buffer, matrix, centre, right, up,
                    Math.cos(a1) * radius, Math.sin(a1) * radius,
                    red, green, blue, shade);
            corner(buffer, matrix, centre, right, up,
                    Math.cos(a1) * inner, Math.sin(a1) * inner,
                    red, green, blue, shade);
            corner(buffer, matrix, centre, right, up,
                    Math.cos(a0) * inner, Math.sin(a0) * inner,
                    red, green, blue, shade);
        }
        Tesselator.getInstance().end();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
    }

    /**
     * One ring vertex: centre plus the rotated billboard axes scaled
     * by the ring coordinates, baked through the pose.
     *
     * @param buffer the open quad buffer
     * @param matrix the stage pose
     * @param centre the ring centre, camera-relative
     * @param right the camera right axis
     * @param up the camera up axis
     * @param across the offset along the camera right axis
     * @param along the offset along the camera up axis
     * @param red the colour's red channel
     * @param green the colour's green channel
     * @param blue the colour's blue channel
     * @param shade the vertex alpha (0-255)
     */
    private static void corner(BufferBuilder buffer, Matrix4f matrix,
                               Vec3 centre, Vector3f right, Vector3f up,
                               double across, double along,
                               int red, int green, int blue, int shade) {
        double x = centre.x + right.x * across + up.x * along;
        double y = centre.y + right.y * across + up.y * along;
        double z = centre.z + right.z * across + up.z * along;
        buffer.vertex(matrix, (float) x, (float) y, (float) z)
                .color(red, green, blue, shade)
                .endVertex();
    }
}
//?}
