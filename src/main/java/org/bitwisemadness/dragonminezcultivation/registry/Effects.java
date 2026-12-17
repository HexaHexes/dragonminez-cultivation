//? if forge {
package org.bitwisemadness.dragonminezcultivation.registry;

import java.util.function.Supplier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The mod's mob-effect registry (canon A30): one beneficial pill
 * effect per cultivation path - the meditation pill's player-facing
 * line is now the vanilla effect HUD (icon + timer), so each path
 * states itself by effect identity.
 *
 * <p>Research: DMZ's {@code MainEffects} ships only combat/status and
 * race effects (STAGGER, STUN, SAIYAN_PASSIVE, MIGHTFRUIT ...),
 * Sparking ships none, and the vanilla list has no cultivation
 * concept - so three effects are minted here, following DMZ's own
 * {@code DMZEffect} pattern (the vanilla {@link MobEffect}
 * constructor is protected).</p>
 */
public final class Effects {

    /** Item-registry-style deferred register for our mob effects. */
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS,
                    DragonMineZCultivation.MOD_ID);

    /** Body Tempering (pill_body): the physical path quickens. */
    public static final RegistryObject<MobEffect> PILL_BODY =
            EFFECTS.register("pill_body", pill(0xE0A938));

    /** Ki Condensing (pill_ki): the energy path quickens. */
    public static final RegistryObject<MobEffect> PILL_KI =
            EFFECTS.register("pill_ki", pill(0x4FA3D1));

    /** Spirit Attunement (pill_spirit): the spiritual path quickens. */
    public static final RegistryObject<MobEffect> PILL_SPIRIT =
            EFFECTS.register("pill_spirit", pill(0x9B6BCE));

    /** Herb Surge (issue #2): the low-grade spirit herb's temporary bite. */
    public static final RegistryObject<MobEffect> HERB_SURGE =
            EFFECTS.register("herb_surge", HerbMobEffect::new);

    private Effects() {
    }

    /**
     * The pill effect for one path (canon A30's HUD line).
     *
     * @param path the boosted cultivation path
     * @return that path's registered effect, or null for an unknown path
     */
    public static RegistryObject<MobEffect> pillFor(Track path) {
        if (path == null) {
            return null;
        }
        return switch (path) {
            case PHYSICAL -> PILL_BODY;
            case ENERGY -> PILL_KI;
            case SPIRITUAL -> PILL_SPIRIT;
        };
    }

    /**
     * Binds the deferred register to the mod (FML) event bus.
     *
     * @param modBus the mod (FML) event bus
     */
    public static void register(IEventBus modBus) {
        EFFECTS.register(modBus);
    }

    /**
     * A beneficial pill effect in the alchemy tint palette (layer0
     * grade colours: earth gold, spirit blue, high-spirit violet).
     *
     * @param color the HUD/particle colour
     * @return the effect supplier for the register
     */
    private static Supplier<MobEffect> pill(int color) {
        return () -> new PillMobEffect(color);
    }

    /** The vanilla constructor is protected - subclass, like DMZ does. */
    private static final class PillMobEffect extends MobEffect {
        private PillMobEffect(int color) {
            super(MobEffectCategory.BENEFICIAL, color);
        }
    }

    /**
     * The low-grade herb's combat/utility buff: attack damage and
     * movement speed per amplifier level (amplifier carries grade and
     * realm - the registry cannot vary modifiers per dose). The name
     * strings must parse as UUIDs (vanilla builds the modifier from one).
     */
    private static final class HerbMobEffect extends MobEffect {
        private HerbMobEffect() {
            super(MobEffectCategory.BENEFICIAL, 0x7FD8A0);
            this.addAttributeModifier(Attributes.ATTACK_DAMAGE,
                    "3B0F1A2C-6D4E-4F58-9A17-2C8D5E6F7A81", 0.06D,
                    AttributeModifier.Operation.MULTIPLY_TOTAL);
            this.addAttributeModifier(Attributes.MOVEMENT_SPEED,
                    "3B0F1A2C-6D4E-4F58-9A17-2C8D5E6F7A82", 0.03D,
                    AttributeModifier.Operation.MULTIPLY_TOTAL);
        }
    }
}
//?}
