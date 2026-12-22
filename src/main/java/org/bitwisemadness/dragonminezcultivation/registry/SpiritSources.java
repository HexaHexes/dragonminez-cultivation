//? if forge {
package org.bitwisemadness.dragonminezcultivation.registry;

import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import org.bitwisemadness.dragonminezcultivation.LoaderAccess;

/**
 * The spirit-ore and spirit-ingot source table (canon A63, source set
 * corrected by A76): one entry per RAW material - "spirit ores are RAW
 * materials (raw copper, raw iron, raw gold ...), NOT the ore blocks"
 * - so both items are single registry entries whose {@code source}
 * stamp picks the art through the model predicate, and this table is
 * the one place that knows an entry's id, the ORE BLOCKS whose mining
 * may drop it (A66), the raw/ingot textures the models show, and
 * whether the owning mod is present here.
 *
 * <p><b>Source set (A76 survey, cited):</b></p>
 * <ul>
 *   <li>vanilla: raw iron/gold/copper + their ingots (en_us verbatim:
 *       "Raw Iron"/"Iron Ingot" etc.); drop blocks = the stone and
 *       deepslate ores of those three metals (both drop the raw item -
 *       vanilla loot), plus DMZ's namek ores of the same metals,
 *       whose loot tables drop the SAME vanilla raws (verified in
 *       {@code data/dragonminez/loot_tables/blocks/*}: silk touch
 *       gives the block, otherwise {@code minecraft:raw_iron} etc.).
 *       Nether gold ore is NOT a source (it drops gold NUGGETS), and
 *       ancient debris has no raw form.</li>
 *   <li>Immersive Engineering (optional): its five raw metals and
 *       ingots - verbatim names include IE's own spellings ("Raw
 *       Bauxite", "Aluminium Ingot"). Drop blocks = IE's stone AND
 *       deepslate ores of those metals. Every IE entry is gated by
 *       {@link #available()}: without the mod its rows never appear
 *       and its textures swap for the loader's placeholder at bake
 *       (the JSON declares only the placeholder, so a no-IE
 *       environment never even references a missing file).</li>
 *   <li>DMZ: contributes NO sources - it ships no raw metal items
 *       (its only {@code raw_*} items are dino meat), and
 *       {@code gete_debris_ore} drops ITSELF with no raw stage (its
 *       chain is ore -&gt; scrap, and gete_ingot is crafted from
 *       netherite scraps) - FLAGGED: gete, majilite and kikono are
 *       therefore dropped from the set per A76's "no raw variant =
 *       dropped" rule.</li>
 * </ul>
 *
 * <p>The {@code source} stamp value is the entry id, so refining
 * spirit ore -&gt; spirit ingot copies it verbatim and both items show
 * the same metal.</p>
 */
public final class SpiritSources {

    /**
     * The NBT stamp carrying an entry id on spirit ore and spirit
     * ingot stacks (canon A63's generalized {@code source} stamp - the
     * essence {@code source_species} pattern), read by the model
     * predicate, the display name (A76: the counterpart's verbatim
     * string) and the refining recipe.
     */
    public static final String STAMP = "source";

    /**
     * The substitution target for a texture whose owning mod is absent
     * here: a never-shown grey square in our own namespace (the rows
     * that would display it are gated away too), declared by the
     * datagen'd foreign-namespace models and resolved by the
     * {@code source_layers} loader at bake. Neutral home so neither
     * the client loader nor the datagen provider has to reference the
     * other (datagen runs on the server dist).
     */
    public static final ResourceLocation PLACEHOLDER = new ResourceLocation(
            "dragonminez_cultivation", "item/source_placeholder");

