package org.bitwisemadness.dragonminezcultivation.realm;

import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

/**
 * Parses the datapack colour palettes (canon A112) and feeds
 * {@link RealmPaletteHolder} - the house datapack pattern, mirrored
 * from {@link RealmLadderManager}: one file per track at
 * {@code data/dragonminez_cultivation/colors/<track>.json}, only our
 * namespace is read, and the reload path is deliberately forgiving -
 * a malformed palette is <b>logged and skipped</b>, never crashes the
 * server, and that track keeps its {@link RealmPaletteTables}
 * built-ins. Unlike the ladders, a track whose file is missing or
 * malformed does NOT keep a previously loaded override: every reload
 * pass resets the holder first, so the pack set currently on disk
 * always decides (a removed palette file reverts the path to built-ins
 * immediately; presentation always has a fallback to land on).
 */
public final class RealmPaletteManager {

    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * The file shape: the realm colours, the grade colours and the
     * grade treatment's two knobs - mirrors
     * {@code RealmPaletteProvider}'s datagen output exactly. Colours
     * ride as {@code 0xRRGGBB} strings; an unparseable literal becomes
     * a null entry that {@link RealmPalette#validate()} reports with a
     * 1-based index so the pack author can fix the exact row.
     */
    private static final Codec<RealmPalette> PALETTE_CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    Codec.STRING.listOf().fieldOf("realms")
                            .forGetter(palette -> palette.realmColors().stream()
                                    .map(RealmPalette::formatColor).toList()),
                    Codec.STRING.listOf().fieldOf("grades")
                            .forGetter(palette -> palette.gradeColors().stream()
                                    .map(RealmPalette::formatColor).toList()),
                    Codec.DOUBLE.fieldOf("floor").forGetter(RealmPalette::floor),
                    Codec.DOUBLE.fieldOf("huePush").forGetter(RealmPalette::huePush)
            ).apply(instance, (realms, grades, floor, huePush) ->
                    new RealmPalette(decodeColors(realms), decodeColors(grades),
                            floor, huePush)));

    private RealmPaletteManager() {
    }

    /**
     * Parses one file element into a validated palette.
     *
     * @param id the file's resource id, for error messages
     * @param element the file's JSON
     * @return the palette, empty (with the reason logged) when the
     *     file is malformed - the track then falls back to built-ins
     */
    static Optional<RealmPalette> parse(ResourceLocation id, JsonElement element) {
        DataResult<RealmPalette> result =
                PALETTE_CODEC.parse(JsonOps.INSTANCE, element);
        Optional<RealmPalette> parsed = result.result();
        if (parsed.isEmpty()) {
            LOGGER.error("Skipping color palette {}: {}",
                    id, result.error()
                            .map(error -> error.message())
                            .orElse("unparseable JSON"));
            return Optional.empty();
        }
        Optional<String> invalid = parsed.get().validate();
        if (invalid.isPresent()) {
            LOGGER.error("Skipping color palette {}: {}", id, invalid.get());
            return Optional.empty();
        }
        return parsed;
    }

    /**
     * Applies one reload pass: resets every override, then loads the
     * files the current pack set ships (canon A112's explicit
     * precedence - datapack wins, absent/malformed falls back to the
     * shipped built-ins).
     *
     * @param jsons all {@code colors/<track>.json} elements by resource id
     */
    public static void apply(Map<ResourceLocation, JsonElement> jsons) {
        RealmPaletteHolder.reset();
        for (Map.Entry<ResourceLocation, JsonElement> entry : jsons.entrySet()) {
            ResourceLocation id = entry.getKey();
            if (!DragonMineZNamespace.isOurs(id)) {
                continue;
            }
            Optional<Track> track = Track.byId(id.getPath());
            if (track.isEmpty()) {
                LOGGER.warn("Ignoring color palette with unknown track id: {}", id);
                continue;
            }
            parse(id, entry.getValue()).ifPresent(palette ->
                    RealmPaletteHolder.set(track.get(), palette));
        }
    }

    private static List<Integer> decodeColors(List<String> literals) {
        return literals.stream()
                .map(literal -> RealmPalette.parseColor(literal).orElse(null))
                .toList();
    }

    /**
     * Installs a synced override map (canon A112's dedicated-server
     * channel): resets the holder first, then sets every track the map
     * carries - so a track the server ships no palette for lands on the
     * built-ins, the same precedence the datapack reload applies. Runs
     * on the CLIENT from {@code RealmPaletteSyncS2C}'s handler (the
     * one writer on a remote client); single player shares this holder
     * with the reload pass, and re-applying the same map is a no-op.
     *
     * @param overrides the server's loaded overrides by track
     */
    public static void applyOverrides(Map<Track, RealmPalette> overrides) {
        RealmPaletteHolder.reset();
        overrides.forEach(RealmPaletteHolder::set);
    }
}
