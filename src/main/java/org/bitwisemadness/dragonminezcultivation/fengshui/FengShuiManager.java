//? if forge {
package org.bitwisemadness.dragonminezcultivation.fengshui;

import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import net.minecraft.resources.ResourceLocation;
import org.bitwisemadness.dragonminezcultivation.realm.DragonMineZNamespace;
import org.slf4j.Logger;

/**
 * Holds the two feng-shui rows (the five-elements table from
 * {@code fengshui/elements.json} and the form/light weights from
 * {@code fengshui/site.json}) that the site scan scores against.
 *
 * <p>The datapack reload path mirrors {@code TrickleManager}
 * (decision 9): a file that parses but is unusable is **logged and
 * skipped**, never crashes the server, and a file that fails keeps
 * its previously loaded row - while a file that disappears drops its
 * row, so packs silence one layer by deleting its file. Only files in
 * this mod's namespace are read.</p>
 */
public final class FengShuiManager {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** The two file paths this manager understands. */
    private static final Pattern FILE_ID =
            Pattern.compile("elements|site");

    /** The runtime instance the reload listener feeds. */
    public static final FengShuiManager INSTANCE = new FengShuiManager();

    private FengShuiElements elements;
    private FengShuiTerms terms;

    /**
     * Applies one reload pass: successful rows move to the next
     * state, broken files fall back to their last good row, absent
     * files drop (decision 9).
     *
     * @param jsons all {@code fengshui/<file>.json} elements by id
     */
    public void apply(Map<ResourceLocation, JsonElement> jsons) {
        FengShuiElements nextElements = null;
        FengShuiTerms nextTerms = null;
        for (Map.Entry<ResourceLocation, JsonElement> entry
                : jsons.entrySet()) {
            ResourceLocation id = entry.getKey();
            if (!DragonMineZNamespace.isOurs(id)) {
                continue;
            }
            String file = id.getPath();
            if (!FILE_ID.matcher(file).matches()) {
                LOGGER.warn("Ignoring fengshui file with unusable"
                        + " path: {}", id);
                continue;
            }
            if ("elements".equals(file)) {
                nextElements = elementsPass(id, entry.getValue());
            } else {
                nextTerms = termsPass(id, entry.getValue());
            }
        }
        elements = nextElements;
        terms = nextTerms;
        if (elements == null && terms == null) {
            LOGGER.error("No fengshui rows loaded - meditation site"
                    + " scoring stays neutral until a valid fengshui/"
                    + " datapack loads");
        }
    }

    /**
     * @param id the file's resource id
     * @param json the file's parsed JSON
     * @return the accepted row, the last good row when the file is
     *     broken, or null when it is absent or unusable
     */
    private FengShuiElements elementsPass(ResourceLocation id,
                                          JsonElement json) {
        DataResult<FengShuiElements> result =
                FengShuiCodec.ELEMENTS.parse(JsonOps.INSTANCE, json);
        Optional<FengShuiElements> row = result.result();
        if (row.isEmpty()) {
            return keepElements(id, result.error()
                    .map(error -> error.message())
                    .orElse("unparseable JSON"));
        }
        String problem = problemElements(row.get());
        if (problem != null) {
            return keepElements(id, problem);
        }
        return row.get();
    }

    /**
     * @param id the file's resource id
     * @param json the file's parsed JSON
     * @return the accepted row, the last good row when the file is
     *     broken, or null when it is absent or unusable
     */
    private FengShuiTerms termsPass(ResourceLocation id, JsonElement json) {
        DataResult<FengShuiTerms> result =
                FengShuiCodec.TERMS.parse(JsonOps.INSTANCE, json);
        Optional<FengShuiTerms> row = result.result();
        if (row.isEmpty()) {
            return keepTerms(id, result.error()
                    .map(error -> error.message())
                    .orElse("unparseable JSON"));
        }
        String problem = problemTerms(row.get());
        if (problem != null) {
            return keepTerms(id, problem);
        }
        return row.get();
    }

    /**
     * @param id the failing file's resource id
     * @param problem why the file was rejected
     * @return the previously loaded row, or null when none ever loaded
     */
    private FengShuiElements keepElements(ResourceLocation id,
                                          String problem) {
        if (elements == null) {
            LOGGER.error("Skipping fengshui file {}: {}", id, problem);
            return null;
        }
        LOGGER.error("Fengshui file {} is broken ({}); keeping its"
                + " last good row", id, problem);
        return elements;
    }

