package dev.mnafix;

import java.lang.ref.WeakReference;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

/**
 * Iteration 16 (0.14.0): identity cache for recipe -> id.
 *
 * <p>Why: LC's {@code RecipeCompat.getId(Recipe)} (the 1.21.1 stand-in
 * for 1.20.1's O(1) {@code Recipe.getId()} field read) linearly scans
 * every recipe in the manager on every call. M&A's
 * {@code SpellPartList.validParts} calls it inside nested streams
 * (per spell part, per candidate recipe), so opening the inscription
 * table with Magichem installed (~10k recipes) froze the render
 * thread for minutes (jstack: GuiInscriptionTable.init ->
 * SpellPartList.reInit -> validParts -> RecipeCompat.getId ->
 * ClientIds.find). The same shape can hit any GUI that resolves
 * recipe ids in a loop.
 *
 * <p>This cache is rebuilt from the holder list whenever recipes are
 * (re)loaded: {@code RecipeManager.apply} (server / datapack reload)
 * and {@code RecipeManager.replaceRecipes} (client sync). Lookups
 * are identity-based, matching LC's {@code if_acmpne} semantics.
 * A miss falls through to LC's original scan, so recipes created
 * outside a manager (ownId path) keep working.
 */
public final class RecipeIdCache {

    private static volatile Map<Recipe<?>, ResourceLocation> cache = Map.of();
    private static volatile WeakReference<RecipeManager> lastManager = new WeakReference<>(null);
    private static volatile int lastSize = -1;

    private RecipeIdCache() {
    }

    public static void rebuild(RecipeManager manager) {
        IdentityHashMap<Recipe<?>, ResourceLocation> next = new IdentityHashMap<>();
        for (RecipeHolder<?> holder : manager.getRecipes()) {
            next.put(holder.value(), holder.id());
        }
        cache = next;
        lastManager = new WeakReference<>(manager);
        lastSize = next.size();
    }

    /** Returns the cached id, or null on a miss (caller falls through). */
    public static ResourceLocation lookup(Recipe<?> recipe) {
        ResourceLocation id = cache.get(recipe);
        if (id != null) {
            return id;
        }
        // Cache may predate the manager's current contents (e.g. first
        // GUI open before any rebuild hook ran on this side). Rebuild
        // once from the last seen manager if its size changed.
        RecipeManager manager = lastManager.get();
        if (manager != null && manager.getRecipes().size() != lastSize) {
            rebuild(manager);
            return cache.get(recipe);
        }
        return null;
    }
}
