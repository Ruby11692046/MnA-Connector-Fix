package dev.mnafix;

import com.mna.api.items.ITieredItem;
import com.mna.api.recipes.IMARecipe;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Minecraft-facing half of the tier fix. Replaces the body of
 * {@code ITieredItem.resolveTier} (see {@link TierSelection} for why) while
 * preserving its contract: -2 for no recipes, 0 for recipes that set no
 * tier, otherwise the lowest gating tier. The single-enchantment result
 * filter from the original is preserved.
 *
 * <p>Common code only: no client classes are touched, so this is safe on a
 * dedicated server even though the tooltip caller is client-side.
 */
public final class TierResolver {

    /**
     * Ritual recipes whose JSON carries {@code createsItem} (MnA 3.1.11
     * data, 7 rituals). The ritual serializer's network form does not
     * carry {@code createdItem}, so on the client every ritual's result
     * is the {@code rune_ritual_metal} representation and the created
     * item (motes, spell) never appears as a candidate -- mote_air
     * displayed the eldrin-altar tier 4 instead of the ritual tier 2
     * that actually gates obtaining it (verified in client-fix21/22
     * tier probe). Supply the relation by recipe id so the ritual tier
     * counts for the created item, matching the agreed expected table.
     */
    private static final Map<String, String> RITUAL_CREATED_ITEMS = Map.of(
            "mna:rituals/ancient_stone", "mna:mote_earth",
            "mna:rituals/arcana", "mna:spell",
            "mna:rituals/deep_ocean", "mna:mote_water",
            "mna:rituals/endless_void", "mna:mote_ender",
            "mna:rituals/forgotten_lore", "mna:mote_arcane",
            "mna:rituals/searing_inferno", "mna:mote_fire",
            "mna:rituals/untamed_wind", "mna:mote_air");

    private TierResolver() {
    }

    public static int resolveTier(ITieredItem<?> self, Level level, ItemStack stack) {
        RegistryAccess access = level.registryAccess();
        ItemEnchantments stackEnchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        boolean filterEnchanted = stackEnchantments.size() == 1;

        List<TierSelection.Candidate> candidates = new ArrayList<>();
        for (RecipeHolder<?> holder : level.getRecipeManager().getRecipes()) {
            Recipe<?> recipe = holder.value();
            if (recipe == null) {
                continue;
            }
            ItemStack result = recipe.getResultItem(access);
            String createdItemId = RITUAL_CREATED_ITEMS.get(holder.id().toString());
            boolean ritualCreatesSelf = createdItemId != null
                    && createdItemId.equals(String.valueOf(
                            BuiltInRegistries.ITEM.getKey((Item) self)));
            if (!ritualCreatesSelf
                    && (result == null || result.getItem() != (Item) self)) {
                continue;
            }
            if (filterEnchanted
                    && !EnchantmentHelper.getEnchantmentsForCrafting(result).equals(stackEnchantments)) {
                continue;
            }
            ResourceLocation serializerId = BuiltInRegistries.RECIPE_SERIALIZER.getKey(recipe.getSerializer());
            boolean maRecipe = recipe instanceof IMARecipe;
            int tier = maRecipe ? ((IMARecipe) recipe).getTier() : 0;
            ResourceLocation resultId = ritualCreatesSelf
                    ? ResourceLocation.parse(createdItemId)
                    : BuiltInRegistries.ITEM.getKey(result.getItem());
            candidates.add(new TierSelection.Candidate(
                    serializerId == null ? null : serializerId.toString(),
                    classNamesOf(recipe.getClass()),
                    maRecipe, tier,
                    resultId == null ? null : resultId.toString()));
        }
        return TierSelection.choose(candidates);
    }

    /** Class name followed by superclass names, for the allowlist fallback. */
    private static List<String> classNamesOf(Class<?> type) {
        List<String> names = new ArrayList<>();
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            names.add(current.getName());
        }
        return names;
    }
}