    /**
     * @param id the failing file's resource id
     * @param problem why the file was rejected
     * @return the previously loaded row, or null when none ever loaded
     */
    private FengShuiTerms keepTerms(ResourceLocation id, String problem) {
        if (terms == null) {
            LOGGER.error("Skipping fengshui file {}: {}", id, problem);
            return null;
        }
        LOGGER.error("Fengshui file {} is broken ({}); keeping its"
                + " last good row", id, problem);
        return terms;
    }

    /**
     * @param row the parsed element row
     * @return why the row is unusable, or null when it is sound
     */
    private static String problemElements(FengShuiElements row) {
        if (row.minCount() < 0 || row.minCount() > 1024) {
            return "minCount must be between 0 and 1024";
        }
        if (!Double.isFinite(row.monocultureFactor())
                || row.monocultureFactor() < 0.0D
                || row.monocultureFactor() > 1.0D) {
            return "monocultureFactor must be between 0 and 1";
        }
        for (Map.Entry<String, FengShuiElements.ElementRow> entry
                : row.elements().entrySet()) {
            String problem = problemElement(entry.getKey(), entry.getValue());
            if (problem != null) {
                return problem;
            }
        }
        return null;
    }

    /**
     * @param id the element id from the map key
     * @param element the element's row
     * @return why the row is unusable, or null when it is sound
     */
    private static String problemElement(String id,
                                         FengShuiElements.ElementRow element) {
        if (id == null || !id.matches("[a-z0-9_]+")) {
            return "element id '" + id + "' is unusable";
        }
        if (!Double.isFinite(element.weight()) || element.weight() < 0.0D) {
            return "element " + id + ": weight must be finite and"
                    + " non-negative";
        }
        if (!Double.isFinite(element.cap()) || element.cap() < 0.0D) {
            return "element " + id + ": cap must be finite and"
                    + " non-negative";
        }
        if (element.blocks().isEmpty()) {
            return "element " + id + ": blocks must not be empty";
        }
        for (String block : element.blocks()) {
            if (!usableBlockId(block)) {
                return "element " + id + ": unusable block id '" + block + "'";
            }
        }
        return null;
    }

    /**
     * @param block a block id or {@code #tag} id from an element row
     * @return true when the id parses as a resource location
     */
    private static boolean usableBlockId(String block) {
        if (block == null || block.isEmpty()) {
            return false;
        }
        try {
            new ResourceLocation(block.startsWith("#")
                    ? block.substring(1) : block);
            return true;
        } catch (RuntimeException invalid) {
            return false;
        }
    }

    /**
     * @param row the parsed form/light row
     * @return why the row is unusable, or null when it is sound
     */
    private static String problemTerms(FengShuiTerms row) {
        double[] weights = {row.backing(), row.openView(), row.waterFront(),
                row.waterBelow(), row.sky(), row.daylight()};
        for (double weight : weights) {
            if (!Double.isFinite(weight) || weight < 0.0D) {
                return "every term weight must be finite and non-negative";
            }
        }
        int[] depths = {row.backingDepth(), row.viewReach(),
                row.waterReach(), row.waterDepth()};
        for (int depth : depths) {
            if (depth < 1 || depth > 64) {
                return "depths and reaches must be between 1 and 64";
            }
        }
        return null;
    }

    /**
     * @return the loaded five-elements row, empty when none has ever
     *     loaded (the element term then reads zero)
     */
    public Optional<FengShuiElements> elements() {
        return Optional.ofNullable(elements);
    }

    /**
     * @return the loaded form/light row, empty when none has ever
     *     loaded (the form terms then read zero)
     */
    public Optional<FengShuiTerms> terms() {
        return Optional.ofNullable(terms);
    }

    /**
     * @return true when neither file has ever loaded - the site scan
     *     would only waste reads, so the scorer short-circuits
     */
    public boolean isEmpty() {
        return elements == null && terms == null;
    }

    /** Drops all loaded rows (tests only). */
    public void clear() {
        elements = null;
        terms = null;
    }
}
//?}
