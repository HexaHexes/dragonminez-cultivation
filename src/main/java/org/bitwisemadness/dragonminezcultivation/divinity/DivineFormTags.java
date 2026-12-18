//? if forge {
package org.bitwisemadness.dragonminezcultivation.divinity;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

/**
 * Canon A93.2's data seam: WHICH forms are divine is a datapack
 * tag, not code - adding or removing a divine form is a JSON edit,
 * no rebuild.
 *
 * <p>Shape (our own; DMZ/Sparking ship no form-tag mechanism - see
 * the A93.2 report): every {@code data/<ns>/divine_forms/*.json}
 * file carries a vanilla-tag-style {@code "values": [...]} array;
 * rows are unioned across packs and files. A bare row
 * ({@code godforms}) tags a whole form GROUP; a dotted row
 * ({@code frostgodforms.golden}) tags ONE form inside a group.
 * Rows are lower-cased on ingest; group keys and form names are
 * compared lower-cased too.</p>
 *
 * <p>The shipped file
 * ({@code data/dragonminez_cultivation/divine_forms/default.json})
 * enumerates the A93 type-heuristic set (every god/divine-typed
 * group), A93.1's frost-demon row and A93.4's Ultra Instinct /
 * Ultra Ego rows, so behavior is preserved out of the box while
 * the set stays data-editable. Cross-pack {@code replace} is NOT
 * honoured (files merge additively): to remove a row, edit the
 * shipped file - FLAGGED for the owner.</p>
 *
 * <p>Reload: {@link DivineFormReload} feeds {@link #apply} on every
 * datapack reload (the house {@code SimpleJsonResourceReloadListener}
 * pattern). The state is swapped as one immutable record, so a
 * reload racing a read never tears - the derive walk either sees
 * the old set or the new one.</p>
 */
public final class DivineFormTags {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** The runtime instance the reload listener feeds. */
    public static final DivineFormTags INSTANCE = new DivineFormTags();

    /**
     * One tag state: the whole-group rows and the per-form rows
     * (group -> form names), both lower-case. Immutable; a reload
     * builds a fresh record and swaps it in one write.
     *
     * @param groups the whole-group rows
     * @param forms the dotted {@code group.form} rows by group
     */
    public record Rows(Set<String> groups, Map<String, Set<String>> forms) {
    }

    private volatile Rows state = new Rows(Set.of(), Map.of());

    private DivineFormTags() {
    }

    /**
     * Applies one reload pass: every file's {@code values} rows are
     * unioned into the new state (files are replaced as a whole set,
     * so a reload without our file leaves the tag EMPTY - vanilla
     * missing-tag semantics, deliberately: no tag, no divinity).
     * Malformed files are logged and skipped (decision 9's
     * crash-free rule).
     *
     * @param jsons the parsed {@code divine_forms/*.json} files
     */
    public void apply(Map<ResourceLocation, JsonElement> jsons) {
        Set<String> groups = new HashSet<>();
        Map<String, Set<String>> forms = new HashMap<>();
        int files = 0;
        int rows = 0;
        for (Map.Entry<ResourceLocation, JsonElement> entry
                : jsons.entrySet()) {
            JsonElement root = entry.getValue();
            if (root == null || !root.isJsonObject()) {
                LOGGER.warn("Ignoring divine form tag {}: not an object",
                        entry.getKey());
                continue;
            }
            JsonObject object = root.getAsJsonObject();
            JsonElement values = object.get("values");
            if (values == null || !values.isJsonArray()) {
                LOGGER.warn("Ignoring divine form tag {}: no values array",
                        entry.getKey());
                continue;
            }
            files++;
            JsonArray array = values.getAsJsonArray();
            for (JsonElement element : array) {
                if (element == null || !element.isJsonPrimitive()
                        || !element.getAsJsonPrimitive().isString()) {
                    LOGGER.warn("Skipping non-string row in {}",
                            entry.getKey());
                    continue;
                }
                String row = element.getAsString().trim()
                        .toLowerCase(Locale.ROOT);
                if (row.isEmpty()) {
                    continue;
                }
                int dot = row.indexOf('.');
                if (dot > 0 && dot < row.length() - 1) {
                    forms.computeIfAbsent(row.substring(0, dot),
                            key -> new HashSet<>())
                            .add(row.substring(dot + 1));
                } else {
                    groups.add(row);
                }
                rows++;
            }
        }
        Map<String, Set<String>> frozenForms = new HashMap<>();
        for (Map.Entry<String, Set<String>> entry : forms.entrySet()) {
            frozenForms.put(entry.getKey(), Set.copyOf(entry.getValue()));
        }
        this.state = new Rows(Set.copyOf(groups), Map.copyOf(frozenForms));
        LOGGER.info("Divine form tag loaded: {} row(s) from {} file(s)",
                rows, files);
    }

    /**
     * @param group the form group key (lower-case comparison)
     * @return true when the tag lists the whole group as divine
     */
    public boolean isDivineGroup(String group) {
        return group != null && this.state.groups()
                .contains(group.toLowerCase(Locale.ROOT));
    }

    /**
     * @param group the form group key
     * @return the per-form rows tagged inside that group (empty when
     *     none; never null)
     */
    public Set<String> formRows(String group) {
        if (group == null) {
            return Set.of();
        }
        return this.state.forms()
                .getOrDefault(group.toLowerCase(Locale.ROOT), Set.of());
    }

    /**
     * @return every current row (whole-group and dotted) as plain
     *     strings - the snapshot seam tests restore from
     */
    public Set<String> rows() {
        Rows current = this.state;
        Set<String> rows = new HashSet<>(current.groups());
        for (Map.Entry<String, Set<String>> entry
                : current.forms().entrySet()) {
            for (String form : entry.getValue()) {
                rows.add(entry.getKey() + "." + form);
            }
        }
        return rows;
    }
}
//?}