    /**
     * One source material.
     *
     * @param id the {@code source} stamp value, the model-name key and
     *     the lang-key suffix ({@code iron}, {@code lead}, ...)
     * @param modNamespace the namespace whose presence gates the rows
     *     and the textures ({@code minecraft} is always present)
     * @param sourceBlocks the ore blocks whose mining may drop this
     *     source (A66) - stone AND deepslate forms, since they all
     *     drop the same raw item
     * @param rawTexture the texture the spirit ore shows (the raw item)
     * @param ingotTexture the texture the spirit ingot shows
     */
    public record Entry(String id, String modNamespace,
                        List<ResourceLocation> sourceBlocks,
                        ResourceLocation rawTexture,
                        ResourceLocation ingotTexture) {

        /**
         * @return whether this environment carries the art (canon A63:
         *     an absent optional mod takes its rows out of the ladder -
         *     the Apotheosis gem-pouch pattern, registry/Items)
         */
        public boolean available() {
            return "minecraft".equals(modNamespace)
                    || LoaderAccess.isLoaded(modNamespace);
        }
    }

    /**
     * Every source, in model-predicate ordinal order - the datagen'd
     * override lists, the {@code source} stamps and the model names
     * ({@code spirit_ore_<id>}) all derive from this list, so they
     * can never drift.
     */
    public static final List<Entry> ALL = List.of(
            // Vanilla raw metals: raw item art + ingot art; drop
            // blocks = stone + deepslate ores + DMZ's namek twins
            // (their loot drops the same vanilla raws).
            new Entry("iron", "minecraft",
                    List.of(
                            new ResourceLocation("minecraft", "iron_ore"),
                            new ResourceLocation("minecraft", "deepslate_iron_ore"),
                            new ResourceLocation("dragonminez", "namek_iron_ore"),
                            new ResourceLocation("dragonminez", "namek_deepslate_iron_ore")),
                    new ResourceLocation("minecraft", "item/raw_iron"),
                    new ResourceLocation("minecraft", "item/iron_ingot")),
            new Entry("gold", "minecraft",
                    List.of(
                            new ResourceLocation("minecraft", "gold_ore"),
                            new ResourceLocation("minecraft", "deepslate_gold_ore"),
                            new ResourceLocation("dragonminez", "namek_gold_ore"),
                            new ResourceLocation("dragonminez", "namek_deepslate_gold_ore")),
                    new ResourceLocation("minecraft", "item/raw_gold"),
                    new ResourceLocation("minecraft", "item/gold_ingot")),
            new Entry("copper", "minecraft",
                    List.of(
                            new ResourceLocation("minecraft", "copper_ore"),
                            new ResourceLocation("minecraft", "deepslate_copper_ore"),
                            new ResourceLocation("dragonminez", "namek_copper_ore"),
                            new ResourceLocation("dragonminez", "namek_deepslate_copper_ore")),
                    new ResourceLocation("minecraft", "item/raw_copper"),
                    new ResourceLocation("minecraft", "item/copper_ingot")),
            // Immersive Engineering's five raw metals (optional gate).
            new Entry("lead", "immersiveengineering",
                    List.of(
                            new ResourceLocation("immersiveengineering", "ore_lead"),
                            new ResourceLocation("immersiveengineering", "deepslate_ore_lead")),
                    new ResourceLocation("immersiveengineering", "item/metal_raw_lead"),
                    new ResourceLocation("immersiveengineering", "item/metal_ingot_lead")),
            new Entry("silver", "immersiveengineering",
                    List.of(
                            new ResourceLocation("immersiveengineering", "ore_silver"),
                            new ResourceLocation("immersiveengineering", "deepslate_ore_silver")),
                    new ResourceLocation("immersiveengineering", "item/metal_raw_silver"),
                    new ResourceLocation("immersiveengineering", "item/metal_ingot_silver")),
            new Entry("uranium", "immersiveengineering",
                    List.of(
                            new ResourceLocation("immersiveengineering", "ore_uranium"),
                            new ResourceLocation("immersiveengineering", "deepslate_ore_uranium")),
                    new ResourceLocation("immersiveengineering", "item/metal_raw_uranium"),
                    new ResourceLocation("immersiveengineering", "item/metal_ingot_uranium")),
            new Entry("aluminum", "immersiveengineering",
                    List.of(
                            new ResourceLocation("immersiveengineering", "ore_aluminum"),
                            new ResourceLocation("immersiveengineering", "deepslate_ore_aluminum")),
                    new ResourceLocation("immersiveengineering", "item/metal_raw_aluminum"),
                    new ResourceLocation("immersiveengineering", "item/metal_ingot_aluminum")),
            new Entry("nickel", "immersiveengineering",
                    List.of(
                            new ResourceLocation("immersiveengineering", "ore_nickel"),
                            new ResourceLocation("immersiveengineering", "deepslate_ore_nickel")),
                    new ResourceLocation("immersiveengineering", "item/metal_raw_nickel"),
                    new ResourceLocation("immersiveengineering", "item/metal_ingot_nickel")));

