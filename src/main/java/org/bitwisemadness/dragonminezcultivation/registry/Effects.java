//? if forge {
package org.bitwisemadness.dragonminezcultivation.registry;

import java.util.List;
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
import org.bitwisemadness.dragonminezcultivation.client.color.RealmTints;
import org.bitwisemadness.dragonminezcultivation.pills.PillItem;
import org.bitwisemadness.dragonminezcultivation.realm.Track;

/**
 * The mod's mob-effect registry (canons A30 + A56 + A57 + A58): one
 * beneficial pill effect per (path, pill_type) PAIR, all nine under
 * ONE uniform id pattern {@code pill_<type>_<path>} (A58 - A30's
 * {@code pill_body}/{@code pill_ki}/{@code pill_spirit} were renamed
 * away, replaced never aliased), nourishment and temporary_buff rows
 * placeholders until their pill families land (flagged), and the
 * senzu family stays out of the table until M6's restore. The single
 * resolver {@link #pillEffect(Track, String)} feeds every reader:
 * consume, the A30 HUD line and the A49 tooltip.
 *
 * <p>Colours follow canon A57: pill type is NEVER a colour input -
 * every effect colour derives from the path's {@link RealmTints}
 * ladder at one fixed (realm, grade) anchor, so the three type-
 * variants of a path share a colour (they can never coexist; the
 * consume replaces sibling effects). RealmTints is pure arithmetic
 * (no client classes), safe to load here on servers, exactly like
 * the A7 AlchemyTintHelper precedent.</p>
 *
 * <p>Research: DMZ's {@code MainEffects} ships only combat/status and
 * race effects (STAGGER, STUN, SAIYAN_PASSIVE, MIGHTFRUIT ...),
 * Sparking ships none, and the vanilla list has no cultivation
 * concept - so the rows are minted here, following DMZ's own
 * {@code DMZEffect} pattern (the vanilla {@link MobEffect}
 * constructor is protected).</p>
 */
public final class Effects {

