//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;

/**
 * Serves one embedded HD pack straight from the mod jar: the zip's entries
 * are read into memory once per open, so the pack behaves exactly like the
 * same zip dropped into resourcepacks/ - same {@code pack.mcmeta} metadata,
 * same assets - without any file landing on disk.
 */
final class EmbeddedZipPackResources extends AbstractPackResources {

    private final Map<String, byte[]> entries;

    EmbeddedZipPackResources(String packId, String zipPath) {
        super(packId, false);
        this.entries = readZip(zipPath);
    }

    @Override
    public IoSupplier<InputStream> getRootResource(String... paths) {
        return supplier(String.join("/", paths));
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
        return supplier(pathFromLocation(type, location));
    }

    @Override
    public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
        String namespacePrefix = type.getDirectory() + "/" + namespace + "/";
        String queryPrefix = path.isEmpty() ? namespacePrefix : namespacePrefix + path + "/";
        for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
            String name = entry.getKey();
            if (!name.startsWith(queryPrefix)) {
                continue;
            }
            ResourceLocation id = ResourceLocation.tryBuild(namespace,
                    name.substring(namespacePrefix.length()));
            if (id == null) {
                DragonMineZCultivation.LOGGER.warn(
                        "Invalid path in embedded pack: {}:{}, ignoring", namespace, name);
            } else {
                byte[] data = entry.getValue();
                output.accept(id, () -> new ByteArrayInputStream(data));
            }
        }
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        String prefix = type.getDirectory() + "/";
        Set<String> namespaces = new HashSet<>();
        for (String name : entries.keySet()) {
            if (!name.startsWith(prefix)) {
                continue;
            }
            String[] parts = name.split("/", 3);
            if (parts.length < 2) {
                continue;
            }
            if (parts[1].equals(parts[1].toLowerCase(Locale.ROOT))) {
                namespaces.add(parts[1]);
            } else {
                DragonMineZCultivation.LOGGER.warn(
                        "Ignored non-lowercase namespace: {} in {}", parts[1], packId());
            }
        }
        return namespaces;
    }

    @Override
    public void close() {
        // The entries are plain byte arrays; dropping the instance frees them.
    }

    private IoSupplier<InputStream> supplier(String key) {
        byte[] data = entries.get(key);
        return data == null ? null : () -> new ByteArrayInputStream(data);
    }

    private static String pathFromLocation(PackType type, ResourceLocation location) {
        return type.getDirectory() + "/" + location.getNamespace() + "/" + location.getPath();
    }

    private static Map<String, byte[]> readZip(String zipPath) {
        try (InputStream in = EmbeddedZipPackResources.class.getResourceAsStream(zipPath)) {
            if (in == null) {
                DragonMineZCultivation.LOGGER.error(
                        "Embedded HD pack {} missing from the mod jar", zipPath);
                return Map.of();
            }
            Map<String, byte[]> read = new HashMap<>();
            try (ZipInputStream zip = new ZipInputStream(in)) {
                ZipEntry entry;
                while ((entry = zip.getNextEntry()) != null) {
                    if (!entry.isDirectory()) {
                        read.put(entry.getName(), zip.readAllBytes());
                    }
                }
            }
            return read;
        } catch (IOException e) {
            DragonMineZCultivation.LOGGER.error(
                    "Could not read embedded HD pack {}", zipPath, e);
            return Map.of();
        }
    }
}
//?}