    private SpiritSources() {
    }

    /**
     * The entries whose art this environment carries - the tab ladders
     * build from these, so an absent optional mod shrinks its own rows
     * to nothing (canon A63).
     *
     * @return the available sources, in ordinal order
     */
    public static List<Entry> available() {
        return ALL.stream().filter(Entry::available).toList();
    }

    /**
     * @param sourceBlock the block id that was just mined
     * @return the source whose raw material that ore drops, empty for any other block
     */
    public static Optional<Entry> bySourceBlock(ResourceLocation sourceBlock) {
        for (Entry entry : ALL) {
            if (entry.sourceBlocks().contains(sourceBlock)) {
                return Optional.of(entry);
            }
        }
        return Optional.empty();
    }

    /**
     * @param id the {@code source} stamp value
     * @return the entry with that id, empty when unknown
     */
    public static Optional<Entry> byId(String id) {
        for (Entry entry : ALL) {
            if (entry.id().equals(id)) {
                return Optional.of(entry);
            }
        }
        return Optional.empty();
    }

    /**
     * The model-predicate ordinal of a stamped stack: the datagen'd
     * override lists are written from {@link #ALL} in order, so the
     * ordinal IS the list index. An unknown or absent stamp answers -1
     * (no override matches, the base model shows).
     *
     * @param source the {@code source} stamp value, null/empty when unstamped
     * @return the ordinal, -1 when the stamp names no source
     */
    public static int ordinal(String source) {
        if (source == null || source.isEmpty()) {
            return -1;
        }
        for (int i = 0; i < ALL.size(); i++) {
            if (ALL.get(i).id().equals(source)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Whether a texture lives in a namespace every environment carries,
     * i.e. whether its model may reference it directly instead of
     * through the substituting {@code source_layers} loader. Vanilla art
     * ships with the game, so only {@code minecraft:} takes the plain
     * {@code item/generated} path; a foreign namespace (IE) routes
     * through the loader, which derives the REAL texture from this
     * table at bake and swaps an absent namespace's texture for the
     * placeholder - the JSON never declares a foreign path, so no
     * environment can log a missing texture.
     *
     * @param namespace the texture's namespace
     * @return true when the model can be a plain generated model
     */
    public static boolean plainModel(String namespace) {
        return "minecraft".equals(namespace);
    }

    /**
     * Resolves a variant model's texture from its MODEL NAME - the
     * loader's safe path: {@code spirit_ore_<id>}/{@code spirit_ingot_<id>}
     * names are datagen'd from this table, so the Java table stays the
     * single source of truth for art and the JSON only carries the
     * always-present placeholder.
     *
     * @param modelPath the model's registry path (no namespace)
     * @return the texture that model must show, empty when the name is
     *     not one of our variant models
     */
    public static Optional<ResourceLocation> textureForModel(String modelPath) {
        final String family;
        String id;
        if (modelPath.startsWith("spirit_ore_")) {
            family = "spirit_ore";
            id = modelPath.substring("spirit_ore_".length());
        } else if (modelPath.startsWith("spirit_ingot_")) {
            family = "spirit_ingot";
            id = modelPath.substring("spirit_ingot_".length());
        } else {
            return Optional.empty();
        }
        Optional<Entry> entry = byId(id);
        return entry.map(e -> "spirit_ore".equals(family)
                ? e.rawTexture() : e.ingotTexture());
    }
}
//?}