    /** Item-registry-style deferred register for our mob effects. */
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS,
                    DragonMineZCultivation.MOD_ID);

    /**
     * The ONE fixed colour anchor every pill effect shares (canon
     * A57): the path ladder at realm 1 - the path's signature colour.
     * Type contributes nothing; R=1 is the minimal-signal default,
     * FLAGGED for owner veto.
     *
     * <p>A83 note: the anchor used to ride the grade curve at G=9,
     * which meant "the A35 intensity at full strength". A83 replaced
     * that shared curve with per-path grade colours, so G=9 would now
     * pull the signature colour a third of the way toward the path's
     * grade swatch (measured: physical 0xB69472 - 0xBEAA9C, energy
     * 0x4076B5 - 0x7290AB, spiritual 0x58439D - 0x645C9C) and grey
     * the path's own signature out of its HUD icon. The anchor
     * therefore reads the BARE realm-1 entry - byte-for-byte the
     * colour A57 shipped - and grade colours stay a stamped-item
     * concern. FLAGGED with the A83 palette tables.</p>
     */
    private static final int EFFECT_REALM_ANCHOR = 1;

    /** Meditation x physical - pill_meditation_body (A58 uniform id). */
    public static final RegistryObject<MobEffect> PILL_MEDITATION_BODY =
            EFFECTS.register("pill_meditation_body",
                    pill(effectColor(Track.PHYSICAL)));

    /** Meditation x energy - pill_meditation_ki (A58 uniform id). */
    public static final RegistryObject<MobEffect> PILL_MEDITATION_KI =
            EFFECTS.register("pill_meditation_ki",
                    pill(effectColor(Track.ENERGY)));

    /** Meditation x spiritual - pill_meditation_spirit (A58 uniform id). */
    public static final RegistryObject<MobEffect> PILL_MEDITATION_SPIRIT =
            EFFECTS.register("pill_meditation_spirit",
                    pill(effectColor(Track.SPIRITUAL)));

    /** Nourishment x physical (A56 placeholder - family lands later). */
    public static final RegistryObject<MobEffect> PILL_NOURISHMENT_BODY =
            EFFECTS.register("pill_nourishment_body",
                    pill(effectColor(Track.PHYSICAL)));

    /** Nourishment x energy (A56 placeholder - family lands later). */
    public static final RegistryObject<MobEffect> PILL_NOURISHMENT_KI =
            EFFECTS.register("pill_nourishment_ki",
                    pill(effectColor(Track.ENERGY)));

    /** Nourishment x spiritual (A56 placeholder - family lands later). */
    public static final RegistryObject<MobEffect> PILL_NOURISHMENT_SPIRIT =
            EFFECTS.register("pill_nourishment_spirit",
                    pill(effectColor(Track.SPIRITUAL)));

    /** Temporary buff x physical (A56 placeholder - family lands later). */
    public static final RegistryObject<MobEffect> PILL_TEMPORARY_BUFF_BODY =
            EFFECTS.register("pill_temporary_buff_body",
                    pill(effectColor(Track.PHYSICAL)));

    /** Temporary buff x energy (A56 placeholder - family lands later). */
    public static final RegistryObject<MobEffect> PILL_TEMPORARY_BUFF_KI =
            EFFECTS.register("pill_temporary_buff_ki",
                    pill(effectColor(Track.ENERGY)));

    /** Temporary buff x spiritual (A56 placeholder - family lands later). */
    public static final RegistryObject<MobEffect> PILL_TEMPORARY_BUFF_SPIRIT =
            EFFECTS.register("pill_temporary_buff_spirit",
                    pill(effectColor(Track.SPIRITUAL)));

    /** Every registered pill pair (A56): the one-HUD-line sweep. */
    private static final List<RegistryObject<MobEffect>> ALL_PILL_EFFECTS =
            List.of(PILL_MEDITATION_BODY, PILL_MEDITATION_KI,
                    PILL_MEDITATION_SPIRIT, PILL_NOURISHMENT_BODY,
                    PILL_NOURISHMENT_KI, PILL_NOURISHMENT_SPIRIT,
                    PILL_TEMPORARY_BUFF_BODY, PILL_TEMPORARY_BUFF_KI,
                    PILL_TEMPORARY_BUFF_SPIRIT);

    /** Herb Surge (issue #2): the low-grade spirit herb's temporary bite. */
    public static final RegistryObject<MobEffect> HERB_SURGE =
            EFFECTS.register("herb_surge", HerbMobEffect::new);

    private Effects() {
    }

    /**
     * The paired pill effect (canon A56): effect = f(path, pill_type).
     * This is the ONE source every reader calls - the consume, the A30
     * HUD line and the A49 tooltip all resolve through it, so they can
     * never disagree. An absent type reads as the meditation pair
     * (mirror of {@link PillItem#typeOrdinal}'s 0-default); a null
     * path, the senzu type (its own family, M6) and any unknown type
     * answer null - inert.
     *
     * @param path the stamped cultivation path (may be null)
     * @param pillType the stamped {@code pill_type} value (may be null)
     * @return that pair's registered effect, or null when inert
     */
    public static RegistryObject<MobEffect> pillEffect(Track path,
            String pillType) {
        if (path == null) {
            return null;
        }
        String type = pillType == null ? PillItem.TYPE_MEDITATION : pillType;
        return switch (type) {
            case PillItem.TYPE_MEDITATION -> pillFor(path);
            case PillItem.TYPE_NOURISHMENT -> switch (path) {
                case PHYSICAL -> PILL_NOURISHMENT_BODY;
                case ENERGY -> PILL_NOURISHMENT_KI;
                case SPIRITUAL -> PILL_NOURISHMENT_SPIRIT;
            };
            case PillItem.TYPE_TEMPORARY_BUFF -> switch (path) {
                case PHYSICAL -> PILL_TEMPORARY_BUFF_BODY;
                case ENERGY -> PILL_TEMPORARY_BUFF_KI;
                case SPIRITUAL -> PILL_TEMPORARY_BUFF_SPIRIT;
            };
            // Senzu (and anything else): its own family until M6.
            default -> null;
        };
    }

    /**
     * Every registered pill pair (canon A56): the sweep that keeps
     * the A30 rule - one dose, one HUD line - true across types, not
     * just across paths.
     *
     * @return the nine pair registrations, in pairing-table order
     */
    public static List<RegistryObject<MobEffect>> allPillEffects() {
        return ALL_PILL_EFFECTS;
    }

    /**
     * The meditation pair for one path (canon A56's default row,
     * A58 uniform ids): the effect the meditation family resolves.
     *
     * @param path the boosted cultivation path
     * @return that path's registered effect, or null for an unknown path
     */
    public static RegistryObject<MobEffect> pillFor(Track path) {
        if (path == null) {
            return null;
        }
        return switch (path) {
            case PHYSICAL -> PILL_MEDITATION_BODY;
            case ENERGY -> PILL_MEDITATION_KI;
            case SPIRITUAL -> PILL_MEDITATION_SPIRIT;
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
     * The derived effect colour (canon A57): the path's ladder at the
     * fixed realm anchor - exactly {@code getRealmColor(path, R)}, the
     * signature colour A57 shipped (see {@link #EFFECT_REALM_ANCHOR}
     * for why A83 dropped the grade term), and pill type never enters.
     *
     * @param path the cultivation path whose ladder applies
     * @return the packed RGB every type-variant of the path shares
     */
    private static int effectColor(Track path) {
        return RealmTints.getRealmColor(path, EFFECT_REALM_ANCHOR);
    }

    /**
     * A beneficial pill effect carrying its derived colour.
     *
     * @param color the HUD/particle colour (A57 derivation)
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
