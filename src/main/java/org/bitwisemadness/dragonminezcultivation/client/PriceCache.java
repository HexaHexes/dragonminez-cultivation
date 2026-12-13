//? if forge {
package org.bitwisemadness.dragonminezcultivation.client;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.bitwisemadness.dragonminezcultivation.network.PricesSyncS2C;

/**
 * Client-side mirror of the server's price tables (WP4-D2): filled by
 * the sync packet, read by the creator's affordability check and lock
 * tooltip (and later the master shop display). Lookup mirrors the
 * server's semantics - entry first, then the default; empty means "not
 * synced yet" and callers fall back to stock behaviour. Client-only:
 * reached through the packet's DistExecutor.
 */
public final class PriceCache {

    /** One cached creation price. */
    public record CreationPrice(String track, double progress, String resource,
                                double amount) {
    }

    /** One cached teaching price. */
    public record TeachingPrice(String item, int count) {
    }

    private static volatile CreationPrice creationDefault;
    private static final Map<String, CreationPrice> CREATION_ENTRIES = new HashMap<>();
    private static volatile TeachingPrice teachingDefault;
    private static final Map<String, TeachingPrice> TEACHING_ENTRIES = new HashMap<>();

    private PriceCache() {
    }

    /**
     * Replaces the cache with a freshly synced table.
     *
     * @param packet the sync packet
     */
    public static void load(PricesSyncS2C packet) {
        CREATION_ENTRIES.clear();
        TEACHING_ENTRIES.clear();
        for (PricesSyncS2C.CreationRow row : packet.creationEntries()) {
            CREATION_ENTRIES.put(normalize(row.key()), toPrice(row));
        }
        creationDefault = toPrice(packet.creationDefault());
        for (PricesSyncS2C.TeachingRow row : packet.teachingEntries()) {
            TEACHING_ENTRIES.put(normalize(row.key()),
                    new TeachingPrice(row.item(), row.count()));
        }
        teachingDefault = new TeachingPrice(packet.teachingDefault().item(),
                packet.teachingDefault().count());
    }

    /**
     * @param kiType the technique's KiType name (case-insensitive)
     * @return the creation price, or null when nothing is synced yet
     */
    public static CreationPrice creationFor(String kiType) {
        CreationPrice entry = CREATION_ENTRIES.get(normalize(kiType));
        if (entry != null) {
            return entry;
        }
        return creationDefault;
    }

    /**
     * @param skillId the skill id (case-insensitive)
     * @return the teaching price, or null when nothing is synced yet
     */
    public static TeachingPrice teachingFor(String skillId) {
        TeachingPrice entry = TEACHING_ENTRIES.get(normalize(skillId));
        if (entry != null) {
            return entry;
        }
        return teachingDefault;
    }

    /** Drops everything (datapack reload edge / disconnect). */
    public static void clear() {
        CREATION_ENTRIES.clear();
        TEACHING_ENTRIES.clear();
        creationDefault = null;
        teachingDefault = null;
    }

    private static CreationPrice toPrice(PricesSyncS2C.CreationRow row) {
        return new CreationPrice(row.track(), row.progress(), row.resource(),
                row.amount());
    }

    private static String normalize(String key) {
        return key == null ? "" : key.toLowerCase(Locale.ROOT);
    }

}
//?}
