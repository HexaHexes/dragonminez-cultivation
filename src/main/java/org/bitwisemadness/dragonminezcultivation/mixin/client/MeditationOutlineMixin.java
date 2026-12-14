//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.common.config.ConfigManager;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The meditation ki outline (cultivation#1's aura, owner ruling): a
 * sitting player wears an outline through DragonMineZ' own
 * transformation-outline pipeline - the same mask and post-shader
 * system Super Saiyan God's god ki outline runs on - so the look is
 * theirs by construction.
 *
 * <p>Colour follows the meditation stage (five config-tunable pairs,
 * the top pair SSG's own gold/red) and the intensity ramps from a
 * barely-there rim at Calm to SSG's outline numbers
 * (thickness 2.5, fire 1.0, glow 0.6, gradient) at Transcendent -
 * the level-to-intensity mapping retunes from {@code [aura]} config.
 * The stage arrives on the synced capability (the popup's head line
 * records it server-side); the outline therefore covers the local
 * player's own sit, fading when {@code stop} clears the stage.</p>
 *
 * <p>DMZ's state holders ({@code ShaderUniformState},
 * {@code TrackedShaderState}) are package-private, so the state is
 * built through reflection from this mixin - the class itself is
 * public, only its nested records are not.</p>
 */
@Mixin(targets = "com.dragonminez.client.render.shader.TransformationPostShaderManager",
        remap = false)
public final class MeditationOutlineMixin {

    @Shadow
    @Final
    private static Map TRACKED_PLAYERS;

    @Shadow
    @Final
    private static Set ACTIVE_MASK_PLAYERS;

    /** The uniform-state record's constructor (ten floats). */
    private static Constructor<?> cultivation$uniformCtor;

    /** The tracked-state record's no-arg constructor. */
    private static Constructor<?> cultivation$trackedCtor;

    /** The tracked-state record's {@code uniformState} field. */
    private static Field cultivation$uniformField;

    /** The manager's active-uniform field (reflected once). */
    private static Field cultivation$activeUniform;

    /** Reflection trouble is reported once, never per tick. */
    private static boolean cultivation$reportedFailure;

    /** The last stage seen (-2 before the first sample). */
    private static int cultivation$lastStage = -2;

    /** The stage the outline wears while the sit is (or was) active. */
    private static int cultivation$lastOnStage;

    /** When the current fade in/out began (epoch millis). */
    private static long cultivation$fadeStartMs;

    private MeditationOutlineMixin() {
    }

    /**
     * Re-adds the local player's meditation outline after their own
     * per-frame bookkeeping: the meditating player wears a base form
     * (a sit ends on transformation), so their resolver drops the id
     * every tick and this tail puts it back with our stage's uniforms.
     *
     * @param mc the client
     * @param ci the injection callback
     */
    @Inject(method = "updateTrackedPlayers", at = @At("TAIL"))
    private static void cultivation$meditationOutline(Minecraft mc,
                                                      CallbackInfo ci) {
        try {
            if (mc.level == null || mc.player == null) {
                return;
            }
            CultivationData data = mc.player
                    .getCapability(CultivationData.INSTANCE)
                    .resolve().orElse(null);
            if (data == null) {
                return;
            }
            int stage = data.meditationStage();
            long now = System.currentTimeMillis();
            if (cultivation$lastStage == -2) {
                cultivation$lastStage = stage;
                cultivation$lastOnStage = Math.max(stage, 0);
                cultivation$fadeStartMs = now;
            }
            boolean wasOn = cultivation$lastStage >= 0;
            boolean isOn = stage >= 0;
            if (isOn != wasOn) {
                cultivation$fadeStartMs = now;
            }
            if (isOn) {
                cultivation$lastOnStage = stage;
            }
            cultivation$lastStage = stage;
            if (!Boolean.TRUE.equals(ConfigManager.getUserConfig()
                    .getTransformationOutlines())) {
                return;
            }
            // The outline ramps up over the sit's first seconds and
            // bleeds off when the sit ends - no sudden materialising.
            float fadeMs = (float) (CultivationConfig.auraFadeSeconds()
                    * 1000.0D);
            float elapsed = now - cultivation$fadeStartMs;
            float fade;
            if (fadeMs <= 0.0F) {
                fade = isOn ? 1.0F : 0.0F;
            } else if (isOn) {
                fade = Math.min(1.0F, elapsed / fadeMs);
            } else {
                fade = 1.0F - Math.min(1.0F, elapsed / fadeMs);
            }
            if (!isOn && fade <= 0.0F) {
                return;
            }
            int renderStage = isOn ? stage : cultivation$lastOnStage;
            float floor = (float) CultivationConfig.auraIntensityFloor();
            float t = Math.max(0.0F, Math.min(1.0F, renderStage / 4.0F));
            float k = (floor + (1.0F - floor) * t) * fade;
            float thickness =
                    (float) CultivationConfig.auraMaxThickness() * k;
            float fire = (float) CultivationConfig.auraMaxFire() * k;
            float glow = (float) CultivationConfig.auraMaxGlow() * k;
            int primary = CultivationConfig.auraStagePrimary(renderStage);
            int secondary = CultivationConfig.auraStageSecondary(renderStage);
            Object uniforms = cultivation$uniforms(
                    (primary >> 16 & 0xFF) / 255.0F,
                    (primary >> 8 & 0xFF) / 255.0F,
                    (primary & 0xFF) / 255.0F,
                    (secondary >> 16 & 0xFF) / 255.0F,
                    (secondary >> 8 & 0xFF) / 255.0F,
                    (secondary & 0xFF) / 255.0F,
                    thickness, fire, 1.0F, glow);
            Object tracked = cultivation$tracked(uniforms);
            if (uniforms == null || tracked == null) {
                return;
            }
            UUID id = mc.player.getUUID();
            TRACKED_PLAYERS.put(id, tracked);
            ACTIVE_MASK_PLAYERS.add(id);
            // The sit drives the global uniforms while its owner can
            // see themselves; in first person fall back to the
            // resolver's choice (or ours when nothing else is outlined).
            boolean firstPerson = mc.options.getCameraType().isFirstPerson();
            if (!firstPerson) {
                cultivation$setActiveUniform(uniforms);
            } else {
                cultivation$setActiveUniformIfAbsent(uniforms);
            }
        } catch (Throwable throwable) {
            if (!cultivation$reportedFailure) {
                cultivation$reportedFailure = true;
                DragonMineZCultivation.LOGGER.warn(
                        "Meditation outline skipped: {}", throwable.toString());
            }
        }
    }

