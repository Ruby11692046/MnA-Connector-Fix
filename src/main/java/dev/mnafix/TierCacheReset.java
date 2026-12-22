package dev.mnafix;

import com.mna.api.items.ITieredItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/**
 * Clears the per-item cached tier ({@code ITieredItem.getCachedTier}) for
 * every registered tiered item.
 *
 * <p>Why: {@code ITieredItem.getTier} resolves the tier once and caches it on
 * the item singleton forever; nothing in MnA 3.1.11 ever resets it (the only
 * {@code setCachedTier} callers are the item implementations themselves).
 * Item singletons survive world changes in the same JVM, so a tier resolved
 * against one recipe set (before recipe sync, on another server, or before a
 * datapack {@code /reload}) stays wrong until the game restarts. Resetting
 * to {@code TIER_NOT_CHECKED} (-1) after every recipe reload/sync makes the
 * next tooltip resolve against the current recipes. Enchanted stacks bypass
 * the cache in the original code and are unaffected.
 *
 * <p>Common code only: no client classes are touched.
 */
public final class TierCacheReset {

    private TierCacheReset() {
    }

    public static void resetAll() {
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof ITieredItem<?> tiered) {
                tiered.setCachedTier(ITieredItem.TIER_NOT_CHECKED);
            }
        }
    }
}
