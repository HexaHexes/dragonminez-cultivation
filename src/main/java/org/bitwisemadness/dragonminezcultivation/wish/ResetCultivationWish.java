//? if forge {
package org.bitwisemadness.dragonminezcultivation.wish;

import com.dragonminez.common.wish.Wish;
import net.minecraft.server.level.ServerPlayer;
import org.bitwisemadness.dragonminezcultivation.data.CultivationData;

/**
 * Canon A80 part 2's wish: the stat-reset wish's counterpart for the
 * cultivation axis - granting wipes all three paths back to the
 * first realm (the flagged scope: paths only, so DMZ stats, pending
 * AP, purity and the focus ledger stay).
 *
 * <p>The wire type is ours ({@code resetcultivation}); DMZ's
 * {@code WishTypeAdapterFactory.classForType} learns it through
 * {@code WishTypeMixin}, so the wish sync round-trips instead of
 * throwing "Unknown wish type" on the client - the same seam the
 * A31.3 material wishes sidestep by reusing a stock type, kept
 * truthful here because this wish's effect shares nothing with any
 * stock one.</p>
 */
public class ResetCultivationWish extends Wish {

    /** DMZ's wish-type vocabulary key for this wish. */
    public static final String WISH_TYPE = "resetcultivation";

    /**
     * @param name the wish's translation key
     * @param description the wish's description translation key
     */
    public ResetCultivationWish(String name, String description) {
        super(name, description, WISH_TYPE);
    }

    @Override
    public void grant(ServerPlayer player) {
        CultivationData data = player.getCapability(CultivationData.INSTANCE)
                .resolve()
                .orElse(null);
        if (data != null) {
            data.resetAllTracks();
        }
    }
}
//?}