    /**
     * Builds the outline uniforms for one stage.
     *
     * @return the state, or null when reflection fails (logged once)
     */
    private static Object cultivation$uniforms(float primaryR, float primaryG,
                                               float primaryB, float secondaryR,
                                               float secondaryG, float secondaryB,
                                               float thickness, float fire,
                                               float colorMode, float glow) {
        try {
            if (cultivation$uniformCtor == null) {
                Class<?> state = Class.forName("com.dragonminez.client.render."
                        + "shader.TransformationPostShaderManager$"
                        + "ShaderUniformState");
                cultivation$uniformCtor = state.getDeclaredConstructor(
                        float.class, float.class, float.class, float.class,
                        float.class, float.class, float.class, float.class,
                        float.class, float.class);
                cultivation$uniformCtor.setAccessible(true);
            }
            return cultivation$uniformCtor.newInstance(primaryR, primaryG,
                    primaryB, secondaryR, secondaryG, secondaryB, thickness,
                    fire, colorMode, glow);
        } catch (ReflectiveOperationException exception) {
            if (!cultivation$reportedFailure) {
                cultivation$reportedFailure = true;
                DragonMineZCultivation.LOGGER.warn(
                        "Meditation outline skipped: {}", exception.toString());
            }
            return null;
        }
    }

    /**
     * Builds the tracked state carrying the uniforms.
     *
     * @param uniforms the stage's uniforms
     * @return the state, or null when reflection fails (logged once)
     */
    private static Object cultivation$tracked(Object uniforms) {
        try {
            if (cultivation$trackedCtor == null) {
                Class<?> state = Class.forName("com.dragonminez.client.render."
                        + "shader.TransformationPostShaderManager$"
                        + "TrackedShaderState");
                cultivation$trackedCtor = state.getDeclaredConstructor();
                cultivation$trackedCtor.setAccessible(true);
                cultivation$uniformField =
                        state.getDeclaredField("uniformState");
                cultivation$uniformField.setAccessible(true);
            }
            Object tracked = cultivation$trackedCtor.newInstance();
            cultivation$uniformField.set(tracked, uniforms);
            return tracked;
        } catch (ReflectiveOperationException exception) {
            if (!cultivation$reportedFailure) {
                cultivation$reportedFailure = true;
                DragonMineZCultivation.LOGGER.warn(
                        "Meditation outline skipped: {}", exception.toString());
            }
            return null;
        }
    }

    /**
     * Forces the global outline uniforms to the sit's stage.
     *
     * @param uniforms the stage's uniforms
     */
    private static void cultivation$setActiveUniform(Object uniforms) {
        try {
            if (cultivation$activeUniform == null) {
                cultivation$activeUniform = Class.forName(
                                "com.dragonminez.client.render.shader."
                                        + "TransformationPostShaderManager")
                        .getDeclaredField("activeUniformState");
                cultivation$activeUniform.setAccessible(true);
            }
            cultivation$activeUniform.set(null, uniforms);
        } catch (ReflectiveOperationException exception) {
            if (!cultivation$reportedFailure) {
                cultivation$reportedFailure = true;
                DragonMineZCultivation.LOGGER.warn(
                        "Meditation outline skipped: {}", exception.toString());
            }
        }
    }

    /**
     * Sets the global outline uniforms only when nothing else claimed
     * them (the first-person fallback rule).
     *
     * @param uniforms the stage's uniforms
     */
    private static void cultivation$setActiveUniformIfAbsent(
            Object uniforms) {
        try {
            if (cultivation$activeUniform == null) {
                cultivation$activeUniform = Class.forName(
                                "com.dragonminez.client.render.shader."
                                        + "TransformationPostShaderManager")
                        .getDeclaredField("activeUniformState");
                cultivation$activeUniform.setAccessible(true);
            }
            if (cultivation$activeUniform.get(null) == null) {
                cultivation$activeUniform.set(null, uniforms);
            }
        } catch (ReflectiveOperationException exception) {
            if (!cultivation$reportedFailure) {
                cultivation$reportedFailure = true;
                DragonMineZCultivation.LOGGER.warn(
                        "Meditation outline skipped: {}", exception.toString());
            }
        }
    }
}
//?}
