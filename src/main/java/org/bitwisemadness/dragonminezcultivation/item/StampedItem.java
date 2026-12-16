//? if forge {
package org.bitwisemadness.dragonminezcultivation.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.bitwisemadness.dragonminezcultivation.storage.PouchTags;

/**
 * The stamped item base (canon A16): an item's rarity follows the realm
 * stamped on the stack - {@code pill_realm}, {@code pouch_realm} or
 * {@code realm_stage}, whichever the family carries - so one item id
 * renders COMMON through EPIC per stack, the way enchanted books vary by
 * their own data. No realm key reads COMMON (no crash).
 */
public class StampedItem extends Item {

    private static final Rarity[] BAND_RARITIES = {
        Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC
    };

    /** -2 = not resolved yet; the ladder may only exist after a datapack reload. */
    private static volatile int cachedTierCount = -2;

    /**
     * @param properties the item properties
     */
    public StampedItem(Properties properties) {
        super(properties);
    }

    /**
     * The realm-driven rarity (canon A16): the four bands divide the
     * realm ladder's tier count (shipped 12-tier ladder: 0-2 COMMON,
     * 3-5 UNCOMMON, 6-8 RARE, 9+ EPIC). Shared with {@link PouchItem},
     * which cannot extend this class - pouches must stay BundleItems
     * (canon A3.3) - so both override with this helper.
     *
     * @param stack the stack being named
     * @return the stack's rarity
     */
    public static Rarity rarityOf(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return Rarity.COMMON;
        }
        int realm;
        if (tag.contains(PouchTags.PILL_REALM)) {
            realm = tag.getInt(PouchTags.PILL_REALM);
        } else if (tag.contains(PouchTags.POUCH_REALM)) {
            realm = tag.getInt(PouchTags.POUCH_REALM);
        } else if (tag.contains(PouchTags.REALM_STAGE)) {
            realm = tag.getInt(PouchTags.REALM_STAGE);
        } else {
            return Rarity.COMMON;
        }
        return BAND_RARITIES[RealmRarity.band(realm, tierCount())];
    }

    @Override
    public Rarity getRarity(ItemStack stack) {
        return rarityOf(stack);
    }

    private static int tierCount() {
        int count = cachedTierCount;
        if (count == -2) {
            count = 0;
            for (Track track : Track.values()) {
                count = Math.max(count, TabMatrix.realmCount(track));
            }
            cachedTierCount = count;
        }
        return count;
    }
}
//?}
