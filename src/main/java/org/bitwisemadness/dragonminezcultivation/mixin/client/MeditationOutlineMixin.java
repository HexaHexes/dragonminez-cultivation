//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.client;

import com.dragonminez.common.config.ConfigManager;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.config.CultivationConfig;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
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
 * <p>Colour (canon A32) is the sitter's REALM colour - the energy
 * path's six-bucket palette, since this is the ki outline (A34's
 * per-path split) - and it breathes smoothly between that pole and
 * the meditation stage's own pair (five config-tunable pairs, the top
 * pair SSG's own gold/red); the intensity ramps from a barely-there
 * rim at Calm to SSG's outline numbers (thickness 2.5, fire 1.0, glow
 * 0.6, gradient) at Transcendent - the level-to-intensity mapping
 * retunes from {@code [aura]} config, and the fade eases in over
 * {@code auraFadeSeconds} instead of popping. The stage arrives on
 * the synced capability (the popup's head line records it
 * server-side); the outline therefore covers the local player's own
 * sit, fading when {@code stop} clears the stage.</p>
 *
 * <p>DMZ's state holders ({@code ShaderUniformState},
 * {@code TrackedShaderState}) are package-private, so the state is
 * built through reflection from this mixin - the class itself is
 * public, only its nested records are not.</p>
 */
@Mixin(targets = "com.dragonminez.client.render.shader.TransformationPostShaderManager",
        remap = false)
public final class MeditationOutlineMixin {

    /**
     * The energy path's realm colours (canon A32/A34): the A26
     * six-bucket ladder, two realms per colour over the 12-realm
     * ladder - the outline is the ki outline, so it wears the middle
     * dantian's family. FLAG (dedupe): M1's shared per-path
     * {@code RealmTints.getRealmColor(path, realm)} owns this palette
     * when it lands; the PHYSICAL and SPIRITUAL families arrive there.
     */
    private static final int[] REALM_COLORS = {
        0x9E9E9E, // Realm 0 - Mortal / Crude
        0x78C257, // Realm 1 - Low Spirit
        0x4FA3D1, // Realm 2 - Mid Spirit
        0x9B6BCE, // Realm 3 - High Spirit
        0xE0A938, // Realm 4 - Earth / Core
        0xF26D4B  // Realm 5 - Heaven / Immortal
    };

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
                // Prime the clock: a client that joins a world without
                // ever sitting must start already faded out, or the
                // fade-out branch shows a rim for one fade window.
                cultivation$fadeStartMs = stage >= 0 ? now
                        : now - (long) (CultivationConfig
                                .auraFadeSeconds() * 1000.0D) - 1L;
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
            } else {
                float progress = cultivation$eased(elapsed / fadeMs);
                fade = isOn ? progress : 1.0F - progress;
            }
            if (!isOn && fade <= 0.0F) {
                // A74.1: the fade is over - drop this mixin's own mask
                // and uniform, so no stale outline state outlives the
                // sit (the base pass re-fills both next tick).
                TRACKED_PLAYERS.remove(mc.player.getUUID());
                ACTIVE_MASK_PLAYERS.remove(mc.player.getUUID());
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
            // A32: the outline wears the sitter's realm colour and
            // breathes between it and the stage's own colour pair.
            int realm = cultivation$realmColor(data.tier(Track.ENERGY));
            float breath = cultivation$breath(now);
            int primary = cultivation$mix(realm,
                    CultivationConfig.auraStagePrimary(renderStage), breath);
            int secondary = cultivation$mix(realm,
                    CultivationConfig.auraStageSecondary(renderStage), breath);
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
     * The energy path's realm colour for one tier: the six-bucket
     * ladder (A26), two realms of the 12-realm ladder per colour, on
     * the zero-based tier index the capability carries.
     *
     * @param tier the sitter's zero-based energy tier (realm index)
     * @return that tier's realm colour
     */
    private static int cultivation$realmColor(int tier) {
        int index = tier * REALM_COLORS.length / 12;
        return REALM_COLORS[Mth.clamp(index, 0, REALM_COLORS.length - 1)];
    }

    /**
     * The colour breath (canon A32): a smooth cosine cycle between the
     * realm pole and the stage pole, restarting at the realm colour
     * whenever a sit begins or ends - a slow pulse, never a blink.
     *
     * @param now epoch millis
     * @return 0 at the realm colour, 1 at the stage colour, midway
     *         between
     */
    private static float cultivation$breath(long now) {
        double periodMs = CultivationConfig.auraOscillateSeconds() * 1000.0D;
        if (periodMs <= 0.0D) {
            return 0.0F;
        }
        double sinceStart = Math.max(0.0D,
                (double) (now - cultivation$fadeStartMs));
        double phase = (sinceStart % periodMs) / periodMs;
        return (float) (0.5D - 0.5D * Math.cos(phase * 2.0D * Math.PI));
    }

    /**
     * Blends the realm colour towards the stage colour.
     *
     * @param from the realm colour (the breath's pole)
     * @param to the stage colour (the other pole)
     * @param t 0..1 blend factor
     * @return the blended colour
     */
    private static int cultivation$mix(int from, int to, float t) {
        float blend = Math.max(0.0F, Math.min(1.0F, t));
        int r = (int) Mth.lerp(blend, (from >> 16) & 0xFF,
                (to >> 16) & 0xFF);
        int g = (int) Mth.lerp(blend, (from >> 8) & 0xFF,
                (to >> 8) & 0xFF);
        int b = (int) Mth.lerp(blend, from & 0xFF, to & 0xFF);
        return (r << 16) | (g << 8) | b;
    }

    /**
     * Smoothstep easing for the fade: slow at both ends, so the rim
     * creeps in and bleeds off instead of moving at a constant rate.
     *
     * @param x 0..1 linear progress
     * @return the eased 0..1 progress
     */
    private static float cultivation$eased(float x) {
        float t = Math.max(0.0F, Math.min(1.0F, x));
        return t * t * (3.0F - 2.0F * t);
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
