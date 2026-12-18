//? if forge {
package org.bitwisemadness.dragonminezcultivation.wish;

import com.dragonminez.common.wish.DragonWishRegistry;
import com.dragonminez.common.wish.Wish;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The A31/A80 wish seam: appends our material wishes (spirit herbs,
 * beast cores) and the cultivation-reset wish to every dragon's
 * list, idempotently - both injection points (the datapack reload
 * listener and the config merge) funnel through here, so a reload
 * can never duplicate or lose a wish.
 */
public final class DragonWishInjector {

    /** The three dragon wish-list keys (DMZ's dragon ids). */
    public static final List<String> DRAGONS =
            List.of("shenron", "porunga", "porunga_daima");

    /** Translation key of the herb wish's name. */
    public static final String HERB_NAME_KEY =
            "wish.dragonminez_cultivation.spirit_herbs.name";

    /** Translation key of the herb wish's description. */
    public static final String HERB_DESC_KEY =
            "wish.dragonminez_cultivation.spirit_herbs.desc";

    /** Translation key of the core wish's name. */
    public static final String CORE_NAME_KEY =
            "wish.dragonminez_cultivation.beast_cores.name";

    /** Translation key of the core wish's description. */
    public static final String CORE_DESC_KEY =
            "wish.dragonminez_cultivation.beast_cores.desc";

    /** Translation key of the cultivation-reset wish's name. */
    public static final String RESET_NAME_KEY =
            "wish.dragonminez_cultivation.reset_cultivation.name";

    /** Translation key of the cultivation-reset wish's description. */
    public static final String RESET_DESC_KEY =
            "wish.dragonminez_cultivation.reset_cultivation.desc";

    private DragonWishInjector() {
    }

    /**
     * Rebuilds the server wish map with our material wishes present on
     * every dragon exactly once, whatever the datapack and config files
     * carried.
     */
    public static void inject() {
        Map<String, List<Wish>> source = DragonWishRegistry.getServerWishes();
        Map<String, List<Wish>> merged = new LinkedHashMap<>(source);
        for (String dragon : DRAGONS) {
            List<Wish> list = new ArrayList<>(merged.getOrDefault(dragon, List.of()));
            list.removeIf(DragonWishInjector::isOurs);
            list.add(new RealmMaterialWish(HERB_NAME_KEY, HERB_DESC_KEY,
                    dragon, RealmMaterialWish.Kind.HERB));
            list.add(new RealmMaterialWish(CORE_NAME_KEY, CORE_DESC_KEY,
                    dragon, RealmMaterialWish.Kind.CORE));
            // Canon A80 part 2: the stat-reset wish's cultivation
            // counterpart rides every dragon like our other wishes
            // (flagged: DMZ ships its stat reset on Porunga only).
            list.add(new ResetCultivationWish(RESET_NAME_KEY, RESET_DESC_KEY));
            merged.put(dragon, list);
        }
        DragonWishRegistry.setServerWishes(merged);
    }

    /**
     * @param wish any wish from a loaded list
     * @return true when the wish is one of ours (by name key)
     */
    private static boolean isOurs(Wish wish) {
        if (wish == null) {
            return false;
        }
        String name = wish.getName();
        return HERB_NAME_KEY.equals(name) || CORE_NAME_KEY.equals(name)
                || RESET_NAME_KEY.equals(name);
    }
}
//?}
