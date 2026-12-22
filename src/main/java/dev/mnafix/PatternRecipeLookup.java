package dev.mnafix;

import com.mna.recipes.ItemAndPatternRecipe;
import java.util.Optional;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * Iteration 21: manaweaving-altar (and Eldrin altar) crafting could
 * never start. Bytecode chain, verified on the LC-translated jar:
 * the tile builds an {@code ItemAndPatternCraftingInventory} (a
 * {@code CraftingContainer} carrying the drawn pattern ids) and calls
 * {@code RecipeCompat.getRecipeFor(manager, type, container, level)}.
 * LC's bridge converts the container with
 * {@code BridgeHelpers.input(...)}, which for any
 * {@code CraftingContainer} returns {@code asCraftInput()} -- a plain
 * {@code CraftingInput} with only the items. The pattern ids and the
 * inventory type are lost. {@code RecipeManager.getRecipeFor} then
 * calls {@code recipe.matches(RecipeInput, level)}, which LC bridges
 * back through {@code BridgeHelpers.container(...)} into a generic
 * {@code GridContainer}. {@code ManaweavingRecipe.matches} requires
 * {@code instanceof ItemAndPatternCraftingInventory}, so it is false
 * for every recipe, every time: items and patterns are accepted by
 * the altar but {@code crafting} never becomes true. In 1.20.1 the
 * same call passed the inventory itself to
 * {@code matches(CraftingContainer, Level)}.
 *
 * <p>This lookup restores the 1.20.1 semantics for the two call sites
 * that use a pattern inventory: iterate the recipes of the requested
 * type in the manager's own order (the same order
 * {@code RecipeManager.getRecipeFor} scans) and test each
 * {@link ItemAndPatternRecipe} against the original container.
 * Both redirected call sites always pass a pattern inventory and a
 * pattern-recipe type, so no other combination is reachable here.
 */
public final class PatternRecipeLookup {

    private PatternRecipeLookup() {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Optional getRecipeFor(RecipeManager manager, RecipeType type,
                                        Container container, Level level) {
        if (container instanceof CraftingContainer crafting) {
            for (Object holderObj : manager.getAllRecipesFor(type)) {
                RecipeHolder holder = (RecipeHolder) holderObj;
                Recipe recipe = holder.value();
                if (recipe instanceof ItemAndPatternRecipe patternRecipe) {
                    if (patternRecipe.matches(crafting, level)) {
                        return Optional.of(recipe);
                    }
                }
            }
            // No pattern recipe matched. In 1.20.1 this is exactly the
            // empty result; do not fall through to the lossy bridge,
            // which could only match a non-pattern recipe of this
            // type against pattern-stripped items.
            return Optional.empty();
        }
        // Both redirected call sites always pass an
        // ItemAndPatternCraftingInventory; anything else is outside
        // the verified shape and keeps the 1.20.1 "no match" outcome
        // rather than guessing through the lossy bridge.
        return Optional.empty();
    }
}
