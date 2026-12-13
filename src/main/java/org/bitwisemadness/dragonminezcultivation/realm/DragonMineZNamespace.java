package org.bitwisemadness.dragonminezcultivation.realm;

import net.minecraft.resources.ResourceLocation;

/** Namespace helper - everything content-shaped lives under our id. */
public final class DragonMineZNamespace {

    /** Our mod id / datapack namespace. */
    static final String ID = "dragonminez_cultivation";

    private DragonMineZNamespace() {
    }

    /**
     * @param id a resource id from a reload pass
     * @return true when the id belongs to this mod's namespace
     */
    public static boolean isOurs(ResourceLocation id) {
        return ID.equals(id.getNamespace());
    }
}
