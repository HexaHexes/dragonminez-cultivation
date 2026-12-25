//? if forge {
package org.bitwisemadness.dragonminezcultivation.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import org.bitwisemadness.dragonminezcultivation.DragonMineZCultivation;

/**
 * This mod's packet channel: the price sync (WP4-D2) - the datapack
 * prices are server-only data the client must know to display and lock
 * truthfully - the cultivation state sync, the focus pick travelling
 * back from the menu's selector, the KPR/BPR AP purchase (the
 * stat screens' {@code +} buttons on rows 6/7) and the deliberate
 * breakthrough action from the Cultivation screen (canon A102.2).
 */
public final class CultivationNetwork {

    // v3 pill boost, v4 ki-sense, v5 breakthrough, v6 move-lock, v7
    // strike (A111), v8 palette sync (A112), v9 storm zone list
    // (A111 follow-up); mismatches refuse.
    private static final String PROTOCOL_VERSION = "9";

    /** The channel every cultivation packet travels on. */
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(DragonMineZCultivation.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals);

    private static int packetId;
    private static boolean registered;

    private CultivationNetwork() {
    }

    /** Registers every packet once (mod construction). */
    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        CHANNEL.registerMessage(packetId++, PricesSyncS2C.class,
                PricesSyncS2C::encode, PricesSyncS2C::decode,
                PricesSyncS2C::handle);
        CHANNEL.registerMessage(packetId++, CultivationSyncS2C.class,
                CultivationSyncS2C::encode, CultivationSyncS2C::decode,
                CultivationSyncS2C::handle);
        CHANNEL.registerMessage(packetId++, FocusC2S.class,
                FocusC2S::encode, FocusC2S::decode, FocusC2S::handle);
        CHANNEL.registerMessage(packetId++, IncreasePurityC2S.class,
                IncreasePurityC2S::encode, IncreasePurityC2S::decode,
                IncreasePurityC2S::handle);
        CHANNEL.registerMessage(packetId++, LeyVisionModeC2S.class,
                LeyVisionModeC2S::encode, LeyVisionModeC2S::decode,
                LeyVisionModeC2S::handle);
        CHANNEL.registerMessage(packetId++, LeyVisionSyncS2C.class,
                LeyVisionSyncS2C::encode, LeyVisionSyncS2C::decode,
                LeyVisionSyncS2C::handle);
        CHANNEL.registerMessage(packetId++, BreakthroughC2S.class,
                BreakthroughC2S::encode, BreakthroughC2S::decode,
                BreakthroughC2S::handle);
        CHANNEL.registerMessage(packetId++, TribulationLockS2C.class,
                TribulationLockS2C::encode, TribulationLockS2C::decode,
                TribulationLockS2C::handle);
        CHANNEL.registerMessage(packetId++, StormStrikeS2C.class,
                StormStrikeS2C::encode, StormStrikeS2C::decode,
                StormStrikeS2C::handle);
        CHANNEL.registerMessage(packetId++, RealmPaletteSyncS2C.class,
                RealmPaletteSyncS2C::encode, RealmPaletteSyncS2C::decode,
                RealmPaletteSyncS2C::handle);
        CHANNEL.registerMessage(packetId++, StormZoneS2C.class,
                StormZoneS2C::encode, StormZoneS2C::decode,
                StormZoneS2C::handle);
    }
}
//?}
